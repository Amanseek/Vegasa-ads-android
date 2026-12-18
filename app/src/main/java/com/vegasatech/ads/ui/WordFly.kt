package com.vegasatech.ads.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Home, while typing: each useful word (the thing, price, offer, festival, day, time, shop, place) lights up in the text,
 * then flies down in an arc with a little trail and lands under "AI is picking up" with a pop and a buzz.
 * Read on the phone: no AI, no cost.
 */
data class WordSpot(val kind: String, val start: Int, val end: Int, val label: String) {
    val key: String get() = kind + ":" + label.lowercase()
}

private val FESTS = listOf("diwali", "holi", "eid", "christmas", "lohri", "navratri", "new year", "rakhi", "dussehra", "baisakhi", "valentine",
    "karwa chauth", "ganesh chaturthi", "onam", "pongal", "durga puja", "janmashtami", "gurpurab")

private val JOINS = setOf("naya", "nayi", "naye", "new", "mera", "meri", "mere", "hamara", "hamari", "hamare", "ka", "ki", "ke", "ko", "my", "our", "the", "a", "an",
    "for", "on", "par", "pe", "se", "from", "at", "in", "mein", "me", "and", "aur", "with", "of", "is", "hai", "hain", "wala", "wali", "wale", "only", "sirf", "just",
    "shaam", "subah", "raat", "baje", "shop", "dukaan", "banao", "bana", "do", "reel", "video", "post", "poster", "status", "ad", "ads", "chahiye", "please", "make",
    "today", "aaj", "kal", "sale", "offer", "discount", "price", "rate", "rs", "rupees", "off", "get", "buy", "all", "sab", "bhi", "ek", "one", "very", "best", "good", "accha", "achha")

private fun cap(s: String) = s.split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

/** The useful words in their idea, with where they sit. [all] = they paused, so the last word counts too. */
fun spots(text: String, all: Boolean): List<WordSpot> {
    val out = mutableListOf<WordSpot>()
    val o = RegexOption.IGNORE_CASE
    fun free(a: Int, b: Int) = out.none { a < it.end && it.start < b }
    fun add(kind: String, r: Regex, label: (String) -> String) {
        r.findAll(text).firstOrNull { free(it.range.first, it.range.last + 1) }?.let { out += WordSpot(kind, it.range.first, it.range.last + 1, label(it.value.trim())) }
    }
    add("deal", Regex("\\d+\\s?%\\s?(off)?|buy\\s?\\d+\\s?get\\s?\\d+(\\s?free)?|\\bfree\\b", o)) { it.replaceFirstChar { c -> c.uppercase() } }
    add("price", Regex("₹\\s?\\d[\\d,]*|\\brs\\.?\\s?\\d[\\d,]*|\\b\\d[\\d,]*\\s?(rs|rupees|rupaye|/-)", o)) { "₹" + it.filter { c -> c.isDigit() || c == ',' }.trim(',') }
    add("fest", Regex("\\b(" + FESTS.joinToString("|") + ")\\b", o)) { cap(it.lowercase()) }
    add("offer", Regex("\\b(sale|offer|discount|chhoot)\\b", o)) { it.replaceFirstChar { c -> c.uppercase() } }
    add("time", Regex("\\b\\d{1,2}\\s?(se|to|-)\\s?\\d{1,2}(\\s?(am|pm|baje))?\\b|\\b\\d{1,2}\\s?(am|pm|baje)\\b", o)) {
        it.replace(Regex("\\s?(se|-)\\s?", o), " to ").replace(Regex("\\s?baje", o), "")
    }
    add("day", Regex("\\b(aaj se|from today|today|aaj|kal se|kal|tomorrow|this weekend|weekend|sunday|monday|tuesday|wednesday|thursday|friday|saturday)\\b", o)) {
        when (it.lowercase()) { "aaj se", "from today" -> "From today"; "aaj", "today" -> "Today"; "kal", "kal se", "tomorrow" -> "Tomorrow"; else -> cap(it.lowercase()) }
    }
    // Shop names, places and products the phone knows
    runCatching { Words.find(text) }.getOrDefault(emptyList()).forEach { h ->
        val k = when {
            h.label.startsWith("🏪") -> "shop"
            h.label.startsWith("📍") -> "place"
            Words.isProduct(h.label) -> "thing"
            else -> null
        } ?: return@forEach
        if (k == "thing" && out.any { it.kind == "thing" }) return@forEach
        if (h.start < 0 || h.end > text.length || !free(h.start, h.end)) return@forEach
        out += WordSpot(k, h.start, h.end, cap(text.substring(h.start, h.end).trim()))
    }
    // The thing they sell: the first run of real words left over (up to 3), if the phone didn't know it
    if (out.none { it.kind == "thing" }) {
        val ws = Regex("[\\p{L}\\p{M}][\\p{L}\\p{M}'\\-]*").findAll(text).toList()
        var i = 0
        while (i < ws.size) {
            val m = ws[i]
            if (m.value.lowercase() in JOINS || !free(m.range.first, m.range.last + 1)) { i++; continue }
            var j = i
            while (j + 1 < ws.size && j - i < 2) {
                val n = ws[j + 1]
                val gap = text.substring(ws[j].range.last + 1, n.range.first)
                if (gap.any { it != ' ' } || n.value.lowercase() in JOINS || !free(n.range.first, n.range.last + 1)) break
                j++
            }
            val st = m.range.first; val en = ws[j].range.last + 1
            if (en - st >= 3) { out += WordSpot("thing", st, en, cap(text.substring(st, en))); break }
            i = j + 1
        }
    }
    // A word counts once they've moved past it (or paused)
    return out.filter { all || it.end < text.length }.sortedBy { it.start }.distinctBy { it.key }.take(7)
}

