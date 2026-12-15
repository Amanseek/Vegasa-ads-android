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
import com.vegasatech.ads.render.Photos
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.BuildConfig
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.LANG_NAMES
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
    LightStatusBar()
    Column(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp)) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(Color.White).border(1.dp, Color(0xFFECEAF2), CircleShape).press { Ui.back() }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(14.dp))
            val words = title.trim().split(" ")
            Box(Modifier.padding(horizontal = 4.dp)) {
                OneLineTitle(title, 28)
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) { content() }
    }
}

// ---------------- Help center ----------------

private val FAQ = listOf(
    "How do I make an ad?" to "Tap ✦ Create at the bottom. Pick Video ad, Photo post, Status picture, Invite or Festival wish, then say what it is about. Use your own photo, or AI makes 3 pictures for you to pick from.",
    "How do I change the words?" to "Open the ad and tap it, or tap Text at the bottom. You can also tell AI in the box under the ad, like “make it in Hindi” or “add an offer”.",
    "Can I speak instead of typing?" to "Yes. Tap Speak and talk in Hindi, Punjabi or English. For example: “Meri kapdon ki dukaan hai Pathankot mein, 30% off”.",
    "How do I put my shop photo in the ad?" to "Tap ✦ Create → Ad from my photo. Or open any ad and tap Photo at the bottom, then Camera or Gallery.",
    "How do I send it on WhatsApp?" to "Open the ad and tap Next. Pick WhatsApp Status (and any other places) and tap Post. WhatsApp opens with your ad ready. Video ads are sent as a short moving video.",
    "Which size should I pick?" to "You don't need to. AI makes the right size for each place when you post. To change it yourself, open the ad and tap ⋯ → Size.",
    "Where are my ads saved?" to "In “My ads” inside the app. Tap Save to also keep a copy in your phone gallery, in the “Vegasa Ads” folder.",
    "How do reminders work?" to "Turn them on in Brand. We remind you every morning and before festivals. For a planned post, we remind you at the time you picked so you can post it in one tap.",
    "Is my data safe?" to "Your ads and photos are saved on your phone. When you use the AI, only what it needs is sent to Vegasa Tech. We don't sell your data. You can delete everything any time from Brand → Clear my data.",
    "How do I add voice and music?" to "Open a Video ad and tap Sound at the bottom. Pick a voice and music, and tap ▶ Listen to hear it. They are added when you post or save the video.",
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
                DarkButton("Send report", arrow = false) {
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
            Section("Your phone code", "Send this to Vegasa Tech if we ask for it") {
                val code = com.vegasatech.ads.data.Backend.device
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6F5F9)).press {
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("Phone code", code))
                    Ui.toast("Phone code copied")
                }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(code, color = V.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text("Copy", color = V.Purple, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 10.dp))
                }
            }
            Section("Your privacy", null) {
                Text("Your ads, photos and logo are saved on this phone. Shop board photos are read on your phone. When you ask the AI for help, only what it needs is sent to Vegasa Tech.", style = Type.body)
                Spacer(Modifier.height(8.dp))
                LinkRow("memo", "Privacy policy", null) { Ui.go(Route.Privacy) }
                LinkRow("check", "Terms of use", null) { Ui.go(Route.Terms) }
            }
            Section("Open-source licences", "Thank you to these projects") {
                listOf(
                    "3dicons" to "by Vijay Verma · CC0 (public domain)",
                    "Photos" to "Pixabay · Pixabay Content License",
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
            val onPlan = when (s.plan) { "pro" -> "You're on Pro."; "business" -> "You're on Business."; else -> "You're on Free: 5 AI ads a day." }
            Text(onPlan, color = Color(0xFF777777), fontSize = 13.5.sp, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(14.dp))
            // Monthly / 3 months / Yearly
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFF6F5F9)).padding(4.dp)) {
                listOf("monthly" to "Monthly", "quarterly" to "3 months", "yearly" to "Yearly").forEach { (k, label) ->
                    val on = period == k
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (on) Color.White else Color.Transparent)
                            .press(scaleTo = 0.96f) { period = k }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(label, fontSize = 14.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) V.Ink else V.Ink2) }
                }
            }
            Text(
                when (period) { "yearly" -> "Save the most with yearly"; "quarterly" -> "Save a little with 3 months"; else -> "Pay month by month. Cancel any time." },
                color = Color(0xFF1E9E57), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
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
                "Manage my subscription", color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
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
            confirmButton = { TextButton({ Billing.note = null }) { Text("OK", color = V.Ink, fontWeight = FontWeight.Bold) } },
        )
    }
}

