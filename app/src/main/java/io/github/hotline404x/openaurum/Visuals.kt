package io.github.hotline404x.openaurum

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.*
import android.graphics.Paint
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
    val audio=LocalAudio.current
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
    FlowRow(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(116.dp).graphicsLayer().drawWithCache {
            val radius = size.minDimension / 2f
            val tint = Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = radius)
            onDrawBehind {
                drawCircle(spectrum, radius)
                drawCircle(tint, radius)
            }
        }.graphicsLayer().pointerInput(preview) {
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
                            audio.play(Cue.SELECT)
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
        ChannelControls(Modifier.widthIn(min = 120.dp).weight(1f), light, preview, update)
    }
}

@Composable
private fun ChannelControls(modifier: Modifier, light: Lighting, preview: State<Int?>, update: (Lighting) -> Unit) {
    val audio=LocalAudio.current
    val foreground = LocalContentColor.current
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.secondaryContainer
    val textSize = MaterialTheme.typography.bodyLarge.fontSize
    val pen = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val digits = remember { CharArray(7) }
    // Keep Material sliders for input, TalkBack and keyboard navigation. During a wheel
    // drag only the canvas changes, without remeasuring labels or repositioning sliders.
    fun Modifier.readout(shift: Int) = drawWithContent {
        val live = preview.value
        if (live == null) {
            drawContent()
        } else {
            pen.textSize = textSize.toPx()
            pen.color = foreground.toArgb()
            val baseline = center.y - (pen.ascent() + pen.descent()) / 2
            val count = formatReadout(live, shift, digits)
            drawContext.canvas.nativeCanvas.drawText(digits, 0, count, 0f, baseline, pen)
        }
    }
    Column(modifier.graphicsLayer()) {
        var editing by remember { mutableStateOf(false) }
        val label = stringResource(R.string.hex_label)
        Column(Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = label) { audio.click(); editing = true }) {
            Spacer(Modifier.fillMaxWidth().height(25.dp).drawBehind {
                drawRoundRect(rgb(preview.value ?: light.color), cornerRadius = CornerRadius(10.dp.toPx()))
            })
            Row(Modifier.fillMaxWidth().heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(hexColor(light.color), Modifier.weight(1f).readout(-1))
                Icon(Icons.Default.Edit, label, Modifier.size(18.dp), tint = accent)
            }
        }
        if (editing) HexEditor(light.color, dismiss = { editing = false }) { color ->
            editing = false
            update(light.copy(color = color))
        }
        for ((index, shift) in listOf(16, 8, 0).withIndex()) {
            val value = light.color shr shift and 255
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Text("RGB"[index] + " " + value, Modifier.width(52.dp).readout(shift))
                Slider(value / 255f, { update(light.copy(color = (light.color and (255 shl shift).inv()) or
                    ((it * 255).roundToInt() shl shift))) }, onValueChangeFinished={audio.play(Cue.SELECT)}, modifier = Modifier.weight(1f).drawWithContent {
                    val live = preview.value
                    if (live == null) {
                        drawContent()
                    } else {
                        val fraction = (live shr shift and 255) / 255f
                        val x = 2.dp.toPx() + (size.width - 4.dp.toPx()) * fraction
                        val half = 8.dp.toPx()
                        val start = Offset(0f, center.y - half)
                        drawRoundRect(track, start, Size(size.width, half * 2), CornerRadius(half))
                        drawRoundRect(accent, start, Size(x, half * 2), CornerRadius(half))
                        drawLine(accent, Offset(x, center.y - 22.dp.toPx()), Offset(x, center.y + 22.dp.toPx()),
                            4.dp.toPx(), StrokeCap.Round)
                    }
                })
            }
        }
    }
}

internal fun formatReadout(color: Int, shift: Int, out: CharArray): Int {
    if (shift < 0) {
        out[0] = '#'
        for (i in 0..5) out[6 - i] = "0123456789ABCDEF"[color shr (4 * i) and 15]
        return 7
    }
    val value = color shr shift and 255
    out[0] = "BGR"[shift / 8]
    out[1] = ' '
    var position = 2
    if (value >= 100) out[position++] = '0' + value / 100
    if (value >= 10) out[position++] = '0' + value / 10 % 10
    out[position++] = '0' + value % 10
    return position
}

internal data class KeyColors(val rim: Color, val fill: Color)

internal fun keyColors(color: Color, strength: Float): KeyColors {
    val rim = lerp(Color(0xff181b25), color, strength)
    return KeyColors(rim, lerp(Color(0xff10121b), rim, .36f))
}

