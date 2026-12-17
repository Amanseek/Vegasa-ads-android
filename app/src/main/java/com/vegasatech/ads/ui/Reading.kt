package com.vegasatech.ads.ui

import androidx.compose.ui.draw.drawBehind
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
    PLACE(Color(0xFF82DCB4), Icons.Rounded.Place),
    SHOP(Color(0xFF4FD1FF), Icons.Rounded.Storefront),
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
    val taken = BooleanArray(w.length).also { a -> out.forEach { p -> for (i in p.start until p.end) a[i] = true } }
    fun mark(r: IntRange) { for (i in r) if (i in taken.indices) taken[i] = true }
    // "Mere juice corner ka …" is about the shop: that's the shop, not the product
    Regex("^\\s*(mer[aei]|my|hamar[aei]|humar[aei]|apn[aei]|our)\\s+(.+?)\\s+(ka|ki|ke|for|me|mein|par|pe)\\b", o).find(w)?.let { m ->
        val g = m.groups[2]!!
        if (g.range.none { taken[it] }) out += Piece(g.range.first, g.range.last + 1, Part.SHOP, "Your " + g.value.trim().lowercase())
        mark(m.range)
    }
    // Shop names and places the phone recognises ("Gupta Cloth House", "Pathankot") come before the product
    Words.find(w).filter { it.label.startsWith("🏪") || it.label.startsWith("📍") }.forEach { h ->
        if ((h.start until h.end).any { taken[it] }) return@forEach
        out += Piece(h.start, h.end, if (h.label.startsWith("🏪")) Part.SHOP else Part.PLACE, h.label.substringAfter(" ").trim())
        mark(h.start until h.end)
    }
    // The product: the first run of real words left over, without little joining words at either end, stopping at "at/in/for/se…"
    val joins = setOf("at", "in", "for", "from", "se", "par", "pe", "on", "ka", "ki", "ke", "ko", "the", "a", "an", "and", "aur", "with", "of", "my", "mera", "meri", "mere", "is", "hai", "wala", "wali", "wale")
    run {
        Regex("[\\p{L}][\\p{L}'\\- ]*").findAll(w).forEach { m ->
            val words = Regex("[\\p{L}'\\-]+").findAll(m.value).map { it.range.first + m.range.first until it.range.last + 1 + m.range.first }.toList()
            var i = 0
            while (i < words.size) {
                if (words[i].any { taken[it] } || w.substring(words[i]).lowercase() in joins) { i++; continue }
                var j = i
                while (j + 1 < words.size && j - i < 4 && words[j + 1].none { taken[it] } && w.substring(words[j + 1]).lowercase() !in joins) j++
                val st = words[i].first; val en = words[j].last + 1
                if (w.substring(st, en).length >= 3) { out += Piece(st, en, Part.THING, w.substring(st, en).replaceFirstChar { it.uppercase() }); mark(st until en); return@run }
                i = j + 1
            }
        }
    }
    // Anything else the phone's word finder spots (day, time, more things)
    Words.find(w).forEach { h ->
        if (out.any { h.start < it.end && it.start < h.end }) return@forEach
        val label = h.label.substringAfter(" ").trim()
        val part = when (h.label.substringBefore(" ")) { "📍" -> Part.PLACE; "🏪" -> Part.SHOP; "📅", "🕗", "✨" -> Part.WHEN; "💰" -> Part.PRICE; "🔥" -> Part.OFFER; else -> null } ?: return@forEach
        out += Piece(h.start, h.end, part, label.replaceFirstChar { it.uppercase() })
    }
    // Shown in this order: product, price, offer, day, shop, place
    return out.sortedWith(compareBy({ it.part.ordinal }, { it.start })).distinctBy { it.line.lowercase() }.take(6)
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

/** What the reading screen is showing; it stays up to 2 s after the AI is done so the last word can land (the flow underneath is unchanged). */
private object Reading {
    var text by androidx.compose.runtime.mutableStateOf<String?>(null)
    var done by androidx.compose.runtime.mutableStateOf(true)   // the animation has finished
}

private class Spark(val x: Float, val y: Float, val c: Color, val born: Long, val dx: Float)

/**
 * Covers the screen while the AI reads (Flow.checking or the first-time path).
 * A light sweeps across their words; then each part (product, price, offer, day, shop) glows in its colour, lifts out as a chip,
 * flies down in an arc leaving sparkles, and lands in "Your ad will show" with a ring burst, a pop and a little buzz.
 */
