package com.vegasatech.ads.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Man
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Woman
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/*
 * "What should we make?": its own page after Home (and after the first-time questions).
 * Each kind is a small moving picture of what they'll get, made from the app's own pictures. AI's pick glows.
 * Under it: how long (videos) and who speaks (videos). The button says exactly what will be made.
 */

/** One kind on the page: its key (Flow.fmt), whether it's Premium, the name, the small line, its pictures and words. */
private data class PageKind(val key: String, val premium: Boolean, val name: String, val sub: String, val pics: List<String>, val words: List<String>)

private val KINDS_PAGE = listOf(
    PageKind("video", false, "Video ad", "With music · 8 seconds", listOf("res:stock_food_2"), listOf("Swaad ka khazana")),
    PageKind("video", true, "Premium video", "Scenes move like a camera", listOf("res:stock_event_0"), listOf("Wedding season")),
    PageKind("reel", false, "Reel", "15 seconds, for Instagram", listOf("res:stock_shop_5", "res:stock_shop_7"), listOf("New collection", "Aaj se store mein")),
    PageKind("carousel", false, "Slides", "3 to 5 to swipe", listOf("res:stock_salon_0", "res:stock_salon_6", "res:stock_salon_2"), listOf("1. New haircut", "2. Hair colour", "3. Facial ₹499")),
    PageKind("post", false, "Photo post", "One picture for the feed", listOf("res:stock_event_1"), listOf("Fresh cakes ₹499")),
    PageKind("story", false, "Status", "WhatsApp and Instagram", listOf("res:fest_newyear_0"), listOf("Happy New Year!")),
    PageKind("flyer", false, "Poster", "To print for your shop", listOf("res:stock_any_0"), listOf("SALE 50% OFF")),
)

/** A short line each voice says when they tap "Hear", in the ad's language (kept on the phone after the first time). */
private val VOICE_SAMPLE = mapOf(
    "en" to "Hello! This is how your ad will sound.", "hing" to "Namaste! Aapka ad aisa sunai dega.", "hi" to "नमस्ते! आपका विज्ञापन ऐसा सुनाई देगा।",
    "pa" to "ਸਤ ਸ੍ਰੀ ਅਕਾਲ! ਤੁਹਾਡਾ ਇਸ਼ਤਿਹਾਰ ਇੰਝ ਸੁਣੇਗਾ।", "mr" to "नमस्कार! तुमची जाहिरात अशी ऐकू येईल.", "gu" to "નમસ્તે! તમારી જાહેરાત આવી સંભળાશે.",
    "bn" to "নমস্কার! আপনার বিজ্ঞাপন এমন শোনাবে।", "ta" to "வணக்கம்! உங்கள் விளம்பரம் இப்படி ஒலிக்கும்.", "te" to "నమస్కారం! మీ ప్రకటన ఇలా వినిపిస్తుంది.",
    "kn" to "ನಮಸ್ಕಾರ! ನಿಮ್ಮ ಜಾಹೀರಾತು ಹೀಗೆ ಕೇಳಿಸುತ್ತದೆ.", "ml" to "നമസ്കാരം! നിങ്ങളുടെ പരസ്യം ഇങ്ങനെ കേൾക്കും.", "or" to "ନମସ୍କାର! ଆପଣଙ୍କ ବିଜ୍ଞାପନ ଏମିତି ଶୁଣାଯିବ।",
)

private val ChPink = Color(0xFFFF4D8D)
private val ChPurple = Color(0xFF8B5CF6)
private val ChGold = Color(0xFFFFD640)

/**
 * The page. [said] is what they asked for (shown small at the top); [onMake] makes the 3 ads.
 * AI's guess comes from their words until they pick a kind themselves.
 */
