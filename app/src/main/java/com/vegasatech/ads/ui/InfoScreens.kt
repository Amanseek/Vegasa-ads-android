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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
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
        Row(Modifier.fillMaxWidth().background(V.heroBrush()).statusBarsPadding().padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).press { Ui.back() }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
            }
            Text(title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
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
    "Is my data safe?" to "Your ads, photos and business details stay on your phone. We don't sell your data. You can delete everything any time from Brand → Clear my data.",
    "How do I remove “Made with Vegasa Ads”?" to "It goes away on the Pro and Business plans. Payments are coming soon.",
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
                LinkRow("globe", "Website", "vegasatech.in") { Links.open(ctx, Links.SITE + "/contact") }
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
                Text("Your ads, photos, logo and business details are kept only on this phone. Shop board text is read on your phone too. Nothing is uploaded unless you share it yourself.", style = Type.body)
                Spacer(Modifier.height(8.dp))
                LinkRow("memo", "Privacy policy", null) { Links.open(ctx, Links.PRIVACY) }
                LinkRow("check", "Terms of use", null) { Links.open(ctx, Links.TERMS) }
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

private data class Plan(val key: String, val name: String, val price: String, val icon: String, val points: List<String>, val popular: Boolean = false)

@Composable
fun PlansScreen() {
    val s = Store.state
    var picked by remember { mutableStateOf(if (s.plan == "free") "pro" else s.plan) }
    var soon by remember { mutableStateOf(false) }
    val plans = listOf(
        Plan("free", "Free", "₹0", "sprout", listOf("Unlimited picture ads", "Video ads", "“Made with Vegasa Ads” mark")),
        Plan("pro", "Pro", "₹199/mo", "gem", listOf("No Vegasa mark", "Your logo colours on every ad", "Festival ad packs"), popular = true),
        Plan("business", "Business", "₹499/mo", "rocket", listOf("Everything in Pro", "Up to 3 businesses", "Priority help on WhatsApp")),
    )
    SubPage(tr("planH")) {
        Column(Modifier.padding(16.dp)) {
            Text(tr("planS"), style = Type.body)
            Spacer(Modifier.height(10.dp))
            plans.forEach { p ->
                val on = picked == p.key
                Box(Modifier.padding(vertical = 7.dp)) {
                    Column(
                        Modifier.fillMaxWidth().tilt(5f)
                            .shadow(if (on) 16.dp else 4.dp, RoundedCornerShape(22.dp), ambientColor = V.Pink, spotColor = V.Pink)
                            .clip(RoundedCornerShape(22.dp)).background(Color.White)
                            .border(if (on) 2.5.dp else 1.dp, if (on) V.Pink else V.Line, RoundedCornerShape(22.dp))
                            .press(scaleTo = 0.98f) { picked = p.key }.padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon3D(p.icon, 44.dp); Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name + if (s.plan == p.key) " · Your plan" else "", style = Type.h2)
                                Text(p.price, color = V.Pink, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            }
                            if (p.popular) Text("Most popular", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black,
                                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(V.ctaBrush()).padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        p.points.forEach { Text("✓  $it", style = Type.body) }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            GradientButton(tr("payUpi"), Modifier.fillMaxWidth(), icon = "crown") {
                if (picked == "free") Ui.toast("You're on the Free plan") else soon = true
            }
            Text(tr("upiNote"), style = Type.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }
    if (soon) AlertDialog(
        onDismissRequest = { soon = false },
        title = { Text("Coming soon") },
        text = { Text("You'll soon be able to upgrade with UPI (GPay, PhonePe, Paytm). Nothing has been charged.") },
        confirmButton = { TextButton({ soon = false }) { Text("OK", color = V.Pink, fontWeight = FontWeight.Bold) } },
    )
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
    Box(Modifier.fillMaxSize().background(V.heroBrush())) {
        AnimatedContent(step, transitionSpec = {
            (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
        }, label = "onb") { st ->
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (st) {
                    0 -> {
                        Spacer(Modifier.height(40.dp))
                        Icon3D("video", 150.dp, Modifier.tilt(14f))
                        Spacer(Modifier.height(20.dp))
                        Text("Vegasa Ads", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Black)
                        Text(tr("heroTitle"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Text(tr("heroSub"), color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(26.dp))
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White).padding(16.dp)) {
                            Column { Text(tr("language"), style = Type.h3); Spacer(Modifier.height(8.dp)); LangGrid() }
                        }
                    }
                    1 -> {
                        Spacer(Modifier.height(30.dp))
                        Icon3D("store", 110.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(tr("promoting"), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(18.dp))
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White).padding(vertical = 16.dp)) {
                            Column {
                                CategoryRow()
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    s.brand.name, { v -> Store.brand { it.copy(name = v.take(40)) } }, label = { Text(tr("bizName")) }, singleLine = true,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Pink, focusedLabelColor = V.Pink),
                                )
                                Text("You can change this any time in Brand.", style = Type.small, modifier = Modifier.padding(start = 20.dp, top = 6.dp))
                            }
                        }
                    }
                    else -> {
                        Spacer(Modifier.height(40.dp))
                        Icon3D("bell", 130.dp, Modifier.tilt(14f))
                        Spacer(Modifier.height(14.dp))
                        Text(tr("notifH"), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black)
                        Text("We'll tell you before festivals and give you a fresh ad idea every morning. You can turn this off any time.",
                            color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(30.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { i -> Box(Modifier.size(if (i == st) 22.dp else 8.dp, 8.dp).clip(CircleShape).background(if (i == st) Color.White else Color.White.copy(alpha = 0.4f))) }
                }
                Spacer(Modifier.height(18.dp))
                val finish = {
                    Store.update { it.copy(onboarded = true) }
                    Reminders.syncDaily(ctx)
                }
                Box(
                    Modifier.fillMaxWidth().height(58.dp).shadow(14.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp)).background(Color.White)
                        .press {
                            when (st) {
                                0, 1 -> step = st + 1
                                else -> Ui.askNotify { ok -> Store.update { it.copy(daily = ok, fest = ok) }; finish() }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(if (st < 2) "Next →" else "Turn on reminders", color = V.Pink, fontSize = 18.sp, fontWeight = FontWeight.Black) }
                if (st == 2) Text("Not now", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(14.dp).press { Store.update { it.copy(daily = false, fest = false) }; finish() })
                Spacer(Modifier.height(10.dp))
                Text("By continuing you agree to our Terms and Privacy policy.", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.press { Links.open(ctx, Links.PRIVACY) })
            }
        }
    }
}

@Suppress("unused")
private val unusedPad = PaddingValues(0.dp)
