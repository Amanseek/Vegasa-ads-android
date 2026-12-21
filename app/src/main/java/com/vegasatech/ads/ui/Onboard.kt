package com.vegasatech.ads.ui

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.LANG_NAMES
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.render.Photos

// ---------- shared pieces of the new look (white, soft pink/purple glows, one AI gradient) ----------

val AiBrush get() = Brush.horizontalGradient(listOf(V.Pink, V.Purple))

/** White page with the two soft glows in the top corners. */
@Composable
fun GlowPage(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(V.Card)) {
        Box(Modifier.offset(x = 200.dp, y = (-140).dp).size(340.dp).background(Brush.radialGradient(listOf(V.Pink.copy(alpha = 0.18f), Color.Transparent)), CircleShape))
        Box(Modifier.offset(x = (-160).dp, y = 40.dp).size(320.dp).background(Brush.radialGradient(listOf(V.Purple.copy(alpha = 0.14f), Color.Transparent)), CircleShape))
        content()
    }
}

/** Round back button, progress in [steps] parts, and "Skip". */
@Composable
fun StepTop(done: Int, steps: Int = 3, onBack: () -> Unit, onSkip: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(V.Card).border(1.dp, V.Border, CircleShape).press(onClick = onBack), contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(steps) { i ->
                Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).then(
                    if (i < done) Modifier.background(AiBrush) else Modifier.background(Color(0xFFECECF2))))
            }
        }
        Spacer(Modifier.width(12.dp))
        Text("Skip", color = if (onSkip != null) Color(0xFF9590A8) else Color.Transparent, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.press { onSkip?.invoke() }.padding(4.dp))
    }
}

/** Two-line title; the second line in the AI colours. */
@Composable
fun TwoToneTitle(first: String, second: String, size: Int = 28) {
    Text(buildAnnotatedString {
        append(first); append("\n")
        withStyle(SpanStyle(brush = AiBrush)) { append(second) }
    }, color = V.Ink, fontSize = size.sp, lineHeight = (size * 1.1).sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp)
}

@Composable
fun AiButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.testTag(text).fillMaxWidth().height(58.dp)
            .then(if (enabled) Modifier.shadow(18.dp, RoundedCornerShape(18.dp), ambientColor = V.Purple, spotColor = V.Purple) else Modifier)
            .clip(RoundedCornerShape(18.dp))
            .then(if (enabled) Modifier.background(AiBrush) else Modifier.background(Color(0xFF1B1824)))
            .press(scaleTo = 0.97f) { if (enabled) onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = if (enabled) Color.White else Color(0xFF6E6A7E), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, color = if (enabled) Color.White else Color(0xFF6E6A7E), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DarkButton(text: String, modifier: Modifier = Modifier, arrow: Boolean = true, onClick: () -> Unit) {
    Box(modifier.testTag(text).fillMaxWidth().height(58.dp).clip(RoundedCornerShape(20.dp)).background(V.Btn).press(scaleTo = 0.97f, onClick = onClick), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text, color = V.OnBtn, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            if (arrow) { Spacer(Modifier.width(8.dp)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = V.OnBtn, modifier = Modifier.size(19.dp)) }
        }
    }
}

// ---------- the setup flow ----------