@Composable
private fun PlanBox(c: PlanCard, period: String, myPlan: String, onBuy: () -> Unit) {
    val p = Billing.price(c.product, period)
    val mine = myPlan == c.key
    val shape = RoundedCornerShape(22.dp)
    Column(
        Modifier.padding(top = 16.dp).fillMaxWidth()
            .clip(shape).background(Color.White)
            .border(if (c.popular) 2.dp else 1.dp, if (c.popular) V.Ink else Color(0xFFECEAF2), shape).padding(16.dp),
    ) {
        if (c.popular) Text("Most popular", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(bottom = 8.dp).clip(RoundedCornerShape(9.dp)).background(AiBrush).padding(horizontal = 10.dp, vertical = 4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon3D(c.icon, 44.dp); Spacer(Modifier.width(10.dp))
            Text(c.name + if (mine) " · Your plan" else "", color = V.Ink, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text(if (period == "monthly") p.total else p.perMonth, color = V.Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
            Text(" / month", color = Color(0xFF888888), fontSize = 12.sp, modifier = Modifier.padding(bottom = 5.dp))
        }
        Text(
            when (period) {
                "monthly" -> "${p.total} paid every month"
                "quarterly" -> "${p.total} paid every 3 months" + (p.save?.let { " · you save $it" } ?: "")
                else -> "${p.total} paid once a year" + (p.save?.let { " · you save $it" } ?: "")
            }, color = Color(0xFF888888), fontSize = 11.5.sp, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        c.points.forEach { pt ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
                Text("✓", color = Color(0xFF1E9E57), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                Spacer(Modifier.width(8.dp)); Text(pt, color = Color(0xFF3C3850), fontSize = 13.5.sp, lineHeight = 18.sp)
            }
        }
        Spacer(Modifier.height(14.dp))
        val label = if (mine && Billing.current?.second == period) "Your plan" else if (mine) "Switch to this" else "Get ${c.name}"
        if (c.popular) DarkButton(label, arrow = false, onClick = onBuy)
        else Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFF6F5F9)).press(onClick = onBuy), contentAlignment = Alignment.Center) {
            Text(label, color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        }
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
        val list = Catalog.festsSorted()
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text("AI keeps an ad ready for each one.", color = Color(0xFF777777), fontSize = 13.5.sp)
            Spacer(Modifier.height(14.dp))
            val (f0, d0) = list.first()
            PhotoBox(Photos.fest(f0.icon, 0) ?: "", Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(20.dp)).press(scaleTo = 0.98f) { Ui.openEditor(Catalog.festAd(f0, d0)) }) {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.78f))))
                GlassTag("Next up · " + if (d0 == 0) "today" else "in $d0 days", Modifier.padding(10.dp))
                Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                    Text(f0.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${f0.day} ${f0.month} · your ad is ready", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                }
                Text("Open", color = V.Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp))
            }
            Spacer(Modifier.height(6.dp))
            list.drop(1).forEach { (f, d) ->
                Row(Modifier.fillMaxWidth().press(scaleTo = 0.98f) { Ui.openEditor(Catalog.festAd(f, d)) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PhotoBox(Photos.fest(f.icon, 0) ?: "", Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.name, color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text("${f.day} ${f.month} · " + if (d == 1) "tomorrow" else "in $d days", color = Color(0xFF888888), fontSize = 12.sp)
                    }
                    if (d <= 30) Text("✓ Ad ready", color = Color(0xFF1E9E57), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(Color(0xFFE7F9EE)).padding(horizontal = 9.dp, vertical = 5.dp))
                    else Text("✦ Make", color = Color(0xFF6A4CF0), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(Color(0xFFF3EFFF)).padding(horizontal = 9.dp, vertical = 5.dp))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFF2F0F6)))
            }
        }
    }
}