@Composable
fun ChooseScreen(said: String, onBack: () -> Unit, onMake: () -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        Ui.refreshUsage()
        if (!Flow.fmtPicked) { Flow.fmt = Flow.suggest(said); Flow.premium = false }
    }
    val aiPick = remember(said) { Flow.suggest(said) }
    val left = premiumLeft()
    val video = Flow.fmt == "video" || Flow.fmt == "reel"
    DisposableEffectStopPlayer()
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop(onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 118.dp)) {
                if (said.isNotBlank()) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF1B1824)).padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Text("“", color = Color(0xFFC9B8FF), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(4.dp))
                    Text(said, color = Color.White, fontSize = 13.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text("What should we make?", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta,
                    modifier = Modifier.padding(top = 16.dp))
                Text("AI picked the best one for your idea. Tap to change.", color = Color(0xFF9590A8), fontSize = 12.5.sp, modifier = Modifier.padding(top = 2.dp, bottom = 14.dp))
                ActedCard(said)
                StoryVideoCard(said)
                KINDS_PAGE.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                        row.forEach { k ->
                            val on = Flow.fmt == k.key && Flow.premium == k.premium
                            PageTile(k, on, ai = !Flow.fmtPicked && k.key == aiPick && !k.premium, left = if (k.premium) left else null, modifier = Modifier.weight(1f)) {
                                if (k.premium && left == 0) { Ui.toast("You've used this month's Premium videos."); Ui.go(Route.Plans); return@PageTile }
                                Flow.fmt = k.key; Flow.premium = k.premium; Flow.fmtPicked = true; Sfx.pop(0)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                if (video) {
                    Text("How long?", color = Color(0xFF9590A8), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp, bottom = 6.dp))
                    LengthSwitch()
                    Text("Voice-over", color = Color(0xFF9590A8), fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                    VoiceCards()
                    Text(when (Flow.voice) {
                        "none" -> "Only background music. You pick the song on the next step."
                        "man" -> "A man reads your ad in your language, with music softly behind."
                        else -> "A woman reads your ad in your language, with music softly behind."
                    }, color = Color(0xFF9590A8), fontSize = 11.5.sp, modifier = Modifier.padding(top = 8.dp, start = 2.dp))
                }
            }
        }
        val word = when {
            Flow.fmt == "video" && Flow.premium -> "Premium videos"; Flow.fmt == "video" -> "video ads"; Flow.fmt == "reel" -> "reels"
            Flow.fmt == "carousel" -> "slide sets"; Flow.fmt == "post" -> "posts"; Flow.fmt == "story" -> "statuses"; Flow.fmt == "flyer" -> "posters"; else -> "ads"
        }
        DkFooter {
            val prem = Flow.premium && Flow.fmt == "video"
            // Premium: 3 ideas are made as normal videos, then the one they pick becomes the Premium video (uses 1)
            Text(if (prem) "Make 3 ideas, pick 1 for Premium" else "Make 3 $word", color = if (prem) Color(0xFF3A2A00) else Color.White, fontSize = if (prem) 15.sp else 16.sp, fontWeight = FontWeight.ExtraBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(99.dp))
                    .background(if (Flow.premium && Flow.fmt == "video") Brush.horizontalGradient(listOf(Color(0xFFFFB547), ChGold)) else Brush.horizontalGradient(listOf(ChPink, ChPurple)))
                    .testTag("make-3").press(enabled = !Flow.checking) { Player.stop(); onMake() }.padding(vertical = 16.dp))
        }
    }
}

@Composable
private fun DisposableEffectStopPlayer() {
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { Player.stop() } }
}

