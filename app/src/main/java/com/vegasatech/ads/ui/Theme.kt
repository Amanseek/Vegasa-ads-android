package com.vegasatech.ads.ui

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Store

object V {
    val Pink = Color(0xFFFF3D8B)
    val Magenta = Color(0xFFC026D3)
    val Purple = Color(0xFF7B5CFF)
    val Deep = Color(0xFF6D28D9)
    val Ink = Color(0xFF1B1530)
    val Ink2 = Color(0xFF5B5675)
    val Muted = Color(0xFF8F8AA8)
    val Bg = Color(0xFFFBF7FF)
    val Card = Color.White
    val Line = Color(0xFFEDE7F6)
    val Gold = Color(0xFFFFD54F)
    val Green = Color(0xFF25D366)

    /** Accent pair: the brand colours from the logo when set, else Vegasa pink/purple. */
    fun accent(): Pair<Color, Color> {
        val t = Store.state.theme
        return if (t != null && t.size >= 2) Color(t[0]) to Color(t[1]) else Pink to Deep
    }

    fun heroBrush(): Brush {
        val (a, b) = accent()
        return Brush.linearGradient(listOf(a, if (Store.state.theme == null) Magenta else a.copy(alpha = 0.85f), b))
    }

    fun ctaBrush(): Brush { val (a, b) = accent(); return Brush.horizontalGradient(listOf(a, b)) }
}

/** Calm = the phone has animations turned off. Lite = a low-memory phone. */
data class Motion(val calm: Boolean, val lite: Boolean)
val LocalMotion = staticCompositionLocalOf { Motion(calm = false, lite = false) }

object Type {
    val h1 = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 32.sp, color = V.Ink)
    val h2 = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = V.Ink)
    val h3 = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = V.Ink)
    val body = TextStyle(fontSize = 15.sp, color = V.Ink2, lineHeight = 21.sp)
    val small = TextStyle(fontSize = 13.sp, color = V.Muted)
    val label = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = V.Ink2)
}

@Composable
fun VegasaTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val motion = remember {
        val scale = runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
        val am = ctx.getSystemService(android.app.ActivityManager::class.java)
        Motion(calm = scale == 0f, lite = am?.isLowRamDevice == true || Runtime.getRuntime().availableProcessors() <= 4)
    }
    val scheme = lightColorScheme(
        primary = V.accent().first, secondary = V.accent().second, background = V.Bg,
        surface = V.Card, onPrimary = Color.White, onSurface = V.Ink,
    )
    CompositionLocalProvider(LocalMotion provides motion) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
