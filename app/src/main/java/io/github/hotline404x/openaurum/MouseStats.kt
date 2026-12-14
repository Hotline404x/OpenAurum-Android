package io.github.hotline404x.openaurum

import kotlin.math.*

// Active test only. Fixed storage, no event objects retained or written to disk.
internal class MouseStats(val device: Int) {
    var buttons = 0
        private set
    var seen = 0
        private set
    val counts = IntArray(32)
    val pressedAt = LongArray(32) { -10000L }
    val releasedAt = LongArray(32) { -10000L }
    var quickPairs = 0
    var clicks = 0
    var gaps = 0
    var up = 0f
    var down = 0f
    var side = 0f
    var wheelAt = -10000L
    var direction = 0f
    private val clickTimes = ArrayDeque<Long>()
    private val bins = LongArray(100) { -1L }
    private val motion = FloatArray(100)
    private val samples = IntArray(100)
    private val events = IntArray(100)
    private val trailX = FloatArray(256)
    private val trailY = FloatArray(256)
    var points = 0
    var x = 0f
    var y = 0f
    var dx = 0f
    var dy = 0f
    var movedAt = -10000L
    var last = -10000L
    private var lastGapCandidate = false
    private fun bin(time: Long): Int {
        val stamp = time / 20
        val i = (stamp % bins.size).toInt()
        if (bins[i] != stamp) {
            bins[i] = stamp
            samples[i] = 0
            events[i] = 0
            motion[i] = 0f
        }
        return i
    }

    fun frame(id: Int, time: Long, mask: Int, vertical: Float = 0f, horizontal: Float = 0f) {
        if (id != device) return
        last = time
        events[bin(time)]++
        setButtons(time, mask)
        if (vertical != 0f || horizontal != 0f) {
            wheelAt = time
            direction = vertical
            up += max(0f, vertical)
            down += max(0f, -vertical)
            side += abs(horizontal)
        }
    }

    fun buttonsReleased() { buttons = 0 }
    fun button(time: Long, bit: Int, down: Boolean) {
        setButtons(time, if (down) buttons or bit else buttons and bit.inv())
    }
    private fun setButtons(time: Long, mask: Int) {
        val change = buttons xor mask
        if (change != 0) {
            for (i in 0..31) if (change and (1 shl i) != 0) {
                if (mask and (1 shl i) != 0) {
                    if (time - pressedAt[i] in 1..80) quickPairs++
                    pressedAt[i] = time
                    counts[i]++
                    clicks++
                    if (clickTimes.size == 2048) clickTimes.removeFirst()
                    clickTimes.addLast(time)
                } else releasedAt[i] = time
            }
            buttons = mask
            seen = seen or mask
        }

    }

    fun move(id: Int, time: Long, a: Float, b: Float) {
        if (id != device || !a.isFinite() || !b.isFinite() || (a == 0f && b == 0f)) return
        val gap = time - movedAt
        if (lastGapCandidate && gap in 80..499) gaps++
        lastGapCandidate = gap in 0..25
        movedAt = time
        x += a
        y += b
        dx = a
        dy = b
        val i = points++ and 255
        trailX[i] = x
        trailY[i] = y
        val j = bin(time)
        samples[j]++
        motion[j] += hypot(a, b)
    }

    fun trailX(index: Int) = trailX[index and 255]
    fun trailY(index: Int) = trailY[index and 255]
    fun level(now: Long, offset: Int): Float {
        val stamp = now / 20 - offset
        if (stamp < 0) return 0f
        val i = (stamp % bins.size).toInt()
        return if (bins[i] == stamp) motion[i] else 0f
    }
    private fun sum(now: Long, values: IntArray) = bins.indices.sumOf {
        if (bins[it] >= 0 && now / 20 - bins[it] in 0..49) values[it] else 0
    }
    fun rate(now: Long) = sum(now, events)
    fun moves(now: Long) = sum(now, samples)
    fun cps(now: Long): Int {
        while (clickTimes.isNotEmpty() && now - clickTimes.first() >= 1000) clickTimes.removeFirst()
        return clickTimes.size
    }
    fun intensity(now: Long, index: Int, animate: Boolean): Float {
        if (buttons and (1 shl index) != 0) return 1f
        if (!animate) return 0f
        return (1f - (now - releasedAt[index]) / 240f).coerceIn(0f, 1f)
    }
}
