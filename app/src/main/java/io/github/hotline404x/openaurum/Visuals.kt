package io.github.hotline404x.openaurum

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

fun rgb(value: Int) = Color(value or 0xff000000.toInt())
fun hue(angle: Float, saturation: Float = 1f) =
    Color.hsv((angle % 360 + 360) % 360, saturation, 1f).toArgb() and 0xffffff

internal fun wheelColor(dx: Float, dy: Float, radius: Float): Int {
    val angle = atan2(dy, dx) * 180f / PI.toFloat()
    return hue(angle, (hypot(dx, dy) / radius).coerceIn(0f, 1f))
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun Picker(light: Lighting, preview: ((Int?) -> Unit)? = null, update: (Lighting) -> Unit) {
    // Color changes recompose the picker. Keep the same pointer coroutine until lift.
    val current by rememberUpdatedState(light)
    val commit by rememberUpdatedState(update)
    val show by rememberUpdatedState(preview)
    var dragging by remember { mutableStateOf(false) }
    val marker by animateFloatAsState(if (dragging) 1.55f else 1f,
        spring(dampingRatio = .72f, stiffness = 550f), label = "color marker")
    val hsv = remember(light.color) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(light.color, it) }
    }
    val spectrum = remember { Brush.sweepGradient((0..6).map { rgb(hue(it * 60f)) }) }
    FlowRow(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.size(136.dp).pointerInput(Unit) {
            awaitEachGesture {
                val first = awaitFirstDown()
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = min(center.x, center.y)
                if (radius <= 0f || (first.position - center).getDistance() > radius) return@awaitEachGesture
                first.consume()
                dragging = true
                var last = -1
                fun sample(point: Offset) {
                    val v = point - center
                    val color = wheelColor(v.x, v.y, radius)
                    if (color == last) return
                    last = color
                    show?.invoke(color) ?: commit(current.copy(color = color))
                }
                try {
                    sample(first.position)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break
                        if (change.isConsumed) break
                        change.consume()
                        sample(change.position)
                        if (!change.pressed) {
                            if (show != null) commit(current.copy(color = last))
                            break
                        }
                    }
                } finally {
                    dragging = false
                    show?.invoke(null)
                }
            }
        }) {
            val radius = size.minDimension / 2f
            drawCircle(spectrum, radius)
            drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = radius), radius)
            val angle = hsv[0] * PI / 180
            val pos = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (hsv[1] * radius)
            drawCircle(Color.Black.copy(alpha = .55f), 8.dp.toPx() * marker, pos)
            drawCircle(Color.White, 6.5.dp.toPx() * marker, pos)
            drawCircle(rgb(light.color), 4.5.dp.toPx() * marker, pos)
        }
        Column(Modifier.widthIn(min = 132.dp).weight(1f)) {
            Box(Modifier.fillMaxWidth().height(40.dp).background(rgb(light.color), RoundedCornerShape(10.dp)))
            Text("#%06X".format(light.color))
            for ((index, shift) in listOf(16, 8, 0).withIndex()) {
                val value = light.color shr shift and 255
                Text("RGB"[index] + " " + value)
                Slider(value / 255f, { update(light.copy(color = (light.color and (255 shl shift).inv()) or
                    ((it * 255).roundToInt() shl shift))) })
            }
        }
    }
}

@Composable
fun Board(light: Lighting, selected: Set<Int>, interactive: Boolean, select: (Int) -> Unit) {
    val transition = rememberInfiniteTransition(label = "RGB")
    val time by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(5400 - 1600 * light.speed,
        easing = LinearEasing)), label = "phase")
    var trigger by remember { mutableIntStateOf(64) }
    val phase = if (light.mode in 2..15) time else 0f
    val base = rgb(light.color)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val unit = if (interactive) maxOf(45.dp, maxWidth / 15) else maxWidth / 15
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            rows.forEachIndexed { y, row ->
                Row {
                    row.forEachIndexed { x, key ->
                        val distance = hypot((key.index % 21 - trigger % 21).toDouble(), (key.index / 21 - trigger / 21).toDouble())
                        val wave = when (light.mode) {
                            2 -> phase
                            3 -> phase + atan2(y - 2.0, x - 7.0) / (2 * PI)
                            4 -> phase
                            5 -> phase - x / 14.0
                            6 -> phase - hypot(y - 2.0, x - 7.0) / 8
                            7 -> phase - y / 5.0
                            8 -> phase - min(abs(x - 7), abs(y - 2)) / 4.0
                            9 -> phase - y / 5.0 + x * 0.618
                            10 -> phase - (x + y) / 16.0
                            11 -> phase - distance / 10
                            12 -> phase + distance / 10
                            13 -> if (trigger == key.index) phase else 0f
                            14 -> phase + (x % 3 + y % 3) / 5.0
                            else -> phase - (x + 2 * y) / 20.0
                        }.toDouble()
                        val pulse = if (light.mode in 2..15 && light.mode !in 3..4)
                            (0.15 + 0.85 * (0.5 - 0.5 * cos(wave * 2 * PI))).toFloat() else 1f
                        val color = when {
                            light.mode == 0 -> Color.Black
                            light.mode == 16 -> rgb(light.rgb(key.index))
                            light.multi -> rgb(hue((wave * 360).toFloat()))
                            else -> base
                        }
                        val amount = when {
                            light.mode == 16 -> 1f
                            light.multi -> light.level / 10f
                            else -> light.factor.toFloat()
                        }
                        val glow = lerp(Color(0xff181b25), color, pulse * amount)
                        val shape = RoundedCornerShape(if (interactive) 7.dp else 3.dp)
                        Box(Modifier.width(unit * key.width).height(unit).padding(1.dp)
                            .background(lerp(Color(0xff10121b), glow, .36f), shape)
                            .border(if (key.index in selected) 2.dp else 1.dp,
                                if (key.index in selected) Color.White else glow, shape)
                            .clickable { trigger = key.index; if (interactive) select(key.index) },
                            contentAlignment = Alignment.Center) {
                            Text(key.label, color = Color.White, fontSize = (unit.value * .31f).coerceIn(7f, 13f).sp,
                                maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}
