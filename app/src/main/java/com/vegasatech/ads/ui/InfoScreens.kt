package com.vegasatech.ads.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.vegasatech.ads.data.Billing
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.text.withLink
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.BuildConfig
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.work.Reminders

object Links {
    const val PRIVACY = "https://vegasatech.in/privacy"
    const val TERMS = "https://vegasatech.in/terms"
    const val SITE = "https://vegasatech.in"
    const val EMAIL = "ai@vegasatech.in"

    fun open(ctx: Context, url: String) {
        if (runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isFailure)
            Ui.toast("Open $url in your browser")
    }

    fun email(ctx: Context, subject: String, body: String) {
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(EMAIL)); putExtra(Intent.EXTRA_SUBJECT, subject); putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { ctx.startActivity(i) }.isFailure) Ui.toast("No email app found. Write to $EMAIL")
    }

    fun deviceInfo() = "App ${BuildConfig.VERSION_NAME} · Android ${Build.VERSION.RELEASE} · ${Build.MANUFACTURER} ${Build.MODEL}"
}

@Composable
fun SubPage(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().background(V.Bg)) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp))) {
            Mesh(Modifier.matchParentSize())
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 10.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).glass(22.dp).press { Ui.back() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Text(title, color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) { content() }
    }
}

// ---------------- Help center ----------------

private val FAQ = listOf(
    "How do I make an ad?" to "Tap “Make my ad” or the pink + button. Pick Video, Post, Square, Story or Flyer. Your ad is ready in a few seconds. You can change any word after that.",
    "How do I change the words?" to "Open the ad and tap the big line or the sticker on the ad. Or type in the box below it, like “make text bigger”, “add 20% off”, “change colour” or “title: Diwali Sale”.",
    "Can I speak instead of typing?" to "Yes. Tap Speak and talk in Hindi, Punjabi or English. For example: “Meri kapdon ki dukaan hai Pathankot mein, 30% off”.",
    "How do I put my shop photo in the ad?" to "Tap “Snap shop board” on Home, or “Use my photo” inside an ad. We read your shop name and number from the board photo.",
    "How do I send it on WhatsApp?" to "Open the ad and tap Share. WhatsApp opens with your ad ready. Video ads are sent as a short moving video.",
    "Which size should I pick?" to "Video and Story are tall (9:16) for WhatsApp Status and Reels. Post (4:5) and Square (1:1) are for Instagram and Facebook. Flyer is for printing.",
    "Where are my ads saved?" to "In “My ads” inside the app. Tap Save to also keep a copy in your phone gallery, in the “Vegasa Ads” folder.",
    "How do reminders work?" to "Turn them on in Brand. We remind you every morning and before festivals. For a planned post, we remind you at the time you picked so you can post it in one tap.",
    "Is my data safe?" to "Your ads and photos are saved on your phone. When you use the AI, only what it needs is sent to Vegasa Tech. We don't sell your data. You can delete everything any time from Brand → Clear my data.",
    "How do I add voice and music?" to "Open a Video ad. Under the sizes you'll see Voice, Music and Words. Tap ▶ Listen to hear it. The voice and music are added when you share or save the video.",
    "How do I remove “Made with Vegasa Ads”?" to "It goes away on the Pro and Business plans. Go to Brand → Your plan to see them.",
)

@Composable
fun HelpScreen() {
    var open by remember { mutableIntStateOf(-1) }
    SubPage("Help center") {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon3D("bulb", 56.dp); Spacer(Modifier.width(10.dp))
                Column { Text("How can we help?", style = Type.h2); Text("Tap a question to see the answer.", style = Type.small) }
            }
            Spacer(Modifier.height(14.dp))
            FAQ.forEachIndexed { i, (q, a) ->
                val on = open == i
                val r by animateFloatAsState(if (on) 90f else 0f, label = "chev")
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp), pad = 0.dp) {
                    Column(Modifier.press(scaleTo = 0.99f) { open = if (on) -1 else i }.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q, style = Type.h3, modifier = Modifier.weight(1f))
                            Text("›", fontSize = 24.sp, color = V.Pink, modifier = Modifier.rotate(r))
                        }
                        AnimatedVisibility(on, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Text(a, style = Type.body, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            SoftButton("Still need help? Contact us", Modifier.fillMaxWidth(), icon = "phone") { Ui.go(Route.Support) }
        }
    }
}

// ---------------- Support ----------------

