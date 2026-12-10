package io.github.sandip_mods.whatsappglass.bar

import android.graphics.Color
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import io.github.sandip_mods.whatsappglass.core.GlassLog
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import kotlin.math.roundToInt

/**
 * How the bottom bar is laid out to make room for the glass capsule.
 * Two modes:
 * - [WaCapsuleLayout]: content scrolls behind the floating translucent capsule and FABs lift clear of it.
 * - [PlainLayout]: "Floating bar" off — keep native layout, overlay pill and drag only.
 */
internal interface BarLayout {
    val name: String
    val stale: Boolean

    fun capsule(out: RectF): Boolean
    fun baseOffsetY(): Float
    fun enforce(): Boolean
    fun prepare(tab: String?) {}
    fun afterLayout(tab: String?, capsuleTop: Float, compactFraction: Float) {}
    fun restore()
}

/**
 * Discovers the shared visual container holding WhatsApp's scrolling content
 * alongside the bottom bar subtree, plus coordinate mapping between them.
 */
internal class Backdrop private constructor(
    val host: ViewGroup,
    private val barBranch: View,
    private val bar: View,
) {
    private val sources = ArrayList<View>(4)
    private val originPoint = PointF()

    fun sources(): List<View> {
        sources.clear()
        for (i in 0 until host.childCount) {
            val child = host.getChildAt(i) ?: continue
            if (child === barBranch) continue
            if (child is DragLayer) continue
            if (child.visibility == View.VISIBLE && child.width > 0 && child.height > 0) {
                sources += child
            }
        }
        return sources
    }

    /** Bar's layout origin inside [host] (ancestor translations included, bar's own excluded). */
    fun origin(): PointF {
        Wa.originIn(host, bar, originPoint)
        return originPoint
    }

    fun isBehindBar(view: View): Boolean {
        var cur: Any? = view
        while (cur is View) {
            if (cur === bar || cur === barBranch) return false
            if (cur.parent === host) return true
            cur = cur.parent
        }
        return false
    }

    companion object {
        fun of(bar: View): Backdrop {
            val root = bar.rootView
            var branch: View = Wa.findBarContainer(bar) ?: bar
            var cur = branch.parent as? ViewGroup
            while (cur != null && cur !== root) {
                val hasSibling = (0 until cur.childCount).any { idx ->
                    val sibling = cur.getChildAt(idx)
                    sibling !== branch && sibling !is DragLayer &&
                        sibling.visibility == View.VISIBLE && sibling.width > 0 && sibling.height > 0
                }
                if (hasSibling) {
                    return Backdrop(cur, branch, bar)
                }
                if (cur.id == android.R.id.content) {
                    return Backdrop(cur, branch, bar)
                }
                branch = cur
                cur = cur.parent as? ViewGroup
            }
            val fallback = (bar.parent as? ViewGroup) ?: (root as ViewGroup)
            return Backdrop(fallback, bar, bar)
        }
    }
}

