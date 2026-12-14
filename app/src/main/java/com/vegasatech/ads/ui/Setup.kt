package com.vegasatech.ads.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.AdRenderer
import com.vegasatech.ads.work.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** What Step 2 hands to Step 3. */
class Heard {
    var text by mutableStateOf("")
    val chips = mutableStateListOf<String>()      // words the phone spotted (and AI sells)
    val aiChips = mutableStateListOf<String>()    // what the AI added on its own
    var quick: Backend.Biz? = null
}

private fun kindWords(kind: String): Triple<String, List<String>, String> = when (kind) {
    "party" -> Triple("your party", listOf("“Riya's 18th birthday, Saturday 8 pm at Café Brew, Pathankot”", "“College fest Tarang on 20 Jan, DJ night and food stalls”"), "Make my invite")
    "instagram" -> Triple("your page", listOf("“I sell handmade earrings on Instagram, @priyacrafts, from Amritsar”", "“Fitness page, home workouts and diet tips in Hindi”"), "Understand my page")
    "festival" -> Triple("who's wishing", listOf("“Gupta Cloth House, Pathankot, Lohri wishes for our customers”", "“Wishes from the Sharma family”"), "Understand it")
    else -> Triple("your business", listOf("“Meri Pathankot mein chai ki dukaan hai, Sharma Tea Stall”", "“I run a beauty salon in Amritsar, bridal makeup is our speciality”"), "Understand my business")
}

