package com.vegasatech.ads.ui

import androidx.compose.foundation.layout.FlowRow

import androidx.compose.material.icons.rounded.ChevronRight

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.R
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.AdRenderer
import com.vegasatech.ads.render.Photos
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Shown on Create: "AI picks size", or the size they chose. */
fun fmtShort(f: Fmt) = when (f) { Fmt.VIDEO -> "Reel"; Fmt.POST -> "Post"; Fmt.SQUARE -> "Square"; Fmt.STORY -> "Story"; Fmt.FLYER -> "Print" }

/** A photo from any of our sources: "res:..." built-in, a file, or none (soft AI colours). */
@Composable
fun PhotoBox(path: String, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    val res = Photos.resIdOf(path)
    val bmp = remember(path) { if (res == null && path.isNotBlank()) AdRenderer.photo(path, 700) else null }
    Box(modifier) {
        when {
            res != null -> Image(painterResource(res), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            bmp != null -> Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else -> Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF2B1F4A), Color(0xFF6A3FD0), Color(0xFFFF3D8B)))))
        }
        content()
    }
}

/** A soft white shine across the content at position [t] (0..1 crosses it; outside that, nothing). */
fun Modifier.drawWithContentShine(t: Float): Modifier = this.then(
    Modifier.drawWithContent {
        drawContent()
        if (t in 0f..1f) {
            val x = -size.width * 0.4f + t * size.width * 1.8f
            rotate(18f, Offset(x, size.height / 2)) {
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.32f), Color.Transparent), startX = x - 70f, endX = x + 70f),
                    topLeft = Offset(x - 70f, -size.height * 0.4f), size = Size(140f, size.height * 1.8f))
            }
        }
    }
)

/** Cards slide up and settle one after another. */
@Composable
private fun Modifier.enter(i: Int): Modifier {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(60L + i * 70L); a.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 320f)) }
    return this.graphicsLayer { alpha = a.value.coerceIn(0f, 1f); translationY = (1f - a.value) * 60f; val s = 0.94f + 0.06f * a.value; scaleX = s; scaleY = s }
}

// ---------------- The "✦ Create" button in the bottom bar ----------------

