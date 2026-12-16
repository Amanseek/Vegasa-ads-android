package com.vegasatech.ads.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
    LaunchedEffect(Unit) {
        Ui.refreshUsage()
        if (s.onboarded && s.aiIdeas.isEmpty() && !Ui.demo) Ui.freshIdeas(ctx)
        Ui.loadSuggestions(ctx)
    }
    var text by remember { mutableStateOf("") }
    val recent = s.ads.sortedByDescending { it.created }.take(10)
    DkPage {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 130.dp)) {
            Row(Modifier.statusBarsPadding().padding(start = 20.dp, end = 18.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(greeting(), color = V.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text(s.brand.name.ifBlank { "Vegasa Ads" }, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, letterSpacing = (-0.5).sp)
                }
                Avatar(44) { Ui.go(Route.Business) }
            }
            // The one question
            GlowCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp).fillMaxWidth().enterUp(0)) {
                Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 18.dp)) {
                    Text("What shall we\nmake today?", color = Color.White, fontSize = 29.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1.1).sp)
                    Spacer(Modifier.height(16.dp))
                    Row(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(19.dp)).background(Color(0x8C0A0812))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(19.dp)).padding(start = 16.dp, end = 7.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (text.isEmpty()) Text("Type what you need…", color = Color.White.copy(alpha = 0.4f), fontSize = 14.5.sp)
                            BasicTextField(text, { text = it.take(300) }, singleLine = true, cursorBrush = SolidColor(V.Pink),
                                textStyle = TextStyle(color = Color.White, fontSize = 14.5.sp, fontFamily = Jakarta),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go), keyboardActions = KeyboardActions(onGo = { if (text.isNotBlank()) Flow.start(text) }),
                                modifier = Modifier.fillMaxWidth())
                        }
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(AiBrush).press(scaleTo = 0.88f) {
                            if (text.isNotBlank()) Flow.start(text) else Ui.listen { heard -> Flow.start(heard) }
                        }, contentAlignment = Alignment.Center) {
                            Icon(if (text.isNotBlank()) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Mic, if (text.isNotBlank()) "Go" else "Speak", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        homeIdeas().forEach { idea ->
                            Text(idea, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f)).press(scaleTo = 0.94f) { Flow.start(idea) }.padding(horizontal = 11.dp, vertical = 8.dp))
                        }
                    }
                    val u = Ui.aiLeft
                    if (u != null && s.plan == "free" && u.second < 999) Text("✦ ${(u.second - u.first).coerceAtLeast(0)} of ${u.second} free AI ads left today", color = V.Lilac,
                        fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp).press { Ui.go(Route.Plans) })
                }
            }
            // Two quick starts
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).enterUp(1), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile("video", "Video ad", "Moves, with music", Color(0x38FFB547), Modifier.weight(1f)) { Flow.start("", "video") }
                QuickTile("post", "Photo post", "For Instagram", Color(0x384F8CFF), Modifier.weight(1f)) { Flow.start("", "post") }
            }
            // Until the AI knows the business well: a gentle nudge to answer a few questions
            if (s.brand.factList.size < 4) {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, V.Lilac.copy(alpha = 0.25f), RoundedCornerShape(18.dp)).press(scaleTo = 0.98f) { Ui.go(Route.Learn) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(AiBrush), contentAlignment = Alignment.Center) { Text("✦", color = Color.White, fontSize = 16.sp) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Help AI know your business", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text("A few quick questions for much better ads", color = V.Muted, fontSize = 12.sp)
                    }
                    Text("›", color = V.Lilac, fontSize = 22.sp)
                }
            }
            // Their ads (or the AI's ideas until they make one)
            val ideas = recent.isEmpty()
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (ideas) "Ideas for you" else "Your recent ads", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                if (!ideas) Text("See all", color = V.Lilac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.press { Ui.tab = 1 }.padding(4.dp))
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                items(if (ideas) todaysAds().take(6) else recent) { ad ->
                    Box(Modifier.width(92.dp).clip(RoundedCornerShape(16.dp)).press(scaleTo = 0.95f) { Ui.openEditor(if (ideas) ad.copy(id = Ad().id) else ad) }) {
                        AdPreview(ad.copy(fmt = if (ad.fmt == "carousel" || ad.fmt == "post" || ad.fmt == "square") ad.fmt else "story").let { if (it.isCarousel) it.slide(0) else it },
                            Modifier.fillMaxWidth(), scale = 0.12f, corner = 16.dp, showKind = ad.isVideo)
                    }
                }
            }
        }
    }
}

/** Ideas to tap on Home, without spending AI: the next festival, what they sell, a sale. */
private fun homeIdeas(): List<String> {
    if (Ui.suggestions.isNotEmpty()) return Ui.suggestions.take(4)
    val s = Store.state
    val (f, d) = Catalog.festsSorted().first()
    return (listOf(if (d <= 40) "${f.name} offer" else "Weekend offer") + s.brand.sellList.take(1).map { "New ${it.lowercase()}" } + listOf("Sale", "Shop opening"))
        .distinctBy { it.lowercase() }.take(4)
}

@Composable
private fun QuickTile(icon: String, title: String, sub: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.height(118.dp).clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(tint, Color.White.copy(alpha = 0.03f))))
        .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(22.dp)).press(scaleTo = 0.96f, onClick = onClick).padding(14.dp)) {
        Icon3D(icon, 46.dp)
        Spacer(Modifier.weight(1f))
        Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
        Text(sub, color = V.Muted, fontSize = 11.sp)
    }
}

private fun greeting(): String = when (LocalTime.now().hour) { in 4..11 -> "Good morning"; in 12..16 -> "Good afternoon"; else -> "Good evening" }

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
                        Box(Modifier.fillMaxWidth(if (k < i) 1f else if (k == i) p.value else 0f).height(3.dp).background(V.Card))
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
        Icon(icon, null, tint = if (dark) V.OnBtn else Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(7.dp))
        Text(label, color = if (dark) V.OnBtn else Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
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
