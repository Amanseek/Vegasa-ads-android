package com.vegasatech.ads.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/*
 * The app's effects (Dec 2026 look): drifting colour glows behind every page, a colour light running around
 * important boxes, twinkling sparkles, a shine sweeping across the main button, pulsing rings and rise-ins.
 * Every moving value is read while drawing only, so the screen is never rebuilt each frame (smooth on cheaper phones).
 */
object Fx {
    val Rainbow = listOf(Color(0xFF7B2FF7), Color(0xFFE0308F), Color(0xFFFFB547), Color(0xFF4FD1FF), Color(0xFF7B2FF7))
    val Lilac = Color(0xFFC9B8FF)
    val Glow1 = Color(0xFF6D28FF)
    val Glow2 = Color(0xFFE0308F)
    val Glow3 = Color(0xFF2BB8FF)
}

/** One slow clock for an effect: 0..1 over [ms], looping. Read it only inside draw lambdas. */
@Composable
fun fxClock(ms: Int): () -> Float {
    val t = rememberInfiniteTransition(label = "fx")
    val v = t.animateFloat(0f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Restart), label = "fx")
    return { v.value }
}

/** The page background: deep black with three soft colour glows that drift, light from the top, and sparkles. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier, strength: Float = 1f, sparkles: Boolean = false) {
    val slow = fxClock(16000)
    val tw = fxClock(5200)
    Canvas(modifier.fillMaxSize()) {
        drawRect(Color(0xFF050409))
        val w = size.width; val h = size.height
        val a = slow() * 2f * Math.PI.toFloat()
        fun blob(c: Color, cx: Float, cy: Float, r: Float, alpha: Float) =
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha * strength), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
        blob(Fx.Glow1, w * (0.05f + 0.12f * sin(a)), h * (0.36f + 0.05f * cos(a)), w * 0.85f, 0.42f)
        blob(Fx.Glow2, w * (1.0f + 0.10f * cos(a)), h * (0.52f + 0.06f * sin(a)), w * 0.8f, 0.32f)
        blob(Fx.Glow3, w * (0.45f + 0.10f * sin(a + 1f)), h * (0.88f + 0.04f * cos(a)), w * 0.6f, 0.16f)
        drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.07f), Color.Transparent), Offset(w / 2, 0f), w * 0.9f))
        if (sparkles) {
            val t = tw()
            for (i in 0 until 12) {
                val ph = ((t + i * 0.137f) % 1f)
                val op = (if (ph < 0.5f) ph * 2 else (1 - ph) * 2) * 0.85f
                val x = ((i * 53) % 100) / 100f * w
                val y = ((i * 37 + 11) % 100) / 100f * h - ph * 14.dp.toPx()
                drawCircle(Fx.Lilac.copy(alpha = op * 0.5f), (2.5f + i % 3).dp.toPx() * 2f, Offset(x, y))
                drawCircle(Color.White.copy(alpha = op), (1f + (i % 3) * 0.5f).dp.toPx(), Offset(x, y))
            }
        }
    }
}

/** A light in rainbow colours running around the edge of a rounded box. Put it before clip/background. */
fun Modifier.glowEdge(radius: Dp = 24.dp, width: Dp = 1.6.dp, glow: Boolean = true, ms: Int = 6000): Modifier = composed {
    val spin = fxClock(ms)
    drawWithContent {
        val r = radius.toPx(); val sw = width.toPx()
        if (glow) drawRoundRect(Brush.radialGradient(listOf(Fx.Glow1.copy(alpha = 0.35f), Color.Transparent), center, size.maxDimension * 0.75f),
            Offset(-24.dp.toPx(), -24.dp.toPx()), Size(size.width + 48.dp.toPx(), size.height + 48.dp.toPx()), CornerRadius(r + 24.dp.toPx()))
        drawContent()
        drawRoundRect(brush = rotatedSweep(spin() * 360f, center), topLeft = Offset(sw / 2, sw / 2), size = Size(size.width - sw, size.height - sw),
            cornerRadius = CornerRadius(r), style = Stroke(sw))
    }
}

/** The rainbow sweep, turned by [deg] around [c]: the colours appear to run around the box. */
private fun rotatedSweep(deg: Float, c: Offset): Brush {
    val n = Fx.Rainbow.size
    val shift = (deg / 360f) % 1f
    val stops = Fx.Rainbow.mapIndexed { i, col -> (((i.toFloat() / (n - 1)) + shift) % 1f) to col }.sortedBy { it.first }
    val first = stops.first(); val last = stops.last()
    val edge = lerpColor(last.second, first.second, (1f - last.first) / ((1f - last.first) + first.first).coerceAtLeast(0.0001f))
    val full = listOf(0f to edge) + stops + listOf(1f to edge)
    return Brush.sweepGradient(*full.toTypedArray(), center = c)
}

private fun lerpColor(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f)

/** A shine sweeping across (for the main white button). */
fun Modifier.sheen(ms: Int = 3200): Modifier = composed {
    val t = fxClock(ms)
    drawWithContent {
        drawContent()
        val x = -size.width * 0.5f + t() * size.width * 2f
        drawRect(Brush.linearGradient(listOf(Color.Transparent, Color(0x55E9D5FF), Color.Transparent), Offset(x - 60.dp.toPx(), 0f), Offset(x + 60.dp.toPx(), size.height)))
    }
}

/** Soft rings spreading out from a round button, like it is listening. */
fun Modifier.pulseRings(color: Color = Fx.Lilac, ms: Int = 2200): Modifier = composed {
    val t = fxClock(ms)
    drawBehind {
        for (k in 0..1) {
            val p = (t() + k * 0.5f) % 1f
            drawCircle(color.copy(alpha = 0.55f * (1 - p)), size.minDimension / 2 * (1f + 0.9f * p), style = Stroke(2.dp.toPx()))
        }
    }
}

/** Slides up and fades in once, after [delayMs]. */
fun Modifier.riseIn(delayMs: Int = 0): Modifier = composed {
    var p by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMs.toLong())
        androidx.compose.animation.core.animate(0f, 1f, animationSpec = tween(450)) { v, _ -> p = v }
    }
    graphicsLayer { alpha = p; translationY = (1 - p) * 14.dp.toPx() }
}

/** Title with one word in rainbow letters, e.g. GlowTitle("What shall we\n", "make", " today?"). */
@Composable
fun GlowTitle(before: String, word: String, after: String, style: TextStyle, modifier: Modifier = Modifier) {
    Text(buildAnnotatedString {
        append(before)
        withStyle(SpanStyle(brush = Brush.linearGradient(listOf(Fx.Lilac, Color(0xFFFF7AC6), Color(0xFFFFB547))))) { append(word) }
        append(after)
    }, style = style, color = Color.White, modifier = modifier)
}

/** A glowing round "orb" that breathes, for waiting screens. */
@Composable
fun Orb(size: Dp, content: @Composable BoxScope.() -> Unit = {}) {
    val spin = fxClock(6000)
    val breathe = fxClock(2400)
    Box(Modifier.size(size), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val b = 1f + 0.05f * sin(breathe() * 2f * Math.PI.toFloat())
            drawCircle(Brush.radialGradient(listOf(Fx.Glow2.copy(alpha = 0.45f), Color.Transparent), center, size.toPx() * 0.75f * b), size.toPx() * 0.75f * b)
            drawCircle(rotatedSweep(spin() * 360f, center), this.size.minDimension / 2, style = Stroke(3.dp.toPx()))
            drawCircle(Color(0xFF0B0912), this.size.minDimension / 2 - 3.dp.toPx())
        }
        content()
    }
}