@Composable
fun CreatePill() {
    val view = LocalView.current
    val inf = rememberInfiniteTransition(label = "pill")
    val shine by inf.animateFloat(-0.6f, 2.4f, infiniteRepeatable(tween(3800, easing = LinearEasing)), label = "shine")
    val burst = remember { Animatable(1f) }
    var go by remember { mutableStateOf(0) }
    LaunchedEffect(go) { if (go > 0) { burst.snapTo(0f); burst.animateTo(1f, tween(520)) } }
    val colors = listOf(V.Pink, Color(0xFFFFB547), V.Purple, Color(0xFF4FD1FF))
    Box(contentAlignment = Alignment.Center) {
        // sparks when tapped
        Canvas(Modifier.matchParentSize()) {
            val p = burst.value
            if (p < 1f) repeat(12) { i ->
                val a = i / 12f * 2 * PI.toFloat()
                val d = (1 - (1 - p) * (1 - p)) * 70f
                drawCircle(colors[i % 4].copy(alpha = 1f - p), radius = 5f * (1f - p) + 1f, center = Offset(size.width / 2 + cos(a) * d * 1.5f, size.height / 2 + sin(a) * d))
            }
        }
        Row(
            Modifier.height(46.dp)
                .shadow(14.dp, RoundedCornerShape(23.dp), ambientColor = V.Pink, spotColor = V.Pink)
                .clip(RoundedCornerShape(23.dp)).background(AiBrush).drawWithContentShine(shine)
                .press(scaleTo = 0.9f) {
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    go++
                    Ui.sheet = if (Ui.sheet == Sheet.Type) Sheet.None else Sheet.Type
                }
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(7.dp))
            Text("Create", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ---------------- "What shall we make?" ----------------

/** The kinds of thing to make. Tapping one only asks what it's about: nothing is made until "Make". */
private data class MakeKind(val key: String, val name: String, val fmt: String, val ask: String, val make: String)
private val KINDS = listOf(
    MakeKind("video", "Video ad", "video", "What's your video", "Make my video ad"),
    MakeKind("post", "Photo post", "post", "What's your post", "Make my post"),
    MakeKind("status", "Status picture", "story", "What's your Status", "Make my Status picture"),
    MakeKind("invite", "Invite", "post", "What's the", "Make my invite"),
)

/** Ready ideas for this business, without spending AI: the next festival, what they sell, the AI's ideas already made for Home. */
private fun ideasFor(kind: String): List<String> {
    val s = Store.state
    if (kind == "invite") return listOf("Birthday party", "Wedding", "Shop opening", "Puja at home", "Office party", "Kitty party")
    val fest = Catalog.festsSorted().first().first.name
    return (listOf("$fest sale") + s.brand.sellList.take(2).map { "New ${it.lowercase()} arrived" } + s.aiIdeas.map { it.title }.take(2) +
        listOfNotNull(s.brand.rating.takeIf { it.isNotBlank() }?.let { "Rated $it on Google" }) + "Thank you, customers")
        .filter { it.isNotBlank() }.distinctBy { it.lowercase() }.take(6)
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun CreateSheet() {
    val s = Store.state
    var pick by remember { mutableStateOf<String?>(Ui.createPick) }   // null: the list; else a Kind key, "fest" or "photo"
    var text by remember { mutableStateOf(Ui.createText) }
    val focus = remember { FocusRequester() }
    val inf = rememberInfiniteTransition(label = "create")
    val loop by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing)), label = "loop")
    val sweep = remember { Animatable(-0.6f) }
    LaunchedEffect(Unit) { delay(900); sweep.animateTo(1.6f, tween(1100)); Ui.createPick = null; Ui.createText = "" }
    LaunchedEffect(Unit) {
        if (Ui.createListen) { Ui.createListen = false; pick = "video"; Ui.listen { heard -> text = heard } }
    }
    androidx.activity.compose.BackHandler(enabled = pick != null) { pick = null; text = "" }
    val kind = KINDS.firstOrNull { it.key == pick }

    if (kind != null) {
        // ----- "What's your video about?" -----
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF6F5F9)).press { pick = null; text = "" }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Row(Modifier.clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6F5F9)).padding(start = 5.dp, end = 11.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                PhotoBox(kindPhoto(kind.key), Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)))
                Spacer(Modifier.width(8.dp))
                Text(kind.name, color = V.Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                Text("  ·  " + fmtShort(Fmt.of(kind.fmt)), color = Color(0xFF999999), fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(16.dp))
        TwoToneTitle(kind.ask, if (kind.key == "invite") "event?" else "about?", 28)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().height(58.dp).shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = V.Purple, spotColor = V.Purple)
            .clip(RoundedCornerShape(20.dp)).background(Color.White).border(2.dp, Brush.horizontalGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple)), RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(9.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) Text("Type or say it…", color = V.Muted, fontSize = 14.5.sp)
                BasicTextField(text, { text = it.take(200) }, singleLine = true, textStyle = TextStyle(color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    cursorBrush = SolidColor(V.Purple), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), modifier = Modifier.fillMaxWidth().focusRequester(focus))
            }
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(V.Ink).press(scaleTo = 0.88f) { Ui.listen { heard -> text = heard } }, contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
        Row(Modifier.padding(top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(13.dp)); Spacer(Modifier.width(6.dp))
            Text(if (kind.key == "invite") "PICK ONE, OR TYPE YOUR OWN" else "IDEAS FOR " + s.brand.name.uppercase().ifBlank { "YOU" },
                color = Color(0xFF6B6680), fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
        }
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ideasFor(kind.key).forEach { idea ->
                val on = text == idea
                Text(idea, color = V.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White)
                        .border(if (on) 2.dp else 1.dp, if (on) V.Ink else Color(0xFFECEAF2), RoundedCornerShape(14.dp))
                        .press(scaleTo = 0.95f) { text = idea }.padding(horizontal = 13.dp, vertical = 10.dp))
            }
        }
        if (kind.key != "invite") {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF7F4FF)).press {
                Ui.nextFmt = kind.fmt; Ui.sizeChosen = true; Ui.startMake("")
            }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Surprise me", color = V.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                    Text("AI picks the best idea for today", color = Color(0xFF777777), fontSize = 11.sp)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFC4C0D0), modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        AiButton(kind.make, enabled = text.isNotBlank()) {
            Ui.nextFmt = kind.fmt; Ui.sizeChosen = true
            Ui.startMake(if (kind.key == "invite") "Invite for " + text.trim() else text.trim())
        }
        Text("Next: use your photo, or AI makes one", color = Color(0xFFAAAAAA), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 6.dp), textAlign = TextAlign.Center)
        return
    }
    if (pick == "fest") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF6F5F9)).press { pick = null }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            TwoToneTitle("Which", "festival?", 26)
        }
        Text("Each one has an ad ready. Open it to change anything.", color = Color(0xFF777777), fontSize = 12.5.sp, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
        Catalog.festsSorted().take(6).forEach { (f, d) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).press(scaleTo = 0.98f) {
                Ui.sheet = Sheet.None; Ui.openEditor(Catalog.festAd(f, d).copy(id = Ad().id))
            }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                PhotoBox(Photos.fest(f.icon, 0) ?: "", Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.name, color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text(if (d == 0) "Today" else if (d == 1) "Tomorrow" else "in $d days", color = Color(0xFF888888), fontSize = 12.sp)
                }
                Text("Open", color = V.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(11.dp)).background(Color(0xFFF6F5F9)).padding(horizontal = 12.dp, vertical = 7.dp))
            }
        }
        return
    }
    if (pick == "photo") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF6F5F9)).press { pick = null }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            TwoToneTitle("Ad from", "my photo", 26)
        }
        Text("AI looks at your photo and makes the ad.", color = Color(0xFF777777), fontSize = 12.5.sp, modifier = Modifier.padding(top = 8.dp, bottom = 14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f).height(120.dp).clip(RoundedCornerShape(20.dp)).background(V.Ink).press(scaleTo = 0.96f) { Ui.takePhoto { p -> Ui.photoToAd(p) } },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.PhotoCamera, null, tint = Color.White, modifier = Modifier.size(28.dp))
                Text("Take a photo", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
            }
            Column(Modifier.weight(1f).height(120.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFFF6F5F9)).press(scaleTo = 0.96f) { Ui.pickPhoto { p -> Ui.photoToAd(p) } },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.PhotoLibrary, null, tint = V.Ink, modifier = Modifier.size(28.dp))
                Text("From gallery", color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        return
    }

    // ----- The list -----
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            TwoToneTitle("What shall we", "make?", 26)
            Text("Pick one. AI asks what it's about next.", color = Color(0xFF666677), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF6F5F9)).press { Ui.sheet = Sheet.None }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, "Close", tint = V.Ink, modifier = Modifier.size(16.dp))
        }
    }
    Spacer(Modifier.height(14.dp))
    // Video ad: big and moving
    Box(Modifier.enter(0).fillMaxWidth().height(158.dp).clip(RoundedCornerShape(22.dp)).background(Color.Black).drawWithContentShine(sweep.value)
        .press(scaleTo = 0.97f) { pick = "video" }) {
        Image(painterResource(R.drawable.fest_newyear_0), null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { val k = 1.06f + 0.1f * loop; scaleX = k; scaleY = k; translationX = -20f * loop })
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))))
        Glass("▶ 0:08 · music + voice", Modifier.padding(10.dp))
        Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.94f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, tint = V.Ink, modifier = Modifier.size(19.dp))
        }
        CardText("Video ad", "Moving ad for WhatsApp Status and Reels", big = true) {
            Box(Modifier.padding(top = 7.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.3f))) {
                Box(Modifier.fillMaxWidth((loop * 4f) % 1f).height(3.dp).background(Color.White))
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KindCard(1, kindPhoto("post"), "4:5", "Photo post", "Instagram, Facebook", sweep.value - 0.15f, Modifier.weight(1f)) { pick = "post" }
        KindCard(2, kindPhoto("status"), "9:16", "Status picture", "WhatsApp Status, Stories", sweep.value - 0.3f, Modifier.weight(1f)) { pick = "status" }
    }
    Spacer(Modifier.height(10.dp))
    val (f, d) = remember { Catalog.festsSorted().first() }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KindCard(3, "res:stock_event_0", "SAT · 8 PM", "Invite", "Party, wedding, event", sweep.value - 0.45f, Modifier.weight(1f)) { pick = "invite" }
        KindCard(4, Photos.fest(f.icon, 0) ?: "", if (d == 0) "${f.name} today" else "${f.name} in $d days", "Festival wish", "Ready for you", sweep.value - 0.6f, Modifier.weight(1f)) { pick = "fest" }
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.enter(5).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFF6F5F9)).press(scaleTo = 0.98f) { pick = "photo" }.padding(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(V.Ink), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PhotoCamera, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Ad from my photo", color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            Text("Take or pick a photo, AI makes the ad", color = Color(0xFF888888), fontSize = 11.sp)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFC4C0D0), modifier = Modifier.size(18.dp))
    }
    Spacer(Modifier.height(8.dp))
}

