package com.vegasatech.ads.ui

import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.material.icons.rounded.Place
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Store
import kotlinx.coroutines.delay

/*
 * "AI is reading your idea": the owner's own words appear, and each part lights up as it is understood
 * (the thing, the price, the offer, the day), then drops into a small "Your ad will show" card.
 * Shown while the AI checks if anything important is missing (a few seconds). Found on the phone, no extra AI.
 */

private enum class Part(val color: Color, val icon: ImageVector) {
    THING(Color(0xFFC084FC), Icons.Rounded.AutoAwesome),
    PRICE(Color(0xFFFFD27A), Icons.Rounded.Sell),
    OFFER(Color(0xFFFF7AB6), Icons.Rounded.LocalOffer),
    WHEN(Color(0xFF82DCB4), Icons.Rounded.Event),
    PLACE(Color(0xFF4FD1FF), Icons.Rounded.Place),
    SHOP(Color(0xFF82DCB4), Icons.Rounded.Storefront),
}

private data class Piece(val start: Int, val end: Int, val part: Part, val line: String)

private val FESTS = "diwali|deepawali|holi|eid|lohri|navratri|christmas|new year|rakhi|raksha bandhan|dussehra|baisakhi|vaisakhi|karwa chauth|ganesh|onam|pongal|janmashtami"

private fun pieces(words: String): List<Piece> {
    val w = words
    val out = mutableListOf<Piece>()
    fun add(r: Regex, part: Part, line: (String) -> String) {
        r.findAll(w).forEach { m -> if (out.none { m.range.first < it.end && it.start <= m.range.last }) out += Piece(m.range.first, m.range.last + 1, part, line(m.value.trim())) }
    }
    val o = RegexOption.IGNORE_CASE
    add(Regex("\\d+\\s?(%|percent|pc|pratishat)(\\s?(off|discount|chhoot))?|buy\\s?\\d+\\s?get\\s?\\d+(\\s?free)?|free\\s+[a-z]+", o), Part.OFFER) { "${it.replace(Regex("\\s?(percent|pc|pratishat)", o), "%")}, big and clear" }
    add(Regex("(₹|rs\\.?\\s?|inr\\s?)\\s?\\d[\\d,]*|\\d[\\d,]*\\s?(rs|rupees|rupaye|/-)", o), Part.PRICE) { "Price ₹" + it.filter { c -> c.isDigit() || c == ',' } }
    add(Regex("\\b($FESTS)\\b", o), Part.WHEN) { it.replaceFirstChar { c -> c.uppercase() } + " feel" }
    add(Regex("\\b(aaj se|aaj|today|kal se|kal|tomorrow|this weekend|weekend|is hafte|sunday|monday|tuesday|wednesday|thursday|friday|saturday)\\b", o), Part.WHEN) {
        when (it.lowercase()) { "aaj se", "aaj", "today" -> "New from today"; "kal se", "kal", "tomorrow" -> "Starts tomorrow"; else -> it.replaceFirstChar { c -> c.uppercase() } }
    }
    add(Regex("\\b(sale|offer|discount|chhoot)\\b", o), Part.OFFER) { "A ${it.lowercase()}, shown big" }
    // The thing: the first words that are not a price, offer or day (up to 4 words). "Mere juice corner ka …" is about the shop, so skip it.
    val taken = BooleanArray(w.length).also { a -> out.forEach { p -> for (i in p.start until p.end) a[i] = true } }
    Regex("^\\s*(mer[aei]|my|hamar[aei]|humar[aei]|apn[aei]|our)\\b.*?\\b(ka|ki|ke|for|me|mein|par|pe)\\b", o).find(w)?.let { m -> for (i in m.range) taken[i] = true }
    Regex("[\\p{L}][\\p{L}'\\- ]{2,}").findAll(w).map { m -> trimTaken(m, taken, w) }.filterNotNull().firstOrNull { m -> (m.range).none { taken[it] } && m.value.trim().split(" ").any { it.length > 2 } }?.let { m ->
        val t = m.value.trim().split(Regex("\\s+")).take(4).joinToString(" ")
        val start = m.range.first + (m.value.length - m.value.trimStart().length)
        out += Piece(start, start + t.length, Part.THING, t.replaceFirstChar { it.uppercase() })
    }
    // Anything else the phone's word finder spots (place, shop name, day, time, the thing)
    Words.find(w).forEach { h ->
        if (out.any { h.start < it.end && it.start < h.end }) return@forEach
        val label = h.label.substringAfter(" ").trim()
        val part = when (h.label.substringBefore(" ")) { "📍" -> Part.PLACE; "🏪" -> Part.SHOP; "📅", "🕗", "✨" -> Part.WHEN; "💰" -> Part.PRICE; "🔥" -> Part.OFFER; "🏷" -> Part.THING; else -> Part.THING }
        out += Piece(h.start, h.end, part, label.replaceFirstChar { it.uppercase() })
    }
    return out.sortedBy { it.start }
}

/** The part of a match that starts after any words already used for something else. */
private fun trimTaken(m: MatchResult, taken: BooleanArray, input: String): MatchResult? {
    var a = m.range.first
    while (a <= m.range.last && (taken[a] || m.value[a - m.range.first] == ' ')) a++
    if (a > m.range.last) return null
    var b = a
    while (b <= m.range.last && !taken[b]) b++
    val v = m.value.substring(a - m.range.first, b - m.range.first)
    return if (v.isBlank()) null else Regex(Regex.escape(v)).find(input, a)
}