// ---------------- Onboarding ----------------

/** The older setup steps (business type and reminders). Shown after the new Welcome and "What will you make?" pages until those are rebuilt too. */
@Composable
fun LegacySetup(onBack: () -> Unit) {
    val ctx = LocalContext.current
    var step by remember { mutableIntStateOf(1) }
    var langOpen by remember { mutableStateOf(false) }
    val s = Store.state
    val finish = {
        Store.update { it.copy(onboarded = true) }
        Reminders.syncDaily(ctx)
    }
    LightStatusBar()
    androidx.activity.compose.BackHandler(enabled = true) { if (step > 1) step-- else onBack() }
    Column(Modifier.fillMaxSize().background(Color.White).statusBarsPadding().navigationBarsPadding().imePaddingCompat()) {
        // Top: brand + language on page 1, progress afterwards
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step == 0) {
                Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(V.ctaBrush()))
                Spacer(Modifier.width(9.dp))
                Text("Vegasa Ads", color = V.Ink, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                Text((LANG_NAMES[s.lang] ?: "English") + "  ▾", color = V.Ink2, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, V.Border, RoundedCornerShape(50)).press { langOpen = true }
                        .padding(horizontal = 12.dp, vertical = 6.dp))
            } else {
                Box(Modifier.size(40.dp).clip(CircleShape).press { if (step > 1) step-- else onBack() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = V.Ink)
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(V.Border)) {
                    Box(Modifier.fillMaxWidth(step / 2f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(V.Pink))
                }
                Spacer(Modifier.width(16.dp))
            }
        }
        AnimatedContent(step, transitionSpec = {
            (slideInHorizontally { it / 5 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 5 } + fadeOut())
        }, label = "step", modifier = Modifier.weight(1f)) { st ->
            when (st) {
                0 -> Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { SampleAds() }
                    Column(Modifier.padding(horizontal = 26.dp)) {
                        Text(tr("heroTitle"), color = V.Ink, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 32.sp, letterSpacing = (-0.4).sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Real photos, your offer, your phone number. Ready for WhatsApp, Instagram and Facebook.", style = Type.body)
                    }
                }
                1 -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp)) {
                    Text("What's your business?", color = V.Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
                    Spacer(Modifier.height(4.dp))
                    Text("We'll pick photos and ideas that fit.", style = Type.body)
                    Spacer(Modifier.height(16.dp))
                    CategoryGrid()
                    Spacer(Modifier.height(14.dp))
                    OutlinedTextField(
                        s.brand.name, { v -> Store.brand { it.copy(name = v.take(40)) } }, label = { Text(tr("bizName")) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Ink, focusedLabelColor = V.Ink, unfocusedBorderColor = V.Border),
                    )
                    Spacer(Modifier.height(12.dp))
                }
                else -> Column(Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
                    Text("A fresh ad idea every morning", color = V.Ink, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 30.sp, letterSpacing = (-0.3).sp)
                    Spacer(Modifier.height(6.dp))
                    Text("And a reminder before every festival, so you post on time. You can turn this off any time.", style = Type.body)
                    Spacer(Modifier.height(28.dp))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(V.Surface2).padding(16.dp)) {
                        NotifMock("sun", "Your ad for today is ready", "New stock arrived. Tap to share on WhatsApp", 1)
                        Spacer(Modifier.height(10.dp))
                        NotifMock("lohri", "Lohri is in 3 days", "Make your Lohri ad now and share it early", 2)
                    }
                }
            }
        }
        // Bottom button
        Column(Modifier.padding(horizontal = 22.dp, vertical = 14.dp)) {
            val label = when (step) { 0 -> "Get started"; 1 -> "Next"; else -> "Turn on reminders" }
            Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(V.Ink).press {
                when (step) {
                    0 -> step = 1
                    1 -> step = 2
                    else -> Ui.askNotify { ok -> Store.update { it.copy(daily = ok, fest = ok) }; finish() }
                }
            }, contentAlignment = Alignment.Center) { Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            if (step == 2) Text("Not now", color = V.Ink2, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().press { Store.update { it.copy(daily = false, fest = false) }; finish() }.padding(top = 12.dp))
            if (step == 0) { Spacer(Modifier.height(10.dp)); TermsLine() }
        }
    }
    if (langOpen) AlertDialog(
        onDismissRequest = { langOpen = false },
        title = { Text(tr("language")) },
        text = { Column { LangGrid { langOpen = false } } },
        confirmButton = { TextButton({ langOpen = false }) { Text("OK", color = V.Ink, fontWeight = FontWeight.Bold) } },
    )
}