@Composable
fun SupportScreen() {
    val ctx = LocalContext.current
    var report by remember { mutableStateOf("") }
    SubPage("Contact support") {
        Column(Modifier.padding(16.dp)) {
            Section("Talk to us", "We usually reply within one working day.") {
                LinkRow("send", "Email us", Links.EMAIL) { Links.email(ctx, "Vegasa Ads help", "\n\n— ${Links.deviceInfo()}") }
            }
            Section("Report a problem", "Tell us what went wrong. We add your phone and app version so we can fix it faster.") {
                OutlinedTextField(
                    report, { report = it.take(1000) }, placeholder = { Text("For example: the video didn't open on WhatsApp", color = V.Muted) },
                    modifier = Modifier.fillMaxWidth().height(130.dp), shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Pink, unfocusedBorderColor = V.Line),
                )
                Spacer(Modifier.height(10.dp))
                GradientButton("Send report", Modifier.fillMaxWidth(), icon = "send") {
                    if (report.isBlank()) Ui.toast("Please write what happened")
                    else { Links.email(ctx, "Vegasa Ads problem report", report + "\n\n— " + Links.deviceInfo()); report = "" }
                }
            }
        }
    }
}

// ---------------- About ----------------

@Composable
fun AboutScreen() {
    val ctx = LocalContext.current
    SubPage("About Vegasa Ads") {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = V.Pink, spotColor = V.Pink).clip(RoundedCornerShape(28.dp)).background(V.ctaBrush()), contentAlignment = Alignment.Center) {
                Icon3D("video", 64.dp)
            }
            Spacer(Modifier.height(10.dp))
            Text("Vegasa Ads", style = Type.h1)
            Text("Version ${BuildConfig.VERSION_NAME}", style = Type.small)
            Text("Made in Pathankot, Punjab by Vegasa Tech", style = Type.small)
            Spacer(Modifier.height(16.dp))
            Section("Your privacy", null) {
                Text("Your ads, photos and logo are saved on this phone. Shop board photos are read on your phone. When you ask the AI for help, only what it needs is sent to Vegasa Tech.", style = Type.body)
                Spacer(Modifier.height(8.dp))
                LinkRow("memo", "Privacy policy", null) { Ui.go(Route.Privacy) }
                LinkRow("check", "Terms of use", null) { Ui.go(Route.Terms) }
            }
            Section("Open-source licences", "Thank you to these projects") {
                listOf(
                    "Fluent Emoji 3D icons" to "© Microsoft Corporation · MIT License",
                    "Jetpack Compose, AndroidX, WorkManager, Palette" to "© The Android Open Source Project · Apache License 2.0",
                    "Kotlin and kotlinx.coroutines" to "© JetBrains · Apache License 2.0",
                    "ML Kit Text Recognition" to "© Google · ML Kit Terms of Service",
                ).forEach { (n, l) ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { Text(n, style = Type.h3.copy(fontSize = 14.sp)); Text(l, style = Type.small) }
                }
            }
        }
    }
}

// ---------------- Plans ----------------
// Google Play subscriptions (data/Billing.kt). No free trial. Yearly is picked first.

private data class PlanCard(val key: String, val product: String, val name: String, val icon: String, val points: List<String>, val popular: Boolean)

private val PLAN_CARDS = listOf(
    PlanCard("pro", Billing.PRO, "Pro", "gem", listOf("No “Made with Vegasa Ads” mark", "30 AI ads every day", "Videos with voice and music", "20 AI pictures every day"), popular = true),
    PlanCard("business", Billing.BIZ, "Business", "rocket", listOf("Everything in Pro", "100 AI ads every day", "40 AI pictures every day", "Your product in new photo settings (coming soon)", "Up to 3 businesses (coming soon)"), popular = false),
)