@Composable
fun ReadingOverlay() {
    val live = when { Flow.checking -> Flow.want; FirstRun.busy -> FirstRun.text; else -> null }
    LaunchedEffect(live) {
        if (live != null) { Reading.text = live; Reading.done = false }
        else if (Reading.text != null) {
            val t0 = System.currentTimeMillis()
            while (!Reading.done && System.currentTimeMillis() - t0 < 2000) delay(50)
            Reading.text = null
        }
    }
    AnimatedVisibility(Reading.text != null, enter = fadeIn(), exit = fadeOut()) {
        val text = remember { (Reading.text ?: "").trim().take(220) }
        val ps = remember(text) { pieces(text) }
        val view = androidx.compose.ui.platform.LocalView.current
        val density = androidx.compose.ui.platform.LocalDensity.current
        var lit by remember(text) { mutableIntStateOf(0) }
        var landed by remember(text) { mutableIntStateOf(0) }
        var finding by remember(text) { androidx.compose.runtime.mutableStateOf(false) }
        var layout by remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
        var textPos by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        var rootPos by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val linePos = remember { androidx.compose.runtime.mutableStateMapOf<Int, androidx.compose.ui.geometry.Offset>() }
        var cardPos by remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val scan = remember { androidx.compose.animation.core.Animatable(-0.3f) }
        val fly = remember { androidx.compose.animation.core.Animatable(0f) }
        val glow = remember { androidx.compose.animation.core.Animatable(0f) }
        val sparks = remember { androidx.compose.runtime.mutableStateListOf<Spark>() }
        var bursts by remember { androidx.compose.runtime.mutableStateOf(listOf<Triple<androidx.compose.ui.geometry.Offset, Color, Long>>()) }
        var now by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
        LaunchedEffect(Unit) { while (true) { androidx.compose.runtime.withFrameMillis { now = it } } }
        val pad = with(density) { 18.dp.toPx() }
        fun wordAt(p: Piece): androidx.compose.ui.geometry.Offset {
            val bx = layout?.takeIf { p.start < it.layoutInput.text.length }?.getBoundingBox(p.start)
            return textPos + androidx.compose.ui.geometry.Offset((bx?.left ?: 0f) + pad, (bx?.top ?: 0f) + pad) - rootPos
        }
        LaunchedEffect(text) {
            delay(600)
            scan.animateTo(1.3f, androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.LinearEasing))
            for (i in ps.indices) {
                lit = i + 1
                glow.snapTo(0f); glow.animateTo(1f, androidx.compose.animation.core.tween(450))
                delay(150)
                fly.snapTo(0f)
                fly.animateTo(1f, androidx.compose.animation.core.tween(950, easing = androidx.compose.animation.core.FastOutSlowInEasing))
                landed = i + 1
                linePos[i]?.let { bursts = bursts + Triple(it, ps[i].part.color, now) }
                Sfx.pop(i + 1); view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                delay(350)
            }
            finding = true
            Reading.done = true
        }
        DkPage {
            Box(Modifier.fillMaxSize().onGloballyPositioned { rootPos = it.positionInRoot() }) {
                Column(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) {}.statusBarsPadding().padding(horizontal = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(70.dp))
                    Text("AI IS READING YOUR IDEA", color = Color(0xFFB9A8D8), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Spacer(Modifier.height(22.dp))
                    // Their words: a light sweeps across, then each part glows with an outline in its colour
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))) {
                        Text(buildAnnotatedString {
                            append(text)
                            ps.take(lit).forEach { p -> addStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold), p.start, p.end) }
                        }, color = Color(0xFFEDE8FA), fontSize = 19.sp, lineHeight = 31.sp, fontFamily = Jakarta, onTextLayout = { layout = it },
                            modifier = Modifier.fillMaxWidth().padding(18.dp).onGloballyPositioned { textPos = it.positionInRoot() - androidx.compose.ui.geometry.Offset(pad, pad) }
                                .drawBehind {
                                    val l = layout ?: return@drawBehind
                                    ps.take(lit).forEachIndexed { i, p ->
                                        if (p.end > l.layoutInput.text.length) return@forEachIndexed
                                        val path = l.getPathForRange(p.start, p.end)
                                        val g = if (i == lit - 1) glow.value else 1f
                                        drawPath(path, p.part.color.copy(alpha = 0.30f * g))
                                        if (i == lit - 1 && landed < lit) {
                                            // the glowing outline while it is being picked up
                                            for (wd in listOf(10f, 6f, 2.5f)) drawPath(path, p.part.color.copy(alpha = (if (wd > 3f) 0.18f else 0.95f) * g),
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(wd * density.density / 2f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                                        }
                                    }
                                })
                        // the reading light
                        Box(Modifier.matchParentSize().drawBehind {
                            val x = size.width * scan.value
                            if (scan.value > -0.25f && scan.value < 1.25f) drawRect(Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0x55FF7AB6), Color(0x99FFFFFF), Color(0x55C084FC), Color.Transparent),
                                startX = x - 90f, endX = x + 90f), topLeft = androidx.compose.ui.geometry.Offset(x - 90f, 0f), size = androidx.compose.ui.geometry.Size(180f, size.height))
                        })
                    }
                    Icon(Icons.Rounded.ArrowDownward, null, tint = V.Pink, modifier = Modifier.padding(vertical = 14.dp).size(22.dp))
                    // What the ad will show: each line slides in as its part lands
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(Color(0x38A855F7), Color(0x1FFF5F9E))))
                        .border(1.dp, Color(0x66FF7AB6), RoundedCornerShape(22.dp)).onGloballyPositioned { cardPos = it.positionInRoot() - rootPos }
                        .padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Your ad will show", color = Color(0xFFE8D8FF), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        ps.forEachIndexed { i, p ->
                            Box(Modifier.onGloballyPositioned { linePos[i] = it.positionInRoot() - rootPos }) {
                                if (i < landed) Line(p.part.icon, p.part.color, p.line)
                                else if (i < lit) Spacer(Modifier.height(30.dp))
                            }
                        }
                        val shop = Store.state.brand.name
                        if (finding && shop.isNotBlank() && ps.none { it.part == Part.SHOP }) Line(Icons.Rounded.Storefront, Color(0xFF4FD1FF), shop)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = Color(0xFF9C93B6), strokeWidth = 2.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(if (finding) "Finding the right look…" else "Understanding your words…", color = Color(0xFF9C93B6), fontSize = 14.sp)
                        }
                    }
                }
                // The chip flying down in an arc, with sparkles behind it
                val p = ps.getOrNull(lit - 1)
                if (p != null && landed < lit && fly.value > 0f) {
                    val from = wordAt(p)
                    val to = linePos[lit - 1] ?: (cardPos + androidx.compose.ui.geometry.Offset(pad, pad * 2))
                    val k = fly.value
                    val x = from.x + (to.x - from.x) * k
                    val y = from.y + (to.y - from.y) * k - kotlin.math.sin(k * Math.PI).toFloat() * with(density) { 60.dp.toPx() }
                    LaunchedEffect((k * 20).toInt()) { if (k < 0.97f) sparks.add(Spark(x + with(density) { 20.dp.toPx() } * kotlin.random.Random.nextFloat() * 2, y + with(density) { 14.dp.toPx() }, p.part.color, now, kotlin.random.Random.nextFloat() - 0.5f)) }
                    Chip(p.line, ai = true, Modifier.offset { androidx.compose.ui.unit.IntOffset(x.toInt(), y.toInt()) }
                        .graphicsLayer { val sc = 1f + 0.25f * kotlin.math.sin(k * Math.PI).toFloat(); scaleX = sc; scaleY = sc; rotationZ = -6f * kotlin.math.sin(k * Math.PI).toFloat() }
                        .shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = p.part.color, spotColor = p.part.color), onRemove = null)
                }
                // Sparkles and landing bursts
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    sparks.removeAll { now - it.born > 520 }
                    sparks.forEach { sp ->
                        val age = ((now - sp.born) / 520f).coerceIn(0f, 1f)
                        drawCircle(sp.c.copy(alpha = 1f - age), (5f - 3f * age) * density.density / 2f,
                            androidx.compose.ui.geometry.Offset(sp.x + sp.dx * 30f * age, sp.y + 40f * age))
                    }
                    bursts.forEach { (o, c, t0) ->
                        val age = ((now - t0) / 450f).coerceIn(0f, 1f)
                        if (age < 1f) drawCircle(c.copy(alpha = 1f - age), (12f + 40f * age) * density.density / 2f,
                            o + androidx.compose.ui.geometry.Offset(15f * density.density, 15f * density.density), style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f * density.density))
                    }
                }
            }
        }
    }
}

@Composable
private fun Line(icon: ImageVector, c: Color, t: String) {
    val st = remember { androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(st, enter = fadeIn() + androidx.compose.animation.scaleIn(androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 500f), initialScale = 0.85f) + slideInVertically { -it / 2 }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = c, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(t, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
