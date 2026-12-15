package com.vegasatech.ads.ui

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.Typography
import com.vegasatech.ads.R
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Store

object V {
    val Pink = Color(0xFFFF3D8B)
    val Magenta = Color(0xFFC026D3)
    val Purple = Color(0xFF7B5CFF)
    val Deep = Color(0xFF6D28D9)
    // Dark and premium: near-black page, soft lifted cards, white words.
    val Ink = Color.White                 // main words
    val Ink2 = Color(0xFFCFCADB)          // second line of words
    val Muted = Color(0xFF948FA6)         // small hints
    val Bg = Color(0xFF0B0A10)            // the page
    val Card = Color(0xFF17141F)          // cards and sheets
    val Line = Color(0xFF2A2633)
    val Btn = Color.White                 // the main button (white on dark)
    val OnBtn = Color(0xFF0B0A10)         // words on the main button
    val Glass = Color.White.copy(alpha = 0.07f)      // soft tiles, rows, icon boxes
    val GlassLine = Color.White.copy(alpha = 0.10f)
    val Lilac = Color(0xFFC9B8FF)         // AI hints, links
    val Gold = Color(0xFFFFD54F)
    val Green = Color(0xFF25D366)
    val Surface2 = Color(0xFF1B1824)
    val Border = Color(0xFF2E2A38)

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

/** Plus Jakarta Sans (SIL Open Font Licence). Hindi and Punjabi fall back to the phone's own fonts. */
val Jakarta = FontFamily(
    Font(R.font.jakarta_400, FontWeight.Normal),
    Font(R.font.jakarta_500, FontWeight.Medium),
    Font(R.font.jakarta_600, FontWeight.SemiBold),
    Font(R.font.jakarta_700, FontWeight.Bold),
    Font(R.font.jakarta_800, FontWeight.ExtraBold),
    Font(R.font.jakarta_800, FontWeight.Black),
)

object Type {
    val h1 = TextStyle(fontFamily = Jakarta, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 33.sp, color = V.Ink, letterSpacing = (-0.5).sp)
    val h2 = TextStyle(fontFamily = Jakarta, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = V.Ink, letterSpacing = (-0.3).sp)
    val h3 = TextStyle(fontFamily = Jakarta, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = V.Ink)
    val body = TextStyle(fontFamily = Jakarta, fontSize = 15.sp, color = V.Ink2, lineHeight = 22.sp)
    val small = TextStyle(fontFamily = Jakarta, fontSize = 13.sp, color = V.Muted, lineHeight = 18.sp)
    val label = TextStyle(fontFamily = Jakarta, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = V.Ink2, letterSpacing = 0.3.sp)
}

private fun appTypography(): Typography {
    val t = Typography()
    fun TextStyle.j() = copy(fontFamily = Jakarta)
    return Typography(
        displayLarge = t.displayLarge.j(), displayMedium = t.displayMedium.j(), displaySmall = t.displaySmall.j(),
        headlineLarge = t.headlineLarge.j(), headlineMedium = t.headlineMedium.j(), headlineSmall = t.headlineSmall.j(),
        titleLarge = t.titleLarge.j(), titleMedium = t.titleMedium.j(), titleSmall = t.titleSmall.j(),
        bodyLarge = t.bodyLarge.j(), bodyMedium = t.bodyMedium.j(), bodySmall = t.bodySmall.j(),
        labelLarge = t.labelLarge.j(), labelMedium = t.labelMedium.j(), labelSmall = t.labelSmall.j(),
    )
}

@Composable
fun VegasaTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val motion = remember {
        val scale = runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
        val am = ctx.getSystemService(android.app.ActivityManager::class.java)
        Motion(calm = scale == 0f, lite = am?.isLowRamDevice == true || Runtime.getRuntime().availableProcessors() <= 4)
    }
    val scheme = darkColorScheme(
        primary = V.accent().first, secondary = V.accent().second, background = V.Bg,
        surface = V.Card, onPrimary = Color.White, onSurface = V.Ink, onBackground = V.Ink,
        surfaceVariant = V.Surface2, onSurfaceVariant = V.Ink2, outline = V.Border,
        surfaceContainerHigh = V.Card, surfaceContainerHighest = V.Card, surfaceContainer = V.Card,
    )
    CompositionLocalProvider(LocalMotion provides motion) {
        MaterialTheme(colorScheme = scheme, typography = appTypography(), content = content)
    }
}
