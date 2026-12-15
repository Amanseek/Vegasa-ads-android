package com.vegasatech.ads.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------- What to picture, from their words ----------------

private val NOT_PRODUCT = listOf("📍", "🏪", "🏷", "📅", "🕗")

/** The thing to picture ("watches"), from what they said, else what they sell, else their kind of business. */
fun subjectOf(text: String): String {
    val b = Store.state.brand
    val hit = Words.find(text).firstOrNull { h -> NOT_PRODUCT.none { h.label.startsWith(it) } }?.label?.substringAfter(" ")
    return (hit ?: b.sellList.firstOrNull() ?: b.type.ifBlank { "" }).lowercase().ifBlank { "your product" }
}

/** A festival or season in their words, for the picture's theme. */
private fun seasonOf(text: String): String {
    val t = text.lowercase()
    return listOf("new year" to "newyear", "diwali" to "diwali", "lohri" to "lohri", "christmas" to "christmas", "holi" to "holi",
        "wedding" to "wedding", "shaadi" to "wedding", "eid" to "eid", "rakhi" to "rakhi", "valentine" to "valentine").firstOrNull { it.first in t }?.second ?: "none"
}

/** The 3 looks AI makes first, then 3 more; each with one plain line on why it's good. */
private val LOOKS = listOf("dark", "wood", "life", "studio", "festive", "dark")
private val LOOK_WHY = mapOf(
    "dark" to "Dark and premium. Leaves room for big words.", "wood" to "Warm and natural, like a real shop photo.",
    "life" to "Shows it in use, so people imagine owning it.", "studio" to "Clean and bright, the product stands out.",
    "festive" to "Festive lights for the season.", "custom" to "Made the way you asked.",
)

// ---------------- "Have a photo?" then "Pick your picture" ----------------

private class Pic(val look: String) { var path by mutableStateOf<String?>(null); var failed by mutableStateOf<String?>(null) }