// ---------------- Step 2: Tell us ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TellUs(heard: Heard, onBack: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val kind = Store.state.brand.kind
    val (what, examples, cta) = remember(kind) { kindWords(kind) }
    var typing by remember { mutableStateOf(heard.text.isNotEmpty() || Ui.demoText.isNotEmpty()) }
    var base by remember { mutableStateOf("") }          // words before this round of speaking
    var checking by remember { mutableStateOf(false) }
    var checks by remember { mutableStateOf(0) }
    var lastChecked by remember { mutableStateOf(0) }
    var msg by remember { mutableStateOf<String?>(null) }
    val removed = remember { mutableStateListOf<String>() }

    // Positions on screen: where each spotted word is in the text, and where each chip sits
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var fieldPos by remember { mutableStateOf(Offset.Zero) }
    var pagePos by remember { mutableStateOf(Offset.Zero) }
    val slots = remember { mutableStateMapOf<String, Offset>() }
    data class Fly(val label: String, val from: Offset, val p: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>)
    val flying = remember { mutableStateListOf<Fly>() }
    val landed = remember { mutableStateListOf<String>().apply { addAll(heard.chips) } }

    LaunchedEffect(Unit) { if (Ui.demoText.isNotEmpty() && heard.text.isEmpty()) { heard.text = Ui.demoText } }
    DisposableEffect(Unit) { onDispose { LiveListener.stop() } }

    val hits = remember(heard.text) { Words.find(heard.text) }
    // New words: fly from the text into the chip area, then pop
    LaunchedEffect(hits) {
        hits.forEach { h ->
            if (h.label in heard.chips || h.label in removed) return@forEach
            heard.chips.add(h.label)
            val box = layout?.takeIf { h.start < it.layoutInput.text.length }?.getBoundingBox(h.start)
            val from = if (box != null) fieldPos + Offset(box.left, box.top) else fieldPos
            val fly = Fly(h.label, from, Animatable(0f))
            flying.add(fly)
            launch {
                var waited = 0
                while (slots[h.label] == null && waited < 30) { delay(16); waited++ }
                fly.p.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                flying.remove(fly); landed.add(h.label)
                Sfx.pop(landed.size); view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            delay(90)
        }
    }
    // After a pause, the AI reads the whole sentence and adds what the phone can't know
    LaunchedEffect(heard.text, LiveListener.listening) {
        val t = heard.text.trim()
        if (t.length < 12 || LiveListener.listening) return@LaunchedEffect
        // Each check uses a little of the day's AI, so: only when enough is new, and at most 4 times
        if (checks >= 4 || t.length < lastChecked + 8) return@LaunchedEffect
        delay(1300)
        checks++; lastChecked = t.length
        checking = true
        val r = withContext(Dispatchers.IO) { runCatching { Backend.biz(t, kind, Store.state.lang, quick = true) } }
        checking = false
        r.onSuccess { b ->
            heard.quick = b
            val have = (heard.chips + heard.aiChips).map { it.substringAfter(" ").lowercase() }
            val add = (b.extra + b.sells).filter { it.isNotBlank() && it.lowercase() !in have && it !in removed }.take(3)
            add.forEachIndexed { i, a -> delay(250L * i); heard.aiChips.add(a) }
            if (add.isNotEmpty()) { Sfx.sparkle(); view.performHapticFeedback(HapticFeedbackConstants.CONFIRM) }
        }
    }

    fun listen() {
        msg = null
        Ui.askMic { ok ->
            if (!ok) { msg = "Please allow the microphone to speak, or type instead."; return@askMic }
            base = heard.text.trim()
            LiveListener.start(ctx, onWords = { words, _ -> heard.text = (if (base.isEmpty()) "" else "$base ") + words }, onFail = { msg = it })
        }
    }

    GlowPage {
        Box(Modifier.fillMaxSize().onGloballyPositioned { pagePos = it.positionInRoot() }) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                StepTop(done = 2, onBack = { LiveListener.stop(); onBack() })
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(6.dp))
                    TwoToneTitle("Tell us about", what, 28)
                    Spacer(Modifier.height(8.dp))
                    Text(if (typing) "Type or speak. AI picks out what matters." else "Just talk, like you'd tell a friend. Any language.",
                        color = Color(0xFF666677), fontSize = 14.sp)
                    if (!typing || LiveListener.listening) {
                        Spacer(Modifier.height(12.dp))
                        MicOrb(listening = LiveListener.listening, level = LiveListener.level) {
                            if (LiveListener.listening) LiveListener.stop() else { typing = true; listen() }
                        }
                        Text(if (LiveListener.listening) "● Listening… tap to stop" else "Tap to speak",
                            color = if (LiveListener.listening) V.Purple else V.Ink, fontSize = if (LiveListener.listening) 13.sp else 17.sp,
                            fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        if (!LiveListener.listening) Text("Hindi · Punjabi · English · Hinglish", color = V.Muted, fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                    if (typing) {
                        Spacer(Modifier.height(14.dp))
                        // The words, with the useful ones lit up
                        Box(
                            Modifier.fillMaxWidth().heightIn(min = 120.dp)
                                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = V.Purple, spotColor = V.Purple)
                                .clip(RoundedCornerShape(18.dp)).background(Color.White).border(2.dp, AiBrush, RoundedCornerShape(18.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            if (heard.text.isEmpty()) Text("Shop name, what you sell, and your town…", color = V.Muted, fontSize = 16.sp)
                            BasicTextField(
                                heard.text, { heard.text = it.take(500) },
                                readOnly = LiveListener.listening,
                                textStyle = TextStyle(color = V.Ink, fontSize = 17.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
                                cursorBrush = SolidColor(V.Purple),
                                visualTransformation = Highlight(hits),
                                onTextLayout = { layout = it },
                                modifier = Modifier.fillMaxWidth().onGloballyPositioned { fieldPos = it.positionInRoot() },
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(V.Purple))
                            Spacer(Modifier.width(6.dp))
                            Text(if (checking) "✦ AI IS CHECKING…" else "✦ AI IS PICKING UP", color = V.Purple, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(min = 40.dp)) {
                            heard.chips.forEach { c ->
                                val shown = c in landed
                                val sc = remember(c) { Animatable(0.6f) }
                                LaunchedEffect(shown) { if (shown) sc.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) }
                                Chip(c, ai = false, Modifier.graphicsLayer { alpha = if (shown) 1f else 0f; scaleX = sc.value; scaleY = sc.value }
                                    .onGloballyPositioned { slots[c] = it.positionInRoot() }) { heard.chips.remove(c); landed.remove(c); removed.add(c) }
                            }
                            heard.aiChips.forEach { c ->
                                val sc = remember(c) { Animatable(0.6f) }
                                LaunchedEffect(c) { sc.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) }
                                Chip("✦ $c", ai = true, Modifier.scale(sc.value)) { heard.aiChips.remove(c); removed.add(c) }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(18.dp))
                        Text("YOU COULD SAY", color = Color(0xFF9A96A8), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                        Spacer(Modifier.height(8.dp))
                        examples.forEach { e ->
                            Text(e, color = Color(0xFF444455), fontSize = 13.5.sp, lineHeight = 19.sp,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFF7F6FA))
                                    .border(1.dp, Color(0xFFEEECF4), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp))
                        }
                    }
                    msg?.let { Text(it, color = Color(0xFFB3261E), fontSize = 13.sp, modifier = Modifier.padding(top = 10.dp)) }
                    Spacer(Modifier.height(16.dp))
                }
                if (!typing) Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AltButton(Icons.Rounded.Edit, "Type it", Modifier.weight(1f)) { typing = true }
                    if (kind == "party") AltButton(Icons.Rounded.CalendarMonth, "Pick a date", Modifier.weight(1f)) { typing = true; heard.text = heard.text }
                    else AltButton(Icons.Rounded.Search, "Find on Google", Modifier.weight(1f)) { typing = true }
                } else Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AltButton(Icons.Rounded.Mic, if (LiveListener.listening) "Stop" else "Speak", Modifier.weight(1f)) {
                        if (LiveListener.listening) LiveListener.stop() else listen()
                    }
                }
                AiButton(cta, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), enabled = heard.text.trim().length >= 6) {
                    LiveListener.stop(); onNext()
                }
            }
            // Words flying into the chip area
            flying.forEach { f ->
                val to = slots[f.label] ?: return@forEach
                val p = f.p.value
                val x = f.from.x + (to.x - f.from.x) * p - pagePos.x
                val y = f.from.y + (to.y - f.from.y) * p - pagePos.y - sin(p * PI).toFloat() * with(density) { 44.dp.toPx() }
                Chip(f.label, ai = false, Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .graphicsLayer { val s = 0.85f + 0.25f * sin(p * PI).toFloat(); scaleX = s; scaleY = s }
                    .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = V.Purple, spotColor = V.Purple), onRemove = null)
            }
        }
    }
}

