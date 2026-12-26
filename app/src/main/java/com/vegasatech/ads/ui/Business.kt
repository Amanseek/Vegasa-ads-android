package com.vegasatech.ads.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.work.Reminders

/** "Your business": the card, the plan, reminders and help. Opened from the initials on Home. */
@Composable
fun BusinessScreen(asTab: Boolean = false) {
    val s = Store.state
    val ctx = LocalContext.current
    val plan = when (s.plan) { "pro" -> "Pro"; "business" -> "Business"; else -> "Free" }
    val left = Ui.aiLeft
    DkPage {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = if (asTab) 130.dp else 40.dp)) {
            if (asTab) Column(Modifier.statusBarsPadding().padding(start = 22.dp, top = 14.dp)) {
                GlowTitle("Your ", "business", "", androidx.compose.ui.text.TextStyle(fontFamily = Jakarta, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp))
            } else DkTop({ Ui.back() })
            // The business card
            GlowCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp).fillMaxWidth().enterUp(0), strong = true) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(58) { Ui.go(Route.EditBusiness) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.brand.name.ifBlank { "Your business" }, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOf(s.brand.type, s.brand.city).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Add your details" },
                            color = V.Muted, fontSize = 12.5.sp, maxLines = 2)
                        if (s.brand.rating.isNotBlank()) Text("★ ${s.brand.rating} on Google", color = Color(0xFF4ADE80), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("Edit", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.12f)).press { Ui.go(Route.EditBusiness) }.padding(horizontal = 12.dp, vertical = 8.dp))
                }
            }
            // The plan: free, active, ending soon or expired (dates come from Google Play through our server)
            PlanCard(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).enterUp(1))
            ChoiceRow("Brand kit", "your logo, colours and name on every ad", modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).enterUp(2),
                lead = { IconBox(Icons.Rounded.Palette, bg = Color(0x33C9B8FF)) }) { Ui.go(Route.BrandKit) }
            ChoiceRow("What customers say", "turn a happy message or review into an ad", modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).enterUp(2),
                lead = { IconBox(Icons.Rounded.Star, bg = Color(0x33FFB547)) }) { Ui.go(Route.Reviews) }
            // What the AI knows about the business
            ChoiceRow("Help AI know your business", if (s.brand.factList.isEmpty()) "a few quick questions, much better ads" else "AI knows ${s.brand.factList.size} things · add more or change them",
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).enterUp(2), lead = { IconBox(Icons.Rounded.AutoAwesome, bg = Color(0x33FF3D8B)) }) { Ui.go(Route.Learn) }
            Spacer(Modifier.height(22.dp))
            SectionLabel("More")
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                ChoiceRow("Festival calendar", "make festival ads early", modifier = Modifier.enterUp(2), lead = { IconBox(Icons.Rounded.CalendarMonth) }) { Ui.go(Route.Festivals) }
                ChoiceRow("Daily reminders", "every morning at about 9", modifier = Modifier.enterUp(3), lead = { IconBox(Icons.Rounded.Schedule) },
                    trailing = { DkToggle(s.daily) { on -> toggleDaily(ctx, on) } }) { toggleDaily(ctx, !s.daily) }
                ChoiceRow("Festival reminders", "7 days, 3 days and on the day", modifier = Modifier.enterUp(4), lead = { IconBox(Icons.Rounded.NotificationsNone) },
                    trailing = { DkToggle(s.fest) { on -> toggleFest(ctx, on) } }) { toggleFest(ctx, !s.fest) }
                ChoiceRow("Little sounds", "pops and sparkles when you tap", modifier = Modifier.enterUp(5), lead = { IconBox(Icons.Rounded.VolumeUp) },
                    trailing = { DkToggle(s.sounds) { on -> Store.update { it.copy(sounds = on) } } }) { Store.update { it.copy(sounds = !s.sounds) } }
                ChoiceRow("Language", "for the words on your ads", modifier = Modifier.enterUp(6), lead = { IconBox(Icons.Rounded.Language) }) { Ui.sheet = Sheet.Lang }
                ChoiceRow("Help", "answers to common questions", modifier = Modifier.enterUp(7), lead = { IconBox(Icons.Rounded.HelpOutline) }) { Ui.go(Route.Help) }
                ChoiceRow("Contact us", "email us, we reply in a day", modifier = Modifier.enterUp(8), lead = { IconBox(Icons.Rounded.MailOutline) }) { Ui.go(Route.Support) }
                ChoiceRow("Share Jingle", "send it to a friend who has a business", modifier = Modifier.enterUp(9), lead = { IconBox(Icons.Rounded.Share) }) { Grow.shareApp(ctx) }
                ChoiceRow("Rate Jingle", "tell others what you think on Play Store", modifier = Modifier.enterUp(10), lead = { IconBox(Icons.Rounded.StarOutline) }) { Grow.rateInPlay(ctx) }
                ChoiceRow("About and privacy", "version, privacy, terms", modifier = Modifier.enterUp(11), lead = { IconBox(Icons.Rounded.Info) }) { Ui.go(Route.About) }
            }
        }
    }
}

