package io.github.hotline404x.openaurum

import kotlin.math.hypot
import kotlin.math.roundToInt

// Integrate relative counts, never screen pixels. Keep only the displacement.
internal class DpiMeasurement(private val deviceId: Int, private val distanceCm: Int) {
    init { require(distanceCm > 0) }
    private var x = 0.0
    private var y = 0.0

    fun add(source: Int, dx: Float, dy: Float) {
        if (deviceId != source || !dx.isFinite() || !dy.isFinite()) return
        x += dx
        y += dy
    }

    fun estimate(): Int? {
        val dpi = hypot(x, y) * 2.54 / distanceCm
        return if (dpi in 1.0..Int.MAX_VALUE.toDouble()) dpi.roundToInt() else null
    }
}

internal fun dpiTarget(value: String): Int? =
    value.takeIf { it.length in 1..6 && it.all { c -> c in '0'..'9' } }
        ?.toIntOrNull()?.takeIf { it > 0 }
