package com.vegasatech.ads.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.mutableStateOf
import com.vegasatech.ads.data.Backend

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
        item { Spacer(Modifier.height(24.dp)); GoalSection() }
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

// ---------------- What do you want to do? ----------------

private data class Goal(val label: String, val icon: String, val sub: () -> String, val say: () -> String)

private val GOALS = listOf(
    Goal("More customers", "megaphone", { "Bring new people in" }) { "I want more customers" },
    Goal("Clear old stock", "money", { "Sell what is left" }) { "I want to clear my old stock" },
    Goal("New arrivals", "gift", { "Show what just came" }) { "I have new stock to show" },
    Goal("Festival offer", "fire", { Catalog.festsSorted().first().let { (f, d) -> if (d == 0) "${f.name} today" else "${f.name} in $d days" } }) { "I want an offer for " + Catalog.festsSorted().first().first.name },
    Goal("Google reviews", "star", { "Get more stars" }) { "I want more Google reviews" },
    Goal("Thank customers", "heart", { "Keep them coming back" }) { "I want to thank my customers" },
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalSection() {
    var text by remember { mutableStateOf("") }
    val plan = Ui.plan
    fun ask(goal: String) { text = ""; Ui.makePlan(goal) }
    fun send() { val t = text.trim(); if (t.isEmpty() || Ui.planBusy) return; text = ""; if (plan != null) Ui.changePlan(t) else Ui.makePlan(t) }
    Column(Modifier.padding(horizontal = 18.dp)) {
        Text("What do you want to do?", color = V.Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
        Text("Tell AI your goal. It plans your posts.", color = Color(0xFF777777), fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp))
        if (plan == null && !Ui.planBusy) { Spacer(Modifier.height(12.dp)); AskBox(text, { text = it }, "“I have 20 old watches to sell”", ::send) }
        Spacer(Modifier.height(12.dp))
        GOALS.chunked(2).forEach { row ->
            Row(Modifier.padding(bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                row.forEach { g ->
                    val on = plan?.goal == g.say() || Ui.planGoal == g.say()
                    Row(Modifier.weight(1f).height(72.dp).shadow(if (on) 0.dp else 4.dp, RoundedCornerShape(20.dp)).clip(RoundedCornerShape(20.dp)).background(Color.White)
                        .border(if (on) 2.dp else 1.dp, if (on) V.Ink else Color(0xFFECEAF2), RoundedCornerShape(20.dp))
                        .press(scaleTo = 0.95f) { if (!Ui.planBusy) ask(g.say()) }.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Icon3D(g.icon, 44.dp); Spacer(Modifier.width(9.dp))
                        Column {
                            Text(g.label, color = V.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 16.sp, maxLines = 2)
                            Text(g.sub(), color = Color(0xFF888888), fontSize = 10.5.sp, lineHeight = 13.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
        when {
            Ui.planBusy -> { Spacer(Modifier.height(14.dp)); PlanThinking(Ui.planGoal) }
            Ui.planError != null -> Text(Ui.planError!!, color = Color(0xFFB3261E), fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
            plan != null -> {
                Spacer(Modifier.height(14.dp))
                PlanCard(plan)
                Spacer(Modifier.height(12.dp))
                AskBox(text, { text = it }, "Change the plan: “I want 50% off”", ::send)
                Text("New goal", color = V.Purple, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 10.dp).clip(RoundedCornerShape(10.dp)).press { Ui.plan = null; Ui.planGoal = "" }.padding(6.dp))
            }
        }
    }
}

@Composable
private fun AskBox(value: String, onChange: (String) -> Unit, hint: String, onSend: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(56.dp).shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = V.Purple, spotColor = V.Purple)
        .clip(RoundedCornerShape(20.dp)).background(Color.White)
        .border(2.dp, Brush.horizontalGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple)), RoundedCornerShape(20.dp)).padding(start = 15.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(9.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) Text(hint, color = V.Muted, fontSize = 14.sp, maxLines = 1)
            BasicTextField(value, { onChange(it.take(300)) }, singleLine = true, textStyle = TextStyle(color = V.Ink, fontSize = 15.sp), cursorBrush = SolidColor(V.Purple),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { onSend() }), modifier = Modifier.fillMaxWidth())
        }
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (value.isBlank()) V.Ink else V.Purple).press(scaleTo = 0.88f) {
            if (value.isBlank()) Ui.listen { heard -> onChange(heard); onSend() } else onSend()
        }, contentAlignment = Alignment.Center) {
            Icon(if (value.isBlank()) Icons.Rounded.Mic else Icons.AutoMirrored.Rounded.Send, if (value.isBlank()) "Speak" else "Send", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PlanThinking(goal: String) {
    val inf = rememberInfiniteTransition(label = "pt")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "spin")
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).drawBehind {
        rotate(spin) { drawCircle(Brush.sweepGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple, Color(0xFF4FD1FF), V.Pink)), radius = size.maxDimension) }
    }.padding(2.dp).clip(RoundedCornerShape(20.dp)).background(Color.White).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(AiBrush), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("AI is planning…", color = V.Ink, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
                Text("“$goal”", color = Color(0xFF888888), fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlanCard(plan: Backend.Plan) {
    Column(Modifier.fillMaxWidth().shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = V.Purple, spotColor = V.Purple)
        .clip(RoundedCornerShape(22.dp)).background(Color.White).border(2.dp, AiBrush, RoundedCornerShape(22.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(AiBrush), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(plan.title.ifBlank { "AI's plan" }, color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                Text("${plan.steps.size} posts this week", color = Color(0xFF888888), fontSize = 11.5.sp)
            }
        }
        if (plan.why.isNotBlank()) Text(plan.why, color = Color(0xFF444444), fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
        plan.steps.forEachIndexed { i, st ->
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(1.dp).background(Color(0xFFF0EDF6)))
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(V.Ink), contentAlignment = Alignment.Center) {
                    Text("${i + 1}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text((if (st.kind == "video") "Video: " else "") + st.title, color = V.Ink, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 17.sp)
                    Text(listOf(st.where, st.whenText).filter { it.isNotBlank() }.joinToString(" · "), color = Color(0xFF888888), fontSize = 11.5.sp, modifier = Modifier.padding(top = 2.dp))
                }
                Spacer(Modifier.width(8.dp))
                Row(Modifier.height(34.dp).clip(RoundedCornerShape(11.dp)).background(AiBrush).press(scaleTo = 0.92f) {
                    Ui.nextFmt = when (st.kind) { "video" -> "video"; "status" -> "story"; else -> "post" }
                    Ui.sizeChosen = true
                    Ui.startMake(st.prompt.ifBlank { st.title })
                }.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(4.dp))
                    Text("Make", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
                }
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