/** Lights up the spotted words inside the text box. */
private class Highlight(val hits: List<Words.Hit>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val spans = hits.filter { it.end <= text.length }.map {
            AnnotatedString.Range(SpanStyle(color = Color(0xFF4B36C9), background = Color(0x247B5CFF)), it.start, it.end)
        }
        return TransformedText(AnnotatedString(text.text, spans), OffsetMapping.Identity)
    }
}

@Composable
private fun Chip(label: String, ai: Boolean, modifier: Modifier = Modifier, onRemove: (() -> Unit)?) {
    Row(
        modifier.clip(RoundedCornerShape(20.dp))
            .then(if (ai) Modifier.background(AiBrush) else Modifier.background(Color(0xFFF4F1FF)).border(1.dp, Color(0xFFE3DCFF), RoundedCornerShape(20.dp)))
            .padding(start = 11.dp, end = if (onRemove != null) 6.dp else 11.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (ai) Color.White else Color(0xFF4B36C9), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        if (onRemove != null) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Close, "Remove", tint = if (ai) Color.White.copy(alpha = 0.8f) else Color(0xFFA99DE6),
                modifier = Modifier.size(16.dp).clip(CircleShape).press(onClick = onRemove))
        }
    }
}

@Composable
private fun AltButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.height(50.dp).shadow(2.dp, RoundedCornerShape(15.dp)).clip(RoundedCornerShape(15.dp)).background(Color.White)
        .border(1.dp, V.Border, RoundedCornerShape(15.dp)).press(onClick = onClick), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = V.Ink, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp))
        Text(label, color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** The big glossy mic. While listening: rings that breathe with your voice, and a little sound wave. */
@Composable
private fun MicOrb(listening: Boolean, level: Float, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "orb")
    val pulse by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
        if (listening) {
            repeat(3) { i ->
                val ph = (pulse + i / 3f) % 1f
                Box(Modifier.size((130 + 110 * ph + 30 * level).dp).graphicsLayer { alpha = (1f - ph) * 0.5f }
                    .border(2.dp, if (i % 2 == 0) V.Purple else V.Pink, CircleShape))
            }
        } else Box(Modifier.size(156.dp).clip(CircleShape).background(V.Pink.copy(alpha = 0.06f)).border(2.dp, V.Purple.copy(alpha = 0.22f), CircleShape))
        Box(
            Modifier.size(118.dp).shadow(22.dp, CircleShape, ambientColor = V.Purple, spotColor = V.Purple).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(0xFFFF7AB0), V.Pink, V.Purple), center = Offset(110f, 90f), radius = 380f))
                .press(scaleTo = 0.94f, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (listening) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(0.35f, 0.7f, 1f, 0.6f, 0.85f, 0.45f).forEachIndexed { i, f ->
                    val wob = 0.55f + 0.45f * sin((pulse * 6.283f * 2) + i).toFloat()
                    Box(Modifier.width(5.dp).height((10 + 34 * f * (0.35f + level) * wob).coerceIn(8f, 44f).dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
                }
            } else Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(44.dp))
        }
    }
}