/** One kind: a small moving picture of what they'll get, its name and line. */
@Composable
private fun PageTile(k: PageKind, on: Boolean, ai: Boolean, left: Int?, modifier: Modifier, onClick: () -> Unit) {
    val lift by animateFloatAsState(if (on) 1.03f else 1f, tween(250), label = "lift")
    val gold = k.premium
    Column(modifier.graphicsLayer { scaleX = lift; scaleY = lift }.clip(RoundedCornerShape(16.dp)).background(Color(0xFF16121F))
        .border(if (on) 2.dp else 1.dp, if (on) ChPink else if (gold) Color(0xFF6B5420) else Color(0xFF2A2438), RoundedCornerShape(16.dp))
        .testTag("kind-${k.key}${if (k.premium) "-premium" else ""}").press(scaleTo = 0.97f, onClick = onClick).padding(8.dp)) {
        Box(Modifier.fillMaxWidth().height(118.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF222222))) {
            when {
                k.premium -> PremiumPic(k)
                k.key == "reel" -> ReelPic(k)
                k.key == "carousel" -> SlidesPic(k)
                k.key == "post" -> PostPic(k)
                k.key == "story" -> StatusPic(k)
                k.key == "flyer" -> PosterPic(k)
                else -> VideoPic(k)
            }
            if (ai) Text("AI pick", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).clip(RoundedCornerShape(99.dp)).background(ChPink).padding(horizontal = 7.dp, vertical = 2.dp))
        }
        Text(k.name, color = if (gold) ChGold else Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        Text(if (gold && left != null && left < 900) "${k.sub} · $left left" else k.sub, color = Color(0xFF9590A8), fontSize = 11.sp, maxLines = 2)
    }
}

/** The words on a little picture, top left, with a soft shadow so they read on any photo. */
@Composable
private fun BoxScope.TileWords(t: String, color: Color = Color.White) {
    Text(t, color = color, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 13.sp, maxLines = 2,
        style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.8f), blurRadius = 8f)),
        modifier = Modifier.align(Alignment.TopStart).padding(start = 7.dp, top = 8.dp, end = 44.dp))
}

@Composable
private fun VideoPic(k: PageKind) {
    val t = fxClock(8000)
    Box(Modifier.fillMaxSize()) {
        PhotoBox(k.pics[0], Modifier.fillMaxSize().graphicsLayer { val p = sin(t() * PI.toFloat()); val z = 1f + 0.22f * p; scaleX = z; scaleY = z })
        TileWords(k.words[0])
        Box(Modifier.align(Alignment.BottomCenter).padding(6.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxSize().graphicsLayer { scaleX = (t() * 2f) % 1f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }.background(Color.White))
        }
    }
}

@Composable
private fun PremiumPic(k: PageKind) {
    val t = fxClock(6000)
    val sh = fxClock(2400)
    Box(Modifier.fillMaxSize()) {
        PhotoBox(k.pics[0], Modifier.fillMaxSize().graphicsLayer {
            val p = sin(t() * 2f * PI.toFloat()); val z = 1.15f + 0.1f * p; scaleX = z; scaleY = z; translationX = 8f * p; translationY = -6f * p
        })
        Box(Modifier.fillMaxSize().graphicsLayer { translationX = (sh() * 1.6f - 0.4f) * size.width }
            .background(Brush.horizontalGradient(0.30f to Color.Transparent, 0.5f to Color(0x66FFE9A8), 0.70f to Color.Transparent)))
        TileWords(k.words[0], ChGold)
    }
}

@Composable
private fun ReelPic(k: PageKind) {
    val t = fxClock(6000)
    Box(Modifier.fillMaxSize()) {
        // two reels, one flicks up to the next and back, like scrolling Instagram
        val y = { val p = t(); val u = when { p < 0.4f -> 0f; p < 0.5f -> (p - 0.4f) / 0.1f; p < 0.9f -> 1f; else -> 1f - (p - 0.9f) / 0.1f }; u }
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = -y() * size.height }) { PhotoBox(k.pics[0], Modifier.fillMaxSize()); TileWords(k.words[0]) }
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - y()) * size.height }) { PhotoBox(k.pics[1], Modifier.fillMaxSize()); TileWords(k.words[1]) }
    }
}