@Composable
fun MakeScreen(text: String, forAd: String? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val subject = remember(text) { subjectOf(text) }
    val season = remember(text) { seasonOf(text) }
    val b = Store.state.brand
    val prompt = remember(subject) { subject + (if (b.type.isNotBlank() && !b.type.lowercase().contains(subject)) " sold at a ${b.type.lowercase()}" else "") }
    var page by remember { mutableIntStateOf(0) }
    val pics = remember { mutableStateListOf<Pic>() }
    var sel by remember { mutableIntStateOf(0) }
    var ask by remember { mutableStateOf("") }
    val left = Ui.picsLeft?.let { (it.second - it.first).coerceAtLeast(0) }
    BackHandler(page == 1) { page = 0 }

    fun make(looks: List<String>, extra: String = "") {
        val start = pics.size
        looks.forEachIndexed { i, look ->
            val p = Pic(if (extra.isNotBlank()) "custom" else look); pics.add(p)
            scope.launch {
                delay(i * 150L)
                if (Ui.demo) { delay(1200L + i * 500L); p.path = com.vegasatech.ads.render.Photos.builtIn("any", start + i); return@launch }   // screenshots: never spend AI
                val r = withContext(Dispatchers.IO) {
                    runCatching { Backend.aiProduct(ctx, if (extra.isNotBlank()) "$prompt, $extra" else prompt, if (extra.isNotBlank()) "studio" else look, season, start + i) }
                }
                r.onSuccess { p.path = it; com.vegasatech.ads.ui.Sfx.pop(start + i + 1) }.onFailure { p.failed = it.message ?: "Couldn't make this one." }
                Ui.refreshUsage()
            }
        }
        if (start == 0) sel = 0 else sel = start
        page = 1
    }

    /** Their picture: into the ad they're editing, or a new ad made with it. */
    fun use(path: String) {
        val a = forAd?.let { Store.ad(it) }
        if (a != null) { Store.keep(a.copy(bg = path)); Ui.back(); Ui.toast("Picture changed") } else Ui.photoToAd(path, text)
    }
    LaunchedEffect(Unit) { Ui.refreshUsage(); if (Ui.demo && Ui.demoMakePick) make(LOOKS.take(3)) }
    GlowPage {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            StepTop(done = page + 1, onBack = { if (page == 1) page = 0 else Ui.back() })
            if (page == 0) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                    if (forAd == null) Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(13.dp)); Spacer(Modifier.width(6.dp))
                        Text("You said", color = Color(0xFF8A85A0), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("Edit", color = V.Purple, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.press { Ui.createText = text; Ui.back(); Ui.sheet = Sheet.Type; Ui.createFocus = !Ui.createFocus })
                    }
                    if (forAd == null) Text(said(text), color = Color(0xFF3C3850), fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(24.dp))
                    TwoToneTitle("Have a photo of", "your $subject?", 30)
                    Spacer(Modifier.height(18.dp))
                    MagicFan()
                    Text("No photo? AI makes 3", color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
                    Text("Real-looking pictures of $subject, from your words", color = Color(0xFF777777), fontSize = 12.5.sp, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 3.dp))
                }
                Column(Modifier.padding(horizontal = 22.dp, vertical = 12.dp)) {
                    val n = if (left == null) 3 else minOf(3, left)
                    AiButton(if (n <= 0) "No AI pictures left today" else if (n == 3) "Make 3 pictures" else "Make $n pictures", enabled = n > 0) { make(LOOKS.take(n)) }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftPill(Icons.Rounded.PhotoCamera, "Camera", Modifier.weight(1f)) { Ui.takePhoto { p -> use(p) } }
                        SoftPill(Icons.Rounded.PhotoLibrary, "Gallery", Modifier.weight(1f)) { Ui.pickPhoto { p -> use(p) } }
                    }
                    Text(when { left == null -> "Uses 3 of today's AI pictures"; left <= 0 -> "Use your own photo, or more AI pictures come tomorrow"; else -> "Uses ${minOf(3, left)} of the $left AI pictures you have left today" },
                        color = Color(0xFFAAAAAA), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp))
                }
            } else {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                    TwoToneTitle("Pick your", "picture", 30)
                    val done = pics.count { it.path != null }
                    Text(if (pics.any { it.path == null && it.failed == null }) "AI is making your pictures…" else "AI made $done. Tap one to compare.",
                        color = Color(0xFF666677), fontSize = 13.5.sp, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(14.dp))
                    BigPic(pics.getOrNull(sel), sel, pics.size)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        pics.takeLast(4).forEach { p ->
                            val i = pics.indexOf(p)
                            Box(Modifier.size(70.dp, 88.dp).then(if (i == sel) Modifier.border(2.5.dp, V.Ink, RoundedCornerShape(14.dp)).padding(4.dp) else Modifier)
                                .clip(RoundedCornerShape(11.dp)).press { sel = i }) {
                                if (p.path != null) PhotoBox(p.path!!, Modifier.fillMaxSize()) else Making(Modifier.fillMaxSize(), small = true, failed = p.failed != null)
                            }
                        }
                        val more = left == null || left >= 3
                        Column(Modifier.size(70.dp, 88.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6F5F9))
                            .press { if (more && pics.none { it.path == null && it.failed == null }) make(LOOKS.drop(3)) }, horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.Refresh, null, tint = if (more) V.Ink else Color(0xFFBBBBBB), modifier = Modifier.size(20.dp))
                            Text("3 more", color = if (more) V.Ink else Color(0xFFBBBBBB), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    // change it: one new picture the way they say
                    Row(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)
                        .border(2.dp, Brush.horizontalGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple)), RoundedCornerShape(18.dp)).padding(start = 14.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(8.dp))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (ask.isEmpty()) Text("Change it: “on a wooden table”", color = V.Muted, fontSize = 13.5.sp, maxLines = 1)
                            BasicTextField(ask, { ask = it.take(80) }, singleLine = true, textStyle = TextStyle(color = V.Ink, fontSize = 14.sp), cursorBrush = SolidColor(V.Purple),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { if (ask.isNotBlank() && (left == null || left > 0)) { make(listOf("custom"), ask.trim()); ask = "" } }),
                                modifier = Modifier.fillMaxWidth())
                        }
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(V.Ink).press {
                            if (ask.isNotBlank() && (left == null || left > 0)) { make(listOf("custom"), ask.trim()); ask = "" }
                        }, contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.Send, "Make it", tint = Color.White, modifier = Modifier.size(17.dp)) }
                    }
                    Text("Each change makes 1 new AI picture", color = Color(0xFFAAAAAA), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                }
                val chosen = pics.getOrNull(sel)?.path
                Box(Modifier.padding(horizontal = 22.dp, vertical = 12.dp)) {
                    if (chosen != null) DarkButton("Use this picture") { use(chosen) }
                    else DarkButton("Waiting for the picture…", arrow = false) { }
                }
            }
        }
    }
}