@Composable
fun PlansScreen() {
    val s = Store.state
    val ctx = LocalContext.current
    var period by remember { mutableStateOf(Billing.current?.second?.takeIf { it.isNotEmpty() } ?: "yearly") }
    LaunchedEffect(Unit) { Billing.refresh() }
    SubPage(tr("planH")) {
        Column(Modifier.padding(16.dp)) {
            val onPlan = when (s.plan) { "pro" -> "You're on Pro"; "business" -> "You're on Business"; else -> "You're on Free · 5 AI ads a day" }
            Text(onPlan, style = Type.h3)
            Spacer(Modifier.height(12.dp))
            // Monthly / 3 months / Yearly
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(V.Surface2).border(1.dp, V.Border, RoundedCornerShape(50)).padding(4.dp)) {
                listOf("monthly" to "Monthly", "quarterly" to "3 months", "yearly" to "Yearly").forEach { (k, label) ->
                    val on = period == k
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(50)).background(if (on) Color.White else Color.Transparent)
                            .then(if (on) Modifier.border(1.dp, V.Border, RoundedCornerShape(50)) else Modifier)
                            .press(scaleTo = 0.96f) { period = k }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, fontSize = 14.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) V.Ink else V.Ink2) }
                }
            }
            Text(
                when (period) { "yearly" -> "Save the most with yearly"; "quarterly" -> "Save a little with 3 months"; else -> "Pay month by month. Cancel any time." },
                color = Color(0xFF0F6E56), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp),
            )
            PLAN_CARDS.forEach { c -> PlanBox(c, period, s.plan) { 
                if (Billing.current?.let { it.first == c.product && it.second == period } == true) { Ui.toast("You're already on this plan"); return@PlanBox }
                val act = ctx.findActivity()
                if (act == null || !Billing.buy(act, c.product, period))
                    Billing.note = "Google Play isn't ready on this phone. Please install the app from the Play Store and try again."
            } }
            Spacer(Modifier.height(14.dp))
            Text("Pay with Google Play: GPay, UPI or card", style = Type.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("Renews by itself. Cancel any time in Google Play.", style = Type.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(
                "Manage my subscription", color = V.Pink, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).press {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Billing.manageUrl(ctx))).setPackage("com.android.vending")) }
                        .onFailure { Ui.toast("Open Play Store → Profile → Payments and subscriptions") }
                }.padding(8.dp),
            )
        }
    }
    Billing.note?.let { msg ->
        AlertDialog(
            onDismissRequest = { Billing.note = null },
            text = { Text(msg, style = Type.body) },
            confirmButton = { TextButton({ Billing.note = null }) { Text("OK", color = V.Pink, fontWeight = FontWeight.Bold) } },
        )
    }
}

@Composable
private fun PlanBox(c: PlanCard, period: String, myPlan: String, onBuy: () -> Unit) {
    val p = Billing.price(c.product, period)
    val mine = myPlan == c.key
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.padding(top = 12.dp).fillMaxWidth()
            .shadow(if (c.popular) 14.dp else 3.dp, shape, ambientColor = V.Pink, spotColor = V.Pink)
            .clip(shape).background(Color.White)
            .border(if (c.popular) 2.dp else 1.dp, if (c.popular) V.Pink else V.Border, shape).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon3D(c.icon, 40.dp); Spacer(Modifier.width(10.dp))
            Text(c.name + if (mine) " · Your plan" else "", style = Type.h2, modifier = Modifier.weight(1f))
            if (c.popular) Text("Most popular", color = Color(0xFF72243E), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFFBEAF0)).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(if (period == "monthly") p.total else p.perMonth, color = V.Ink, fontSize = 30.sp, fontWeight = FontWeight.Black)
            Text(" a month", style = Type.body, modifier = Modifier.padding(bottom = 5.dp))
        }
        Text(
            when (period) {
                "monthly" -> "${p.total} paid every month"
                "quarterly" -> "${p.total} paid every 3 months" + (p.save?.let { " · you save $it" } ?: "")
                else -> "${p.total} paid once a year" + (p.save?.let { " · you save $it" } ?: "")
            }, style = Type.small,
        )
        Spacer(Modifier.height(10.dp))
        c.points.forEach { pt ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Text("✓", color = Color(0xFF1D9E75), fontWeight = FontWeight.Black, fontSize = 15.sp)
                Spacer(Modifier.width(8.dp)); Text(pt, style = Type.body)
            }
        }
        Spacer(Modifier.height(12.dp))
        val label = if (mine && Billing.current?.second == period) "Your plan" else if (mine) "Switch to this" else "Get ${c.name}"
        if (c.popular) GradientButton(label, Modifier.fillMaxWidth(), height = 52.dp, onClick = onBuy)
        else SoftButton(label, Modifier.fillMaxWidth(), onClick = onBuy)
    }
}

private fun Context.findActivity(): android.app.Activity? {
    var c: Context? = this
    while (c is android.content.ContextWrapper) { if (c is android.app.Activity) return c; c = c.baseContext }
    return null
}

// ---------------- Festivals ----------------

