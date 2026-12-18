package com.vegasatech.ads.ui

import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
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
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Event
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
import androidx.compose.runtime.key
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun HomeScreen() {
    // Dec 2026 Home: calm and premium. Only the question and one big box; the choice of what to make and the
    // Make button appear once there is something to make. Pressing Make goes straight to the AI (one quick
    // question if something important is missing), never to another page that asks again.
    val s = Store.state
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Ui.refreshUsage() }
    var text by Flow::homeText   // kept in Flow, so it survives moving around and is cleared once the ad is made
    var focused by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val ready = text.isNotBlank() || Flow.mine.isNotEmpty()
    // Once they've typed and the keyboard is down, their words shrink to one line so the choices get the room
    // The keyboard going down (Back or Done) is what "finished typing" looks like
    val ime = WindowInsets.isImeVisible
    var wasIme by remember { mutableStateOf(false) }
    var typedDone by remember { mutableStateOf(text.isNotBlank()) }
    LaunchedEffect(ime) { if (wasIme && !ime) { typedDone = true; editing = false }; if (ime) typedDone = false; wasIme = ime }
    val compact = text.isNotBlank() && Flow.mine.isEmpty() && typedDone && !editing
    LaunchedEffect(text, Flow.mine.size) {
        if (!Flow.fmtPicked) Flow.fmt = if (Flow.mine.any { it.video }) "video" else Flow.suggest(text)
    }
    LaunchedEffect(editing) { if (editing) { kotlinx.coroutines.delay(120); runCatching { focus.requestFocus() } } }
    val fly = rememberWordFly(text)
    DkPage {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().imePadding().padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 130.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s.brand.name.ifBlank { "Jingle" }.uppercase(), color = Color(0xFFB9B3CC), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                // the language for their ads, one tap away
                Text((com.vegasatech.ads.data.LANG_NAMES[s.lang] ?: "English") + "  ▾", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.padding(end = 10.dp).clip(RoundedCornerShape(99.dp)).border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(99.dp))
                        .testTag("home-lang").press { Ui.sheet = Sheet.Lang }.padding(horizontal = 11.dp, vertical = 6.dp))
                RingAvatar(42) { Ui.tab = 3 }
            }
            MakingStrip(Modifier.padding(top = 16.dp))
            if (!compact) {
                Spacer(Modifier.height(if (Flow.mine.isEmpty() && !ready) 64.dp else 30.dp))
                GlowTitle("What shall we\n", "make", " today?", androidx.compose.ui.text.TextStyle(fontFamily = Jakarta, fontSize = if (ready) 32.sp else 40.sp,
                    lineHeight = if (ready) 36.sp else 44.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp))
                Spacer(Modifier.height(20.dp))
                // The glowing idea card: a slowly turning colour edge, example ideas that type themselves, photo and video chips, and the mic
                val calm = LocalMotion.current.calm
                val spin = fxClock(4000)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).drawBehind {
                    val c = listOf(Color(0xFF7B2FF7), Color(0xFFE0308F), Color(0xFFFFB547), Color(0xFF4FD1FF), Color(0xFF7B2FF7))
                    rotate(if (calm) 0f else spin() * 360f) { drawCircle(Brush.sweepGradient(c, center), size.maxDimension, center, alpha = if (focused) 1f else 0.75f) }
                }.padding(2.dp)) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color(0xFF14101F))
                    .padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 12.dp)) {
                    Box(Modifier.fillMaxWidth().heightIn(min = if (Flow.mine.isEmpty()) 84.dp else 30.dp)) {
                        if (text.isEmpty()) TypingHint(calm)
                        androidx.compose.runtime.DisposableEffect(Unit) { fly.fieldOn = true; onDispose { fly.fieldOn = false } }
                        BasicTextField(text, { text = it.take(400) }, textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 17.sp, lineHeight = 25.sp, fontFamily = Jakarta),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(V.Pink),
                            visualTransformation = WordGlow(fly.lit), onTextLayout = { fly.layout = it },
                            modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }.testTag("ask")
                                .onGloballyPositioned { fly.fieldPos = it.positionInRoot() })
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
                    Row(verticalAlignment = Alignment.Bottom) {
                        if (Flow.mine.isEmpty()) {
                            ToolChip(Icons.Rounded.AddPhotoAlternate, "Photo", "Add photos") { addMine() }
                            Spacer(Modifier.width(8.dp))
                            ToolChip(Icons.Rounded.VideoCall, "Video", "Add videos") { addMine() }
                        } else {
                            val n = Flow.mine.size
                            val left = (Flow.scenesN - n).coerceAtLeast(0)
                            Text(if (Flow.fmt == "video" || Flow.fmt == "reel") "$n of yours" + (if (left > 0) " · AI adds $left more scenes" else "") else "$n of yours",
                                color = Fx.Lilac, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 14.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(52.dp).pulseRings().clip(RoundedCornerShape(18.dp)).background(AiBrush).press(scaleTo = 0.88f) {
                                Ui.listen { heard -> text = (text.trim() + " " + heard).trim() }
                            }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(24.dp)) }
                            Text("Tap and speak", color = Color(0xFFB9B3CC), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                }
                }
                // What AI picked up from their words, popping in as they type
                if (text.isNotBlank()) WordFlyRow(fly, Modifier.padding(top = 14.dp))
                // Idea chips: a starting line in the box, then they finish it in their own words. Nothing is made until they tap Make.
                if (text.isBlank() && Flow.mine.isEmpty()) FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(Icons.Rounded.AutoAwesome to ("New item" to "New item: "), Icons.Rounded.LocalOffer to ("Offer or sale" to "Offer: "),
                        Icons.Rounded.Celebration to ("Festival wish" to "Festival wish for my customers: "), Icons.Rounded.Event to ("Event or opening" to "Event: ")).forEach { (ic, pair) ->
                        val (label, start) = pair
                        Row(Modifier.clip(RoundedCornerShape(99.dp)).border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(99.dp)).testTag("idea-$label")
                            .press { text = start; editing = true; runCatching { focus.requestFocus() } }.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(ic, null, tint = Color(0xFFFFB547), modifier = Modifier.size(15.dp)); Spacer(Modifier.width(6.dp))
                            Text(label, color = Color(0xFFE6E0F2), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                // Their words in one small line; the pencil opens the box again
                Row(Modifier.padding(top = 22.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp)).press { editing = true }.testTag("Your words")
                    .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(text.trim(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(10.dp))
                    Icon(Icons.Rounded.Edit, "Change words", tint = Color(0xFFB9B3CC), modifier = Modifier.size(18.dp))
                }
                WordFlyRow(fly, Modifier.padding(top = 14.dp))
            }
            if (!ready) {
                // A happy customer's words → an ad
                Row(Modifier.padding(top = 26.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Brush.linearGradient(listOf(Color(0x1FFFD27A), Color(0x14FF7AB6)))).border(1.dp, Color(0x40FFD27A), RoundedCornerShape(18.dp))
                    .press { Ui.go(Route.Reviews) }.testTag("Turn a review into an ad").padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x2EFFD27A)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Star, null, tint = Color(0xFFFFD27A), modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Got a happy customer?", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text("Turn their review into an ad", color = Color(0xFFCBBFA0), fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                }
            } else {
                Spacer(Modifier.height(22.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFF4D8D), Color(0xFF8B5CF6))))
                    .testTag("home-next").press { Ui.go(Route.Choose) }.padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text("Next: choose what to make", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                if (Flow.mine.isNotEmpty()) Text("Your photos and videos go in first. AI never changes them.", color = Color(0xFF8C86A0), fontSize = 12.5.sp,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        WordFlyOverlay(fly)
    }
}