private fun toggleDaily(ctx: android.content.Context, on: Boolean) {
    if (on) Ui.askNotify { ok -> if (ok) { Store.update { it.copy(daily = true) }; Reminders.syncDaily(ctx) } else Ui.toast("Allow notifications to get reminders") }
    else { Store.update { it.copy(daily = false) }; Reminders.syncDaily(ctx) }
}

private fun toggleFest(ctx: android.content.Context, on: Boolean) {
    if (on) Ui.askNotify { ok -> if (ok) { Store.update { it.copy(fest = true) }; Reminders.syncDaily(ctx) } else Ui.toast("Allow notifications to get reminders") }
    else { Store.update { it.copy(fest = false) }; Reminders.syncDaily(ctx) }
}


/** The plan card. It changes by itself: Free, Active (renews on…), Ends in N days (auto-renew off) or Expired. */
@Composable
fun PlanCard(modifier: Modifier = Modifier) {
    val s = Store.state
    val now = System.currentTimeMillis()
    val day = 86_400_000L
    val date = { t: Long -> java.text.SimpleDateFormat("d MMM yyyy", java.util.Locale.ENGLISH).format(t) }
    val name = { p: String -> if (p == "business") "Business" else "Pro" }
    val paidName = name(s.plan.takeIf { it != "free" } ?: s.paidPlan)
    data class Look(val title: String, val badge: String, val badgeBg: Color, val badgeInk: Color, val line: String, val button: String, val tint: Color?, val glow: Boolean)
    val daysLeft = if (s.paidUntil > now) ((s.paidUntil - now + day - 1) / day).toInt() else 0
    val look = when {
        s.plan != "free" && s.paidUntil > now && !s.renews && daysLeft <= 7 ->
            Look("$paidName plan", "Ends in $daysLeft day" + (if (daysLeft == 1) "" else "s"), Color(0xFFFFB547), Color(0xFF3A2300), "Ends on ${date(s.paidUntil)}. Auto-renew is off.", "Keep $paidName", Color(0xFFFFB547), false)
        s.plan != "free" -> Look("$paidName plan", "● Active", Color(0xFF7CF5B0), Color(0xFF0B2E1C),
            when { s.paidUntil <= 0 -> "All features on"; s.renews -> "Renews on ${date(s.paidUntil)}"; else -> "Ends on ${date(s.paidUntil)}" },
            if (s.plan == "pro") "Go Business" else "Manage", null, true)
        s.paidPlan.isNotBlank() && s.paidUntil in 1 until now && now - s.paidUntil < 60 * day ->
            Look("${name(s.paidPlan)} plan", "Expired", Color(0xFFFF8A8A), Color(0xFF3B0B0B), "Ended on ${date(s.paidUntil)}. You're on Free now. Your ads are safe.", "Renew ${name(s.paidPlan)}", Color(0xFFFF6B6B), false)
        else -> Look("Free plan", "Free", Color.Transparent, Color(0xFFCFCADB), "Pro gives 30 ads and 6 Premium videos a month, with no Vegasa mark.", "See Pro plans", null, false)
    }
    val shape = RoundedCornerShape(22.dp)
    Column(modifier.fillMaxWidth().then(if (look.glow) Modifier.glowEdge(radius = 22.dp) else Modifier).clip(shape)
        .background(look.tint?.copy(alpha = 0.08f) ?: Color(0xF0100C18))
        .then(if (look.glow) Modifier else Modifier.border(1.dp, look.tint?.copy(alpha = 0.4f) ?: Color.White.copy(alpha = 0.1f), shape)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(look.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
            Text(look.badge, color = look.badgeInk, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(look.badgeBg)
                .then(if (look.badgeBg == Color.Transparent) Modifier.border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(99.dp)) else Modifier).padding(horizontal = 10.dp, vertical = 4.dp))
        }
        Text(look.line, color = Color(0xFFCFCADB), fontSize = 13.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s.plan != "free") GhostButton("Manage", Modifier.weight(1f).height(44.dp)) { Ui.go(Route.Plans) }
            WhiteButton(look.button, Modifier.weight(1.3f).height(44.dp)) { Ui.go(Route.Plans) }
        }
    }
}
