package io.github.hotline404x.openaurum

import androidx.compose.runtime.*
import kotlin.math.*

// Last drawn phase is read only when pausing. Avoid recomposing the editor every frame.
internal class SpinCursor {
    var drawn = 0f
    var paused by mutableStateOf<Float?>(null)
    fun pause() { paused = drawn }
}

// Account for staggered rows, key widths and the one LED behind both Enter cells.
private val turns by lazy {
    boardCells.groupBy { it.key.index }.mapValues { (_, cells) ->
        val x = cells.map { (it.left + it.key.width / 2.0 - 7.5) / 7.5 }.average()
        val y = cells.map { (it.y - 2.0) / 2.5 }.average()
        atan2(y, x) / (2 * PI)
    }
}

internal fun spinStrength(index: Int, phase: Float): Float {
    val beam = (.5 + .5 * cos((phase + turns.getValue(index)) * 2 * PI)).toFloat()
    return .06f + .94f * beam * beam * beam * beam
}

// A single local mode-16 scene. No timer, transport or automatic write.
internal fun Lighting.stillSpin(phase: Float): Lighting {
    require(previewOnly && phase in 0f..1f)
    val frame = keys.associateWith { index ->
        val strength = spinStrength(index, phase)
        var result = 0
        for (shift in 0..16 step 8) {
            val channel = color shr shift and 255
            result = result or ((channel * strength).roundToInt() shl shift)
        }
        result
    }
    return copy(mode=16, paint=frame, rainbow=false, spinPreview=false)
}