/** One plain line about each kind, shown under the tiles. */
private val KIND_WORDS = mapOf(
    "video" to "A moving video with music and a voice. Best for WhatsApp Status.",
    "reel" to "A 15-second video for Instagram Reels, with music.",
    "carousel" to "3 to 5 pictures people swipe through, one idea on each.",
    "post" to "One picture for Instagram and Facebook.",
    "story" to "A tall picture for WhatsApp Status and Instagram Story.",
    "flyer" to "A poster you can print and put up in your shop.",
)

private data class KindTile(val key: String, val name: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val a: Color, val b: Color)
private val KINDS = listOf(
    KindTile("video", "Video", Icons.Rounded.PlayArrow, Color(0xFFFF9A5A), Color(0xFFD6457A)),
    KindTile("reel", "Reel", Icons.Rounded.Movie, Color(0xFF8B5CF6), Color(0xFF4FD1FF)),
    KindTile("carousel", "Slides", Icons.Rounded.ViewCarousel, Color(0xFFFFD27A), Color(0xFFFF7AB6)),
    KindTile("post", "Post", Icons.Rounded.Image, Color(0xFF3FBF55), Color(0xFF2BB8FF)),
    KindTile("story", "Status", Icons.Rounded.DonutLarge, Color(0xFFC084FC), Color(0xFFFF5F9E)),
    KindTile("flyer", "Poster", Icons.Rounded.Print, Color(0xFFFFB35A), Color(0xFF8B5CF6)),
)