@Composable
private fun SlidesPic(k: PageKind) {
    val t = fxClock(7500)
    val pos = { val p = t() * 3f; val i = p.toInt().coerceAtMost(2); val f = p - i; i + if (f > 0.85f) (f - 0.85f) / 0.15f else 0f }
    Box(Modifier.fillMaxSize()) {
        k.pics.forEachIndexed { i, pic ->
            Box(Modifier.fillMaxSize().graphicsLayer { translationX = (i - (pos() % 3f)) * size.width }) { PhotoBox(pic, Modifier.fillMaxSize()); TileWords(k.words[i]) }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { i -> Box(Modifier.size(5.dp).graphicsLayer { alpha = if (pos().toInt() % 3 == i) 1f else 0.5f }.clip(CircleShape).background(Color.White)) }
        }
    }
}

@Composable
private fun PostPic(k: PageKind) {
    val t = fxClock(2400)
    Box(Modifier.fillMaxSize()) {
        PhotoBox(k.pics[0], Modifier.fillMaxSize())
        TileWords(k.words[0])
        // a "like" pops in, like on the feed
        Icon(Icons.Rounded.Favorite, null, tint = Color(0xFFFF4D6D), modifier = Modifier.align(Alignment.BottomEnd).padding(7.dp).size(20.dp).graphicsLayer {
            val p = t(); val s = when { p < 0.6f -> 0f; p < 0.7f -> (p - 0.6f) / 0.1f * 1.4f; p < 0.8f -> 1.4f - (p - 0.7f) / 0.1f * 0.4f; else -> 1f }
            scaleX = s; scaleY = s; alpha = if (p < 0.6f) 0f else 1f
        })
    }
}

@Composable
private fun StatusPic(k: PageKind) {
    val t = fxClock(3000)
    Box(Modifier.fillMaxSize()) {
        PhotoBox(k.pics[0], Modifier.fillMaxSize())
        Box(Modifier.padding(start = 7.dp, top = 7.dp).size(22.dp).border(2.dp, Color(0xFF25D366), CircleShape).padding(2.dp).clip(CircleShape)) { PhotoBox(k.pics[0], Modifier.fillMaxSize()) }
        Box(Modifier.padding(start = 36.dp, top = 15.dp, end = 7.dp).fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.35f))) {
            Box(Modifier.fillMaxSize().graphicsLayer { scaleX = t(); transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f) }.background(Color.White))
        }
        Text(k.words[0], color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
            style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.8f), blurRadius = 8f)),
            modifier = Modifier.padding(start = 7.dp, top = 36.dp))
    }
}

@Composable
private fun PosterPic(k: PageKind) {
    val t = fxClock(6000)
    Box(Modifier.fillMaxSize().background(Color(0xFF2A2438)), contentAlignment = Alignment.Center) {
        // a printed paper, gently swaying
        Column(Modifier.padding(vertical = 8.dp, horizontal = 22.dp).fillMaxSize().graphicsLayer { rotationZ = 3f * sin(t() * 2f * PI.toFloat()) }
            .clip(RoundedCornerShape(3.dp)).background(Color(0xFFFFF8EC))) {
            PhotoBox(k.pics[0], Modifier.fillMaxWidth().weight(0.62f))
            Text(k.words[0], color = Color(0xFF7A2D00), fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        }
    }
}

/** Short or Long, as one slim switch; the picked side fills with colour and its little bars light up. */
@Composable
private fun LengthSwitch() {
    val pulse = fxClock(1600)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)).background(Color(0xFF16121F)).border(1.dp, Color(0xFF2A2438), RoundedCornerShape(99.dp)).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf(3 to ("Short" to "8 sec"), 5 to ("Long" to "15 sec")).forEach { (n, l) ->
            val on = Flow.scenesN == n
            Row(Modifier.weight(1f).clip(RoundedCornerShape(99.dp)).background(if (on) Brush.horizontalGradient(listOf(ChPink, ChPurple)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                .testTag("$n scenes").press { Flow.scenesN = n }.padding(vertical = 9.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(n) { i -> Box(Modifier.size(4.dp, 12.dp).graphicsLayer { alpha = if (on) 0.45f + 0.55f * abs(sin((pulse() + i * 0.1f) * PI.toFloat())) else 0.6f }
                        .clip(RoundedCornerShape(2.dp)).background(if (on) Color.White else Color(0xFFB9B3CC))) }
                }
                Spacer(Modifier.width(7.dp))
                Text(l.first, color = if (on) Color.White else Color(0xFFB9B3CC), fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(5.dp))
                Text(l.second, color = if (on) Color(0xFFFDE7FF) else Color(0xFF8C86A0), fontSize = 11.sp)
            }
        }
    }
}

