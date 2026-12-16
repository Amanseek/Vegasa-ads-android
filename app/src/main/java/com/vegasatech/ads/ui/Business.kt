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
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun BusinessScreen() {
    val s = Store.state
    val ctx = LocalContext.current
    val plan = when (s.plan) { "pro" -> "Pro"; "business" -> "Business"; else -> "Free" }
    val left = Ui.aiLeft
    DkPage {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 40.dp)) {
            DkTop({ Ui.back() })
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
            // The plan
            GlassBlock(Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp).enterUp(1)) {
                IconBox(Icons.Rounded.WorkspacePremium, 44.dp, tint = Color(0xFFFFD27A), bg = Color(0x1FFFD27A))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("$plan plan", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(left?.takeIf { it.second < 999 }?.let { "${(it.second - it.first).coerceAtLeast(0)} of ${it.second} AI ads left today" } ?: "AI ads every day", color = V.Muted, fontSize = 12.sp)
                }
                if (s.plan != "business") Text(if (s.plan == "free") "Upgrade" else "See plans", color = V.OnBtn, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).press { Ui.go(Route.Plans) }.padding(horizontal = 13.dp, vertical = 9.dp))
            }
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
                ChoiceRow("About and privacy", "version, privacy, terms", modifier = Modifier.enterUp(9), lead = { IconBox(Icons.Rounded.Info) }) { Ui.go(Route.About) }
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