/** A real photo for each kind: their own ad photos first, else ones that fit. */
private fun kindPhoto(kind: String): String {
    val pics = todaysAds().map { it.bg }.filter { it.isNotBlank() }
    return when (kind) {
        "video" -> "res:fest_newyear_0"
        "post" -> pics.getOrNull(0) ?: "res:stock_any_0"
        "status" -> pics.getOrNull(1) ?: pics.getOrNull(0) ?: "res:stock_any_1"
        else -> "res:stock_event_0"
    }
}

@Composable
private fun KindCard(i: Int, photo: String, tag: String, title: String, sub: String, shine: Float, modifier: Modifier, onClick: () -> Unit) {
    PhotoBox(photo, modifier.enter(i).height(132.dp).clip(RoundedCornerShape(20.dp)).drawWithContentShine(shine).press(scaleTo = 0.96f, onClick = onClick)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.38f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))))
        Glass(tag, Modifier.padding(9.dp))
        CardText(title, sub)
    }
}

@Composable
private fun Glass(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
        modifier = modifier.clip(RoundedCornerShape(9.dp)).background(Color.White.copy(alpha = 0.22f)).border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp))
}

@Composable
private fun BoxScope.CardText(title: String, sub: String, dark: Boolean = false, big: Boolean = false, extra: @Composable () -> Unit = {}) {
    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp)) {
        Text(title, color = if (dark) V.Ink else Color.White, fontSize = if (big) 19.sp else 15.sp, fontWeight = FontWeight.ExtraBold)
        Text(sub, color = if (dark) Color(0xFF666677) else Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp, maxLines = 1)
        extra()
    }
}