/** The 6 kinds as drawn icons only (no boxes). The picked one is bright with a soft glow, its name in white and a pink dot. */
@Composable
private fun KindTiles() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        KINDS.chunked(3).forEach { row ->
            Row {
                row.forEach { k ->
                    val on = Flow.fmt == k.key
                    val sc by androidx.compose.animation.core.animateFloatAsState(if (on) 1.12f else 1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = 500f), label = "kind")
                    Column(Modifier.weight(1f).testTag("kind-" + k.key).press(scaleTo = 0.9f) { Flow.fmt = k.key; Flow.fmtPicked = true },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        KindIcon(k.key, Modifier.size(50.dp).graphicsLayer { scaleX = sc; scaleY = sc; alpha = if (on) 1f else 0.5f }
                            .then(if (on) Modifier.shadow(16.dp, CircleShape, ambientColor = V.Pink, spotColor = V.Pink) else Modifier))
                        Text(k.name, color = if (on) Color.White else Color(0xFFA9A0C4), fontSize = 12.5.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 6.dp))
                        Box(Modifier.padding(top = 4.dp).size(5.dp).clip(CircleShape).background(if (on) V.Pink else Color.Transparent))
                    }
                }
            }
        }
    }
}

/** The little drawings: a phone playing, a reel with film holes, stacked slides, a photo, the Status ring, a pinned poster. */
@Composable
private fun KindIcon(key: String, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val u = size.minDimension / 48f
        fun r(x: Float, y: Float, w: Float, h: Float, rad: Float, c: Color, a: Float = 1f) =
            drawRoundRect(c.copy(alpha = a), androidx.compose.ui.geometry.Offset(x * u, y * u), androidx.compose.ui.geometry.Size(w * u, h * u), androidx.compose.ui.geometry.CornerRadius(rad * u))
        fun tri(x: Float, y: Float, s: Float) = drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(x * u, y * u); lineTo((x + s) * u, (y + s * 0.67f) * u); lineTo(x * u, (y + s * 1.33f) * u); close() }, Color.White)
        when (key) {
            "video" -> { r(12f, 2f, 24f, 44f, 5f, Color(0xFFFF7AB6)); tri(21f, 18f, 9f); r(15f, 38f, 18f, 2f, 1f, Color.White, 0.6f); r(15f, 38f, 9f, 2f, 1f, Color.White) }
            "reel" -> { r(12f, 2f, 24f, 44f, 5f, Color(0xFFA855F7)); listOf(6f, 12f, 33f, 39f).forEach { y -> r(14f, y, 3f, 3f, 1f, Color.White) }; tri(22f, 19f, 9f) }
            "carousel" -> { r(18f, 4f, 26f, 34f, 4f, Color(0xFFFFD27A), 0.45f); r(14f, 7f, 26f, 34f, 4f, Color(0xFFFFD27A), 0.7f); r(10f, 10f, 26f, 32f, 4f, Color(0xFFFFD27A))
                listOf(20f to 1f, 24f to 0.4f, 28f to 0.4f).forEach { (x, a) -> drawCircle(Color(0xFF3A2205).copy(alpha = a), 1.6f * u, androidx.compose.ui.geometry.Offset(x * u, 38f * u)) } }
            "post" -> { r(7f, 7f, 34f, 34f, 6f, Color(0xFF4FD1A5)); drawCircle(Color.White, 4f * u, androidx.compose.ui.geometry.Offset(17f * u, 17f * u))
                drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(10f * u, 36f * u); lineTo(20f * u, 24f * u); lineTo(27f * u, 31f * u); lineTo(32f * u, 26f * u); lineTo(39f * u, 36f * u); close() }, Color.White.copy(alpha = 0.9f)) }
            "story" -> { drawCircle(Color(0xFF4FD1FF), 19f * u, center, style = androidx.compose.ui.graphics.drawscope.Stroke(3f * u, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(26f * u, 4f * u))))
                drawCircle(Color(0xFF25D366), 12f * u, center)
                drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(18f * u, 24f * u); lineTo(22f * u, 28f * u); lineTo(30f * u, 20f * u) }, Color.White,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(3f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)) }
            else -> { r(10f, 6f, 28f, 38f, 3f, Color(0xFFFF9A5A)); drawCircle(Color(0xFFFF5F9E), 4f * u, androidx.compose.ui.geometry.Offset(24f * u, 6f * u))
                r(15f, 14f, 18f, 4f, 2f, Color.White); r(15f, 22f, 12f, 3f, 1.5f, Color.White, 0.8f); r(15f, 33f, 18f, 6f, 3f, Color.White) }
        }
    }
}