/** Their sentence with the words AI understood underlined. */
private fun said(text: String) = buildAnnotatedString {
    val hits = Words.find(text).sortedBy { it.start }
    var at = 0
    append("“")
    hits.forEach { h ->
        if (h.start < at || h.end > text.length) return@forEach
        append(text.substring(at, h.start))
        withStyle(SpanStyle(color = Color(0xFF6A4CF0), textDecoration = TextDecoration.Underline)) { append(text.substring(h.start, h.end)) }
        at = h.end
    }
    append(text.substring(at)); append("”")
}

/** Three tilted cards shimmering: pictures that AI will make. */
@Composable
private fun MagicFan() {
    val inf = rememberInfiniteTransition(label = "fan")
    val f by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(2200), RepeatMode.Reverse), label = "f")
    Box(Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
        Making(Modifier.offset(x = (-78).dp, y = 14.dp).size(140.dp, 190.dp).rotate(-9f + f * 2f).shadow(16.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)), tone = 1)
        Making(Modifier.offset(x = 78.dp, y = 14.dp).size(140.dp, 190.dp).rotate(9f - f * 2f).shadow(16.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)), tone = 2)
        Making(Modifier.offset(y = (-4 + f * 4).dp).size(156.dp, 214.dp).shadow(22.dp, RoundedCornerShape(24.dp), ambientColor = V.Purple, spotColor = V.Purple)
            .clip(RoundedCornerShape(24.dp)).border(3.dp, Color.White, RoundedCornerShape(24.dp)))
    }
}

/** A picture being made: soft colours with a moving shine and a sparkle. */
@Composable
private fun Making(modifier: Modifier, small: Boolean = false, failed: Boolean = false, tone: Int = 0) {
    val inf = rememberInfiniteTransition(label = "mk")
    val x by inf.animateFloat(-1f, 2f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "x")
    val tw by inf.animateFloat(0.7f, 1.15f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "tw")
    val base = when (tone) { 1 -> listOf(Color(0xFFFFE3EF), Color(0xFFF3E9FF)); 2 -> listOf(Color(0xFFEDE7FF), Color(0xFFFFF0E1)); else -> listOf(Color(0xFFF1EAFF), Color(0xFFFFE6F1)) }
    Box(modifier.background(Brush.linearGradient(base)).drawBehind {
        if (!failed) drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.7f), Color.Transparent),
            start = Offset(x * size.width - 120f, 0f), end = Offset(x * size.width + 120f, size.height)))
    }, contentAlignment = Alignment.Center) {
        if (failed) Icon(Icons.Rounded.Close, null, tint = Color(0xFFBBBBBB), modifier = Modifier.size(if (small) 18.dp else 30.dp))
        else Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple.copy(alpha = 0.8f), modifier = Modifier.size(if (small) 20.dp else 34.dp).graphicsLayer { scaleX = tw; scaleY = tw })
    }
}

/** The chosen picture, big, with glass labels; a rainbow edge while it's being made. */
@Composable
private fun BigPic(p: Pic?, i: Int, total: Int) {
    val inf = rememberInfiniteTransition(label = "big")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "spin")
    val ready = p?.path != null
    val pop = remember(p?.path) { Animatable(if (p?.path != null) 0.94f else 1f) }
    LaunchedEffect(p?.path) { if (p?.path != null) pop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 400f)) }
    Box(Modifier.fillMaxWidth().aspectRatio(0.82f).graphicsLayer { scaleX = pop.value; scaleY = pop.value }
        .then(if (!ready && p?.failed == null) Modifier.clip(RoundedCornerShape(28.dp)).drawBehind {
            rotate(spin) { drawCircle(Brush.sweepGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple, Color(0xFF4FD1FF), V.Pink)), radius = size.maxDimension) }
        }.padding(3.dp) else Modifier)
        .shadow(22.dp, RoundedCornerShape(26.dp)).clip(RoundedCornerShape(26.dp))) {
        if (ready) PhotoBox(p!!.path!!, Modifier.fillMaxSize()) else Making(Modifier.fillMaxSize(), failed = p?.failed != null)
        if (ready) {
            if (i == 0) GlassTag("✦ AI's pick", Modifier.align(Alignment.TopStart).padding(14.dp))
            GlassTag("${i + 1} / $total", Modifier.align(Alignment.TopEnd).padding(14.dp))
            GlassTag(LOOK_WHY[p!!.look] ?: "", Modifier.align(Alignment.BottomStart).padding(14.dp))
        } else if (p?.failed != null) {
            Text(p.failed!!, color = Color(0xFF666677), fontSize = 13.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(18.dp))
        } else {
            Text("Making picture ${i + 1}…", color = V.Purple, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomCenter).padding(18.dp))
        }
    }
}