/** Music only, Woman or Man: the picked card lifts with a colour edge and its sound bars dance; Woman and Man can be heard first. */
@Composable
private fun VoiceCards() {
    val ctx = LocalContext.current
    val wave = fxClock(900)
    var loading by remember { mutableStateOf("") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Triple("none", "Music only", "No one speaks"), Triple("woman", "Woman", "Reads your ad"), Triple("man", "Man", "Reads your ad")).forEach { (k, name, sub) ->
            val on = Flow.voice == k
            val lift by animateFloatAsState(if (on) -4f else 0f, tween(200), label = "lift")
            Column(Modifier.weight(1f).offset(y = lift.dp).clip(RoundedCornerShape(14.dp))
                .background(if (on) Color(0xFF211836) else Color(0xFF16121F))
                .border(if (on) 1.5.dp else 1.dp, if (on) Brush.linearGradient(listOf(ChPink, ChPurple, Color(0xFF4FD1FF))) else Brush.linearGradient(listOf(Color(0xFF2A2438), Color(0xFF2A2438))), RoundedCornerShape(14.dp))
                .testTag("voice-$k").press { Flow.voice = k }.padding(vertical = 10.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(38.dp).then(if (on) Modifier.border(2.dp, ChPink, CircleShape).padding(3.dp) else Modifier).clip(CircleShape)
                    .background(when (k) { "woman" -> Color(0xFF3A1028); "man" -> Color(0xFF102A3A); else -> Color(0xFF2A1F45) }), contentAlignment = Alignment.Center) {
                    Icon(when (k) { "woman" -> Icons.Rounded.Woman; "man" -> Icons.Rounded.Man; else -> Icons.Rounded.MusicNote }, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                Text(sub, color = Color(0xFF8C86A0), fontSize = 9.5.sp)
                Row(Modifier.padding(top = 6.dp).height(14.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                    repeat(5) { i -> Box(Modifier.width(3.dp).height(14.dp).graphicsLayer {
                        val h = if (on) 0.2f + 0.8f * abs(sin((wave() + i * 0.21f) * PI.toFloat())) else 0.25f
                        scaleY = h; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    }.clip(RoundedCornerShape(2.dp)).background(if (on) Color(0xFFFF7AC6) else Color(0xFF4A4260))) }
                }
                if (k != "none") {
                    val playing = Player.now == "sample-$k"
                    Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(99.dp)).border(1.dp, Color(0xFF3A3150), RoundedCornerShape(99.dp))
                        .press {
                            if (playing) { Player.stop(); return@press }
                            if (loading.isNotEmpty()) return@press
                            loading = k
                            Ui.scope.launch {
                                val lang = Store.state.lang
                                val f = withContext(Dispatchers.IO) { runCatching { Backend.voice(ctx, VOICE_SAMPLE[lang] ?: VOICE_SAMPLE.getValue("en"), k, lang) }.getOrNull() }
                                loading = ""
                                if (f != null) Player.play(f, "sample-$k") else Ui.toast("Couldn't play the sample. Check your internet.")
                            }
                        }.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (loading == k) androidx.compose.material3.CircularProgressIndicator(Modifier.size(10.dp), color = Color(0xFFC9B8FF), strokeWidth = 1.5.dp)
                        else Icon(if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null, tint = Color(0xFFC9B8FF), modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(if (playing) "Stop" else "Hear", color = Color(0xFFC9B8FF), fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