// ---------------- Pick a size ----------------

@Composable
fun SizeSheet() {
    val inf = rememberInfiniteTransition(label = "size")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "spin")
    val float by inf.animateFloat(-1f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "float")
    var pick by remember { mutableStateOf(Fmt.of(Ui.nextFmt)) }
    val sample = todaysAds().first()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF6F5F9)).press { Ui.sheet = Sheet.Type }, contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Text(androidx.compose.ui.text.buildAnnotatedString {
            append("Pick a ")
            withStyle(androidx.compose.ui.text.SpanStyle(brush = AiBrush)) { append("size") }
        }, color = V.Ink, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp)
    }
    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(6.dp))
        Text("AI suggests Reel: moving ads stand out on Status", color = Color(0xFF6B6680), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
    Spacer(Modifier.height(22.dp))
    @Composable
    fun Frame(f: Fmt, w: Dp, i: Int, use: String, mod: Modifier) {
        val on = pick == f
        val pop = remember { Animatable(1f) }
        LaunchedEffect(on) { if (on) { pop.snapTo(0.88f); pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) } }
        Column(mod.enter(i).graphicsLayer { translationY = float * 4f * (if (i % 2 == 0) 1 else -1) }.press(scaleTo = 0.95f) { pick = f },
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(RoundedCornerShape(17.dp))
                .then(if (on) Modifier.drawBehind {
                    rotate(spin) { drawCircle(Brush.sweepGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple, Color(0xFF4FD1FF), V.Pink)), radius = size.maxDimension) }
                } else Modifier).padding(if (on) 3.dp else 0.dp)) {
                AdPreview(sample.copy(fmt = f.key), Modifier.width(w).shadow(8.dp, RoundedCornerShape(14.dp)), scale = 0.22f, corner = 14.dp, showKind = false)
            }
            Text(fmtShort(f), color = V.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
            Text(use, color = Color(0xFF888899), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        }
    }
    // sizes in their real shapes, the same height
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Frame(Fmt.VIDEO, 74.dp, 0, "Status, Reels", Modifier)
        Frame(Fmt.POST, 105.dp, 1, "Instagram feed", Modifier)
        Frame(Fmt.SQUARE, 128.dp, 2, "Any feed", Modifier)
    }
    Spacer(Modifier.height(20.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        Frame(Fmt.STORY, 74.dp, 3, "Status, Stories", Modifier)
        Frame(Fmt.FLYER, 93.dp, 4, "Flyer for your shop", Modifier)
    }
    Spacer(Modifier.height(24.dp))
    DarkButton("Continue with ${fmtShort(pick)}") { Ui.nextFmt = pick.key; Ui.sizeChosen = true; Ui.sheet = Sheet.Type }
}
