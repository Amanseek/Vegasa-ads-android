package com.vegasatech.ads.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Brand
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.render.AdRenderer
import com.vegasatech.ads.render.Media
import com.vegasatech.ads.work.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BrandScreen() {
    val s = Store.state
    val ctx = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
        item { PageHero("store", tr("kitH"), tr("kitS")) { BizCard() } }

        // Logo + colours
        item {
            Section(tr("yourLogo"), tr("logoHint")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(78.dp).shadow(8.dp, RoundedCornerShape(22.dp)).clip(RoundedCornerShape(22.dp)).background(Color(0xFFF7F3FF))
                        .press {
                            Ui.pickPhoto { path ->
                                Ui.scope.launch {
                                    val logo = withContext(Dispatchers.IO) {
                                        val b = AdRenderer.photo(path, 512)
                                        b?.let { Media.keepBitmap(ctx, it, "logo") }
                                    }
                                    if (logo != null) {
                                        val theme = withContext(Dispatchers.Default) { Media.themeFromLogo(logo) }
                                        Store.update { it.copy(brand = it.brand.copy(logo = logo), theme = theme) }
                                        Ui.toast("Logo added. Colours picked from it ✨")
                                    }
                                }
                            }
                        }, contentAlignment = Alignment.Center) {
                        val logo = remember(s.brand.logo, s.theme) { AdRenderer.photo(s.brand.logo, 300) }
                        if (logo != null) androidx.compose.foundation.Image(logo.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon3D("palette", 34.dp); Text("Add", style = Type.label) }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Colours", style = Type.label)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val (a, b) = V.accent()
                            listOf(a, b).forEach { c -> Box(Modifier.size(34.dp).shadow(4.dp, CircleShape).clip(CircleShape).background(c).border(3.dp, Color.White, CircleShape)) }
                        }
                        if (s.theme != null) Text(tr("resetCol"), color = V.Pink, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.padding(top = 8.dp).press { Store.update { it.copy(theme = null) } })
                    }
                }
            }
        }

        // Details
        item {
            Section(tr("details"), tr("detailsS")) {
                Field("store", tr("bizName"), s.brand.name) { v -> Store.brand { it.copy(name = v.take(40)) } }
                Field("tag", tr("bizType"), s.brand.type) { v -> Store.brand { it.copy(type = v.take(40)) } }
                Field("phone", tr("phone"), s.brand.phone, KeyboardType.Phone) { v -> Store.brand { it.copy(phone = v.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(15)) } }
                Field("pin", tr("city"), s.brand.city) { v -> Store.brand { it.copy(city = v.take(30)) } }
                Spacer(Modifier.height(6.dp))
                Text(tr("promoting"), style = Type.label)
                Spacer(Modifier.height(8.dp))
            }
        }
        item { CategoryRow() }

        // Language
        item { Section(tr("language"), tr("langS")) { LangGrid() } }

        // Plan
        item {
            Section(tr("planH"), tr("planS")) {
                val plan = when (s.plan) { "pro" -> "Pro"; "business" -> "Business"; else -> "Free" }
                LinkRow(if (s.plan == "free") "sprout" else "gem", "$plan plan", "See Pro and Business") { Ui.go(Route.Plans) }
            }
        }

        // Reminders
        item {
            Section(tr("notifH"), tr("notifS")) {
                ToggleRow("sun", tr("dailyN"), "Every morning at about 9", s.daily) { on ->
                    if (on) Ui.askNotify { ok ->
                        if (ok) { Store.update { it.copy(daily = true) }; Reminders.syncDaily(ctx) } else Ui.toast("Allow notifications to get reminders")
                    } else { Store.update { it.copy(daily = false) }; Reminders.syncDaily(ctx) }
                }
                ToggleRow("bell", tr("festN"), "7 days, 3 days and on the day", s.fest) { on ->
                    if (on) Ui.askNotify { ok ->
                        if (ok) { Store.update { it.copy(fest = true) }; Reminders.syncDaily(ctx) } else Ui.toast("Allow notifications to get reminders")
                    } else { Store.update { it.copy(fest = false) }; Reminders.syncDaily(ctx) }
                }
            }
        }

        // Help and app info
        item {
            Section("Help and support", "We're here for you") {
                LinkRow("bulb", "Help center", "Answers to common questions") { Ui.go(Route.Help) }
                LinkRow("phone", "Contact support", "Email or report a problem") { Ui.go(Route.Support) }
                LinkRow("memo", "Privacy policy", "How your data is kept") { Links.open(ctx, Links.PRIVACY) }
                LinkRow("check", "Terms of use", null) { Links.open(ctx, Links.TERMS) }
                LinkRow("globe", "About Vegasa Ads", "Version and licences") { Ui.go(Route.About) }
                Spacer(Modifier.height(6.dp))
                Text("Clear my data", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    modifier = Modifier.press { confirmClear = true }.padding(vertical = 10.dp))
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all your data?") },
            text = { Text("This deletes every ad, photo, logo and setting from this phone. This can't be undone.") },
            confirmButton = {
                TextButton({
                    confirmClear = false
                    Reminders.cancelAll(ctx); Store.clearAll(ctx); Ui.stack.clear(); Ui.tab = 0
                    Ui.toast("All your data was removed")
                }) { Text("Delete everything", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ confirmClear = false }) { Text("Cancel", color = V.Ink2) } },
        )
    }
}

/** Live business card with a moving shine. */
@Composable
private fun BizCard() {
    val s = Store.state
    val shine = shineOffset()
    Box(
        Modifier.fillMaxWidth().height(150.dp).tilt()
            .shadow(20.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1B1530), Color(0xFF3B1E6E))))
            .padding(18.dp),
    ) {
        Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.18f), Color.Transparent),
            start = Offset(shine * 900f, 0f), end = Offset(shine * 900f + 300f, 500f))))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(52) {}
            Spacer(Modifier.width(12.dp))
            Column {
                Text(s.brand.name.ifBlank { "Your Business" }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(s.brand.type.ifBlank { tr("bizType") }, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, maxLines = 1)
            }
        }
        Row(Modifier.align(Alignment.BottomStart), verticalAlignment = Alignment.CenterVertically) {
            Text("📞 " + s.brand.phone.ifBlank { "—" }, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(14.dp))
            Text("📍 " + s.brand.city.ifBlank { "—" }, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(tr("onEvery"), color = V.Gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomEnd))
    }
}

@Composable
fun Section(title: String, sub: String?, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Column {
            Text(title, style = Type.h2)
            if (sub != null) Text(sub, style = Type.small)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun Field(icon: String, label: String, value: String, kb: KeyboardType = KeyboardType.Text, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        leadingIcon = { Icon3D(icon, 26.dp) },
        keyboardOptions = KeyboardOptions(keyboardType = kb),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Pink, unfocusedBorderColor = V.Line, focusedLabelColor = V.Pink),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
    )
}

@Suppress("unused")
private fun Brand.isEmpty() = name.isBlank() && phone.isBlank()
