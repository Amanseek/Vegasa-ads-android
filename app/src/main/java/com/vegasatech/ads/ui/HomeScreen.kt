package com.vegasatech.ads.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.AdRenderer
import com.vegasatech.ads.render.Photos
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.Instant

private val IG = Brush.linearGradient(listOf(Color(0xFFFEDA75), Color(0xFFFA7E1E), Color(0xFFD62976), Color(0xFF962FBF), Color(0xFF4F5BD5)))
private val WA = Color(0xFF1FAF54)

/** The day's ads: what the AI wrote for this business, or ready ideas until it has. */
fun todaysAds(): List<Ad> {
    val s = Store.state
    return s.aiIdeas.ifEmpty {
        Catalog.ideasFor(s.brand.cat, s.ideaShift).mapIndexed { i, it -> Catalog.adFrom(it, "post").copy(bg = Photos.builtInIfFits(s.brand.cat, i)) }
    }
}

@Composable
fun HomeScreen() {
    val s = Store.state
    val ctx = LocalContext.current
    LightStatusBar()
    LaunchedEffect(Unit) {
        Ui.refreshUsage()
        if (s.onboarded && s.aiIdeas.isEmpty() && !Ui.demo) Ui.freshIdeas(ctx)
    }
    val ads = todaysAds()
    LazyColumn(Modifier.fillMaxSize().background(Color.White), contentPadding = PaddingValues(bottom = 130.dp)) {
        item { HomeTop() }
        item { Spacer(Modifier.height(14.dp)); Stories(ads) }
        item { Spacer(Modifier.height(16.dp)); AskBar() }
        item { Spacer(Modifier.height(22.dp)); BestAd(ads.first()) }
        item { Spacer(Modifier.height(18.dp)); Streak() }
        item { Spacer(Modifier.height(24.dp)); Title("Coming up", "See all") { Ui.go(Route.Festivals) }; Spacer(Modifier.height(10.dp)); Festivals() }
        item {
            Spacer(Modifier.height(24.dp))
            Title(if (s.brand.rating.isNotBlank()) "Ideas from your Google reviews" else "More ideas for you", if (Ui.ideasBusy) null else "New ideas") { Ui.freshIdeas(ctx, more = true) }
            Spacer(Modifier.height(10.dp))
        }
        val rest = ads.drop(1).chunked(2)
        items(rest.size) { r ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rest[r].forEach { ad -> IdeaCard(ad, Modifier.weight(1f)) }
                if (rest[r].size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private fun greeting(): String = when (LocalTime.now().hour) { in 4..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }

@Composable
private fun HomeTop() {
    val s = Store.state
    Row(Modifier.statusBarsPadding().padding(start = 20.dp, end = 18.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(greeting(), color = V.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(s.brand.name.ifBlank { "Vegasa Ads" }, color = V.Ink, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        AiRing()
        Spacer(Modifier.width(10.dp))
        Avatar(44) { Ui.tab = 3 }
    }
}

/** How many AI ads are left today, as a ring. */
@Composable
private fun AiRing() {
    val u = Ui.aiLeft
    val left = u?.let { (it.second - it.first).coerceAtLeast(0) }
    val frac = u?.let { if (it.second > 0) left!!.toFloat() / it.second else 0f } ?: 1f
    Row(Modifier.clip(RoundedCornerShape(22.dp)).background(Color(0xFFF6F3FF)).press { Ui.go(Route.Plans) }.padding(start = 5.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(32.dp)) {
                val w = 3.5.dp.toPx()
                drawArc(Color(0xFFE6E0FA), 0f, 360f, false, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), style = Stroke(w))
                drawArc(Brush.sweepGradient(listOf(V.Pink, V.Purple, V.Pink)), -90f, 360f * frac, false, topLeft = Offset(w / 2, w / 2),
                    size = Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
            }
            Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(6.dp))
        Column {
            Text(left?.toString() ?: "–", color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 15.sp)
            Text("AI left", color = V.Muted, fontSize = 10.sp, lineHeight = 11.sp)
        }
    }
}

// ---------------- Stories ----------------

private data class StoryItem(val title: String, val photo: Int, val ads: List<Ad>, val ai: Boolean = false)

@Composable
private fun Stories(today: List<Ad>) {
    val s = Store.state
    val list = remember(today, s.brand.name, s.lang) {
        val out = mutableListOf(StoryItem("Today", 0, today.take(4), ai = true))
        Catalog.festsSorted().filter { it.second <= 45 }.take(2).forEach { (f, d) ->
            val ad = Catalog.festAd(f, d)
            val alt = Photos.fest(f.icon, 1)?.let { ad.copy(id = Ad().id, bg = it, tpl = "big") }
            out += StoryItem(f.name, Photos.resIdOf(Photos.fest(f.icon, 0) ?: "") ?: 0, listOfNotNull(ad, alt))
        }
        out += StoryItem("Trending", Photos.resId("any", 0), Catalog.ideasFor("any").mapIndexed { i, x -> Catalog.adFrom(x, "post", cat = "any").copy(bg = Photos.builtIn("any", i)) })
        out += StoryItem("Weddings", Photos.resId("event", 0), Catalog.ideasFor("event").mapIndexed { i, x -> Catalog.adFrom(x, "post", cat = "event").copy(bg = Photos.builtIn("event", i)) })
        out
    }
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(list) { st ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(70.dp).press { Ui.story = st.title to st.ads }) {
                Box(Modifier.size(70.dp).clip(CircleShape).background(if (st.ai) AiBrush else Brush.linearGradient(listOf(Color(0xFFFFB347), V.Pink, V.Purple))).padding(3.dp)
                    .clip(CircleShape).background(Color.White).padding(2.5.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
                    if (st.photo != 0) Image(painterResource(st.photo), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    else {
                        val first = st.ads.firstOrNull()?.bg.orEmpty()
                        val res = Photos.resIdOf(first)
                        val bmp = remember(first) { if (res == null && first.isNotBlank()) AdRenderer.photo(first, 220) else null }
                        when {
                            res != null -> Image(painterResource(res), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            bmp != null -> Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            else -> Box(Modifier.fillMaxSize().background(AiBrush))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(st.title, color = V.Ink, fontSize = 12.sp, fontWeight = if (st.ai) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Full-screen stories: tap right for next, left for back, hold to pause. */
@Composable
fun StoryViewer() {
    val st = Ui.story ?: return
    val ctx = LocalContext.current
    val (title, ads) = st
    var i by remember(st) { mutableIntStateOf(0) }
    val p = remember(st, i) { Animatable(0f) }
    var paused by remember { androidx.compose.runtime.mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    BackHandler { Ui.story = null }
    LaunchedEffect(st, i, paused) {
        if (paused) return@LaunchedEffect
        p.animateTo(1f, tween(((1f - p.value) * 5000).toInt().coerceAtLeast(1), easing = LinearEasing))
        if (i < ads.size - 1) i++ else Ui.story = null
    }
    val ad = ads.getOrNull(i) ?: return
    Box(Modifier.fillMaxSize().background(Color(0xFF0E0B18))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ads.indices.forEach { k ->
                    Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.3f))) {
                        Box(Modifier.fillMaxWidth(if (k < i) 1f else if (k == i) p.value else 0f).height(3.dp).background(Color.White))
                    }
                }
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(AiBrush), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Made by AI for you", color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                }
                Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(28.dp).press { Ui.story = null })
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)
                .pointerInput(st) {
                    detectTapGestures(
                        onPress = { paused = true; tryAwaitRelease(); paused = false },
                        onTap = { o -> scope.launch { if (o.x < size.width / 3) { if (i > 0) i-- else p.snapTo(0f) } else if (i < ads.size - 1) i++ else Ui.story = null } },
                    )
                }, contentAlignment = Alignment.Center) {
                AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.5f, corner = 20.dp, showKind = false)
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Edit", Icons.Rounded.Edit, Color.White.copy(alpha = 0.14f), Modifier.weight(1f)) { Ui.story = null; Ui.openEditor(ad.copy(id = Ad().id)) }
                Row(Modifier.weight(1.3f).height(50.dp).clip(RoundedCornerShape(25.dp)).background(AiBrush).press {
                    Ui.story = null; Ui.makeWithAi(ad.fmt, "A fresh new version of this ad: ${ad.title}. ${ad.sub}")
                }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(7.dp))
                    Text("Remix", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                PillButton("Share", Icons.Rounded.Share, Color.White, Modifier.weight(1f), dark = true) { Ui.share(ctx, ad, whatsApp = false) }
            }
        }
    }
}

@Composable
private fun PillButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color, modifier: Modifier, dark: Boolean = false, onClick: () -> Unit) {
    Row(modifier.height(50.dp).clip(RoundedCornerShape(25.dp)).background(bg).press(onClick = onClick), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (dark) V.Ink else Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(7.dp))
        Text(label, color = if (dark) V.Ink else Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
    }
}

// ---------------- Ask AI, the day's best ad ----------------

@Composable
private fun AskBar() {
    Row(
        Modifier.padding(horizontal = 18.dp).fillMaxWidth().height(58.dp)
            .shadow(14.dp, RoundedCornerShape(29.dp), ambientColor = V.Purple, spotColor = V.Purple)
            .clip(RoundedCornerShape(29.dp)).background(Color.White).border(1.5.dp, AiBrush, RoundedCornerShape(29.dp))
            .press(scaleTo = 0.98f) { Ui.sheet = Sheet.Type }.padding(start = 18.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text("Ask AI to make anything…", color = V.Muted, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Box(Modifier.size(46.dp).clip(CircleShape).background(V.Ink).press { Ui.createListen = true; Ui.createFocus = !Ui.createFocus; Ui.sheet = Sheet.Type }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

private fun postTip(): String = when (LocalTime.now().hour) {
    in 0..10 -> "Good time to post: around 11 am or tonight 7–9 pm, when most people are on their phones."
    in 11..17 -> "Good time to post: tonight 7–9 pm, when most people are on their phones."
    in 18..21 -> "Post it now. Evenings are when most people are on their phones."
    else -> "Good time to post: tomorrow around 11 am."
}

@Composable
private fun BestAd(ad: Ad) {
    val ctx = LocalContext.current
    val s = Store.state
    Column(Modifier.padding(horizontal = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text("TODAY'S BEST AD", color = V.Purple, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        if (Ui.ideasBusy && s.aiIdeas.isEmpty()) {
            MakingCard(s.brand.name)
        } else {
            Box(Modifier.fillMaxWidth().shadow(20.dp, RoundedCornerShape(22.dp), ambientColor = V.Purple, spotColor = V.Purple).clip(RoundedCornerShape(22.dp))
                .press(scaleTo = 0.98f) { Ui.openEditor(ad.copy(id = Ad().id)) }) {
                AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.45f, corner = 22.dp, showKind = false)
                Text(if (Fmt.of(ad.fmt).h > Fmt.of(ad.fmt).w * 1.4f) "Reel · 9:16" else "Post · 4:5", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.45f)).padding(horizontal = 8.dp, vertical = 4.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6F3FF)).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(postTip(), color = Color(0xFF4B36C9), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(0.8f).height(50.dp).clip(RoundedCornerShape(15.dp)).background(V.Ink).press { Ui.openEditor(ad.copy(id = Ad().id)) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Edit, null, tint = Color.White, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(6.dp))
                Text("Edit", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(Modifier.weight(1.1f).height(50.dp).clip(RoundedCornerShape(15.dp)).background(IG).press { Ui.share(ctx, ad, whatsApp = false, instagram = true) }, contentAlignment = Alignment.Center) {
                Text("Instagram", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            Box(Modifier.weight(1.1f).height(50.dp).clip(RoundedCornerShape(15.dp)).background(WA).press { Ui.share(ctx, ad, whatsApp = true) }, contentAlignment = Alignment.Center) {
                Text("WhatsApp", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun MakingCard(name: String) {
    val t = rememberInfiniteTransition(label = "mk")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "x")
    Box(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(22.dp))
        .background(Brush.linearGradient(listOf(Color(0xFFF4F0FF), Color(0xFFEAE2FF), Color(0xFFF4F0FF)), start = Offset(x * 900f, 0f), end = Offset(x * 900f + 600f, 500f)))
        .border(2.dp, AiBrush, RoundedCornerShape(22.dp)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(54.dp).clip(CircleShape).background(AiBrush), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text("AI is making ads for", color = V.Ink2, fontSize = 14.sp)
            Text(name.ifBlank { "you" }, color = V.Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Text("Picking photos that match…", color = V.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

// ---------------- Streak, festivals, more ideas ----------------

/** Days in a row with an ad shared or made (today counts if done). */
private fun streak(ads: List<Ad>): Pair<Int, Boolean> {
    val zone = ZoneId.systemDefault()
    val days = ads.map { Instant.ofEpochMilli(it.created).atZone(zone).toLocalDate() }.toSet()
    val today = LocalDate.now()
    var d = if (today in days) today else today.minusDays(1)
    var n = 0
    while (d in days) { n++; d = d.minusDays(1) }
    return n to (today in days)
}

@Composable
private fun Streak() {
    val (n, doneToday) = streak(Store.state.ads)
    Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
        .background(Brush.horizontalGradient(listOf(Color(0xFFFFF4E8), Color(0xFFFFEDF4)))).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFB347), Color(0xFFFF5E62)))), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (n == 0) "Start a streak" else "$n-day streak", color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(when { n == 0 -> "Make one ad today. Shops that post daily get noticed more."; doneToday -> "Done for today. See you tomorrow!"; else -> "Make one ad today to keep it going." },
                color = V.Ink2, fontSize = 12.5.sp, lineHeight = 17.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(5) { k -> Box(Modifier.size(8.dp).clip(CircleShape).background(if (k < minOf(n, 5)) Color(0xFFFF7A45) else Color(0xFFF2D9CC))) }
        }
    }
}

@Composable
private fun Title(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = V.Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        if (action != null) Text(action, color = V.Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.press(onClick = onAction).padding(6.dp))
    }
}

@Composable
private fun Festivals() {
    val fests = remember { Catalog.festsSorted() }
    val s = Store.state
    LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(fests) { (f, d) ->
            val ad = remember(f, s.brand.name, s.lang) { Catalog.festAd(f, d) }
            Column(Modifier.width(140.dp).press(scaleTo = 0.97f) { Ui.openEditor(ad.copy(id = Ad().id)) }) {
                Box {
                    AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.22f, corner = 16.dp, showKind = false)
                    Row(Modifier.padding(8.dp).clip(RoundedCornerShape(8.dp)).background(Color.White).padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("✓ Ad ready", color = WA, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(f.name, color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (d == 0) "Today" else if (d == 1) "Tomorrow" else "in $d days", color = V.Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun IdeaCard(ad: Ad, modifier: Modifier) {
    Column(modifier) {
        AdPreview(ad, Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(16.dp)).press(scaleTo = 0.97f) { Ui.openEditor(ad.copy(id = Ad().id)) },
            scale = 0.3f, corner = 16.dp, showKind = false)
        Spacer(Modifier.height(7.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(ad.title, color = V.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            Row(Modifier.clip(RoundedCornerShape(12.dp)).background(AiBrush).press { Ui.openEditor(ad.copy(id = Ad().id)) }.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(11.dp)); Spacer(Modifier.width(3.dp))
                Text("Make", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun Avatar(sizeDp: Int, onClick: () -> Unit) {
    val s = Store.state
    val logo = remember(s.brand.logo) { AdRenderer.photo(s.brand.logo, 200) }
    Box(Modifier.size(sizeDp.dp).clip(CircleShape).background(Brush.linearGradient(listOf(V.Ink, Color(0xFF3A2F5C)))).press(onClick = onClick), contentAlignment = Alignment.Center) {
        if (logo != null) Image(logo.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(s.brand.name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "V" },
            color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (sizeDp / 2.8).sp)
    }
}

/** Business types as small round photos (used on the Brand page). */
@Composable
fun CategoryRow(onPick: (String) -> Unit = {}) {
    val s = Store.state
    val st = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyRow(state = st, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(Catalog.CATS) { i, c ->
            val on = s.brand.cat == c.key
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.press {
                Store.brand { it.copy(cat = c.key) }
                onPick(c.key)
                scope.launch { st.animateScrollToItem(maxOf(0, i - 1)) }
            }) {
                Image(painterResource(Photos.resId(c.key, 0)), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(58.dp).clip(CircleShape).border(if (on) 3.dp else 1.dp, if (on) V.Pink else V.Border, CircleShape))
                Spacer(Modifier.height(5.dp))
                Text(c.name, fontSize = 12.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) V.Pink else V.Ink2)
            }
        }
    }
}