/** Background and text colour for each kind of word. */
fun spotColors(kind: String): Pair<Color, Color> = when (kind) {
    "price" -> Color(0xFF3A2A10) to Color(0xFFFFD27A)
    "deal" -> Color(0xFF3A0F1F) to Color(0xFFFF6B9A)
    "offer" -> Color(0xFF3A1028) to Color(0xFFFF9CC2)
    "day" -> Color(0xFF10302A) to Color(0xFF7CF5B0)
    "time" -> Color(0xFF102A3A) to Color(0xFF8FD3FF)
    "fest" -> Color(0xFF3A2010) to Color(0xFFFFB547)
    "shop" -> Color(0xFF1F1230) to Color(0xFFC084FC)
    "place" -> Color(0xFF151A33) to Color(0xFF8B9CFF)
    else -> Color(0xFF2A1F45) to Color(0xFFC9B8FF)
}

class WordFlight(val spot: WordSpot, val from: Offset, val p: Animatable<Float, AnimationVector1D>)

class WordFly {
    val shown = mutableStateListOf<WordSpot>()
    val landed = mutableStateListOf<String>()
    val flying = mutableStateListOf<WordFlight>()
    val slots = mutableStateMapOf<String, Offset>()
    var lit by mutableStateOf(listOf<WordSpot>())
    var layout: TextLayoutResult? = null
    var fieldPos = Offset.Zero
    var fieldOn = false
    var boxPos by mutableStateOf(Offset.Zero)
}

/** Watches the text and sends each new word flying. */
@Composable
fun rememberWordFly(text: String): WordFly {
    val st = remember { WordFly() }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    var paused by remember { mutableStateOf(true) }
    LaunchedEffect(text) { paused = false; delay(900); paused = true }
    val found = remember(text, paused) { spots(text, paused) }
    LaunchedEffect(found) {
        st.lit = found
        val keys = found.map { it.key }.toSet()
        st.shown.removeAll { it.key !in keys }
        st.landed.retainAll(keys)
        for (sp in found) {
            if (st.shown.any { it.key == sp.key }) continue
            val lay = st.layout
            if (!st.fieldOn || lay == null || sp.start >= lay.layoutInput.text.length) {
                // the box isn't showing (their words are folded to one line): just show the chip
                st.shown.add(sp); st.landed.add(sp.key); continue
            }
            val bx = lay.getBoundingBox(sp.start)
            val f = WordFlight(sp, st.fieldPos + Offset(bx.left, bx.top), Animatable(0f))
            st.flying.add(f); st.shown.add(sp)
            scope.launch {
                var w = 0
                while (st.slots[sp.key] == null && w < 30) { delay(16); w++ }
                delay(220)
                f.p.animateTo(1f, tween(720, easing = FastOutSlowInEasing))
                st.flying.remove(f)
                if (st.shown.any { it.key == sp.key } && sp.key !in st.landed) {
                    st.landed.add(sp.key)
                    Sfx.pop(st.landed.size)
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            }
            delay(380)
        }
    }
    return st
}

/** Lights up the found words inside the text box. */
class WordGlow(private val spots: List<WordSpot>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val b = AnnotatedString.Builder(text)
        spots.forEach { if (it.end <= text.length) b.addStyle(SpanStyle(background = spotColors(it.kind).second.copy(alpha = 0.30f)), it.start, it.end) }
        return TransformedText(b.toAnnotatedString(), OffsetMapping.Identity)
    }
    override fun equals(other: Any?) = other is WordGlow && other.spots == spots
    override fun hashCode() = spots.hashCode()
}

