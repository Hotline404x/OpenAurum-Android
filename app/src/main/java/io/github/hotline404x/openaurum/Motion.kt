package io.github.hotline404x.openaurum

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

internal val LocalMotion = compositionLocalOf { true }

@Composable
internal fun motionEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    var enabled by remember { mutableStateOf(ValueAnimator.areAnimatorsEnabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
            }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return enabled
}

// The dashboard is already laid out and interactive under the fading launch artwork.
@Composable
internal fun LaunchArtwork(onFinish: () -> Unit) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(480, easing = LinearEasing))
        onFinish()
    }
    Box(Modifier.fillMaxSize().graphicsLayer {
        alpha = 1f - FastOutSlowInEasing.transform(progress.value)
    }.background(Color(0xff0c0e16)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(180.dp).drawWithCache {
                val cyan = Color(0xff31f5eb)
                val blue = Color(0xff4768ff)
                val pink = Color(0xfffa42c1)
                val rainbow = Brush.sweepGradient(listOf(cyan, blue, pink, Color(0xffffb555), cyan))
                val glow = Brush.radialGradient(listOf(cyan.copy(.7f), blue.copy(.38f), Color.Transparent))
                val ring = Stroke(2.dp.toPx())
                onDrawBehind {
                    val p = progress.value
                    drawCircle(glow)
                    rotate(200f * p) {
                        drawCircle(rainbow, size.minDimension * (.355f + .09f * p), style = ring)
                    }
                }
            }, contentAlignment = Alignment.Center) {
                Image(painterResource(R.drawable.mobicore), null, Modifier.size(116.dp).graphicsLayer {
                    scaleX = 1f + .10f * progress.value
                    scaleY = scaleX
                    shape = RoundedCornerShape(28)
                    clip = true
                })
            }
            Text("MobiCore", color = Color.White, style = MaterialTheme.typography.titleLarge)
            Text("Created by Hotline404x", color = Color(0xffb1bfd9), style = MaterialTheme.typography.labelSmall)
        }
    }
}

internal fun Modifier.arrive(window: Boolean = false): Modifier = composed {
    if (!LocalMotion.current) return@composed this
    val amount = LocalStyle.current.motion/100f
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(if (window) 210 else 175)) }
    graphicsLayer {
        val remaining = (1f - progress.value) * amount
        alpha = 1f - remaining * if (window) 1f else .45f
        translationY = remaining * 8.dp.toPx()
        scaleX = 1f - remaining * if (window) .06f else .012f
        scaleY = scaleX
    }
}

// A single incoming layer keeps navigation responsive.
internal fun Modifier.pageEntrance(): Modifier = composed {
    if (!LocalMotion.current) return@composed this
    val amount = LocalStyle.current.motion/100f
    val offset = remember { Animatable(1f) }
    LaunchedEffect(Unit) { offset.animateTo(0f, tween(80, easing = LinearOutSlowInEasing)) }
    graphicsLayer {
        translationX = offset.value * amount * 7.dp.toPx()
        alpha = 1f - offset.value * amount * .18f
    }
}

internal enum class ActionStyle { Solid, Outline, Text }

@Composable
internal fun Action(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    style: ActionStyle = ActionStyle.Solid, content: @Composable RowScope.() -> Unit
) {
    val audio=LocalAudio.current
    val clicked={ audio.click(); onClick() }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val size by animateFloatAsState(if (LocalMotion.current && pressed) 1f - LocalStyle.current.motion*.0004f else 1f,
        tween(if (pressed) 70 else 150), label = "press")
    val surface = modifier.graphicsLayer { scaleX = size; scaleY = size }
    when (style) {
        ActionStyle.Solid -> Button(clicked, surface, enabled, interactionSource = source, content = content)
        ActionStyle.Outline -> OutlinedButton(clicked, surface, enabled, interactionSource = source, content = content)
        ActionStyle.Text -> TextButton(clicked, surface, enabled, interactionSource = source, content = content)
    }
}

@Composable
internal fun EffectLabel(name: String, expanded: Boolean) {
    val angle by animateFloatAsState(if (expanded) 180f else 0f, tween(160), label = "menu")
    Crossfade(name, animationSpec = tween(140), label = "effect") { Text(it) }
    Text("▾", Modifier.padding(start = 8.dp).graphicsLayer { rotationZ = angle })
}

internal enum class Change { Added, Removed, Replaced }
internal fun deviceChange(before: Set<String>, after: Set<String>): Change? = when {
    before == after -> null
    after.containsAll(before) -> Change.Added
    before.containsAll(after) -> Change.Removed
    else -> Change.Replaced
}

@Composable
internal fun PeripheralPulse(ids: Set<String>) {
    if(!LocalMotion.current) return
    val intensity = remember { Animatable(0f) }
    var previous by remember { mutableStateOf<Set<String>?>(null) }
    var accent by remember { mutableStateOf(Color.Transparent) }
    LaunchedEffect(ids) {
        val before = previous
        if (before == null) withFrameNanos { }
        previous = ids
        if (before == null) return@LaunchedEffect
        val change=deviceChange(before, ids) ?: return@LaunchedEffect
        accent = when (change) {
            Change.Added -> Color(0xff56f4d4)
            Change.Removed -> Color(0xffffa360)
            Change.Replaced -> Color(0xffac93ff)
        }
        intensity.snapTo(.85f)
        intensity.animateTo(0f, tween(650))
    }
    Canvas(Modifier.fillMaxSize()) {
        val strength = intensity.value
        if (strength > 0f) {
            val edge = 16.dp.toPx()
            val color = accent.copy(alpha = strength)
            drawRect(Brush.horizontalGradient(0f to color, 1f to Color.Transparent, endX = edge))
            drawRect(Brush.horizontalGradient(0f to Color.Transparent, 1f to color, startX = size.width - edge))
        }
    }
}

@Composable
internal fun OutlineAction(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) =
    Action(onClick, style = ActionStyle.Outline, content = content)

@Composable
internal fun LabelAction(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) =
    Action(onClick, style = ActionStyle.Text, content = content)