/** A small square tool button inside the box (photo, video). */
/** What AI picked up from their words: the product, price, offer, day, time and festival, each in its own colour.
 *  Read on the phone (no AI, no cost) for English, Hindi and Hinglish words. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun WordChips(text: String, modifier: Modifier = Modifier) {
    val found = remember(text) { pickWords(text) }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        found.forEach { (kind, word) ->
            key(kind + word) {
                val pop = remember { androidx.compose.animation.core.Animatable(0.4f) }
                LaunchedEffect(Unit) { pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f, stiffness = 500f)) }
                val (bg, fg) = when (kind) {
                    "price" -> Color(0xFF3A2A10) to Color(0xFFFFD27A); "offer" -> Color(0xFF3A1028) to Color(0xFFFF9CC2); "day" -> Color(0xFF10302A) to Color(0xFF7CF5B0)
                    "time" -> Color(0xFF102A3A) to Color(0xFF8FD3FF); "fest" -> Color(0xFF3A2010) to Color(0xFFFFB547); else -> Color(0xFF2A1F45) to Color(0xFFC9B8FF)
                }
                Text(word, color = fg, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                    modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = ((pop.value - 0.4f) / 0.6f).coerceIn(0f, 1f) }
                        .clip(RoundedCornerShape(99.dp)).background(bg).padding(horizontal = 11.dp, vertical = 6.dp))
            }
        }
    }
}

private val FILLER = setOf("naya", "nayi", "naye", "new", "mera", "meri", "mere", "hamara", "hamari", "ka", "ki", "ke", "ko", "my", "our", "the", "a", "an", "for", "on", "par", "pe",
    "sale", "offer", "aaj", "se", "today", "from", "shop", "dukaan", "wala", "wali", "banao", "bana", "do", "reel", "video", "post", "poster", "status", "ad", "ads", "chahiye", "hai", "mein", "in", "at")

/** The bits of an idea worth showing back: (kind, words). */
fun pickWords(text: String): List<Pair<String, String>> {
    val t = text.trim(); val l = t.lowercase(); val out = mutableListOf<Pair<String, String>>()
    // the thing: the first part before a comma or price, without little words
    val first = t.split(',', '.', '₹').firstOrNull().orEmpty().split(Regex("\\s+")).filter { it.isNotBlank() && it.lowercase() !in FILLER && !it.any(Char::isDigit) && !it.endsWith("%") }
    val festivals = listOf("diwali", "holi", "eid", "christmas", "lohri", "navratri", "new year", "rakhi", "dussehra", "baisakhi", "valentine")
    val thing = first.filter { w -> festivals.none { w.lowercase().startsWith(it.split(' ')[0]) } }.take(3).joinToString(" ")
    if (thing.length >= 3) out += "thing" to thing.replaceFirstChar { it.uppercase() }
    Regex("₹\\s?\\d[\\d,]*|\\d[\\d,]*\\s?(rs|rupees|rupaye)\\b", RegexOption.IGNORE_CASE).find(t)?.let { out += "price" to "₹" + it.value.filter(Char::isDigit) }
    Regex("\\d+\\s?%\\s?(off)?|\\bfree\\b|\\bsale\\b|\\bdiscount\\b|\\boffer\\b", RegexOption.IGNORE_CASE).find(t)?.let { out += "offer" to it.value.trim().replaceFirstChar { c -> c.uppercase() } }
    Regex("aaj se|from today|\\btoday\\b|\\baaj\\b|\\bkal\\b|tomorrow|sunday|monday|tuesday|wednesday|thursday|friday|saturday|weekend").find(l)?.let {
        out += "day" to when (it.value) { "aaj se", "from today" -> "From today"; "aaj" -> "Today"; "kal" -> "Tomorrow"; else -> it.value.replaceFirstChar { c -> c.uppercase() } } }
    Regex("\\d{1,2}\\s?se\\s?\\d{1,2}|\\d{1,2}\\s?(am|pm|baje)").find(l)?.let { out += "time" to it.value.replace(" se ", " to ").replace("se", " to ") }
    festivals.firstOrNull { l.contains(it) }?.let { out += "fest" to it.split(' ').joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercase() } } }
    return out
}