@Composable
fun FestivalsScreen() {
    SubPage(tr("festAll")) {
        Column(Modifier.padding(16.dp)) {
            Catalog.festsSorted().forEach { (f, d) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp).shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = Color(f.c2), spotColor = Color(f.c2))
                        .clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(f.c1), Color(f.c2))))
                        .tilt(6f).press { Ui.openEditor(Catalog.festAd(f, d)) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon3D(f.icon, 52.dp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        Text("${f.day} ${f.month} · " + if (d == 0) "Today" else "in $d days", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                    }
                    Text("Make ad →", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

// ---------------- Onboarding ----------------

@Composable
fun Onboarding() {
    val ctx = LocalContext.current
    var step by remember { mutableIntStateOf(Ui.demoOnboardingStep) }
    val s = Store.state
    val finish = {
        Store.update { it.copy(onboarded = true) }
        Reminders.syncDaily(ctx)
    }
    Box(Modifier.fillMaxSize()) {
        Mesh(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            // Brand row
            Row(Modifier.padding(horizontal = 22.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(V.ctaBrush()), contentAlignment = Alignment.Center) { Icon3D("video", 24.dp) }
                Spacer(Modifier.width(10.dp))
                Text("Vegasa Ads", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                if (step < 2) Text("Skip", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.press { step = 2 }.padding(8.dp))
            }
            // Visual
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                AnimatedContent(step, transitionSpec = {
                    (fadeIn() + androidx.compose.animation.scaleIn(initialScale = 0.85f)) togetherWith (fadeOut() + androidx.compose.animation.scaleOut(targetScale = 1.1f))
                }, label = "vis") { st ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        when (st) {
                            0 -> ShowcaseVisual()
                            1 -> CategoryVisual()
                            else -> ReminderVisual()
                        }
                    }
                }
            }
            // Panel
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp))
                    .background(Color.White)
                    .navigationBarsPadding().imePaddingCompat()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                AnimatedContent(step, transitionSpec = {
                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
                }, label = "panel") { st ->
                    Column {
                        when (st) {
                            0 -> {
                                Text(tr("heroTitle"), style = Type.h1.copy(fontSize = 25.sp, lineHeight = 30.sp))
                                Spacer(Modifier.height(4.dp))
                                Text(tr("heroSub"), style = Type.body)
                                Spacer(Modifier.height(20.dp))
                                Text(tr("language").uppercase(), style = Type.label.copy(color = V.Muted))
                                Spacer(Modifier.height(10.dp))
                                LangGrid()
                            }
                            1 -> {
                                Text(tr("promoting"), style = Type.h1.copy(fontSize = 25.sp))
                                Spacer(Modifier.height(16.dp))
                                CategoryGrid()
                                Spacer(Modifier.height(18.dp))
                                OutlinedTextField(
                                    s.brand.name, { v -> Store.brand { it.copy(name = v.take(40)) } }, label = { Text(tr("bizName")) }, singleLine = true,
                                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                                    leadingIcon = { Icon3D("store", 24.dp) },
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Pink, focusedLabelColor = V.Pink, unfocusedBorderColor = V.Line),
                                )
                            }
                            else -> {
                                Text(tr("notifH"), style = Type.h1.copy(fontSize = 25.sp))
                                Spacer(Modifier.height(4.dp))
                                Text("A fresh ad idea every morning, and a nudge before every festival. You can turn this off any time.", style = Type.body)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { i ->
                            val w by androidx.compose.animation.core.animateDpAsState(if (i == step) 22.dp else 8.dp, label = "dot")
                            Box(Modifier.size(w, 8.dp).clip(CircleShape).background(if (i == step) V.Pink else V.Line))
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    GradientButton(if (step < 2) "Continue" else "Turn on reminders", Modifier.weight(1f)) {
                        if (step < 2) step++ else Ui.askNotify { ok -> Store.update { it.copy(daily = ok, fest = ok) }; finish() }
                    }
                }
                if (step == 2) Text("Not now", color = V.Ink2, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().press { Store.update { it.copy(daily = false, fest = false) }; finish() }.padding(top = 12.dp))
                Spacer(Modifier.height(14.dp))
                TermsLine()
            }
        }
    }
}

/** Quiet legal line. Only "Terms" and "Privacy policy" are tappable, and they open pages inside the app. */
@Composable
private fun TermsLine() {
    val link = androidx.compose.ui.text.TextLinkStyles(androidx.compose.ui.text.SpanStyle(color = V.Ink2, fontWeight = FontWeight.SemiBold, textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline))
    val text = androidx.compose.ui.text.buildAnnotatedString {
        append("By continuing you agree to our ")
        withLink(androidx.compose.ui.text.LinkAnnotation.Clickable("terms", link) { Ui.go(Route.Terms) }) { append("Terms") }
        append(" and ")
        withLink(androidx.compose.ui.text.LinkAnnotation.Clickable("privacy", link) { Ui.go(Route.Privacy) }) { append("Privacy policy") }
    }
    Text(text, style = Type.small.copy(fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, color = V.Muted), modifier = Modifier.fillMaxWidth())
}

@Composable
private fun ShowcaseVisual() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AdStack(sampleAds(), width = 124.dp)
        Icon3D("mic", 58.dp, Modifier.align(androidx.compose.ui.BiasAlignment(-0.82f, -0.55f)).floaty(1, 8f, 8f))
        Icon3D("cam", 54.dp, Modifier.align(androidx.compose.ui.BiasAlignment(0.85f, -0.35f)).floaty(2, 9f, 8f))
        Icon3D("rocket", 56.dp, Modifier.align(androidx.compose.ui.BiasAlignment(-0.78f, 0.62f)).floaty(3, 7f, 8f))
        Icon3D("any", 44.dp, Modifier.align(androidx.compose.ui.BiasAlignment(0.8f, 0.7f)).floaty(4, 10f, 10f))
    }
}

