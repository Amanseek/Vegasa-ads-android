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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.heightIn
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
    // Dec 2026 Home: calm and premium. Only the question and one big box; the choice of what to make and the
    // Make button appear once there is something to make. Pressing Make goes straight to the AI (one quick
    // question if something important is missing), never to another page that asks again.
    val s = Store.state
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Ui.refreshUsage() }
    var text by Flow::homeText   // kept in Flow, so it survives moving around and is cleared once the ad is made
    var open by remember { mutableStateOf(false) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val ready = text.isNotBlank() || Flow.mine.isNotEmpty()
    LaunchedEffect(text, Flow.mine.size) {
        if (!Flow.fmtPicked) Flow.fmt = if (Flow.mine.any { it.video }) "video" else Flow.suggest(text)
    }
    DkPage {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().imePadding().padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 130.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF7CF5B0)))
                Spacer(Modifier.width(9.dp))
                Text(s.brand.name.ifBlank { "Vegasa Ads" }.uppercase(), color = Color(0xFFB9B3CC), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Avatar(38) { Ui.tab = 3 }
            }
            Spacer(Modifier.height(if (Flow.mine.isEmpty()) 72.dp else 44.dp))
            GlowTitle("What shall we\n", "make", " today?", androidx.compose.ui.text.TextStyle(fontFamily = Jakarta, fontSize = 40.sp, lineHeight = 44.sp,
                fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp))
            Spacer(Modifier.height(22.dp))
            // The box: words, their photos and videos, + and the mic
            Column(Modifier.fillMaxWidth().glowEdge(radius = 26.dp).clip(RoundedCornerShape(26.dp)).background(Color(0xF00E0B16))
                .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 12.dp)) {
                Box(Modifier.fillMaxWidth().heightIn(min = if (Flow.mine.isEmpty()) 104.dp else 30.dp)) {
                    if (text.isEmpty()) Text("Tell AI in your own words…  “naya mango shake, ₹60, aaj se”", color = Color.White.copy(alpha = 0.34f), fontSize = 17.sp, lineHeight = 25.sp)
                    BasicTextField(text, { text = it.take(400) }, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 17.sp, lineHeight = 25.sp, fontFamily = Jakarta),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(V.Pink), modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("ask"))
                }
                if (Flow.mine.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Flow.mine.forEachIndexed { i, m -> MineTile(m) { Flow.mine.removeAt(i) } }
                        if (Flow.mine.size < 5) Box(Modifier.size(width = 56.dp, height = 96.dp).clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp)).press { addMine() }, contentAlignment = Alignment.Center) {
                            Text("+", color = Color(0xFFB9B3CC), fontSize = 22.sp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (Flow.mine.isEmpty()) Box(Modifier.size(40.dp).clip(CircleShape).border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .background(Color.White.copy(alpha = 0.05f)).press(scaleTo = 0.9f) { addMine() }.testTag("Add photos"), contentAlignment = Alignment.Center) {
                        Text("+", color = Color(0xFFD9D3EA), fontSize = 20.sp)
                    } else {
                        val n = Flow.mine.size
                        val left = (Flow.scenesN - n).coerceAtLeast(0)
                        Text(if (Flow.fmt == "video" || Flow.fmt == "reel") "$n of yours" + (if (left > 0) " · AI adds $left more scenes" else "") else "$n of yours",
                            color = Fx.Lilac, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(52.dp).pulseRings().clip(CircleShape).background(AiBrush).press(scaleTo = 0.88f) {
                        Ui.listen { heard -> text = (text.trim() + " " + heard).trim() }
                    }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(22.dp)) }
                }
            }
            if (!ready) {
                Text("Type, or speak in Hindi, Punjabi or English", color = Color(0xFF8C86A0), fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text("★  Or turn a customer's review into an ad", color = Fx.Lilac, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 28.dp).press { Ui.go(Route.Reviews) }.padding(8.dp))
            }
            else {
                // One thin line: what we'll make. Tap Change to pick another kind.
                Row(Modifier.padding(top = 16.dp).fillMaxWidth().riseIn().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp)).press { open = !open }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    val k = SIZES.firstOrNull { it.key == Flow.fmt }
                    Text("▶  " + (k?.name ?: "Video ad") + if (Flow.fmt == "video" || Flow.fmt == "reel") " · ${Flow.scenesN} scenes" else "",
                        color = Color(0xFFEDE8FA), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(if (open) "Done" else "Change", color = Color(0xFFB9B3CC), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                if (open) Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SIZES.forEach { z ->
                        val on = Flow.fmt == z.key
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(if (on) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                            .border(1.dp, if (on) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                            .press { Flow.fmt = z.key; Flow.fmtPicked = true }.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(z.name, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                                Text(z.sub, color = V.Muted, fontSize = 12.sp)
                            }
                            TickCircle(on)
                        }
                    }
                    if (Flow.fmt == "video" || Flow.fmt == "reel") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3 to "3 scenes · quick", 5 to "5 scenes · full story").forEach { (n, t) ->
                            val on = Flow.scenesN == n
                            Box(Modifier.weight(1f).clip(RoundedCornerShape(99.dp)).background(if (on) Color.White else Color.Transparent)
                                .border(1.dp, Color.White.copy(alpha = if (on) 1f else 0.15f), RoundedCornerShape(99.dp)).press { Flow.scenesN = n }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center) { Text(t, color = if (on) V.OnBtn else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                WhiteButton(if (Flow.checking) "Reading what you want…" else "✦  Make 3 ads", Modifier.fillMaxWidth().riseIn(100), enabled = !Flow.checking) {
                    Flow.want = text.trim().ifBlank { "An ad using my own photos and videos" }
                    Flow.begin(ctx)
                }
                if (Flow.mine.isNotEmpty()) Text("Your photos and videos go in first. AI never changes them.", color = Color(0xFF8C86A0), fontSize = 12.5.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}

private fun addMine() = Ui.pickMedia { got -> got.forEach { if (Flow.mine.size < 5) Flow.mine.add(it) } }

/** One of their photos or videos inside the box, with ✕ to take it out. */
@Composable
private fun MineTile(m: Mine, onRemove: () -> Unit) {
    val bmp = remember(m.still) { AdRenderer.photo(m.still, 300) }
    Box(Modifier.size(width = 76.dp, height = 96.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1B1824)).border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))) {
        if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        if (m.video) Text("▶ Video", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(99.dp)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 2.dp))
        Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).press(onClick = onRemove), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, "Remove", tint = Color.White, modifier = Modifier.size(13.dp))
        }
    }
}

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