/** Example ideas typing themselves in the empty box, so people see what to write. */
@Composable
private fun TypingHint(calm: Boolean) {
    val ideas = listOf("naya mango shake, ₹60, aaj se", "Diwali sale, sarees par 20% off", "yoga class 6 baje, pehla din free", "new gym open in our town")
    var shown by remember { mutableStateOf(if (calm) ideas[0] else "") }
    LaunchedEffect(calm) {
        if (calm) return@LaunchedEffect
        var i = 0
        while (true) {
            val s = ideas[i % ideas.size]
            for (k in 1..s.length) { shown = s.take(k); kotlinx.coroutines.delay(65) }
            kotlinx.coroutines.delay(1500)
            for (k in s.length downTo 0) { shown = s.take(k); kotlinx.coroutines.delay(22) }
            kotlinx.coroutines.delay(300); i++
        }
    }
    val blink = fxClock(1000)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (shown.isEmpty()) "Tell AI in your own words" else shown, color = Color.White.copy(alpha = 0.42f), fontSize = 17.sp, lineHeight = 25.sp)
        Box(Modifier.padding(start = 2.dp).size(2.dp, 20.dp).graphicsLayer { alpha = if (blink() < 0.5f) 1f else 0f }.background(V.Pink))
    }
}

@Composable
private fun ToolChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tag: String, onClick: () -> Unit) {
    Row(Modifier.testTag(tag).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f))
        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp)).press(scaleTo = 0.92f, onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Color(0xFFE6DEF7), modifier = Modifier.size(17.dp)); Spacer(Modifier.width(6.dp))
        Text(label, color = Color(0xFFE6DEF7), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ToolSquare(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.testTag(label).size(40.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = 0.08f))
        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(13.dp)).press(scaleTo = 0.9f, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = Color(0xFFE6DEF7), modifier = Modifier.size(20.dp))
    }
}

/** The shop's logo (or a shop icon) in a slowly turning colour ring. Opens Business. */
@Composable
fun RingAvatar(sizeDp: Int, onClick: () -> Unit) {
    val s = Store.state
    val logo = remember(s.brand.logo) { AdRenderer.photo(s.brand.logo, 200) }
    val spin = fxClock(9000)
    Box(Modifier.testTag("Your business").size(sizeDp.dp).press(scaleTo = 0.9f, onClick = onClick)
        .drawBehind {
            rotate(spin() * 360f) { drawCircle(Brush.sweepGradient(listOf(Color(0xFFFF5FA2), Color(0xFFFFB35A), Color(0xFFA855F7), Color(0xFFFF5FA2)))) }
        }.padding(2.5.dp).clip(CircleShape).background(Color(0xFF120C1F)).padding(2.dp).clip(CircleShape).background(Color(0xFF1D1430)),
        contentAlignment = Alignment.Center) {
        if (logo != null) Image(logo.asImageBitmap(), "Your business", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Icon(Icons.Rounded.Storefront, "Your business", tint = Color(0xFFFFD27A), modifier = Modifier.size((sizeDp * 0.45f).dp))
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
