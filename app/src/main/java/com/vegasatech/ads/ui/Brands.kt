package com.vegasatech.ads.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Where an ad can go. Their own colours, with a simple white mark (24×24 paths). */
enum class Where { WHATSAPP, INSTAGRAM, FACEBOOK, PRINT }

val WaGreen = Color(0xFF1FAF54)
val IgBrush = Brush.linearGradient(listOf(Color(0xFFF9A13A), Color(0xFFE1306C), Color(0xFF8A3AB9)))
val FbBlue = Color(0xFF1877F2)

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

/** Just the white mark, for use inside a coloured button. */
@Composable
fun PlaceMark(p: Where, size: Dp = 20.dp) {
    if (p == Where.PRINT) { Icon(Icons.Rounded.Print, null, tint = Color.White, modifier = Modifier.size(size)); return }
    val shapes = remember(p) {
        when (p) {
            Where.WHATSAPP -> listOf(
                path("M4.5 19.5l1.2-3.6A8 8 0 1 1 12 20a8 8 0 0 1-3.9-1z") to false,
                path("M9.2 8.6c.2-.4.5-.5.8-.5h.5l.9 2-.6.8c.5 1 1.3 1.8 2.3 2.3l.8-.6 2 .9v.5c0 .4-.2.7-.5.8-.9.4-2.3.2-4-1.3-1.6-1.5-2.4-3-2.2-3.9z") to true,
            )
            Where.INSTAGRAM -> listOf(
                path("M9 4h6a5 5 0 0 1 5 5v6a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V9a5 5 0 0 1 5-5z") to false,
                path("M12 8.4a3.6 3.6 0 1 1 0 7.2a3.6 3.6 0 1 1 0-7.2z") to false,
                path("M16.8 6.2a1 1 0 1 1 0 2a1 1 0 1 1 0-2z") to true,
            )
            else -> listOf(path("M13.5 21v-7h2.4l.4-2.8h-2.8V9.5c0-.8.3-1.4 1.4-1.4h1.5V5.6c-.3 0-1.1-.1-2.1-.1-2.1 0-3.6 1.3-3.6 3.7v2h-2.4V14h2.4v7z") to true)
        }
    }
    Canvas(Modifier.size(size)) {
        val k = this.size.width / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            shapes.forEach { (pa, fill) ->
                if (fill) drawPath(pa, Color.White, style = Fill)
                else drawPath(pa, Color.White, style = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** A rounded square in the place's colour with its mark: for lists like "Where will you post it?". */
@Composable
fun PlaceIcon(p: Where, size: Dp = 42.dp) {
    val m = Modifier.size(size).clip(RoundedCornerShape(size * 0.31f))
    Box(when (p) {
        Where.WHATSAPP -> m.background(WaGreen)
        Where.INSTAGRAM -> m.background(IgBrush)
        Where.FACEBOOK -> m.background(FbBlue)
        Where.PRINT -> m.background(Color(0xFF2A2633))
    }, contentAlignment = Alignment.Center) { PlaceMark(p, size * 0.52f) }
}