@Composable
fun Onboarding() {
    // One straight path: Welcome, what the ad is for, 1-3 questions, what to make. Then the ads are made in front of them.
    var page by remember { mutableIntStateOf(Ui.demoOnboardingStep.coerceIn(0, 3)) }
    var qi by remember { mutableIntStateOf(0) }
    LightStatusBar()
    fun toKind() { page = 3 }
    AnimatedContent(page * 10 + qi, transitionSpec = {
        if (targetState > initialState) (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
        else (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
    }, label = "setup") { key ->
        val p = key / 10; val i = key % 10
        when (p) {
            0 -> Welcome { page = 1 }
            1 -> FirstAsk(onBack = { page = 0 }) { qi = 0; if (FirstRun.questions.isEmpty()) toKind() else page = 2 }
            2 -> FirstQuestion(i, onBack = { if (i > 0) qi = i - 1 else page = 1 }) {
                if (i + 1 < FirstRun.questions.size) qi = i + 1 else toKind()
            }
            else -> { val c = LocalContext.current
                ChooseScreen(FirstRun.text.trim(), onBack = { if (FirstRun.questions.isEmpty()) page = 1 else { qi = FirstRun.questions.size - 1; page = 2 } }) { FirstRun.make(c) } }
        }
    }
    androidx.activity.compose.BackHandler(enabled = page > 0) {
        when {
            page == 2 && qi > 0 -> qi--
            page == 3 && FirstRun.questions.isNotEmpty() -> { qi = FirstRun.questions.size - 1; page = 2 }
            page == 3 -> page = 1
            else -> page--
        }
    }
}

// ---------- Page 1: Welcome ----------

private data class Sample(val cat: String, val n: Int, val tag: String, val title: String, val name: String, val fest: String? = null)

private val WALL = listOf(
    listOf(Sample("shop", 0, "NEW", "Winter collection is here", "Gupta Cloth House"), Sample("food", 0, "₹199", "South Indian thali", "Sharma Dhaba"),
        Sample("", 0, "HAPPY", "Lohri", "Gupta Cloth House", fest = "lohri"), Sample("event", 1, "SAT 8 PM", "Riya turns 18!", "Birthday bash")),
    listOf(Sample("salon", 0, "30% OFF", "Bridal glow package", "Glow Salon"), Sample("", 0, "2027", "New Year party", "College fest", fest = "newyear"),
        Sample("hotel", 0, "20% OFF", "Christmas long weekend", "The Cozy Nest"), Sample("any", 0, "TRENDING", "Shop the season", "@shopwithpriya")),
    listOf(Sample("clinic", 1, "FREE", "Health check-up Sunday", "Care Clinic"), Sample("classes", 0, "ADMISSIONS", "Board exam batch", "Bright Classes"),
        Sample("shop", 1, "SALE", "End of season sale", "Gupta Cloth House"), Sample("food", 1, "TODAY", "Chaat corner open", "Sharma Dhaba")),
)
private val CARD_H = listOf(150, 190, 170, 200)

@Composable
private fun Welcome(onStart: () -> Unit) {
    var langOpen by remember { mutableStateOf(false) }
    val s = Store.state
    val t = rememberInfiniteTransition(label = "wall")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart), label = "v")
    val setH = (CARD_H.sum() + 9 * CARD_H.size).dp
    Box(Modifier.fillMaxSize().background(V.Card)) {
        // The moving wall of AI-made ads
        Box(Modifier.fillMaxWidth().height(470.dp).clip(RoundedCornerShape(0.dp))) {
            Row(
                Modifier.requiredWidth(440.dp).wrapContentHeight(Alignment.Top, unbounded = true).align(Alignment.TopCenter).offset(y = (-40).dp).rotate(-8f),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                WALL.forEachIndexed { c, col ->
                    val up = c != 1
                    Column(Modifier.weight(1f).requiredHeight(setH * 2).graphicsLayer {
                        val px = setH.toPx()
                        translationY = if (up) -px * v else -px * (1f - v)
                    }) {
                        repeat(2) { col.forEachIndexed { i, smp -> MiniAd(smp, CARD_H[i].dp); Spacer(Modifier.height(9.dp)) } }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(130.dp).background(Brush.verticalGradient(0f to V.Bg, 0.45f to V.Bg, 1f to V.Bg.copy(alpha = 0f))))
            Box(Modifier.fillMaxWidth().height(230.dp).align(Alignment.BottomCenter)
                .background(Brush.verticalGradient(0f to V.Bg.copy(alpha = 0f), 0.6f to V.Bg.copy(alpha = 0.9f), 1f to V.Bg)))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(painterResource(com.vegasatech.ads.R.drawable.logo_mark), "Jingle", Modifier.size(34.dp))
                Spacer(Modifier.width(9.dp))
                Text("Jingle", color = V.Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                Text((LANG_NAMES[s.lang] ?: "English") + "  ▾", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xCC17141F)).border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                        .press { langOpen = true }.padding(horizontal = 13.dp, vertical = 7.dp))
            }
            Spacer(Modifier.weight(1f))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(Modifier.shadow(12.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.92f))
                    .border(1.dp, Color.White, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(6.dp))
                    Text("Every ad here was made by AI", color = V.Purple, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Column(Modifier.padding(horizontal = 26.dp).padding(top = 22.dp)) {
                Text(buildAnnotatedString {
                    append("Posts, reels\nand ads that\n")
                    withStyle(SpanStyle(brush = AiBrush)) { append("look expensive.") }
                }, color = V.Ink, fontSize = 34.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp)
                Spacer(Modifier.height(12.dp))
                Text("Just say what you want. AI writes it, designs it and adds music.", color = Color(0xFF55556A), fontSize = 15.sp, lineHeight = 21.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Tick("Free to start"); Tick("Any Indian language")
                }
            }
            Spacer(Modifier.height(26.dp))
            AiButton("Make my first ad", Modifier.padding(horizontal = 22.dp), onClick = onStart)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().padding(horizontal = 30.dp)) { TermsLineNew() }
            Spacer(Modifier.height(14.dp))
        }
    }
    if (langOpen) AlertDialog(
        onDismissRequest = { langOpen = false },
        title = { Text(tr("language")) },
        text = { Column { LangGrid { langOpen = false } } },
        confirmButton = { TextButton({ langOpen = false }) { Text("OK", color = V.Ink, fontWeight = FontWeight.Bold) } },
    )
}

