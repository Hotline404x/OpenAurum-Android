package io.github.hotline404x.openaurum

import android.content.Context
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View

// Only mounted while the measurement dialog is open. No USB requests or global listener.
internal class MouseCapture(context: Context) : View(context) {
    private var counter: DpiMeasurement? = null
    private var mouseId = -1
    private var acquired = false
    var ready: () -> Unit = {}
    var result: (Int?) -> Unit = {}
    var interrupted: () -> Unit = {}
    private val timeout = Runnable { abort() }

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun start(id: Int, distanceCm: Int) {
        if (counter != null) return
        if (!isAttachedToWindow || !hasWindowFocus() || !requestFocus()) {
            interrupted()
            return
        }
        mouseId = id
        counter = DpiMeasurement(id, distanceCm)
        postDelayed(timeout, 3000L)
        try {
            requestPointerCapture()
        } catch (_: RuntimeException) {
            abort()
        }
    }

    override fun onPointerCaptureChange(hasCapture: Boolean) {
        super.onPointerCaptureChange(hasCapture)
        if (!hasCapture) {
            if (acquired) abort()
            return
        }
        if (counter == null) {
            releasePointerCapture()
            return
        }
        acquired = true
        removeCallbacks(timeout)
        postDelayed(timeout, 30000L)
        ready()
    }

    override fun onCapturedPointerEvent(event: MotionEvent): Boolean {
        val active = counter ?: return false
        if (!acquired || event.deviceId != mouseId ||
            !event.isFromSource(InputDevice.SOURCE_MOUSE_RELATIVE)) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_HOVER_MOVE -> {
                for (i in 0 until event.historySize) {
                    active.add(event.deviceId, event.getHistoricalX(i), event.getHistoricalY(i))
                }
                active.add(event.deviceId, event.x, event.y)
            }
            MotionEvent.ACTION_DOWN -> if (event.buttonState and MotionEvent.BUTTON_PRIMARY != 0) finish()
            MotionEvent.ACTION_CANCEL -> abort()
        }
        return true
    }

    fun finish() {
        if (!acquired) return
        val estimate = counter?.estimate()
        stop()
        result(estimate)
    }

    private fun abort() {
        if (counter == null) return
        stop()
        interrupted()
    }

    fun stop() {
        counter = null
        acquired = false
        removeCallbacks(timeout)
        if (isAttachedToWindow) releasePointerCapture()
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) abort()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }
}
