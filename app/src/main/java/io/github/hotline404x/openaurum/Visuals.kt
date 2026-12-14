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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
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
fun Picker(light: Lighting, preview: MutableState<Int?> = remember { mutableStateOf(null) }, update: (Lighting) -> Unit) {
    // Read the live position only at draw time. Do not restart input on a color change.
    val current by rememberUpdatedState(light)
    val commit by rememberUpdatedState(update)
    val pointOnWheel = remember { mutableStateOf<Offset?>(null) }
    var dragging by remember { mutableStateOf(false) }
    val marker by animateFloatAsState(if (dragging && LocalMotion.current) 1.55f else 1f,
        spring(dampingRatio = .72f, stiffness = 550f), label = "color marker")
    val hsv = remember(light.color) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(light.color, it) }
    }
    val spectrum = remember { Brush.sweepGradient((0..6).map { rgb(hue(it * 60f)) }) }
    FlowRow(Modifier.arrive(), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.size(136.dp).drawWithCache {
            val radius = size.minDimension / 2f
            val tint = Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = radius)
            onDrawBehind {
                drawCircle(spectrum, radius)
                drawCircle(tint, radius)
            }
        }.pointerInput(preview) {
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
                    pointOnWheel.value = center + v * (radius / max(radius, v.getDistance()))
                    val color = wheelColor(v.x, v.y, radius)
                    if (color == last) return
                    last = color
                    preview.value = color
                }
                try {
                    sample(first.position)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == first.id } ?: break
                        if (change.isConsumed) break
                        change.consume()
                        sample(change.position)
                        if (!change.pressed) {
                            commit(current.copy(color = last))
                            break
                        }
                    }
                } finally {
                    dragging = false
                    pointOnWheel.value = null
                    preview.value = null
                }
            }
        }) {
            val radius = size.minDimension / 2f
            val angle = hsv[0] * PI / 180
            val pos = pointOnWheel.value ?: (center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (hsv[1] * radius))
            drawCircle(Color.Black.copy(alpha = .55f), 8.dp.toPx() * marker, pos)
            drawCircle(Color.White, 6.5.dp.toPx() * marker, pos)
            drawCircle(rgb(preview.value ?: light.color), 4.5.dp.toPx() * marker, pos)
        }
        ChannelControls(Modifier.widthIn(min = 132.dp).weight(1f), light, preview, update)
    }
}

@Composable
private fun ChannelControls(modifier: Modifier, light: Lighting, preview: State<Int?>, update: (Lighting) -> Unit) {
    val live = preview.value ?: light.color
    Column(modifier) {
        Box(Modifier.fillMaxWidth().height(40.dp).background(rgb(live), RoundedCornerShape(10.dp)))
        Text("#" + live.toString(16).padStart(6, '0').uppercase())
        for ((index, shift) in listOf(16, 8, 0).withIndex()) {
            val value = live shr shift and 255
            Text("RGB"[index] + " " + value)
            Slider(value / 255f, { update(light.copy(color = (light.color and (255 shl shift).inv()) or
                ((it * 255).roundToInt() shl shift))) })
        }
    }
}

internal data class KeyColors(val rim: Color, val fill: Color)

internal fun keyColors(color: Color, strength: Float): KeyColors {
    val rim = lerp(Color(0xff181b25), color, strength)
    return KeyColors(rim, lerp(Color(0xff10121b), rim, .36f))
}

@Composable
fun Board(light: Lighting, selected: Set<Int>, interactive: Boolean, preview: State<Int?>, select: (Int) -> Unit) {
    val time = if (light.mode in 2..15 && LocalMotion.current) {
        rememberInfiniteTransition(label = "RGB").animateFloat(0f, 1f,
            infiniteRepeatable(tween(5400 - 1600 * light.speed, easing = LinearEasing)), label = "phase")
    } else null
    var trigger by remember { mutableIntStateOf(64) }
    val amount = when {
        light.mode == 16 -> 1f
        light.multi -> light.level / 10f
        else -> light.factor.toFloat()
    }
    // One shared pair of colors for all 63 keys in static single-color mode.
    val uniform = if (light.mode == 1 && !light.multi) remember(preview, light.color, amount) {
        derivedStateOf { keyColors(rgb(preview.value ?: light.color), amount) }
    } else null
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val unit = if (interactive) maxOf(45.dp, maxWidth / 15) else maxWidth / 15
        Column(Modifier.horizontalScroll(rememberScrollState())) {
            rows.forEachIndexed { y, row ->
                Row {
                    row.forEachIndexed { x, key ->
                        val marked = key.index in selected
                        Box(Modifier.width(unit * key.width).height(unit).padding(1.dp)
                            .drawBehind {
                                val colors = uniform?.value ?: run {
                                    val phase = time?.value ?: 0f
                                    val distance = if (light.mode in 11..12) hypot((key.index % 21 - trigger % 21).toDouble(), (key.index / 21 - trigger / 21).toDouble()) else 0.0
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
                                        else -> rgb(preview.value ?: light.color)
                                    }
                                    keyColors(color, pulse * amount)
                                }
                                val radius = CornerRadius((if (interactive) 7.dp else 3.dp).toPx())
                                drawRoundRect(colors.fill, cornerRadius = radius)
                                val stroke = if (marked) 2.dp.toPx() else 1.dp.toPx()
                                inset(stroke / 2) {
                                    drawRoundRect(if (marked) Color.White else colors.rim,
                                        cornerRadius = radius, style = Stroke(stroke))
                                }
                            }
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