@Composable
fun GlassTag(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 15.sp,
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.28f)).border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp))
}

@Composable
fun SoftPill(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.height(50.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF6F5F9)).press(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = V.Ink, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
        Text(label, color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------- "Your ad, ready" ----------------

@Composable
fun ReadyScreen(id: String) {
    val ad = Store.ad(id) ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    val designs = remember(ad.id, ad.tpls) { com.vegasatech.ads.render.Designs.order(ad) }
    val shine = remember { Animatable(-0.6f) }
    LaunchedEffect(Unit) { delay(500); shine.animateTo(1.6f, tween(1200)) }
    GlowPage {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White).border(1.dp, V.Border, CircleShape).press { Ui.back() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Close, "Close", tint = V.Ink, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                Text("✓ Saved in My ads", color = Color(0xFF1E9E57), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                Text(buildAnnotatedString { append("Your "); withStyle(SpanStyle(brush = AiBrush)) { append("ad") }; append(", ready") },
                    color = V.Ink, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp)
                Text("AI chose the design. Tap another to try it.", color = Color(0xFF666677), fontSize = 13.5.sp, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(16.dp))
                Box(Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(if (Fmt.of(ad.fmt).h > Fmt.of(ad.fmt).w * 1.4f) 0.62f else 0.8f)
                    .shadow(26.dp, RoundedCornerShape(22.dp), ambientColor = V.Purple, spotColor = V.Purple).clip(RoundedCornerShape(22.dp)).drawWithContentShine(shine.value)
                    .press(scaleTo = 0.98f) { Ui.openEditor(ad) }) {
                    AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.45f, corner = 22.dp, showKind = false)
                }
                Row(Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(13.dp)); Spacer(Modifier.width(6.dp))
                    Text(ad.why.ifBlank { "AI picked this design for your words" }, color = Color(0xFF6B6680), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 2)
                }
                Spacer(Modifier.height(14.dp))
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(designs) { k ->
                    val on = k == ad.tpl
                    Box(Modifier.width(76.dp).then(if (on) Modifier.border(2.5.dp, V.Ink, RoundedCornerShape(14.dp)).padding(4.dp) else Modifier)
                        .clip(RoundedCornerShape(11.dp)).press { if (!on) { Store.keep(ad.copy(tpl = k)); Sfx.pop(1) } }) {
                        AdPreview(ad.copy(tpl = k, fmt = "square"), Modifier.fillMaxWidth(), scale = 0.14f, corner = 10.dp, showKind = false)
                    }
                }
            }
            Row(Modifier.padding(horizontal = 22.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFF6F5F9)).press { Ui.openEditor(ad) },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Edit, null, tint = V.Ink, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(7.dp))
                    Text("Edit", color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                DarkButton("Where to post", Modifier.weight(2f)) { Ui.go(Route.Post(ad.id)) }
            }
        }
    }
}

// ---------------- "Where will you post it?" ----------------

private data class Place(val key: String, val name: String, val size: String, val fmt: (Ad) -> String)

private val PLACES = listOf(
    Place("status", "WhatsApp Status", "Tall, fills the screen") { if (it.fmt == "video") "video" else "story" },
    Place("reel", "Instagram Reel", "Moving video, tall") { "video" },
    Place("igpost", "Instagram Post", "Feed post") { "post" },
    Place("fb", "Facebook", "Feed post") { "post" },
    Place("print", "Print flyer", "Saved to your gallery to print") { "flyer" },
)

