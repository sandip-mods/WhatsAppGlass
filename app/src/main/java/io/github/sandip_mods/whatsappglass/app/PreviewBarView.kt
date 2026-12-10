package io.github.sandip_mods.whatsappglass.app

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.OverScroller
import android.widget.TextView
import io.github.sandip_mods.whatsappglass.bar.BarTransform
import io.github.sandip_mods.whatsappglass.bar.DragLayer
import io.github.sandip_mods.whatsappglass.core.safe
import io.github.sandip_mods.whatsappglass.glass.CapsuleDrawable
import io.github.sandip_mods.whatsappglass.glass.Theme
import io.github.sandip_mods.whatsappglass.pill.PillFollower
import io.github.sandip_mods.whatsappglass.pill.PillHost
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import io.github.sandip_mods.whatsappglass.settings.Settings
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PREVIEW_NAV_INSET_DP = 14f

/**
 * Live preview of WhatsApp Glass using the real [CapsuleDrawable], [PillHost],
 * [BarTransform], and [DragLayer] over a realistic WhatsApp feed with real photos.
 */
@SuppressLint("ViewConstructor")
internal class PreviewBarView(context: Context) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = (v * density).roundToInt()
    private fun dpF(v: Float) = v * density

    var light = false
        set(value) {
            field = value
            setBackgroundColor(themeColor)
            updateTabColors()
            Settings.touch()
        }

    private val themeColor get() = if (light) Color.WHITE else 0xFF0B141A.toInt()
    private val activeColor get() = if (light) 0xFF103928.toInt() else 0xFFD9FDD3.toInt()
    private val inactiveColor get() = if (light) 0xFF54656F.toInt() else 0xFF8696A0.toInt()

    private val content = FeedView(context, { light }, ::onFeedScrolled)
    private val bar = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
    }
    private val tabs: List<LinearLayout>
    private val tabIcons = ArrayList<ImageView>(5)
    private val tabLabels = ArrayList<TextView>(5)

    private val transform = BarTransform(bar, vertical = false, renderThread = GlassParams.RENDER_THREAD)
    private val capsule = CapsuleDrawable(bar, { listOf(content) }, { themeColor }, transform, ::capsuleShape)
    private val capsuleRect = RectF()
    private val pill: PillHost
    private val follower: PillFollower

    init {
        setBackgroundColor(themeColor)
        clipChildren = false
        addView(content, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val spec = listOf(
            Glyph.Kind.CHATS to "Chats",
            Glyph.Kind.UPDATES to "Updates",
            Glyph.Kind.COMMUNITIES to "Communities",
            Glyph.Kind.CALLS to "Calls",
            Glyph.Kind.YOU to "You",
        )
        tabs = spec.mapIndexed { i, (kind, labelText) ->
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                setOnClickListener { select(i) }

                val iconView = ImageView(context).apply {
                    setImageDrawable(Glyph(kind, density) { if (isSelected) activeColor else inactiveColor })
                }
                tabIcons += iconView
                addView(iconView, LinearLayout.LayoutParams(dp(22f), dp(22f)))

                val tv = TextView(context).apply {
                    text = labelText
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setSingleLine(true)
                    gravity = Gravity.CENTER
                    setPadding(0, dp(2f), 0, 0)
                }
                tabLabels += tv
                addView(tv, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

                val weight = if (kind == Glyph.Kind.COMMUNITIES) 1.18f else 1f
                bar.addView(this, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight))
            }
        }

        addView(bar, LayoutParams(LayoutParams.MATCH_PARENT, dp(GlassParams.CAPSULE_HEIGHT_DP), Gravity.BOTTOM).apply {
            bottomMargin = dp(PREVIEW_NAV_INSET_DP + GlassParams.CAPSULE_MARGIN_BOTTOM_DP.coerceAtLeast(0f))
        })
        bar.background = capsule
        select(0)

        pill = PillHost(bar, tabs, vertical = false, initialIndex = 0, renderThread = GlassParams.RENDER_THREAD, capsule = ::capsuleShape)
        pill.attach()
        follower = PillFollower(bar, pill.motion, ::selectedIndex) { spec[it].second }
        addView(
            DragLayer(context, bar, tabs, pill.motion, transform),
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT),
        )
    }

    private fun capsuleShape(out: RectF): Boolean {
        val margin = GlassParams.CAPSULE_MARGIN_H_DP * density
        out.set(margin, 0f, bar.width - margin, bar.height.toFloat())
        return out.width() > 0f && out.height() > 0f
    }

    private val preDraw = ViewTreeObserver.OnPreDrawListener {
        safe("preview") { onPreDraw() }
        true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        viewTreeObserver.addOnPreDrawListener(preDraw)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnPreDrawListener(preDraw)
        transform.reset()
        pill.motion.stop()
        super.onDetachedFromWindow()
    }

    private fun onPreDraw() {
        val lp = bar.layoutParams as LayoutParams
        val h = dp(GlassParams.CAPSULE_HEIGHT_DP)
        val bottom = dp(PREVIEW_NAV_INSET_DP + GlassParams.CAPSULE_MARGIN_BOTTOM_DP.coerceAtLeast(0f))
        if (lp.height != h || lp.bottomMargin != bottom) {
            lp.height = h
            lp.bottomMargin = bottom
            bar.layoutParams = lp
        }
        val padH = dp(GlassParams.CAPSULE_MARGIN_H_DP + GlassParams.CAPSULE_PADDING_H_DP)
        if (bar.paddingLeft != padH || bar.paddingRight != padH) bar.setPadding(padH, 0, padH, 0)
        if (capsuleShape(capsuleRect)) transform.setFrame(capsuleRect, 0f)
        val compactFrac = transform.compactFraction()
        val labelAlpha = if (GlassParams.COMPACT_HIDE_LABELS) (1f - compactFrac * GlassParams.COMPACT_LABEL_FADE).coerceIn(0f, 1f) else 1f
        for (i in tabs.indices) {
            val tv = tabLabels[i]
            val ic = tabIcons[i]
            if (tv.alpha != labelAlpha) tv.alpha = labelAlpha
            if (tv.height > 0 && GlassParams.COMPACT_HIDE_LABELS) {
                ic.translationY = (tv.height * 0.42f) * (1f - labelAlpha)
            }
        }
        pill.refresh()
        pill.view.color = Theme.pillFill(themeColor, GlassParams.TINT_ALPHA, GlassParams.TINT_ALPHA_LIGHT)
        follower.update()
        capsule.updateBackdrop()
        capsule.invalidateSelf()
    }

    var demoCompact = false
        set(value) {
            field = value
            if (!value) transform.setCompact(false)
        }

    private var scrollAccum = 0f

    private fun onFeedScrolled(dy: Float) {
        if (!demoCompact) return
        if ((dy > 0) != (scrollAccum > 0)) scrollAccum = 0f
        scrollAccum += dy
        if (scrollAccum > GlassParams.COMPACT_TRIGGER_DP * density) {
            transform.setCompact(true)
        } else if (scrollAccum < -GlassParams.EXPAND_TRIGGER_DP * density) {
            transform.setCompact(false)
        }
    }

    private fun select(index: Int) {
        tabs.forEachIndexed { i, tab -> tab.isSelected = i == index }
        updateTabColors()
    }

    private fun updateTabColors() {
        for (i in tabs.indices) {
            val selected = tabs[i].isSelected
            tabIcons[i].invalidate()
            tabLabels[i].setTextColor(if (selected) activeColor else inactiveColor)
        }
    }

    private fun selectedIndex(): Int? = tabs.indexOfFirst { it.isSelected }.takeIf { it >= 0 }

    private class FeedView(
        context: Context,
        private val light: () -> Boolean,
        private val onScrolled: (Float) -> Unit,
    ) : View(context) {
        private val density = resources.displayMetrics.density
        private fun dp(v: Float) = v * density
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()
        private val rect = RectF()
        private val src = Rect()

        private var scroll = 0f
        private var autoScroll = true
        private var lastFrame = SystemClock.uptimeMillis()
        private val scroller = OverScroller(context)
        private var tracker: VelocityTracker? = null
        private var lastY = 0f
        private var downY = 0f
        private var dragging = false
        private val slop = ViewConfiguration.get(context).scaledTouchSlop

        override fun onDraw(canvas: Canvas) {
            val list = PreviewPosts.posts
            val count = maxOf(1, list.size)
            val headerH = dp(46f)
            val mediaH = width * 0.62f
            val footerH = dp(34f)
            val cardH = headerH + mediaH + footerH + dp(12f)
            val cycle = cardH * count
            advance()
            val offset = ((scroll % cycle) + cycle) % cycle
            val isLight = light()
            val fg = if (isLight) 0xFF111B21.toInt() else 0xFFE9EDEF.toInt()
            val sub = if (isLight) 0xFF667781.toInt() else 0xFF8696A0.toInt()
            val now = SystemClock.uptimeMillis()

            var y = -offset
            var i = 0
            while (y < height + cardH) {
                val post = list.getOrNull(i % count)
                drawCard(canvas, y, headerH, mediaH, post, fg, sub, isLight, now, i % count)
                y += cardH
                i++
            }
            postInvalidateOnAnimation()
        }

        private fun advance() {
            val now = SystemClock.uptimeMillis()
            val dt = (now - lastFrame).coerceAtMost(100) / 1000f
            lastFrame = now
            when {
                scroller.computeScrollOffset() -> scrollBy(scroller.currY.toFloat() - scroll)
                autoScroll -> scrollBy(dp(24f) * dt)
            }
        }

        private fun scrollBy(dy: Float) {
            if (dy == 0f) return
            scroll += dy
            onScrolled(dy)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    autoScroll = false
                    scroller.forceFinished(true)
                    tracker?.recycle()
                    tracker = VelocityTracker.obtain()
                    lastY = event.y
                    downY = event.y
                    dragging = false
                    parent?.requestDisallowInterceptTouchEvent(true)
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!dragging && abs(event.y - downY) > slop) dragging = true
                    if (dragging) scrollBy(lastY - event.y)
                    lastY = event.y
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) fling(event)
                    tracker?.recycle()
                    tracker = null
                }
                MotionEvent.ACTION_CANCEL -> {
                    tracker?.recycle()
                    tracker = null
                }
            }
            tracker?.addMovement(event)
            return true
        }

        private fun fling(event: MotionEvent) {
            val t = tracker ?: return
            t.addMovement(event)
            t.computeCurrentVelocity(1000)
            scroller.fling(0, scroll.toInt(), 0, (-t.yVelocity).toInt(), 0, 0, Int.MIN_VALUE / 2, Int.MAX_VALUE / 2)
        }

        private fun drawCard(
            canvas: Canvas,
            top: Float,
            headerH: Float,
            mediaH: Float,
            post: PreviewPosts.Post?,
            fg: Int,
            sub: Int,
            isLight: Boolean,
            nowMs: Long,
            idx: Int,
        ) {
            val w = width.toFloat()
            val cx = dp(30f)
            val cy = top + headerH / 2f
            val r = dp(15f)
            val avatar = post?.avatar
            if (avatar != null) {
                canvas.save()
                path.rewind()
                path.addCircle(cx, cy, r, Path.Direction.CW)
                canvas.clipPath(path)
                rect.set(cx - r, cy - r, cx + r, cy + r)
                canvas.drawBitmap(avatar, null, rect, paint)
                canvas.restore()
            } else {
                paint.color = 0xFF25D366.toInt()
                canvas.drawCircle(cx, cy, r, paint)
            }

            titlePaint.color = fg
            titlePaint.textSize = dp(13.5f)
            canvas.drawText(post?.author ?: "WhatsApp", dp(54f), cy - dp(1f), titlePaint)

            subPaint.color = sub
            subPaint.textSize = dp(11.5f)
            canvas.drawText(post?.subtitle ?: "Just now", dp(54f), cy + dp(13f), subPaint)

            val padX = dp(12f)
            val mTop = top + headerH
            rect.set(padX, mTop, w - padX, mTop + mediaH)
            val corner = dp(14f)
            val bmp = post?.media
            if (bmp != null) {
                canvas.save()
                path.rewind()
                path.addRoundRect(rect, corner, corner, Path.Direction.CW)
                canvas.clipPath(path)
                // Gentle live Ken Burns pan/zoom on video posts to look alive behind glass.
                val zoom = if (post.isVideo) {
                    val phase = ((nowMs + idx * 1400L) % 6000L) / 6000f
                    1f + 0.08f * kotlin.math.sin(phase * Math.PI.toFloat())
                } else {
                    1f
                }
                val boxW = rect.width()
                val boxH = rect.height()
                val baseScale = maxOf(boxW / bmp.width, boxH / bmp.height) * zoom
                val sw = (boxW / baseScale).toInt().coerceIn(1, bmp.width)
                val sh = (boxH / baseScale).toInt().coerceIn(1, bmp.height)
                val sx = (bmp.width - sw) / 2
                val sy = (bmp.height - sh) / 2
                src.set(sx, sy, sx + sw, sy + sh)
                canvas.drawBitmap(bmp, src, rect, paint)
                if (post.isVideo) {
                    val px = rect.right - dp(26f)
                    val py = rect.top + dp(20f)
                    paint.color = 0x88000000.toInt()
                    canvas.drawCircle(px, py, dp(12f), paint)
                    paint.color = Color.WHITE
                    path.rewind()
                    path.moveTo(px - dp(3.5f), py - dp(5f))
                    path.lineTo(px + dp(5.5f), py)
                    path.lineTo(px - dp(3.5f), py + dp(5f))
                    path.close()
                    canvas.drawPath(path, paint)
                }
                canvas.restore()
            } else {
                paint.shader = LinearGradient(
                    rect.left, rect.top, rect.right, rect.bottom,
                    0xFF128C7E.toInt(), 0xFF075E54.toInt(), Shader.TileMode.CLAMP,
                )
                canvas.drawRoundRect(rect, corner, corner, paint)
                paint.shader = null
            }

            subPaint.color = sub
            subPaint.textSize = dp(12f)
            canvas.drawText(post?.caption ?: "", padX + dp(2f), mTop + mediaH + dp(18f), subPaint)

            paint.color = if (isLight) 0x18000000 else 0x18FFFFFF
            canvas.drawRect(padX, mTop + mediaH + dp(34f), w - padX, mTop + mediaH + dp(35f), paint)
        }
    }

    private class Glyph(
        private val kind: Kind,
        private val density: Float,
        private val color: () -> Int,
    ) : Drawable() {
        enum class Kind { CHATS, UPDATES, COMMUNITIES, CALLS, YOU }

        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val path = Path()
        private val r = RectF()

        override fun isStateful() = true
        override fun onStateChange(state: IntArray): Boolean = true.also { invalidateSelf() }

        override fun draw(canvas: Canvas) {
            val b = bounds
            val s = b.width().toFloat()
            val selected = state.contains(android.R.attr.state_selected)
            val c = color()
            val sw = 2.0f * density
            stroke.color = c
            stroke.strokeWidth = sw
            fill.color = c

            canvas.save()
            canvas.translate(b.left.toFloat(), b.top.toFloat())
            when (kind) {
                Kind.CHATS -> {
                    r.set(s * 0.10f, s * 0.14f, s * 0.90f, s * 0.78f)
                    path.rewind()
                    path.addRoundRect(r, s * 0.24f, s * 0.24f, Path.Direction.CW)
                    path.moveTo(s * 0.24f, s * 0.76f)
                    path.lineTo(s * 0.14f, s * 0.90f)
                    path.lineTo(s * 0.42f, s * 0.78f)
                    canvas.drawPath(path, if (selected) fill else stroke)
                }
                Kind.UPDATES -> {
                    val swDash = stroke.strokeWidth
                    stroke.strokeWidth = if (selected) sw * 1.25f else sw
                    r.set(s * 0.14f, s * 0.14f, s * 0.86f, s * 0.86f)
                    canvas.drawArc(r, -80f, 100f, false, stroke)
                    canvas.drawArc(r, 40f, 100f, false, stroke)
                    canvas.drawArc(r, 160f, 100f, false, stroke)
                    canvas.drawCircle(s * 0.50f, s * 0.50f, s * 0.14f, if (selected) fill else stroke)
                    stroke.strokeWidth = swDash
                }
                Kind.COMMUNITIES -> {
                    val p = if (selected) fill else stroke
                    canvas.drawCircle(s * 0.50f, s * 0.34f, s * 0.14f, p)
                    r.set(s * 0.24f, s * 0.54f, s * 0.76f, s * 0.88f)
                    canvas.drawArc(r, 180f, 180f, selected, p)
                    canvas.drawCircle(s * 0.22f, s * 0.42f, s * 0.10f, stroke)
                    canvas.drawCircle(s * 0.78f, s * 0.42f, s * 0.10f, stroke)
                }
                Kind.CALLS -> {
                    path.rewind()
                    path.moveTo(s * 0.22f, s * 0.18f)
                    path.quadTo(s * 0.16f, s * 0.54f, s * 0.46f, s * 0.74f)
                    path.quadTo(s * 0.66f, s * 0.86f, s * 0.82f, s * 0.78f)
                    path.lineTo(s * 0.70f, s * 0.62f)
                    path.lineTo(s * 0.58f, s * 0.66f)
                    path.quadTo(s * 0.42f, s * 0.58f, s * 0.34f, s * 0.42f)
                    path.lineTo(s * 0.38f, s * 0.30f)
                    path.close()
                    canvas.drawPath(path, if (selected) fill else stroke)
                }
                Kind.YOU -> {
                    val p = if (selected) fill else stroke
                    canvas.drawCircle(s * 0.50f, s * 0.34f, s * 0.18f, p)
                    r.set(s * 0.20f, s * 0.56f, s * 0.80f, s * 0.94f)
                    canvas.drawArc(r, 180f, 180f, selected, p)
                }
            }
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}
