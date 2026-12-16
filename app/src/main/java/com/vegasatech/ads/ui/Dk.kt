package com.vegasatech.ads.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * The dark, premium look shared by every page: a near-black page with a soft pink and purple glow at the top,
 * big white titles, calm rows you tick, a white main button, and the pink-purple gradient only where the AI works.
 */

/** The page: dark, with the soft glow at the top. */
@Composable
fun DkPage(modifier: Modifier = Modifier, glow: Float = 1f, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(V.Bg)) {
        AuroraBackground(strength = glow)   // drifting colour glows and sparkles (Fx.kt)
        content()
    }
}

/** Top row: back (or close), optional step bars, optional things on the right. */
@Composable
fun DkTop(onBack: (() -> Unit)?, step: Int = 0, steps: Int = 0, close: Boolean = false, right: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(V.Glass).press(scaleTo = 0.9f, onClick = onBack), contentAlignment = Alignment.Center) {
                Icon(if (close) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack, if (close) "Close" else "Back", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
        }
        if (steps > 0) StepBars(step, steps, Modifier.weight(1f)) else Spacer(Modifier.weight(1f))
        right()
    }
}

/** Thin bars that fill as you go. */
@Composable
fun StepBars(step: Int, steps: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(steps) { k ->
            val c by animateColorAsState(if (k < step) Color.White else Color.White.copy(alpha = 0.14f), tween(400), label = "bar")
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(c))
        }
    }
}

/** The big question at the top of a page, with an optional small line under it. */
@Composable
fun DkTitle(text: String, sub: String? = null, modifier: Modifier = Modifier, size: Int = 30, glow: String? = null) {
    Column(modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
        val st = androidx.compose.ui.text.TextStyle(fontSize = size.sp, lineHeight = (size * 1.12f).sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp, fontFamily = Jakarta)
        val at = if (glow.isNullOrEmpty()) -1 else text.indexOf(glow)
        if (at >= 0) GlowTitle(text.substring(0, at), glow!!, text.substring(at + glow.length), st)   // one word in rainbow letters
        else Text(text, color = Color.White, style = st)
        if (sub != null) Text(sub, color = V.Muted, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

/** A small rounded square with a line icon. */
@Composable
fun IconBox(icon: ImageVector, size: Dp = 46.dp, tint: Color = Color.White, bg: Color = V.Glass, circle: Boolean = false) {
    Box(Modifier.size(size).clip(if (circle) CircleShape else RoundedCornerShape(size * 0.3f)).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.46f))
    }
}

/** The tick circle on a choice. */
@Composable
fun TickCircle(on: Boolean) {
    val s by animateFloatAsState(if (on) 1f else 0.6f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "tick")
    Box(Modifier.size(24.dp).clip(CircleShape).then(if (on) Modifier.background(Color.White) else Modifier.border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)),
        contentAlignment = Alignment.Center) {
        if (on) Icon(Icons.Rounded.Check, null, tint = V.OnBtn, modifier = Modifier.size(15.dp * s))
    }
}

/**
 * One choice in a list. [selected] null = a link row with an arrow instead of a tick.
 * [suggested] adds "✦ Suggested" in lilac before the small line.
 */