@Composable
private fun CategoryVisual() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(150.dp).glass(40.dp).floaty(0, 6f, 6f), contentAlignment = Alignment.Center) { Icon3D(Store.state.brand.cat, 104.dp) }
        val around = listOf("food" to Pair(-0.8f, -0.6f), "salon" to Pair(0.8f, -0.55f), "classes" to Pair(-0.85f, 0.55f), "clinic" to Pair(0.82f, 0.6f), "hotel" to Pair(0f, -0.95f), "event" to Pair(0f, 0.95f))
        around.forEachIndexed { i, (k, p) ->
            Box(Modifier.align(androidx.compose.ui.BiasAlignment(p.first, p.second)).size(58.dp).glass(18.dp).floaty(i + 1, 7f, 8f), contentAlignment = Alignment.Center) { Icon3D(k, 38.dp) }
        }
    }
}

@Composable
private fun ReminderVisual() {
    Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon3D("bell", 120.dp, Modifier.floaty(0, 8f, 10f))
        Spacer(Modifier.height(14.dp))
        NotifMock("sun", "Your ad for today is ready", "New stock arrived — tap to share on WhatsApp", 1)
        Spacer(Modifier.height(12.dp))
        NotifMock("lohri", "Lohri is in 3 days", "Make your Lohri ad now and share it early", 2)
    }
}

/** Looks like a real Android notification. */
@Composable
private fun NotifMock(icon: String, title: String, body: String, phase: Int) {
    Column(
        Modifier.fillMaxWidth().floaty(phase, 4f, 0f)
            .shadow(16.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.94f))
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(18.dp).clip(CircleShape).background(V.ctaBrush()), contentAlignment = Alignment.Center) {
                Text("V", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(6.dp))
            Text("Vegasa Ads", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = V.Ink2)
            Text("  ·  now", fontSize = 12.sp, color = V.Muted)
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = V.Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(body, color = V.Ink2, fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(10.dp))
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(V.Surface2), contentAlignment = Alignment.Center) { Icon3D(icon, 30.dp) }
        }
    }
}

/** All business types at once, 4 per row. Neutral cards; colour only on the chosen one. */
@Composable
fun CategoryGrid() {
    val s = Store.state
    val (accent, _) = V.accent()
    Catalog.CATS.chunked(4).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { c ->
                val on = s.brand.cat == c.key
                val sc by animateFloatAsState(if (on) 1.04f else 1f, androidx.compose.animation.core.spring(dampingRatio = 0.45f), label = "c")
                Column(
                    Modifier.weight(1f).graphicsLayerScale(sc).clip(RoundedCornerShape(16.dp))
                        .background(if (on) accent.copy(alpha = 0.07f) else V.Surface2)
                        .border(if (on) 2.dp else 1.dp, if (on) accent else V.Border, RoundedCornerShape(16.dp))
                        .press { Store.brand { it.copy(cat = c.key) } }.padding(top = 10.dp, bottom = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon3D(c.key, 36.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(c.name, fontSize = 12.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) accent else V.Ink2, maxLines = 1)
                }
            }
        }
    }
}

private fun Modifier.graphicsLayerScale(s: Float) = this.then(Modifier.graphicsLayer { scaleX = s; scaleY = s })
private fun Modifier.imePaddingCompat() = this.then(Modifier.imePadding())