// ---------------- Step 3: the AI business card ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BizCardStep(heard: Heard, onBack: () -> Unit, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val s = Store.state
    val kind = s.brand.kind
    var biz by remember { mutableStateOf<Backend.Biz?>(null) }
    var failed by remember { mutableStateOf(false) }
    var stage by remember { mutableStateOf(0) }       // 0 understanding, 1 google, 2 done
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(s.brand.phone) }
    var insta by remember { mutableStateOf(s.brand.insta) }
    val sells = remember { mutableStateListOf<String>() }
    val aiSells = remember { mutableStateListOf<String>() }
    val photos = remember { mutableStateListOf<String>() }
    var editing by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (heard.text.isBlank() && Ui.demoText.isNotEmpty()) { heard.text = Ui.demoText; heard.chips.addAll(Words.find(Ui.demoText).map { it.label }) }
        val spotted = heard.chips.filter { !it.startsWith("📍") && !it.startsWith("🏪") && !it.startsWith("🏷") && !it.startsWith("📅") && !it.startsWith("🕗") }
            .map { it.substringAfter(" ") }
        sells.addAll(spotted)
        val text = heard.text.trim()
        fun fill(b: Backend.Biz) {
            biz = b
            if (b.name.isNotBlank()) name = b.name
            if (b.type.isNotBlank()) type = b.type
            if (b.city.isNotBlank()) city = b.city
            if (b.area.isNotBlank()) area = b.area
            if (b.phone.isNotBlank() && phone.isBlank()) phone = b.phone
            val have = sells.map { it.lowercase() }
            b.sells.filter { it.lowercase() !in have }.forEach { sells.add(it) }
            (heard.aiChips + b.extra).distinct().filter { x -> x.isNotBlank() && sells.none { it.equals(x, true) } && aiSells.none { it.equals(x, true) } }
                .take((2 - aiSells.size).coerceAtLeast(0)).forEach { aiSells.add(it) }
        }
        name = heard.chips.firstOrNull { it.startsWith("🏪") }?.substringAfter(" ") ?: s.brand.name
        city = heard.chips.firstOrNull { it.startsWith("📍") }?.substringAfter(" ") ?: s.brand.city
        // 1) What the AI understood (already done in Step 2 most of the time)
        val quick = heard.quick ?: withContext(Dispatchers.IO) { runCatching { Backend.biz(text, kind, s.lang, quick = true) }.getOrNull() }
        if (quick != null) fill(quick) else failed = true
        stage = 1
        // 2) Google: wait up to 15 seconds; if it's slower, show the card and add the stars when they come
        if (kind == "business" || kind == "instagram" || kind.isBlank()) {
            val google = async(Dispatchers.IO) { runCatching { Backend.biz(text, kind, s.lang, quick = false) }.getOrNull() }
            val g = withTimeoutOrNull(15_000) { google.await() }
            if (g != null) { fill(g); failed = false }
            else launch { google.await()?.let { fill(it); failed = false; if (it.found) Sfx.sparkle() } }
        }
        stage = 2
        if (biz != null) Sfx.sparkle()
    }

    GlowPage {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            StepTop(done = 3, onBack = onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(6.dp))
                if (stage < 2) {
                    TwoToneTitle("Getting to know", name.ifBlank { heard.chips.firstOrNull { it.startsWith("🏪") }?.substringAfter(" ") ?: "you" }, 28)
                    Spacer(Modifier.height(8.dp))
                    Text("AI is reading what you said and checking Google.", color = Color(0xFF666677), fontSize = 14.sp)
                    Spacer(Modifier.height(18.dp))
                    Shimmer()
                    Spacer(Modifier.height(20.dp))
                    StepLine(if (stage >= 1) 2 else 1, "Understanding what you said")
                    StepLine(if (stage >= 1) 1 else 0, "Looking for you on Google")
                    StepLine(0, "Choosing photos and ideas for you")
                } else {
                    TwoToneTitle("Here's your", if (kind == "party") "event card" else "business card", 28)
                    Spacer(Modifier.height(8.dp))
                    Text(if (failed) "Couldn't reach the AI just now, so please check these yourself." else "AI filled it in. Tap anything to change it.",
                        color = Color(0xFF666677), fontSize = 14.sp)
                    Spacer(Modifier.height(18.dp))
                    // The card
                    Box {
                        Column(
                            Modifier.fillMaxWidth().shadow(18.dp, RoundedCornerShape(22.dp), ambientColor = V.Purple, spotColor = V.Purple)
                                .clip(RoundedCornerShape(22.dp)).background(Color.White).border(2.dp, AiBrush, RoundedCornerShape(22.dp)).padding(16.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.press(scaleTo = 0.99f) { editing = "name" }) {
                                Box(Modifier.size(56.dp).shadow(6.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                                    .background(Brush.linearGradient(listOf(V.Ink, Color(0xFF3A2F5C)))), contentAlignment = Alignment.Center) {
                                    Text(initials(name), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(name.ifBlank { "Add your name" }, color = V.Ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                                    Text(listOf(type, city).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Tap to add what you do" }, color = Color(0xFF666677), fontSize = 12.5.sp)
                                }
                            }
                            biz?.takeIf { it.rating.isNotBlank() }?.let { b ->
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    repeat(5) { Icon(Icons.Rounded.Star, null, tint = Color(0xFFF5A400), modifier = Modifier.size(16.dp)) }
                                    Spacer(Modifier.width(6.dp))
                                    Text(b.rating, color = V.Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                    if (b.reviews > 0) Text("  ·  ${b.reviews} Google reviews", color = Color(0xFF888899), fontSize = 12.5.sp)
                                }
                            }
                            if (kind != "party") {
                                Spacer(Modifier.height(14.dp))
                                Text("WHAT YOU SELL", color = Color(0xFF9A96A8), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp)
                                Spacer(Modifier.height(8.dp))
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    sells.forEach { x -> Chip(x, ai = false) { sells.remove(x) } }
                                    aiSells.forEach { x -> Chip("✦ $x", ai = true) { aiSells.remove(x) } }
                                    Text("+ Add", color = Color(0xFF888899), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clip(RoundedCornerShape(20.dp)).border(1.dp, Color(0xFFCCCCCC), RoundedCornerShape(20.dp))
                                            .press { editing = "sell" }.padding(horizontal = 12.dp, vertical = 7.dp))
                                }
                            }
                        }
                        if (biz?.found == true) Text("✦ Found on Google", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-14).dp, y = (-10).dp).clip(RoundedCornerShape(10.dp)).background(AiBrush).padding(horizontal = 9.dp, vertical = 4.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White).border(1.dp, Color(0xFFECEAF2), RoundedCornerShape(18.dp))) {
                        InfoRow(Icons.Rounded.Phone, Color(0xFFE7F9EE), Color(0xFF1E9E57), "WhatsApp for orders", phone.ifBlank { "+ Add your number" }, phone.isBlank()) { editing = "phone" }
                        InfoRow(Icons.Rounded.PhotoCamera, Color(0xFFFDEEF5), Color(0xFFD6246E), "Instagram", insta.ifBlank { "+ Add your handle" }, insta.isBlank()) { editing = "insta" }
                        InfoRow(Icons.Rounded.Place, Color(0xFFEEF3FF), Color(0xFF3A6EE8), "Address", listOf(area, city).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "+ Add your town" },
                            area.isBlank() && city.isBlank(), last = true) { editing = "area" }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Your photos", color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Ads look best with your own", color = Color(0xFF888899), fontSize = 11.5.sp)
                        }
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(AiBrush).press { Ui.takePhoto { photos.add(it) } }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PhotoCamera, "Take a photo", tint = Color.White)
                        }
                        photos.takeLast(2).forEach { p ->
                            Spacer(Modifier.width(7.dp))
                            val bmp = remember(p) { AdRenderer.photo(p, 200) }
                            Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(V.Surface2)) {
                                bmp?.let { Image(it.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
                            }
                        }
                        Spacer(Modifier.width(7.dp))
                        Box(Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).border(1.5.dp, Color(0xFFCCCCCC), RoundedCornerShape(12.dp)).press { Ui.pickPhoto { photos.add(it) } },
                            contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Photo, "From gallery", tint = Color(0xFF888899)) }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
            AiButton(if (stage < 2) "Making your card…" else "Make my first ads", Modifier.padding(horizontal = 20.dp, vertical = 12.dp), enabled = stage == 2) {
                val b = biz
                Store.update { st ->
                    st.copy(brand = st.brand.copy(
                        name = name.trim(), type = type, city = city, area = area, phone = phone.trim(), insta = insta.trim().removePrefix("@"),
                        cat = b?.cat?.takeIf { it.isNotBlank() } ?: st.brand.cat,
                        sells = (sells + aiSells).distinct().joinToString("|"), about = heard.text.trim().take(500),
                        rating = b?.rating ?: "", reviews = b?.reviews ?: 0,
                    ), onboarded = true)
                }
                // Keep their photos with the brand: the first one becomes the first ad's picture
                photos.firstOrNull()?.let { Ui.firstPhoto = it }
                Reminders.syncDaily(ctx)
                onDone()
            }
        }
    }

    editing?.let { field ->
        var v by remember(field) { mutableStateOf(when (field) { "name" -> name; "phone" -> phone; "insta" -> insta; "area" -> listOf(area, city).filter { it.isNotBlank() }.joinToString(", "); else -> "" }) }
        var v2 by remember(field) { mutableStateOf(type) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(when (field) { "name" -> "Name"; "phone" -> "WhatsApp number"; "insta" -> "Instagram"; "area" -> "Address"; else -> "Add something you sell" }) },
            text = {
                Column {
                    OutlinedTextField(v, { v = it.take(80) }, singleLine = true, placeholder = { Text(when (field) { "phone" -> "98765 43210"; "insta" -> "@yourpage"; "area" -> "Road, town"; "sell" -> "Belts"; else -> "" }) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Purple))
                    if (field == "name") { Spacer(Modifier.height(8.dp)); OutlinedTextField(v2, { v2 = it.take(40) }, singleLine = true, label = { Text("What you do") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Purple)) }
                }
            },
            confirmButton = {
                TextButton({
                    when (field) {
                        "name" -> { name = v.trim(); type = v2.trim() }
                        "phone" -> phone = v.trim()
                        "insta" -> insta = v.trim()
                        "area" -> { val parts = v.split(","); area = parts.dropLast(1).joinToString(",").trim(); city = parts.last().trim() }
                        else -> if (v.isNotBlank()) sells.add(v.trim())
                    }
                    editing = null
                }) { Text("Done", color = V.Purple, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ editing = null }) { Text("Cancel", color = V.Ink2) } },
        )
    }
}

