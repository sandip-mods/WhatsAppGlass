package io.github.sandip_mods.whatsappglass.bar

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Matrix
import android.graphics.PointF
import android.graphics.RectF
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import io.github.sandip_mods.whatsappglass.core.GlassLog
import io.github.sandip_mods.whatsappglass.core.Wa
import io.github.sandip_mods.whatsappglass.core.safe
import io.github.sandip_mods.whatsappglass.pill.PillControl
import io.github.sandip_mods.whatsappglass.settings.GlassParams
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Transparent touch overlay above the capsule that lets you drag the pill
 * across tabs while preserving normal tap / long-press behavior.
 */
@SuppressLint("ViewConstructor")
internal class DragLayer(
    context: Context,
    private val bar: ViewGroup,
    private val tabs: List<View>,
    private val motion: PillControl,
    private val press: BarTransform?,
    private val vertical: Boolean = false,
    private val capsule: ((RectF) -> Boolean)? = null,
    /** Raw layout position (without translation/scale) of [bar] inside [this.parent]. */
    private val barOrigin: () -> PointF = { PointF(bar.left.toFloat(), bar.top.toFloat()) },
) : View(context) {

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val capsuleRect = RectF()
    private val tabRect = RectF()
    private val inverse = Matrix()
    private val point = FloatArray(2)

    private var tracking = false
    private var dragging = false
    private var downX = 0f
    private var downY = 0f
    private var startIndex = 0
    private var lastHapticTab = 0

    private var pendingTap: Runnable? = null

    private var downAlongBar = 0f
    private var grabbed = false
    private var anchor = 0f

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(exactOrZero(widthMeasureSpec), exactOrZero(heightMeasureSpec))
    }

    private fun exactOrZero(spec: Int): Int =
        if (MeasureSpec.getMode(spec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(spec) else 0

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = try {
        handle(event)
    } catch (t: Throwable) {
        GlassLog.w("pill drag failed", t)
        tracking = false
        dragging = false
        false
    }

    private fun handle(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (!bar.isShown || !overBar(event)) return false
                flushPendingTap()
                tracking = true
                dragging = false
                downX = event.x
                downY = event.y
                toBar(event.x, event.y)
                downAlongBar = if (vertical) point[1] else point[0]
                press?.down(point[0], point[1])
                forward(event)
            }

            MotionEvent.ACTION_MOVE -> {
                if (!tracking) return false
                toBar(event.x, event.y)
                press?.move(point[0], point[1], event.x - downX, event.y - downY)
                if (!dragging) {
                    val along = along(event)
                    val across = if (vertical) event.x - downX else event.y - downY
                    if (abs(along) > slop && abs(along) > abs(across) && tabs.size > 1) {
                        beginDrag(event)
                    } else {
                        forward(event)
                    }
                }
                if (dragging) dragTo(along(event))
            }

            MotionEvent.ACTION_UP -> {
                if (!tracking) return false
                tracking = false
                press?.up()
                when {
                    dragging -> endDrag(along(event))
                    !deferTap(event) -> forward(event)
                }
            }

            MotionEvent.ACTION_CANCEL -> {
                if (!tracking) return false
                tracking = false
                press?.up()
                if (dragging) {
                    dragging = false
                    motion.release(startIndex)
                } else {
                    forward(event)
                }
            }

            else -> if (tracking && !dragging) forward(event)
        }
        return true
    }

    private fun beginDrag(event: MotionEvent) {
        dragging = true
        val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
        forward(cancel)
        cancel.recycle()
        parent?.requestDisallowInterceptTouchEvent(true)
        startIndex = motion.index
        val finger = tabPosition(downAlongBar).coerceIn(0f, tabs.lastIndex.toFloat())
        grabbed = abs(finger - startIndex) > GRAB_DISTANCE
        anchor = if (grabbed) finger else startIndex.toFloat()
        lastHapticTab = anchor.roundToInt()
        motion.startDrag()
        if (grabbed) motion.dragTo(anchor)
    }

    private fun dragPosition(rawDx: Float): Float {
        val step = tabStep()
        if (step <= 0f) return anchor
        val raw = anchor + rawDx * direction() / step
        val last = tabs.lastIndex.toFloat()
        return when {
            raw < 0f -> raw * EDGE_RESISTANCE
            raw > last -> last + (raw - last) * EDGE_RESISTANCE
            else -> raw
        }
    }

    private fun dragTo(rawDx: Float) {
        val position = dragPosition(rawDx)
        motion.dragTo(position)

        val approximateTab = position.coerceIn(0f, tabs.lastIndex.toFloat()).roundToInt()
        if (approximateTab != lastHapticTab) {
            bar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            lastHapticTab = approximateTab
        }
    }

    private fun endDrag(rawDx: Float) {
        dragging = false
        val newIndex = if (grabbed) {
            dragPosition(rawDx).roundToInt()
        } else {
            val step = tabStep()
            val ratio = if (step > 0f) rawDx * direction() / step else 0f
            val shift = when {
                ratio > SWITCH_THRESHOLD -> maxOf(1, ratio.roundToInt())
                ratio < -SWITCH_THRESHOLD -> minOf(-1, ratio.roundToInt())
                else -> 0
            }
            startIndex + shift
        }.coerceIn(0, tabs.lastIndex)
        motion.release(newIndex)
        if (newIndex == startIndex) return
        scheduleTap(tabs[newIndex], 0L)
    }

    private fun tabPosition(along: Float): Float {
        val step = tabStep()
        if (step <= 0f || tabs.isEmpty()) return 0f
        Wa.rectIn(bar, tabs[0], tabRect)
        val center = if (vertical) tabRect.centerY() else tabRect.centerX()
        return (along - center) / step * direction()
    }

    private fun deferTap(event: MotionEvent): Boolean {
        val delay = GlassParams.TAB_SWITCH_DELAY_MS
        val offThread = motion.usesRenderThread
        if (!offThread && delay <= 0L) return false
        if (event.eventTime - event.downTime >= ViewConfiguration.getLongPressTimeout()) return false
        toBar(event.x, event.y)
        val index = tabAt(point[0], point[1]) ?: return false
        if (index == motion.index) return false

        val cancel = MotionEvent.obtain(event).apply { action = MotionEvent.ACTION_CANCEL }
        forward(cancel)
        cancel.recycle()
        motion.animateTo(index)
        scheduleTap(tabs[index], if (offThread) 0L else delay)
        return true
    }

    private fun scheduleTap(tab: View, delay: Long) {
        flushPendingTap()
        val tap = object : Runnable {
            override fun run() {
                if (pendingTap !== this) return
                pendingTap = null
                safe("deferred tap") { if (bar.isShown) tapTab(tab) }
            }
        }
        pendingTap = tap
        if (delay <= 0L && motion.usesRenderThread) {
            bar.viewTreeObserver.registerFrameCommitCallback { post(tap) }
            bar.invalidate()
        } else {
            postDelayed(tap, delay)
        }
    }

    private fun flushPendingTap() {
        val tap = pendingTap ?: return
        removeCallbacks(tap)
        tap.run()
    }

    override fun onDetachedFromWindow() {
        pendingTap?.let(::removeCallbacks)
        pendingTap = null
        super.onDetachedFromWindow()
    }

    private fun tabAt(x: Float, y: Float): Int? {
        val index = tabs.indexOfFirst { tab ->
            if (tab.visibility != VISIBLE) return@indexOfFirst false
            Wa.rectIn(bar, tab, tabRect)
            tabRect.contains(x, y)
        }
        return index.takeIf { it >= 0 }
    }

    private fun tapTab(tab: View) {
        Wa.rectIn(bar, tab, tabRect)
        val x = tabRect.centerX()
        val y = tabRect.centerY()
        val now = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(now, now, MotionEvent.ACTION_UP, x, y, 0)
        bar.dispatchTouchEvent(down)
        bar.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    private fun forward(event: MotionEvent) {
        val copy = MotionEvent.obtain(event)
        val org = barOrigin()
        copy.offsetLocation(left - org.x, top - org.y)
        if (!bar.matrix.isIdentity) {
            bar.matrix.invert(inverse)
            copy.transform(inverse)
        }
        bar.dispatchTouchEvent(copy)
        copy.recycle()
    }

    private fun toBar(x: Float, y: Float) {
        val org = barOrigin()
        point[0] = x + left - org.x
        point[1] = y + top - org.y
        if (!bar.matrix.isIdentity) {
            bar.matrix.invert(inverse)
            inverse.mapPoints(point)
        }
    }

    private fun overBar(event: MotionEvent): Boolean {
        toBar(event.x, event.y)
        if (!vertical) {
            val shape = capsule ?: return point[0] in 0f..bar.width.toFloat() && point[1] in 0f..bar.height.toFloat()
            if (!shape(capsuleRect)) return false
            return capsuleRect.contains(point[0], point[1])
        }
        if (tabs.isEmpty()) return point[0] in 0f..bar.width.toFloat() && point[1] in 0f..bar.height.toFloat()
        Wa.rectIn(bar, tabs.first(), tabRect)
        val minY = tabRect.top - slop
        Wa.rectIn(bar, tabs.last(), tabRect)
        val maxY = tabRect.bottom + slop
        return point[0] in 0f..bar.width.toFloat() && point[1] in minY..maxY
    }

    private fun along(event: MotionEvent): Float =
        if (vertical) event.y - downY else event.x - downX

    private fun tabStep(): Float {
        if (tabs.size < 2) return 0f
        Wa.rectIn(bar, tabs[0], tabRect)
        val c0 = if (vertical) tabRect.centerY() else tabRect.centerX()
        Wa.rectIn(bar, tabs[1], tabRect)
        val c1 = if (vertical) tabRect.centerY() else tabRect.centerX()
        return abs(c1 - c0)
    }

    private fun direction() = if (!vertical && bar.layoutDirection == LAYOUT_DIRECTION_RTL) -1f else 1f

    private companion object {
        const val SWITCH_THRESHOLD = 0.3f
        const val EDGE_RESISTANCE = 0.33f
        const val GRAB_DISTANCE = 0.5f
    }
}
