package io.github.hotline404x.openaurum

import kotlin.math.*

internal data class Estimate(val dpi: Int, val margin: Int, val runs: Int)

// Treat ±1 mm as a stated ruler assumption, not as a guarantee about a sensor.
internal fun summarize(samples: List<Double>, cm: Double): Estimate? {
    if (cm !in 1.0..200.0 || samples.isEmpty() || samples.any { !it.isFinite() || it !in 1.0..1e7 }) return null
    val center = samples.average()
    val spread = samples.maxOf { abs(it - center) }
    val error = spread + (center + spread) * 0.1 / (cm - 0.1)
    return Estimate(center.roundToInt(), ceil(error).toInt(), samples.size)
}

internal fun centimeters(s: String) = s.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in 1.0..200.0 }
internal class DpiMeasurement(private val deviceId: Int, private val distanceCm: Double) {
    constructor(deviceId: Int, distanceCm: Int) : this(deviceId, distanceCm.toDouble())
    init { require(distanceCm in 1.0..200.0) }
    private var x = 0.0
    private var y = 0.0
    private var path = 0.0
    fun add(source: Int, dx: Float, dy: Float) {
        if (deviceId != source || !dx.isFinite() || !dy.isFinite()) return
        x += dx
        y += dy
        path += hypot(dx.toDouble(), dy.toDouble())
    }
    fun reading(): Double? {
        val net = hypot(x, y)
        if (net < 10 || net < .8 * path) return null
        return (net * 2.54 / distanceCm).takeIf { it in 1.0..1e7 }
    }
    fun estimate() = reading()?.roundToInt()
}
internal fun dpiTarget(value: String): Int? =
    value.takeIf { it.length in 1..6 && it.all { c -> c in '0'..'9' } }
        ?.toIntOrNull()?.takeIf { it > 0 }

// Session-only estimates for physical button positions tested by the user.
// Reject a ranking if the nearest two uncertainty intervals overlap.
internal data class StageComparison(val closest: Int, val ambiguous: Boolean, val withinMargin: Boolean)

internal fun compareStages(stages: List<Estimate>, target: Int): StageComparison? {
    if (target <= 0) return null
    val eligible = stages.indices.filter { stages[it].runs >= 3 }
    fun gap(i: Int) = abs(stages[i].dpi - target)
    val best = eligible.minByOrNull { gap(it) } ?: return null
    val ambiguous = eligible.any { it != best && gap(it)-stages[it].margin <= gap(best)+stages[best].margin }
    return StageComparison(best, ambiguous, gap(best)<=stages[best].margin)
}
