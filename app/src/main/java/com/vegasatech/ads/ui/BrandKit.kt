package com.vegasatech.ads.ui

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.AdRenderer
import com.vegasatech.ads.render.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Colour pairs to pick from (main colour, second colour). */
private val PAIRS = listOf(
    0xFFF97316 to 0xFFFDE047, 0xFF7C3AED to 0xFFF472B6, 0xFF0EA5E9 to 0xFF22D3EE, 0xFF16A34A to 0xFFFACC15,
    0xFFDC2626 to 0xFFFBBF24, 0xFF111827 to 0xFFD4AF37,
)

/** Brand kit: their logo, their colours, and whether the shop name goes on every ad. Used by every ad from now on. */
@Composable
fun BrandKitScreen() {
    val s = Store.state
    val ctx = LocalContext.current
    val logo = remember(s.brand.logo, s.theme) { AdRenderer.photo(s.brand.logo, 300) }
    val (a, _) = V.accent()
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 118.dp)) {
                GlowTitle("Your ", "brand kit", "", androidx.compose.ui.text.TextStyle(fontFamily = Jakarta, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp))
                Text("Added to every ad, so people know it's you.", color = V.Muted, fontSize = 13.5.sp, modifier = Modifier.padding(top = 4.dp, bottom = 18.dp))
                // Logo
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.05f)).border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(20.dp)).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(72.dp).clip(RoundedCornerShape(20.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                        if (logo != null) Image(logo.asImageBitmap(), "Your logo", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        else Text(logoLetters(s.brand.name), color = a, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Logo", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text(if (logo != null) "Shown next to your shop name" else "No logo? Tap Make one: we draw a simple one from your shop name.", color = V.Muted, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(if (logo != null) "Change logo" else "Add my logo", Modifier.weight(1f).height(46.dp)) { pickLogo(ctx) }
                    GhostButton("Make one", Modifier.weight(1f).height(46.dp)) { makeLogo(ctx) }
                }
                // Colours
                SectionLabel("Your colours", Modifier.padding(top = 22.dp, bottom = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PAIRS.forEach { (m, n) ->
                        val on = s.theme?.getOrNull(0) == m.toInt()
                        Box(Modifier.size(42.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(m), Color(n))))
                            .border(if (on) 3.dp else 1.dp, if (on) Color.White else Color.White.copy(alpha = 0.2f), CircleShape)
                            .press { Store.update { it.copy(theme = listOf(m.toInt(), n.toInt())) } })
                    }
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (logo != null) GhostButton("✦ From my logo", Modifier.weight(1f).height(44.dp)) {
                        Ui.scope.launch {
                            val t = withContext(Dispatchers.Default) { Media.themeFromLogo(s.brand.logo) }
                            if (t != null) { Store.update { it.copy(theme = t) }; Ui.toast("Colours taken from your logo ✨") } else Ui.toast("Couldn't find colours in the logo. Pick a pair instead.")
                        }
                    }
                    if (s.theme != null) GhostButton("AI picks for each ad", Modifier.weight(1f).height(44.dp)) { Store.update { it.copy(theme = null) } }
                }
                Text(if (s.theme == null) "Now: AI picks colours to suit each ad." else "Now: your colours on every ad.", color = Fx.Lilac, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
                // On every ad
                SectionLabel("On every ad", Modifier.padding(top = 22.dp, bottom = 10.dp))
                ChoiceRow("Shop name and logo", "a small white label at the top", trailing = { DkToggle(s.brand.badge) { on -> Store.brand { it.copy(badge = on) } } }) {
                    Store.brand { it.copy(badge = !s.brand.badge) }
                }
                Spacer(Modifier.height(8.dp))
                ChoiceRow("WhatsApp number", if (s.brand.phone.isBlank()) "add it in Edit business" else s.brand.phone + " · on the last scene and in the caption", lead = null) { Ui.go(Route.EditBusiness) }
                // How it looks
                SectionLabel("How it looks", Modifier.padding(top = 22.dp, bottom = 10.dp))
                val sample = s.ads.maxByOrNull { it.created }
                if (sample != null) Box(Modifier.width(150.dp).clip(RoundedCornerShape(18.dp))) {
                    AdPreview(if (sample.isCarousel) sample.slide(0) else sample, Modifier.fillMaxWidth(), scale = 0.26f, corner = 18.dp, showKind = false)
                } else Text("Make your first ad to see it here.", color = V.Muted, fontSize = 13.sp)
            }
        }
        DkFooter { WhiteButton("Save my brand", Modifier.weight(1f), icon = Icons.Rounded.Check) { Ui.back(); Ui.toast("Brand kit saved ✓") } }
    }
}

fun logoLetters(name: String): String =
    name.split(" ").filter { it.isNotBlank() && it[0].isLetterOrDigit() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "V" }

private fun pickLogo(ctx: android.content.Context) = Ui.pickPhoto { path ->
    Ui.scope.launch {
        val logo = withContext(Dispatchers.IO) { AdRenderer.photo(path, 512)?.let { Media.keepBitmap(ctx, it, "logo") } }
        if (logo != null) {
            val theme = withContext(Dispatchers.Default) { Media.themeFromLogo(logo) }
            Store.update { it.copy(brand = it.brand.copy(logo = logo), theme = theme ?: it.theme) }
            Ui.toast("Logo added. Colours picked from it ✨")
        }
    }
}

/** A simple logo drawn on the phone: their initials in white on their main colour, in a rounded square. */
private fun makeLogo(ctx: android.content.Context) {
    Ui.scope.launch {
        val s = Store.state
        val (a, _) = V.accent()
        val path = withContext(Dispatchers.IO) {
            val n = 512
            val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = a.toArgb() }
            c.drawRoundRect(0f, 0f, n.toFloat(), n.toFloat(), 120f, 120f, p)
            p.color = android.graphics.Color.WHITE; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val t = logoLetters(s.brand.name); p.textSize = if (t.length > 1) 230f else 280f
            c.drawText(t, n / 2f, n / 2f - (p.descent() + p.ascent()) / 2, p)
            Media.keepBitmap(ctx, bmp, "logo")
        }
        Store.update { it.copy(brand = it.brand.copy(logo = path)) }
        Ui.toast("Made a simple logo from your shop name ✓")
    }
}