internal class WaCapsuleLayout(
    private val bar: ViewGroup,
    private val tabs: List<View>,
) : BarLayout {

    override val name = "WhatsApp glass capsule"

    private val density = bar.resources.displayMetrics.density
    private fun dp(value: Float) = value * density

    private val container: ViewGroup? = Wa.findBarContainer(bar)
    private val bgWrapper: View? = Wa.findBarBackground(bar)
    private val divider: View? = Wa.findBarDivider(bar.rootView)

    private val originalBarPadding = intArrayOf(bar.paddingLeft, bar.paddingTop, bar.paddingRight, bar.paddingBottom)
    private val baseBarHeight = bar.height
    private val originalContainerBg: Drawable? = container?.background
    private val originalWrapperBg: Drawable? = bgWrapper?.background
    private val originalDividerAlpha: Float? = divider?.alpha
    private val originalContainerTopMargin: Int? = (container?.layoutParams as? ViewGroup.MarginLayoutParams)?.topMargin
    private val originalContainerBottomMargin: Int? = (container?.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin
    private val originalClipBarOutline = bar.clipToOutline
    private val originalClipWrapperOutline = bgWrapper?.clipToOutline
    private val originalClipContainerOutline = container?.clipToOutline
    private val originalClipParentChildren = (container?.parent as? ViewGroup)?.clipChildren
    private val originalClipParentOutline = (container?.parent as? ViewGroup)?.clipToOutline
    private val savedFabs = HashMap<View, Float>()

    override val stale: Boolean
        get() = !bar.isAttachedToWindow

    init {
        disableClipping(bar)
        (bgWrapper as? ViewGroup)?.let(::disableClipping)
        container?.let(::disableClipping)
        (container?.parent as? ViewGroup)?.let(::disableClipping)
    }

    override fun capsule(out: RectF): Boolean {
        val w = bar.width.toFloat()
        val h = bar.height.toFloat()
        if (w <= 0f || h <= 0f) return false
        val marginH = dp(GlassParams.CAPSULE_MARGIN_H_DP)
        val capH = dp(GlassParams.CAPSULE_HEIGHT_DP).coerceAtMost(h)
        // Keep full capsule height vertically inside bar with top clearance for badge & press shift.
        val availBottom = h - originalBarPadding[3]
        val top = dp(3f).coerceAtMost((availBottom - capH).coerceAtLeast(0f))
        val bottom = (top + capH).coerceAtMost(availBottom)
        if (w - marginH <= marginH || bottom <= top) return false
        out.set(marginH, top, w - marginH, bottom)
        return true
    }

    // Bottom margin is applied to bottom_nav_container so bottom_nav stays inside
    // nav_phoenix_rounded_background_container without getting top-clipped at y = 2460.
    override fun baseOffsetY(): Float = 0f

    override fun enforce(): Boolean {
        var changed = false

        // Keep WhatsApp's wrappers from outline-clipping any press/spring excursion.
        if (bar.clipToOutline) bar.clipToOutline = false
        bgWrapper?.let { if (it.clipToOutline) it.clipToOutline = false }
        container?.let { if (it.clipToOutline) it.clipToOutline = false }
        (container?.parent as? ViewGroup)?.let { p ->
            if (p.clipChildren) p.clipChildren = false
            if (p.clipToOutline) p.clipToOutline = false
        }

        // Clear native container chrome & divider so the floating glass stands cleanly over content.
        if (divider != null && divider.alpha != 0f) {
            divider.alpha = 0f
        }
        if (bgWrapper != null && bgWrapper.background != null) {
            bgWrapper.background = null
        }
        if (container != null && container.background != null) {
            container.background = null
        }

        // Overlap container behind bottom_nav and lift it together with bottom_nav by bottomMargin.
        val barH = if (baseBarHeight > 0) baseBarHeight else bar.height
        val liftB = dp(GlassParams.CAPSULE_MARGIN_BOTTOM_DP).roundToInt()
        if (container != null && barH > 0) {
            val lp = container.layoutParams as? ViewGroup.MarginLayoutParams
            val wantTop = -(barH + liftB)
            if (lp != null && (lp.topMargin != wantTop || lp.bottomMargin != liftB)) {
                GlassLog.i("WaCapsuleLayout: bottom_nav_container mar=(top=${lp.topMargin}->$wantTop, bot=${lp.bottomMargin}->$liftB)")
                lp.topMargin = wantTop
                lp.bottomMargin = liftB
                container.layoutParams = lp
                changed = true
            }
        }

        // Only adjust horizontal padding (keep top/bottom padding intact so WRAP_CONTENT height stays fixed).
        val padH = (dp(GlassParams.CAPSULE_MARGIN_H_DP) + dp(GlassParams.CAPSULE_PADDING_H_DP)).roundToInt()
        if (bar.paddingLeft != padH || bar.paddingRight != padH) {
            bar.setPadding(padH, originalBarPadding[1], padH, originalBarPadding[3])
            changed = true
        }
        return changed
    }

    override fun afterLayout(tab: String?, capsuleTop: Float, compactFraction: Float) {
        updateCompactIcons(compactFraction)
        liftFabs(capsuleTop)
    }

    private fun updateCompactIcons(compactFraction: Float) {
        val labelAlpha = if (GlassParams.COMPACT_HIDE_LABELS) {
            (1f - compactFraction * GlassParams.COMPACT_LABEL_FADE).coerceIn(0f, 1f)
        } else {
            1f
        }
        val baseIconDown = dp(3.5f)
        val baseLabelUp = -dp(1.5f)
        bar.clipToOutline = originalClipBarOutline
        if (bgWrapper != null && originalClipWrapperOutline != null) {
            bgWrapper.clipToOutline = originalClipWrapperOutline
        }
        if (container != null && originalClipContainerOutline != null) {
            container.clipToOutline = originalClipContainerOutline
        }
        (container?.parent as? ViewGroup)?.let { p ->
            originalClipParentChildren?.let { p.clipChildren = it }
            originalClipParentOutline?.let { p.clipToOutline = it }
        }
        for (tabView in tabs) {
            val labels = Wa.labelsGroup(tabView)
            val icon = Wa.iconContainer(tabView)
            if (labels != null) {
                if (labels.alpha != labelAlpha) labels.alpha = labelAlpha
                if (labels.translationY != baseLabelUp) labels.translationY = baseLabelUp
            }
            if (icon != null && labels != null && labels.height > 0) {
                val compactShift = if (GlassParams.COMPACT_HIDE_LABELS) {
                    (labels.height * 0.24f) * (1f - labelAlpha)
                } else {
                    0f
                }
                val targetTy = baseIconDown * labelAlpha + compactShift
                if (icon.translationY != targetTy) icon.translationY = targetTy
            }
        }
    }

    private fun liftFabs(capsuleTop: Float) {
        if (capsuleTop <= 0f) return
        val clearance = dp(14f)
        val wantMaxBottom = capsuleTop - clearance
        val root = bar.rootView ?: return
        val loc = IntArray(2)
        val fabs = Wa.findFabs(root)
        var maxLift = 0f
        for (fab in fabs) {
            if (!fab.isShown || fab.height == 0) {
                savedFabs.remove(fab)?.let { fab.translationY = it }
                continue
            }
            val baseTy = savedFabs.getOrPut(fab) { fab.translationY }
            fab.getLocationInWindow(loc)
            val restBottom = (loc[1] + fab.height.toFloat()) - (fab.translationY - baseTy)
            val need = (restBottom - wantMaxBottom).coerceAtLeast(0f)
            if (need > maxLift) maxLift = need
        }
        for (fab in fabs) {
            if (!fab.isShown || fab.height == 0) continue
            val baseTy = savedFabs[fab] ?: continue
            val targetTy = baseTy - maxLift
            if (fab.translationY != targetTy) fab.translationY = targetTy
        }
    }

    override fun restore() {
        bar.setPadding(originalBarPadding[0], originalBarPadding[1], originalBarPadding[2], originalBarPadding[3])
        if (divider != null && originalDividerAlpha != null) divider.alpha = originalDividerAlpha
        if (bgWrapper != null && bgWrapper.background == null && originalWrapperBg != null) {
            bgWrapper.background = originalWrapperBg
        }
        if (container != null) {
            if (container.background == null && originalContainerBg != null) {
                container.background = originalContainerBg
            }
            val lp = container.layoutParams as? ViewGroup.MarginLayoutParams
            if (lp != null && (
                (originalContainerTopMargin != null && lp.topMargin != originalContainerTopMargin) ||
                    (originalContainerBottomMargin != null && lp.bottomMargin != originalContainerBottomMargin)
                )
            ) {
                originalContainerTopMargin?.let { lp.topMargin = it }
                originalContainerBottomMargin?.let { lp.bottomMargin = it }
                container.layoutParams = lp
            }
        }
        bar.clipToOutline = originalClipBarOutline
        if (bgWrapper != null && originalClipWrapperOutline != null) {
            bgWrapper.clipToOutline = originalClipWrapperOutline
        }
        if (container != null && originalClipContainerOutline != null) {
            container.clipToOutline = originalClipContainerOutline
        }
        (container?.parent as? ViewGroup)?.let { p ->
            originalClipParentChildren?.let { p.clipChildren = it }
            originalClipParentOutline?.let { p.clipToOutline = it }
        }
        for (tabView in tabs) {
            Wa.labelsGroup(tabView)?.let {
                it.alpha = 1f
                it.translationY = 0f
            }
            Wa.iconContainer(tabView)?.translationY = 0f
        }
        for ((fab, baseTy) in savedFabs) {
            fab.translationY = baseTy
        }
        savedFabs.clear()
    }

    companion object {
        private fun disableClipping(vg: ViewGroup) {
            vg.clipChildren = false
            vg.clipToPadding = false
            vg.clipToOutline = false
        }
    }
}

internal class PlainLayout(private val bar: View, private val tabs: List<View>) : BarLayout {
    override val name = "no capsule"
    override val stale = false

    private val rect = RectF()

    override fun capsule(out: RectF): Boolean {
        if (tabs.isEmpty() || tabs.first().height <= 0) return false
        Wa.rectIn(bar, tabs.first(), rect)
        val left = rect.left
        val top = rect.top
        val bottom = rect.bottom
        Wa.rectIn(bar, tabs.last(), rect)
        out.set(left, top, rect.right, bottom)
        return out.width() > 0f && out.height() > 0f
    }

    override fun baseOffsetY() = 0f
    override fun enforce() = false
    override fun restore() = Unit
}