@Composable
internal fun Board(light: Lighting, selected: Set<Int>, interactive: Boolean, preview: State<Int?>,
                   spin: SpinCursor, select: (Int) -> Unit) {
    val freeze = light.previewOnly && spin.paused != null
    val time = if (!freeze && light.mode in 2..15 && LocalMotion.current) {
        rememberInfiniteTransition(label = "RGB").animateFloat(0f, 1f,
            infiniteRepeatable(tween(5400 - 1600 * light.speed, easing = LinearEasing)), label = "phase")
    } else null
    var trigger by remember { mutableIntStateOf(64) }
    val amount = when {
        light.mode == 16 -> 1f
        light.previewOnly -> remember(light.level) { Lighting(mode=16, level=light.level).factor.toFloat() }
        light.multi -> light.level / 10f
        else -> light.factor.toFloat()
    }
    val custom = remember(light) {
        if (light.mode == 16) keys.associateWith { keyColors(rgb(light.rgb(it)), 1f) } else emptyMap()
    }
    val onSelect by rememberUpdatedState(select)
    fun tap(key: Key) {
        trigger = key.index
        if (interactive) onSelect(key.index)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val unit = if (interactive) maxOf(45.dp, maxWidth / 15) else maxWidth / 15
        val font = (unit.value * .31f).coerceIn(7f, 13f).sp
        val boardPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
        Box(Modifier.horizontalScroll(rememberScrollState())) {
            Box(Modifier.size(unit * 15, unit * 5)
                .pointerInput(interactive) {
                    detectTapGestures { point ->
                        boardKeyAt(point.x * 15 / size.width, point.y * 5 / size.height)?.let(::tap)
                    }
                }) {
                // One recording layer for all backgrounds. Text stays in a separate static layer.
                Canvas(Modifier.matchParentSize().graphicsLayer()) {
                    val dx = size.width / 15
                    val dy = size.height / 5
                    val phase = if (freeze) spin.paused ?: 0f else time?.value ?: 0f
                    if (light.previewOnly) spin.drawn = phase
                    val base = rgb(preview.value ?: light.color)
                    val uniform = when {
                        light.mode == 0 -> keyColors(Color.Black, amount)
                        light.mode == 1 && !light.multi -> keyColors(base, amount)
                        else -> null
                    }
                    val radius = if (interactive) 7.dp.toPx() else 3.dp.toPx()
                    val gap = 1.dp.toPx()
                    val canvas = drawContext.canvas.nativeCanvas
                    val pen = boardPaint
                    for (cell in boardCells) {
                        val key = cell.key
                        val colors = uniform ?: custom[key.index] ?: effectColors(
                            light, cell, phase, trigger, base, amount)
                        val left = cell.left * dx + gap
                        val right = (cell.left + key.width) * dx - gap
                        val top = cell.y * dy + gap
                        val bottom = (cell.y + 1) * dy - gap
                        val marked = key.index in selected
                        val stroke = if (marked) gap * 2 else gap
                        pen.color = if (marked) android.graphics.Color.WHITE else colors.rim.toArgb()
                        canvas.drawRoundRect(left, top, right, bottom, radius, radius, pen)
                        val depth = min(dy*.085f, 2.6.dp.toPx())
                        pen.color = colors.fill.toArgb()
                        canvas.drawRoundRect(left + stroke, top + stroke, right - stroke, bottom - stroke - depth,
                            radius - stroke, radius - stroke, pen)
                        pen.color = 0x20ffffff
                        canvas.drawRoundRect(left+stroke+radius*.6f,top+stroke,right-stroke-radius*.6f,
                            top+stroke+dy*.045f,radius,radius,pen)
                    }
                }
                val labelPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.WHITE
                    textAlign = Paint.Align.CENTER
                } }
                Canvas(Modifier.matchParentSize().graphicsLayer()) {
                    labelPaint.textSize = font.toPx()
                    val baseline = -(labelPaint.ascent() + labelPaint.descent()) / 2
                    for (cell in boardCells) {
                        drawContext.canvas.nativeCanvas.drawText(cell.key.label,
                            (cell.left + cell.key.width / 2) * size.width / 15,
                            (cell.y + .5f) * size.height / 5 + baseline, labelPaint)
                    }
                }
                // Lightweight accessibility targets share the same geometry as pointer hits.
                for (cell in boardCells) {
                    Spacer(Modifier.offset(unit * cell.left, unit * cell.y)
                        .size(unit * cell.key.width, unit)
                        .semantics {
                            contentDescription = cell.key.label
                            this.selected = cell.key.index in selected
                            onClick { tap(cell.key); true }
                        })
                }
            }
        }
    }
}

internal data class BoardCell(val key: Key, val left: Float, val x: Int, val y: Int)
internal val boardCells = rows.flatMapIndexed { y, row ->
    var left = 0f
    row.mapIndexed { x, key -> BoardCell(key, left, x, y).also { left += key.width } }
}

internal fun boardKeyAt(x: Float, y: Float): Key? = boardCells.firstOrNull {
    y >= it.y && y < it.y + 1 && x >= it.left && x < it.left + it.key.width
}?.key

internal fun effectColors(light: Lighting, cell: BoardCell, phase: Float, trigger: Int,
                         base: Color, amount: Float): KeyColors {
    val (key, _, x, y) = cell
    if (light.previewOnly) return keyColors(base, spinStrength(key.index, phase) * amount)
    val distance = if (light.mode in 11..12) hypot(
        (key.index % 21 - trigger % 21).toDouble(), (key.index / 21 - trigger / 21).toDouble()
    ) else 0.0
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
    return keyColors(color, pulse * amount)
}