@Composable
fun PostScreen(id: String) {
    val ctx = LocalContext.current
    val ad = Store.ad(id) ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    var picked by remember { mutableStateOf(if (ad.fmt == "video") setOf("status", "reel") else setOf("status", "igpost")) }
    var caption by remember { mutableStateOf(ad.caption) }
    val queue = remember { mutableStateListOf<String>() }
    // apps open one after another: the next one when they come back to us
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME && queue.isNotEmpty()) postOne(ctx, Store.ad(id) ?: ad, queue.removeAt(0))
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    GlowPage {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White).border(1.dp, V.Border, CircleShape).press { Ui.back() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink, modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                TwoToneTitle("Where will you", "post it?", 28)
                Text("Pick all that fit. AI makes the right size for each.", color = Color(0xFF666677), fontSize = 13.5.sp, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(16.dp))
                PLACES.forEach { p ->
                    val on = p.key in picked
                    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(18.dp)).background(Color.White)
                        .border(if (on) 2.dp else 1.dp, if (on) V.Ink else Color(0xFFECEAF2), RoundedCornerShape(18.dp))
                        .press(scaleTo = 0.98f) { picked = if (on) picked - p.key else picked + p.key }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        PlaceIcon(p.key)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text(p.size, color = Color(0xFF888899), fontSize = 11.5.sp)
                        }
                        Box(Modifier.size(24.dp).clip(CircleShape).then(if (on) Modifier.background(V.Ink) else Modifier.border(2.dp, Color(0xFFDDD9E8), CircleShape)),
                            contentAlignment = Alignment.Center) { if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Caption", color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Row(Modifier.clip(RoundedCornerShape(10.dp)).press {
                        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("caption", caption))
                        Ui.toast("Caption copied")
                    }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = V.Purple, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
                        Text("Copy", color = V.Purple, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                BasicTextField(caption, { caption = it.take(900) }, textStyle = TextStyle(color = V.Ink, fontSize = 13.5.sp, lineHeight = 19.sp), cursorBrush = SolidColor(V.Purple),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF7F6FA)).padding(14.dp))
                Text("Sent along with your ad. Tap to change it.", color = Color(0xFFAAAAAA), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp, bottom = 10.dp))
            }
            Row(Modifier.padding(horizontal = 22.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFFF6F5F9)).press {
                    if (caption != ad.caption) Store.keep(ad.copy(caption = caption)); Ui.sheet = Sheet.Schedule
                }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Event, null, tint = V.Ink, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text("Later", color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                val n = picked.size
                DarkButton(if (n == 0) "Pick a place" else if (n == 1) "Post now" else "Post to $n places", Modifier.weight(2f)) {
                    if (n == 0) return@DarkButton
                    val a = (Store.ad(id) ?: ad).copy(caption = caption)
                    Store.keep(a)
                    val order = PLACES.map { it.key }.filter { it in picked }
                    queue.clear(); queue.addAll(order.drop(1))
                    postOne(ctx, a, order.first())
                }
            }
        }
    }
}

private fun postOne(ctx: Context, ad: Ad, key: String) {
    val p = PLACES.first { it.key == key }
    val a = ad.copy(fmt = p.fmt(ad))
    when (key) {
        "status" -> Ui.share(ctx, a, whatsApp = true)
        "reel", "igpost" -> Ui.share(ctx, a, whatsApp = false, instagram = true)
        "fb" -> Ui.share(ctx, a, whatsApp = false, facebook = true)
        "print" -> Ui.save(ctx, a)
    }
}

@Composable
private fun PlaceIcon(key: String) {
    val (bg, content) = when (key) {
        "status" -> Brush.linearGradient(listOf(Color(0xFF25D366), Color(0xFF128C4A))) to "W"
        "reel", "igpost" -> Brush.linearGradient(listOf(Color(0xFFFEDA75), Color(0xFFFA7E1E), Color(0xFFD62976), Color(0xFF962FBF))) to if (key == "reel") "▶" else "◻"
        "fb" -> Brush.linearGradient(listOf(Color(0xFF1877F2), Color(0xFF1159C9))) to "f"
        else -> Brush.linearGradient(listOf(Color(0xFF3C3850), Color(0xFF15111F))) to ""
    }
    Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(bg), contentAlignment = Alignment.Center) {
        if (key == "print") Icon(Icons.Rounded.Print, null, tint = Color.White, modifier = Modifier.size(21.dp))
        else Text(content, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
}
