package io.github.hotline404x.openaurum

import android.content.Context
import android.view.*
import android.widget.FrameLayout
import androidx.compose.runtime.*

// Intercept captured events at the window content root, before Compose focus routing.
// Normal dispatch is unchanged outside a user-started test.
internal class MouseCapture(context: Context) : FrameLayout(context) {
    enum class Phase { IDLE, WAITING, RELATIVE, SCREEN, LOST, FAILED, INVALID, DONE }
    var phase by mutableStateOf(Phase.IDLE)
        private set
    var stats by mutableStateOf(MouseStats(-1))
        private set
    var reading by mutableStateOf<Double?>(null)
        private set
    private var meter: DpiMeasurement? = null
    private var previousX = Float.NaN
    private var previousY = Float.NaN
    val running get() = phase == Phase.RELATIVE || phase == Phase.SCREEN || phase == Phase.WAITING
    val calibrating get() = meter != null
    private var requested = false
    private val expire = Runnable { stop(if (phase == Phase.WAITING) Phase.FAILED else Phase.LOST) }

    fun start(mouse: Peripheral, cm: Double? = null, screen: Boolean = false) {
        if (running || Role.MOUSE !in mouse.roles || matchesV60(mouse.vid, mouse.pid)) return
        require(!screen || cm == null)
        reset(mouse.id)
        if (!hasWindowFocus() || !isAttachedToWindow) { phase = Phase.LOST; return }
        if (screen) { phase = Phase.SCREEN; return }
        // Captured dispatch travels down the focused view chain. A tap on a Compose
        // button can leave the window with no focused leaf in touch mode.
        isFocusableInTouchMode = true
        if (!requestFocus()) { stop(Phase.FAILED); return }
        meter = cm?.let { DpiMeasurement(mouse.id, it) }
        phase = Phase.WAITING
        requested = true
        postDelayed(expire, 3000)
        try { requestPointerCapture() } catch (_: RuntimeException) { stop(Phase.FAILED) }
    }
    fun reset(id: Int = -1) {
        stop()
        stats = MouseStats(id)
        reading = null
        previousX = Float.NaN
        previousY = Float.NaN
    }
    fun stop(next: Phase = Phase.IDLE) {
        removeCallbacks(expire)
        val release = requested
        requested = false
        meter = null
        stats.buttonsReleased()
        phase = next
        if (release && isAttachedToWindow) releasePointerCapture()
        if (isFocusableInTouchMode) {
            clearFocus()
            isFocusableInTouchMode = false
            isFocusable = false
        }
    }
    fun finish() {
        val calibration = meter ?: return stop()
        reading = calibration.reading()
        stop(if (reading == null) Phase.INVALID else Phase.DONE)
    }
    override fun onPointerCaptureChange(hasCapture: Boolean) {
        super.onPointerCaptureChange(hasCapture)
        if (!requested) {
            if (hasCapture && isAttachedToWindow) releasePointerCapture()
            return
        }
        if (!hasCapture) { stop(Phase.LOST); return }
        removeCallbacks(expire)
        phase = Phase.RELATIVE
        postDelayed(expire, if (meter == null) 120000 else 30000)
    }
    private fun handle(e: MotionEvent, relative: Boolean): Boolean {
        if (!hasWindowFocus() || e.deviceId != stats.device ||
            phase != (if (relative) Phase.RELATIVE else Phase.SCREEN)) return false
        if (!e.isFromSource(InputDevice.SOURCE_MOUSE_RELATIVE) && !e.isFromSource(InputDevice.SOURCE_MOUSE)) return false
        if (e.actionMasked == MotionEvent.ACTION_CANCEL) { stop(Phase.LOST); return true }
        val scroll = e.actionMasked == MotionEvent.ACTION_SCROLL
        val mask = when (e.actionMasked) {
            MotionEvent.ACTION_BUTTON_PRESS -> e.buttonState or e.actionButton
            MotionEvent.ACTION_BUTTON_RELEASE -> e.buttonState and e.actionButton.inv()
            else -> e.buttonState
        }
        stats.frame(e.deviceId, e.eventTime, mask,
            if (scroll) e.getAxisValue(MotionEvent.AXIS_VSCROLL) else 0f,
            if (scroll) e.getAxisValue(MotionEvent.AXIS_HSCROLL) else 0f)
        if (e.actionMasked == MotionEvent.ACTION_MOVE || e.actionMasked == MotionEvent.ACTION_HOVER_MOVE) {
            for (i in 0..e.historySize) {
                val current = i == e.historySize
                val time = if (current) e.eventTime else e.getHistoricalEventTime(i)
                val x = if (current) e.x else e.getHistoricalX(i)
                val y = if (current) e.y else e.getHistoricalY(i)
                if (relative) {
                    val ax = if (current) e.getAxisValue(MotionEvent.AXIS_RELATIVE_X)
                        else e.getHistoricalAxisValue(MotionEvent.AXIS_RELATIVE_X, i)
                    val ay = if (current) e.getAxisValue(MotionEvent.AXIS_RELATIVE_Y)
                        else e.getHistoricalAxisValue(MotionEvent.AXIS_RELATIVE_Y, i)
                    // X/Y are deltas only for SOURCE_MOUSE_RELATIVE. Never use screen X/Y for DPI.
                    val xy = ax == 0f && ay == 0f && e.isFromSource(InputDevice.SOURCE_MOUSE_RELATIVE)
                    val dx = if (xy) x else ax
                    val dy = if (xy) y else ay
                    stats.move(e.deviceId, time, dx, dy)
                    meter?.add(e.deviceId, dx, dy)
                } else {
                    if (previousX.isFinite()) stats.move(e.deviceId, time, x - previousX, y - previousY)
                    previousX = x
                    previousY = y
                }
            }
        }
        if (meter != null && e.actionMasked == MotionEvent.ACTION_DOWN &&
            mask and MotionEvent.BUTTON_PRIMARY != 0) finish()
        return true
    }
    override fun dispatchCapturedPointerEvent(event: MotionEvent) =
        handle(event, true) || super.dispatchCapturedPointerEvent(event)
    override fun dispatchTouchEvent(event: MotionEvent) = handle(event, false) || super.dispatchTouchEvent(event)
    override fun dispatchGenericMotionEvent(event: MotionEvent) =
        handle(event, false) || super.dispatchGenericMotionEvent(event)

    fun button(e: KeyEvent): Boolean {
        if (!running || !hasWindowFocus()) return false
        if (e.keyCode == KeyEvent.KEYCODE_ESCAPE) { stop(); return true }
        if (e.deviceId != stats.device || (!e.isFromSource(InputDevice.SOURCE_MOUSE) &&
                !e.isFromSource(InputDevice.SOURCE_MOUSE_RELATIVE))) return false
        val bit = when (e.keyCode) {
            KeyEvent.KEYCODE_BACK -> MotionEvent.BUTTON_BACK
            KeyEvent.KEYCODE_FORWARD -> MotionEvent.BUTTON_FORWARD
            else -> return false
        }
        if (e.repeatCount == 0) stats.button(e.eventTime, bit, e.action == KeyEvent.ACTION_DOWN)
        return true
    }
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus && running) stop(Phase.LOST)
    }
    override fun onDetachedFromWindow() {
        reset()
        super.onDetachedFromWindow()
    }
}
