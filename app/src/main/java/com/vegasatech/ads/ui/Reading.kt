package com.vegasatech.ads.ui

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
        var lit by remember(text) { mutableIntStateOf(0) }
        LaunchedEffect(text) { delay(500); while (lit < ps.size + 1) { lit++; delay(650) } }
        DkPage {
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
                        if (p.start > i) append(text.substring(i, p.start))
                        withStyle(SpanStyle(background = p.part.color.copy(alpha = 0.28f), color = Color.White, fontWeight = FontWeight.Bold)) { append(text.substring(p.start, p.end)) }
                        i = p.end
                    }
                    if (i < text.length) append(text.substring(i))
                }, color = Color(0xFFEDE8FA), fontSize = 19.sp, lineHeight = 30.sp, fontFamily = Jakarta,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp)).padding(18.dp))
                Icon(Icons.Rounded.ArrowDownward, null, tint = V.Pink, modifier = Modifier.padding(vertical = 14.dp).size(22.dp))
                // What the ad will show, one line at a time
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0x38A855F7), Color(0x1FFF5F9E))))
                    .border(1.dp, Color(0x66FF7AB6), RoundedCornerShape(22.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Your ad will show", color = Color(0xFFE8D8FF), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    shown.sortedBy { it.part.ordinal }.forEach { p -> Line(p.part.icon, p.part.color, p.line) }
                    val shop = Store.state.brand.name
                    if (lit > ps.size && shop.isNotBlank()) Line(Icons.Rounded.Storefront, Color(0xFF82DCB4), shop)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(16.dp), color = Color(0xFF9C93B6), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(if (lit > ps.size) "Finding the right look…" else "Understanding your words…", color = Color(0xFF9C93B6), fontSize = 14.sp)
                    }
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