/** Three example ads with real photos, fanned out. */
@Composable
private fun SampleAds() {
    Box(Modifier.size(320.dp, 360.dp)) {
        SampleAd("shop", 0, "30% OFF", "New winter collection", null, Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(150.dp, 270.dp).rotate(-7f))
        SampleAd("clinic", 1, "FREE", "Health check-up this Sunday", null, Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(150.dp, 270.dp).rotate(7f))
        SampleAd("hotel", 0, "20% OFF", "Christmas long weekend", "Book 2 nights · WhatsApp us",
            Modifier.align(Alignment.Center).size(176.dp, 316.dp).floaty(0, 5f, 0f).shadow(22.dp, RoundedCornerShape(18.dp)))
    }
}

@Composable
private fun SampleAd(cat: String, n: Int, tag: String, title: String, sub: String?, modifier: Modifier) {
    Box(modifier.clip(RoundedCornerShape(18.dp))) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.vegasatech.ads.render.Photos.resId(cat, n)), null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.8f))))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(tag, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black,
                modifier = Modifier.clip(RoundedCornerShape(5.dp)).background(V.Pink).padding(horizontal = 6.dp, vertical = 2.dp))
            Spacer(Modifier.height(5.dp))
            Text(title, color = Color.White, fontSize = if (sub != null) 18.sp else 15.sp, fontWeight = FontWeight.ExtraBold, lineHeight = if (sub != null) 20.sp else 17.sp)
            sub?.let { Text(it, color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp)) }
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

/** Business types as photo tiles, 2 per row. Neutral borders; pink only on the chosen one. */
@Composable
fun CategoryGrid() {
    val s = Store.state
    val names = mapOf("shop" to "Clothes or shop", "food" to "Food or restaurant", "hotel" to "Hotel or homestay", "salon" to "Salon or beauty",
        "classes" to "Classes or school", "clinic" to "Clinic or doctor", "event" to "Events or weddings", "any" to "Something else")
    Catalog.CATS.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { c ->
                val on = s.brand.cat == c.key
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(Color.White)
                        .border(if (on) 3.dp else 1.dp, if (on) V.Pink else V.Border, RoundedCornerShape(16.dp))
                        .press(scaleTo = 0.97f) { Store.brand { it.copy(cat = c.key) } },
                ) {
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.vegasatech.ads.render.Photos.resId(c.key, 0)), null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxWidth().height(86.dp))
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(names[c.key] ?: c.name, color = V.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        if (on) Text("✓", color = V.Pink, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

private fun Modifier.graphicsLayerScale(s: Float) = this.then(Modifier.graphicsLayer { scaleX = s; scaleY = s })
private fun Modifier.imePaddingCompat() = this.then(Modifier.imePadding())