@Composable
private fun SpotChip(sp: WordSpot, modifier: Modifier = Modifier, solid: Boolean = false) {
    val (bg, fg) = spotColors(sp.kind)
    Text(sp.label, color = if (solid) bg else fg, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(99.dp)).background(if (solid) fg else bg).padding(horizontal = 11.dp, vertical = 6.dp))
}

/** "AI is picking up" and the chips that landed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordFlyRow(st: WordFly, modifier: Modifier = Modifier) {
    if (st.shown.isEmpty()) return
    Column(modifier) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(V.Pink))
            Spacer(Modifier.width(7.dp))
            Text("AI IS PICKING UP", color = Color(0xFFC9B8FF), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
        }
        FlowRow(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            st.shown.forEach { sp ->
                key(sp.key) {
                    val on = sp.key in st.landed
                    val sc = remember { Animatable(0.5f) }
                    val ring = remember { Animatable(1f) }
                    LaunchedEffect(on) {
                        if (on) {
                            launch { ring.snapTo(0f); ring.animateTo(1f, tween(500)) }
                            sc.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 520f))
                        }
                    }
                    val c = spotColors(sp.kind).second
                    SpotChip(sp, Modifier
                        .onGloballyPositioned { st.slots[sp.key] = it.positionInRoot() }
                        .drawBehind {
                            val r = ring.value
                            if (r < 1f) {
                                val g = r * 9.dp.toPx()
                                drawRoundRect(c.copy(alpha = (1f - r) * 0.9f), Offset(-g, -g), Size(size.width + 2 * g, size.height + 2 * g),
                                    CornerRadius(size.height), style = Stroke(2.dp.toPx()))
                            }
                        }
                        .graphicsLayer { alpha = if (on) 1f else 0f; scaleX = sc.value; scaleY = sc.value })
                }
            }
        }
    }
}

/** The words in flight: drawn over the whole page, in an arc, with a short sparkly trail. Put it last in the page's box. */
@Composable
fun BoxScope.WordFlyOverlay(st: WordFly) {
    Box(Modifier.matchParentSize().onGloballyPositioned { st.boxPos = it.positionInRoot() }) {
        st.flying.toList().forEach { f ->
            val to = st.slots[f.spot.key] ?: return@forEach
            val lift = with(androidx.compose.ui.platform.LocalDensity.current) { 70.dp.toPx() }
            fun at(p: Float): Offset {
                val q = p.coerceIn(0f, 1f)
                return Offset(f.from.x + (to.x - f.from.x) * q - st.boxPos.x, f.from.y + (to.y - f.from.y) * q - st.boxPos.y - sin(q * PI).toFloat() * lift)
            }
            val c = spotColors(f.spot.kind).second
            // the trail
            for (k in 1..4) {
                Box(Modifier.offset { val o = at(f.p.value - k * 0.05f); IntOffset((o.x + 14 + k * 3).roundToInt(), (o.y + 12).roundToInt()) }
                    .size((6 - k).dp).graphicsLayer { alpha = if (f.p.value > 0.02f) (1f - k / 5f) * 0.9f else 0f }.clip(CircleShape).background(c))
            }
            SpotChip(f.spot, Modifier.offset { val o = at(f.p.value); IntOffset(o.x.roundToInt(), o.y.roundToInt()) }
                .graphicsLayer { val s = 1f + 0.25f * sin(f.p.value * PI).toFloat(); scaleX = s; scaleY = s }, solid = true)
        }
    }
}