private fun initials(n: String) = n.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "✦" }

@Composable
private fun InfoRow(icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color, fg: Color, label: String, value: String, add: Boolean, last: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().press(scaleTo = 0.99f, onClick = onClick).padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = Color(0xFF888899), fontSize = 11.sp)
            Text(value, color = if (add) V.Purple else V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFFBBBBBB))
    }
    if (!last) Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF2F0F6)))
}

@Composable
private fun StepLine(state: Int, text: String) {   // 0 waiting, 1 working, 2 done
    Row(Modifier.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            when (state) {
                2 -> Box(Modifier.size(24.dp).clip(CircleShape).background(Color(0xFF1E9E57)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
                1 -> CircularProgressIndicator(Modifier.size(22.dp), color = V.Purple, strokeWidth = 3.dp, trackColor = Color(0xFFE3DCFF))
                else -> Box(Modifier.size(22.dp).clip(CircleShape).border(2.dp, Color(0xFFE3E0EA), CircleShape))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = if (state == 0) Color(0xFFAAAAAA) else V.Ink, fontSize = 14.5.sp, fontWeight = if (state == 1) FontWeight.ExtraBold else FontWeight.SemiBold)
    }
}

@Composable
private fun Shimmer() {
    val t = rememberInfiniteTransition(label = "sh")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "x")
    val br = Brush.linearGradient(listOf(Color(0xFFF1EFF6), Color(0xFFE6E1F5), Color(0xFFF1EFF6)), start = Offset(x * 600f, 0f), end = Offset(x * 600f + 400f, 0f))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White).border(2.dp, AiBrush, RoundedCornerShape(22.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(br))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Box(Modifier.fillMaxWidth(0.6f).height(16.dp).clip(RoundedCornerShape(8.dp)).background(br))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(0.8f).height(11.dp).clip(RoundedCornerShape(8.dp)).background(br))
            }
        }
        Spacer(Modifier.height(20.dp))
        Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp)).background(br))
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth(0.7f).height(12.dp).clip(RoundedCornerShape(8.dp)).background(br))
    }
}