@Composable
private fun Tick(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Check, null, tint = V.Ink, modifier = Modifier.size(15.dp)); Spacer(Modifier.width(4.dp))
        Text(text, color = Color(0xFFDCD8E6), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TermsLineNew() {
    val link = androidx.compose.ui.text.TextLinkStyles(SpanStyle(color = V.Ink2, fontWeight = FontWeight.SemiBold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
    val text = buildAnnotatedString {
        append("By continuing you agree to our ")
        withLink(androidx.compose.ui.text.LinkAnnotation.Clickable("terms", link) { Ui.go(Route.Terms) }) { append("Terms") }
        append(" and ")
        withLink(androidx.compose.ui.text.LinkAnnotation.Clickable("privacy", link) { Ui.go(Route.Privacy) }) { append("Privacy policy") }
    }
    Text(text, style = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, color = V.Muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center), modifier = Modifier.fillMaxWidth())
}

/** A small finished-looking ad made of a built-in photo and a few words (for the welcome wall and samples). */
@Composable
private fun MiniAd(smp: Sample, h: Dp) {
    val res = smp.fest?.let { f -> Photos.fest(f)?.let { Photos.resIdOf(it) } } ?: Photos.resId(smp.cat, smp.n)
    Box(Modifier.fillMaxWidth().height(h).shadow(8.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val thumb = remember(res) {
            runCatching {
                val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeResource(ctx.resources, res, o)
                var ss = 1; while (o.outWidth / (ss * 2) >= 360) ss *= 2
                android.graphics.BitmapFactory.decodeResource(ctx.resources, res, android.graphics.BitmapFactory.Options().apply { inSampleSize = ss })?.asImageBitmap()
            }.getOrNull()
        }
        if (thumb != null) Image(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Image(painterResource(res), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
        Text(smp.name, color = V.Ink, fontSize = 7.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
            modifier = Modifier.padding(6.dp).clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha = 0.95f)).padding(horizontal = 5.dp, vertical = 2.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(8.dp)) {
            Text(smp.tag, color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(V.Pink).padding(horizontal = 5.dp, vertical = 1.dp))
            Spacer(Modifier.height(3.dp))
            Text(smp.title, color = Color.White, fontSize = 13.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

// ---------- Page 2: What will you make first? ----------

private data class Kind(val key: String, val title: String, val sub: String)

@Composable
private fun MakeChoice(onBack: () -> Unit, onNext: () -> Unit) {
    val s = Store.state
    val pick = s.brand.kind
    fun choose(k: String) = Store.brand { it.copy(kind = k) }
    GlowPage {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            StepTop(done = 1, onBack = onBack)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(6.dp))
                Box(Modifier.padding(horizontal = 4.dp)) { TwoToneTitle("What will you", "make first?", 28) }
                Spacer(Modifier.height(8.dp))
                Text("AI will set things up for you. You can make everything later.", color = Color(0xFFB4AFC4), fontSize = 14.sp, lineHeight = 20.sp,
                    modifier = Modifier.padding(horizontal = 4.dp))
                Spacer(Modifier.height(16.dp))
                // Wide: business, with three tiny real ads fanned out
                ChoiceCard(pick == "business", Modifier.fillMaxWidth().height(158.dp), wide = true, onClick = { choose("business") }) {
                    Column(Modifier.padding(16.dp).width(168.dp)) {
                        IconChip(Icons.Rounded.Storefront, Color(0xFF331A28), V.Pink)
                        Spacer(Modifier.height(8.dp))
                        Text("Ads for my business", color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Shop, cafe, salon, clinic, hotel", color = Color(0xFFB4AFC4), fontSize = 12.sp, lineHeight = 16.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Sales · new stock · events", color = V.Lilac, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(Modifier.align(Alignment.CenterEnd).padding(end = 6.dp, top = 22.dp).width(150.dp).fillMaxHeight()) {
                        Fan(Sample("food", 0, "₹199", "Thali special", ""), Modifier.align(Alignment.CenterStart).offset(y = 6.dp).size(62.dp, 104.dp).rotate(-8f))
                        Fan(Sample("salon", 0, "30% OFF", "Bridal glow", ""), Modifier.align(Alignment.CenterEnd).offset(x = (-4).dp, y = 6.dp).size(62.dp, 104.dp).rotate(8f))
                        Fan(Sample("shop", 0, "NEW", "Winter collection", ""), Modifier.align(Alignment.Center).size(72.dp, 118.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PhotoChoice(pick == "instagram", "any", 0, null, "My Instagram", "Page, online store, creator", Modifier.weight(1f), insta = true) { choose("instagram") }
                    PhotoChoice(pick == "party", "event", 1, null, "Party or event", "Birthday, college fest, wedding", Modifier.weight(1f), tag = "SAT · 8 PM") { choose("party") }
                }
                Spacer(Modifier.height(12.dp))
                ChoiceCard(pick == "festival", Modifier.fillMaxWidth().height(96.dp), wide = true, onClick = { choose("festival") }) {
                    Photos.fest("newyear")?.let { Photos.resIdOf(it) }?.let { r ->
                        Image(painterResource(r), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                    Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0.3f to V.Bg, 0.55f to V.Bg.copy(alpha = 0.75f), 0.85f to Color.Transparent)))
                    Column(Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp)) {
                        Text("Festival wishes", color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Diwali, Lohri, Eid, New Year", color = Color(0xFFB4AFC4), fontSize = 12.sp)
                        Spacer(Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.vegasatech.ads.data.Catalog.festsSorted().take(2).forEach { (f, d) ->
                                Text("${f.name} in $d days", color = V.Pink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF331A28)).padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            DarkButton("Continue", Modifier.padding(horizontal = 20.dp, vertical = 14.dp), onClick = onNext)
        }
    }
}

@Composable
private fun IconChip(icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color, fg: Color) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ChoiceCard(on: Boolean, modifier: Modifier, wide: Boolean = false, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier.then(if (on) Modifier.shadow(16.dp, shape, ambientColor = V.Purple, spotColor = V.Purple) else Modifier.shadow(2.dp, shape))
            .clip(shape)
            .background(if (on) Brush.linearGradient(listOf(V.Pink.copy(alpha = 0.16f), V.Purple.copy(alpha = 0.16f))) else Brush.linearGradient(listOf(Color(0xFF1B1824), Color(0xFF16131E))))
            .border(if (on) 2.5.dp else 1.dp, if (on) AiBrush else Brush.linearGradient(listOf(Color(0xFF2A2633), Color(0xFF2A2633))), shape)
            .press(scaleTo = 0.98f, onClick = onClick),
    ) {
        content()
        Box(
            Modifier.align(Alignment.TopEnd).padding(12.dp).size(26.dp).clip(CircleShape)
                .then(if (on) Modifier.background(AiBrush) else Modifier.background(Color.Black.copy(alpha = 0.35f)).border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
    }
}

@Composable
private fun PhotoChoice(on: Boolean, cat: String, n: Int, fest: String?, title: String, sub: String, modifier: Modifier,
                        insta: Boolean = false, tag: String? = null, onClick: () -> Unit) {
    ChoiceCard(on, modifier.height(188.dp), onClick = onClick) {
        Image(painterResource(Photos.resId(cat, n)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.25f to Color.Transparent, 0.62f to V.Bg.copy(alpha = 0.92f), 0.78f to V.Bg)))
        if (tag != null) Text(tag, color = V.Ink, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 12.dp, end = 44.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.9f)).padding(horizontal = 7.dp, vertical = 3.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            if (insta) Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Brush.linearGradient(listOf(Color(0xFFF9CE34), Color(0xFFEE2A7B), Color(0xFF6228D7)))),
                contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PhotoCamera, null, tint = Color.White, modifier = Modifier.size(19.dp)) }
            else IconChip(Icons.Rounded.Celebration, Color(0xFF2E2414), Color(0xFFC98A00))
            Spacer(Modifier.height(8.dp))
            Text(title, color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
            Text(sub, color = Color(0xFFB4AFC4), fontSize = 11.5.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun Fan(smp: Sample, modifier: Modifier) {
    Box(modifier.shadow(8.dp, RoundedCornerShape(10.dp)).clip(RoundedCornerShape(10.dp)).border(2.dp, Color.White, RoundedCornerShape(10.dp))) {
        Image(painterResource(Photos.resId(smp.cat, smp.n)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
        Column(Modifier.align(Alignment.BottomStart).padding(5.dp)) {
            Text(smp.tag, color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(V.Pink).padding(horizontal = 3.dp))
            Text(smp.title, color = Color.White, fontSize = 9.sp, lineHeight = 10.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
