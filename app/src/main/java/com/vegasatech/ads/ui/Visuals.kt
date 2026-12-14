package com.vegasatech.ads.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.BiasAlignment
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Store

/**
 * Deep "mesh" background: indigo base with slowly drifting glows in the brand colours.
 * The modern premium look used by top apps; it moves gently even when nobody touches it.
 */
@Composable
fun Mesh(modifier: Modifier = Modifier) {
    val calm = LocalMotion.current.calm
    val (a, b) = V.accent()
    // Painted once; only moved afterwards (cheap for the phone).
    Box(modifier.clipToBounds().drawBehind {
        drawRect(Brush.linearGradient(listOf(Color(0xFF1A0B3D), Color(0xFF2E1065), Color(0xFF14082E)), Offset.Zero, Offset(size.width, size.height)))
    }) {
        val inf = if (calm) null else rememberInfiniteTransition(label = "mesh")
        val t = inf?.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "t")
        Glow(a, 0.85f, Modifier.align(BiasAlignment(-1f, -0.6f)), 1.3f) { val k = t?.value ?: 0.5f; translationX = k * size.width * 0.35f; translationY = k * size.height * 0.15f }
        Glow(Color(0xFFFF8A3D), 0.6f, Modifier.align(BiasAlignment(1f, -1f)), 0.9f) { val k = t?.value ?: 0.5f; translationX = -k * size.width * 0.25f; translationY = k * size.height * 0.25f }
        Glow(b, 0.9f, Modifier.align(BiasAlignment(0.5f, 1f)), 1.1f) { val k = t?.value ?: 0.5f; translationX = -k * size.width * 0.3f }
        // Soft shade behind the phone's status bar so time and battery stay readable.
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(64.dp)
            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.28f), Color.Transparent))))
    }
}

@Composable
private fun Glow(c: Color, alpha: Float, modifier: Modifier, rel: Float, move: androidx.compose.ui.graphics.GraphicsLayerScope.() -> Unit) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val d = maxOf(maxWidth, maxHeight) * rel
        Box(
            modifier.requiredSize(d)
                .graphicsLayer(move)
                .drawBehind { drawCircle(Brush.radialGradient(listOf(c.copy(alpha = alpha), c.copy(alpha = 0f)))) },
        )
    }
}

/** Gentle floating (up/down + slight turn), phase-shifted so things don't move together. */
fun Modifier.floaty(phase: Int = 0, amount: Float = 6f, turn: Float = 3f): Modifier = composed {
    if (LocalMotion.current.calm) return@composed this
    val inf = rememberInfiniteTransition(label = "float")
    val v by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(2600 + phase * 370, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "v")
    this.graphicsLayer { translationY = v * amount * density; rotationZ += v * turn * 0.3f; rotationY += v * turn }
}

/** Soft light sweeping across a surface every few seconds (moved, not redrawn). */
fun Modifier.sheen(): Modifier = composed {
    if (LocalMotion.current.calm) return@composed this
    val inf = rememberInfiniteTransition(label = "sheen")
    val x by inf.animateFloat(-0.6f, 1.6f, infiniteRepeatable(tween(3800, easing = LinearEasing)), label = "x")
    this.drawWithContent {
        drawContent()
        val w = size.width * 0.35f
        val left = x * size.width
        drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent), startX = left, endX = left + w),
            topLeft = Offset(left, 0f), size = androidx.compose.ui.geometry.Size(w, size.height), blendMode = androidx.compose.ui.graphics.BlendMode.SrcAtop)
    }
}

/** A fanned stack of three sample ads, tilted in 3D and floating. */
@Composable
fun AdStack(ads: List<Ad>, modifier: Modifier = Modifier, width: Dp = 120.dp) {
    Box(modifier.size(width * 1.45f, width * 1.95f), contentAlignment = Alignment.Center) {
        val conf = listOf(Triple(-14f, -0.32f, 0.86f), Triple(12f, 0.32f, 0.86f), Triple(0f, 0f, 1f))
        ads.take(3).forEachIndexed { i, ad ->
            val (rot, dx, sc) = conf[i]
            Box(
                Modifier.size(width, width * 16f / 9f)
                    .graphicsLayer {
                        translationX = dx * width.toPx(); rotationZ = rot; scaleX = sc; scaleY = sc
                        rotationY = -10f; cameraDistance = 14f * density
                    }
                    .floaty(i, 5f, 4f)
                    .shadow(18.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
            ) { AdPreview(ad.copy(fmt = "story", size = 1.35f), Modifier.fillMaxWidth(), scale = 0.5f, corner = 16.dp, showKind = false) }
        }
    }
}

/** Square-ish action with a 3D icon on top and a short label underneath (never cut off). */
@Composable
fun ActionTile(icon: String, label: String, modifier: Modifier = Modifier, dark: Boolean = false, onClick: () -> Unit) {
    Column(
        modifier.height(64.dp)
            .shadow(if (dark) 0.dp else 6.dp, RoundedCornerShape(18.dp), ambientColor = V.Purple.copy(alpha = 0.3f), spotColor = V.Purple.copy(alpha = 0.3f))
            .clip(RoundedCornerShape(18.dp))
            .background(if (dark) Color.White.copy(alpha = 0.08f) else Color.White)
            .then(if (dark) Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)) else Modifier)
            .press(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon3D(icon, 28.dp)
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (dark) Color.White.copy(alpha = 0.85f) else V.Ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center, fontFamily = Jakarta)
    }
}

/** Frosted glass panel for use on the mesh background. */
fun Modifier.glass(corner: Dp = 22.dp) = this
    .clip(RoundedCornerShape(corner))
    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.07f))))
    .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))), RoundedCornerShape(corner))

/** Sample ads in the owner's category, for showcases. */
fun sampleAds(): List<Ad> {
    val s = Store.state
    val ideas = com.vegasatech.ads.data.Catalog.ideasFor(s.brand.cat, s.ideaShift)
    return ideas.take(3).map { com.vegasatech.ads.data.Catalog.adFrom(it, "story") }.let { listOf(it[1], it[2], it[0]) }
}

@Suppress("unused")
private val keepPadding = Modifier.padding(0.dp)