@Composable
fun ChoiceRow(
    title: String, sub: String? = null, selected: Boolean? = null, suggested: Boolean = false, modifier: Modifier = Modifier,
    titleColor: Color = Color.White, lead: (@Composable () -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit,
) {
    val on = selected == true
    val bg by animateColorAsState(if (on) Color.White.copy(alpha = 0.09f) else Color.Transparent, tween(250), label = "rowBg")
    val line by animateColorAsState(if (on) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.08f), tween(250), label = "rowLine")
    Row(
        modifier.testTag(title).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).border(1.dp, line, RoundedCornerShape(18.dp))
            .press(scaleTo = 0.98f, onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (lead != null) { lead(); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = titleColor, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (sub != null || suggested) Text(
                (if (suggested) "✦ Suggested" + (if (!sub.isNullOrBlank()) " · " else "") else "") + (sub ?: ""),
                color = if (suggested) V.Lilac else V.Muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        when {
            trailing != null -> trailing()
            selected != null -> TickCircle(on)
            else -> Icon(Icons.Rounded.ChevronRight, null, tint = Color.White.copy(alpha = 0.35f), modifier = Modifier.size(20.dp))
        }
    }
}

/** The main button: white with dark words. */
@Composable
fun WhiteButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier.testTag(text).height(58.dp).alpha(if (enabled) 1f else 0.35f).clip(RoundedCornerShape(999.dp)).background(V.Btn).then(if (enabled) Modifier.sheen() else Modifier).press(enabled = enabled, scaleTo = 0.97f, onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = V.OnBtn, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = V.OnBtn, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}

/** The second button: see-through with white words. */
@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, color: Color = Color.White, onClick: () -> Unit) {
    Row(
        modifier.testTag(text).height(58.dp).clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp)).press(scaleTo = 0.97f, onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** The AI button: the pink-purple gradient with a moving shine. Only for "AI, make it". */
@Composable
fun AiGlowButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val shine = shineOffset()
    Box(
        modifier.testTag(text).height(58.dp).alpha(if (enabled) 1f else 0.4f)
            .shadow(if (enabled) 18.dp else 0.dp, RoundedCornerShape(20.dp), ambientColor = V.Pink, spotColor = V.Purple)
            .clip(RoundedCornerShape(20.dp)).background(AiBrush).drawWithContentShine(shine)
            .press(enabled = enabled, scaleTo = 0.97f) { Sfx.pop(); onClick() },
        contentAlignment = Alignment.Center,
    ) { Text("✦  $text", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
}

/** Buttons stuck to the bottom of the page, over a soft fade. */
@Composable
fun BoxScope.DkFooter(content: @Composable RowScope.() -> Unit) {
    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        .background(Brush.verticalGradient(listOf(V.Bg.copy(alpha = 0f), V.Bg.copy(alpha = 0.94f), V.Bg)))) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

/** A small pill: white when picked, see-through otherwise. [ai] adds the lilac ✦. */
@Composable
fun DkChip(text: String, on: Boolean = false, ai: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (on) Color.White else Color.White.copy(alpha = 0.07f), tween(200), label = "chip")
    Row(
        modifier.clip(RoundedCornerShape(13.dp)).background(bg).then(if (on) Modifier else Modifier.border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(13.dp)))
            .press(scaleTo = 0.94f, onClick = onClick).padding(horizontal = 13.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ai) { Text("✦ ", color = if (on) V.Purple else V.Lilac, fontSize = 12.5.sp, fontWeight = FontWeight.Bold) }
        Text(text, color = if (on) V.OnBtn else Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** On/off switch in the app colours. */
@Composable
fun DkToggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val x by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 500f), label = "tg")
    Box(Modifier.width(46.dp).height(28.dp).clip(RoundedCornerShape(14.dp))
        .background(if (on) AiBrush else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.18f))))
        .press(scaleTo = 0.94f) { onChange(!on) }) {
        Box(Modifier.padding(start = (3 + 18 * x).dp, top = 3.dp).size(22.dp).clip(CircleShape).background(Color.White))
    }
}

/** Small capital words above a group of rows. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = modifier.padding(horizontal = 22.dp))
}

/** A lifted card with the soft pink-purple glass look (business card, plan, the Home question). */
@Composable
fun GlowCard(modifier: Modifier = Modifier, strong: Boolean = false, content: @Composable () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(V.Pink.copy(alpha = if (strong) 0.26f else 0.20f), V.Purple.copy(alpha = if (strong) 0.26f else 0.20f), Color(0xFF4FD1FF).copy(alpha = 0.08f))))
            .border(1.dp, Color.White.copy(alpha = if (strong) 0.22f else 0.13f), RoundedCornerShape(26.dp)),
    ) { content() }
}

/** A soft glass row or block with no tick (toggles, info). */
@Composable
fun GlassBlock(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.05f)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
}

/** Sound bars that move while a track plays. */
@Composable
fun SoundBars(modifier: Modifier = Modifier, playing: Boolean = true) {
    val calm = LocalMotion.current.calm
    val t = if (playing && !calm) rememberInfiniteTransition(label = "bars").animateFloat(0f, 6.283f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "b").value else 1f
    Canvas(modifier.width(34.dp).height(20.dp)) {
        val n = 7; val w = size.width / (n * 2f)
        for (i in 0 until n) {
            val h = size.height * (0.25f + 0.75f * ((kotlin.math.sin(t + i * 0.9f) + 1f) / 2f))
            drawRoundRect(Brush.verticalGradient(listOf(V.Pink, V.Purple)), topLeft = Offset(i * w * 2, (size.height - h) / 2),
                size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2))
        }
    }
}