/** Covers the screen while the AI reads (Flow.checking or the first-time path). */
@Composable
fun ReadingOverlay() {
    val words = when { Flow.checking -> Flow.want; FirstRun.busy -> FirstRun.text; else -> null }
    AnimatedVisibility(words != null, enter = fadeIn(), exit = fadeOut()) {
        val text = remember(words) { (words ?: "").trim().take(220) }
        val ps = remember(text) { pieces(text) }
        val view = androidx.compose.ui.platform.LocalView.current
        val density = androidx.compose.ui.platform.LocalDensity.current
        var lit by remember(text) { mutableIntStateOf(0) }        // parts lit up in the words
        var landed by remember(text) { mutableIntStateOf(0) }     // parts that have flown into the card
        var layout by remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
        var textPos by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        var cardPos by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        var rootPos by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val fly = remember { androidx.compose.animation.core.Animatable(0f) }
        // One part at a time: it lights up in the words, then flies down into "Your ad will show" and pops in
        LaunchedEffect(text) {
            delay(450)
            for (i in ps.indices) {
                lit = i + 1
                delay(260)
                fly.snapTo(0f)
                fly.animateTo(1f, androidx.compose.animation.core.tween(560, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                landed = i + 1
                Sfx.pop(i + 1); view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                delay(160)
            }
            delay(300); landed = ps.size + 1
        }
        DkPage {
            Box(Modifier.fillMaxSize().onGloballyPositioned { rootPos = it.positionInRoot() }) {
                Column(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {}.statusBarsPadding().padding(horizontal = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(70.dp))
                    Text("AI IS READING YOUR IDEA", color = Color(0xFFB9A8D8), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Spacer(Modifier.height(22.dp))
                    // Their words, each part lighting up in its colour
                    val shown = ps.take(lit)
                    Text(buildAnnotatedString {
                        var i = 0
                        shown.sortedBy { it.start }.forEach { p ->
                            if (p.start < i) return@forEach
                            if (p.start > i) append(text.substring(i, p.start))
                            withStyle(SpanStyle(background = p.part.color.copy(alpha = 0.28f), color = Color.White, fontWeight = FontWeight.Bold)) { append(text.substring(p.start, p.end)) }
                            i = p.end
                        }
                        if (i < text.length) append(text.substring(i))
                    }, color = Color(0xFFEDE8FA), fontSize = 19.sp, lineHeight = 30.sp, fontFamily = Jakarta, onTextLayout = { layout = it },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp)).padding(18.dp)
                            .onGloballyPositioned { textPos = it.positionInRoot() })
                    Icon(Icons.Rounded.ArrowDownward, null, tint = V.Pink, modifier = Modifier.padding(vertical = 14.dp).size(22.dp))
                    // What the ad will show, one line at a time as each part lands
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0x38A855F7), Color(0x1FFF5F9E))))
                        .border(1.dp, Color(0x66FF7AB6), RoundedCornerShape(22.dp)).onGloballyPositioned { cardPos = it.positionInRoot() }
                        .padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Your ad will show", color = Color(0xFFE8D8FF), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        ps.take(landed).sortedBy { it.part.ordinal }.forEach { p -> Line(p.part.icon, p.part.color, p.line) }
                        val shop = Store.state.brand.name
                        if (landed > ps.size && shop.isNotBlank() && ps.none { it.part == Part.SHOP }) Line(Icons.Rounded.Storefront, Color(0xFF82DCB4), shop)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = Color(0xFF9C93B6), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(if (landed > ps.size) "Finding the right look…" else "Understanding your words…", color = Color(0xFF9C93B6), fontSize = 14.sp)
                        }
                    }
                }
                // The part that is flying from the words into the card, in a little arc
                val p = ps.getOrNull(lit - 1)
                if (p != null && landed < lit) {
                    val bx = layout?.takeIf { p.start < it.layoutInput.text.length }?.getBoundingBox(p.start)
                    val pad = with(density) { 18.dp.toPx() }
                    val from = textPos + androidx.compose.ui.geometry.Offset((bx?.left ?: 0f) + pad, (bx?.top ?: 0f) + pad) - rootPos
                    val to = cardPos + androidx.compose.ui.geometry.Offset(pad, with(density) { 44.dp.toPx() }) - rootPos
                    Chip(p.line, ai = true, Modifier.offset {
                        val k = fly.value
                        val x = from.x + (to.x - from.x) * k
                        val y = from.y + (to.y - from.y) * k - kotlin.math.sin(k * Math.PI).toFloat() * with(density) { 50.dp.toPx() }
                        androidx.compose.ui.unit.IntOffset(x.toInt(), y.toInt())
                    }.graphicsLayer { val s2 = 0.85f + 0.3f * kotlin.math.sin(fly.value * Math.PI).toFloat(); scaleX = s2; scaleY = s2 }
                        .shadow(12.dp, RoundedCornerShape(20.dp), ambientColor = V.Purple, spotColor = V.Pink), onRemove = null)
                }
            }
        }
    }
}

@Composable
private fun Line(icon: ImageVector, c: Color, t: String) {
    val st = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(st, enter = fadeIn() + slideInVertically { -it / 2 }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = c, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(t, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
