package com.vegasatech.ads.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Brain
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.work.Reminders
import com.vegasatech.ads.data.Backend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Msg(val me: Boolean, val text: String)

@Composable
fun EditorScreen(id: String) {
    val ctx = LocalContext.current
    val ad = Store.ad(id) ?: run { Box(Modifier.fillMaxSize().background(Color(0xFF120E24))); return }
    val history = remember(id) { mutableStateListOf<Ad>() }
    val msgs = remember(id) { mutableStateListOf(Msg(false, "Tap a word on the ad, or tell me what to change. Try “make text bigger” or “add 20% off”.")) }
    var input by remember { mutableStateOf("") }
    var bump by remember { mutableIntStateOf(0) }
    var edit by remember { mutableStateOf<String?>(null) } // "title" | "badge" | "sub"
    var confirmDelete by remember { mutableStateOf(false) }
    var words by remember { mutableStateOf(false) }
    val chat = rememberScrollState()

    fun change(next: Ad, reply: String? = null) {
        history.add(ad); if (history.size > 30) history.removeAt(0)
        Store.keep(next); bump++
        reply?.let { msgs.add(Msg(false, it)) }
    }
    /** Long or unusual requests go to the Vegasa AI, which rewrites the ad. */
    fun askAi(request: String?) {
        if (Ui.aiBusy.isNotEmpty()) return
        Ui.aiBusy = "write"
        msgs.add(Msg(false, "✨ Writing…"))
        Ui.scope.launch {
            val st = Store.state
            val own = if (request == null) null else "Change this ad: $request. The ad now says: \"${ad.title}\" / \"${ad.sub}\"" + (if (ad.badge.isNotBlank()) " / sticker \"${ad.badge}\"" else "")
            val r = withContext(Dispatchers.IO) { runCatching { Backend.ideas(st.brand, st.lang, own, more = request == null) } }
            Ui.aiBusy = ""
            msgs.removeAt(msgs.lastIndex)
            r.onSuccess { ideas ->
                val i = ideas.first()
                val fresh = Backend.toAd(i, ad.fmt, ad.pal, st.brand.phone)
                change(ad.copy(title = fresh.title, sub = fresh.sub, badge = fresh.badge.ifBlank { ad.badge }, caption = fresh.caption,
                    cta = fresh.cta, mood = fresh.mood, season = fresh.season, script = ""), if (request == null) "Here's a new idea ✨" else "Done ✨")
            }.onFailure { msgs.add(Msg(false, it.message ?: "Couldn't reach the AI. Please try again.")) }
        }
    }
    fun say(t: String) {
        if (t.isBlank()) return
        msgs.add(Msg(true, t))
        val r = Brain.command(t, ad, Store.state.theme != null)
        r.phone?.let { p -> Store.brand { it.copy(phone = p) } }
        if (r.unknown) askAi(t) else change(r.ad.copy(script = if (r.ad.title != ad.title || r.ad.sub != ad.sub) "" else r.ad.script), r.reply)
    }
    fun picture(kind: String) {
        if (Ui.aiBusy.isNotEmpty()) return
        Ui.aiBusy = kind
        msgs.add(Msg(false, if (kind == "bg") "✨ Making a background picture… (about 20 seconds)" else "✨ Making your photo look professional…"))
        Ui.scope.launch {
            val st = Store.state
            val r = withContext(Dispatchers.IO) { runCatching { if (kind == "bg") Backend.aiBackground(ctx, st.brand, ad) else Backend.improvePhoto(ctx, ad.bg) } }
            Ui.aiBusy = ""
            msgs.removeAt(msgs.lastIndex)
            r.onSuccess { p -> change(ad.copy(bg = p), if (kind == "bg") "Added an AI background ✨" else "Your photo looks better now ✨") }
                .onFailure { msgs.add(Msg(false, it.message ?: "Couldn't reach the AI. Please try again.")) }
        }
    }
    LaunchedEffect(msgs.size) { chat.animateScrollTo(chat.maxValue) }

    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(bump) { if (bump > 0) { pop.snapTo(0.95f); pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 600f)) } }

    Column(Modifier.fillMaxSize().background(Color(0xFF120E24)).statusBarsPadding().imePadding()) {
        // Top bar
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TopIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") { Ui.back() }
            Text(tr("yourAd"), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).padding(start = 6.dp))
            TopIcon(Icons.AutoMirrored.Rounded.Undo, "Undo") {
                if (history.isEmpty()) Ui.toast("Nothing to undo") else { Store.keep(history.removeAt(history.lastIndex)); bump++; msgs.add(Msg(false, "Undone.")) }
            }
            TopIcon(Icons.Rounded.DeleteOutline, "Delete") { confirmDelete = true }
        }
        // Formats
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Fmt.entries.toList()) { f ->
                val on = ad.fmt == f.key
                val label = when (f) { Fmt.VIDEO -> "🎬 " + tr("fVideo"); Fmt.POST -> tr("fPost"); Fmt.SQUARE -> tr("fSquare"); Fmt.STORY -> tr("fStory"); Fmt.FLYER -> tr("fFlyer") }
                Box(
                    Modifier.clip(RoundedCornerShape(50)).background(if (on) Color.White else Color.White.copy(alpha = 0.1f))
                        .press {
                            if (!on) change(ad.copy(fmt = f.key), when (f) {
                                Fmt.STORY -> "Made it tall for WhatsApp status."
                                Fmt.FLYER -> "Ready to print. Save it and take it to any print shop."
                                Fmt.VIDEO -> "It will move when you share it. Tall size for Reels and Status."
                                else -> "Changed to ${f.sizeLabel}."
                            })
                        }.padding(horizontal = 14.dp, vertical = 8.dp),
                ) { Text(label, color = if (on) V.Ink else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            }
        }
        if (ad.fmt == "video") {
            Spacer(Modifier.height(8.dp))
            SoundRow(ad, onWords = { words = true }, onChange = { n, msg -> change(n, msg) })
        }
        Spacer(Modifier.height(10.dp))
        // The ad. Tap top = sticker, middle = big line, bottom = small line.
        Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
            AdPreview(
                ad,
                Modifier.heightIn(max = 520.dp).widthIn(max = 420.dp)
                    .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                    .shadow(26.dp, RoundedCornerShape(18.dp), ambientColor = V.Pink, spotColor = V.Pink)
                    .pointerInput(ad.id) {
                        detectTapGestures { o ->
                            val y = o.y / size.height
                            edit = when {
                                y < 0.3f && y > 0.08f -> "badge"
                                y in 0.45f..0.72f -> "title"
                                y in 0.72f..0.82f -> "sub"
                                else -> null
                            }
                        }
                    },
                scale = 0.55f,
            )
        }
        Spacer(Modifier.height(8.dp))
        // Chat
        Column(
            Modifier.fillMaxWidth().heightIn(max = 120.dp).verticalScroll(chat).padding(horizontal = 16.dp).animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            msgs.takeLast(8).forEach { m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.me) Arrangement.End else Arrangement.Start) {
                    Text(
                        m.text, color = if (m.me) Color.White else V.Ink, fontSize = 14.sp,
                        modifier = Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (m.me) V.Pink else Color.White).padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
        // Suggestions
        LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val sugs = listOf("✨ New idea", "✨ AI background") + (if (ad.bg.isNotBlank()) listOf("✨ Better photo") else emptyList()) +
                listOf("Make text bigger", "Add 20% off", "Change colour", "Use my photo", "Make it Hindi", "Smaller text", "Remove sticker")
            items(sugs) { sug ->
                Text(
                    sug, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sug.startsWith("✨")) V.Pink.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.12f))
                        .press {
                            when (sug) {
                                "Use my photo" -> Ui.pickPhoto { p -> msgs.add(Msg(true, sug)); change(ad.copy(bg = p), "Added your photo to the ad.") }
                                "✨ New idea" -> { msgs.add(Msg(true, "New idea")); askAi(null) }
                                "✨ AI background" -> { msgs.add(Msg(true, "AI background")); picture("bg") }
                                "✨ Better photo" -> { msgs.add(Msg(true, "Make my photo better")); picture("enhance") }
                                else -> say(sug)
                            }
                        }.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
        // Input
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = input, onValueChange = { input = it.take(120) },
                placeholder = { Text(tr("chatPh"), color = V.Muted) },
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp)),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { say(input); input = "" }),
                colors = TextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
            )
            Spacer(Modifier.width(8.dp))
            RoundAction(if (input.isBlank()) Icons.Rounded.Mic else Icons.AutoMirrored.Rounded.Send) {
                if (input.isBlank()) Ui.listen { say(it) } else { say(input); input = "" }
            }
        }
        // Actions
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GradientButton(tr("share"), Modifier.weight(1.6f), height = 64.dp, icon = "send") { Ui.share(ctx, ad, whatsApp = true) }
            ActionTile("cal", tr("schedule"), Modifier.weight(1f)) { Ui.sheet = Sheet.Schedule }
            ActionTile("check", tr("save"), Modifier.weight(1f)) { Ui.save(ctx, ad) }
        }
    }

    if (words) WordsDialog(ad, onClose = { words = false }) { n -> change(n, "Updated the words the voice says.") }

    edit?.let { field ->
        var v by remember(field) { mutableStateOf(when (field) { "badge" -> ad.badge; "sub" -> ad.sub; else -> ad.title }) }
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(when (field) { "badge" -> "Sticker text"; "sub" -> "Small line"; else -> "Big line" }) },
            text = {
                Column {
                    OutlinedTextField(v, { v = it.take(if (field == "badge") 14 else 60) }, singleLine = field == "badge",
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Pink))
                    if (field == "badge") Text("Leave empty to remove the sticker.", style = Type.small, modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = {
                TextButton({
                    val next = when (field) { "badge" -> ad.copy(badge = v.trim()); "sub" -> ad.copy(sub = v.trim()); else -> ad.copy(title = v.trim().ifEmpty { ad.title }) }
                    change(next, if (field == "badge" && v.isBlank()) "Removed the sticker." else "Changed it.")
                    edit = null
                }) { Text("Done", color = V.Pink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ edit = null }) { Text("Cancel", color = V.Ink2) } },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this ad?") },
            text = { Text("It will be removed from your ads on this phone. This can't be undone.") },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    Reminders.cancelPost(ctx, ad.id)
                    Ui.back(); Store.delete(ctx, ad.id); Ui.toast("Ad deleted")
                }) { Text("Delete", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Keep it", color = V.Ink2) } },
        )
    }
}

@Composable
private fun TopIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).press(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = Color.White)
    }
}

@Composable
private fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(Modifier.size(52.dp).clip(CircleShape).background(V.ctaBrush()).press(scaleTo = 0.88f, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White)
    }
}

/** Voice, music and the spoken words, for video ads. */
@Composable
private fun SoundRow(ad: Ad, onWords: () -> Unit, onChange: (Ad, String) -> Unit) {
    val ctx = LocalContext.current
    var listening by remember { mutableStateOf(false) }
    val voiceLabel = if (!ad.voiceOn) "🎙 Voice: off" else if (ad.voiceWho == "man") "🎙 Man's voice" else "🎙 Woman's voice"
    val musicLabel = "🎵 " + (Backend.MUSIC.firstOrNull { it.first == ad.music }?.second ?: "No music")
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            SoundChip(voiceLabel) {
                val n = when { !ad.voiceOn -> ad.copy(voiceOn = true, voiceWho = "woman"); ad.voiceWho == "woman" -> ad.copy(voiceWho = "man"); else -> ad.copy(voiceOn = false) }
                onChange(n, if (!n.voiceOn) "The video will have no voice." else if (n.voiceWho == "man") "A man's voice will read your ad." else "A woman's voice will read your ad.")
            }
        }
        item { SoundChip(musicLabel) { Ui.sheet = Sheet.Music } }
        if (ad.voiceOn) item { SoundChip("📝 Words") { onWords() } }
        if (ad.voiceOn) item {
            SoundChip(if (listening) "… Getting ready" else if (Player.now == "voice") "■ Stop" else "▶ Listen") {
                if (Player.now == "voice") { Player.stop(); return@SoundChip }
                if (listening) return@SoundChip
                listening = true
                Ui.scope.launch {
                    val st = Store.state
                    val r = withContext(Dispatchers.IO) {
                        runCatching {
                            var a = ad
                            if (a.script.isBlank()) { a = a.copy(script = Backend.script(st.brand, a, st.lang)); Store.keep(a) }
                            Backend.voice(ctx, a.script, a.voiceWho, st.lang)
                        }
                    }
                    listening = false
                    r.onSuccess { Player.play(it, "voice") }.onFailure { Ui.toast(it.message ?: "Couldn't make the voice. Please try again.") }
                }
            }
        }
    }
}

@Composable
private fun SoundChip(text: String, onClick: () -> Unit) {
    Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.1f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            .press(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp))
}

/** See and change the words the voice says. */
@Composable
private fun WordsDialog(ad: Ad, onClose: () -> Unit, onSave: (Ad) -> Unit) {
    var v by remember { mutableStateOf(ad.script) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Words the voice says") },
        text = {
            Column {
                OutlinedTextField(v, { v = it.take(600) }, minLines = 4, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Leave empty and the AI will write them when you share.") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Pink))
                Spacer(Modifier.height(8.dp))
                Text(if (busy) "✨ Writing…" else "✨ Write with AI", color = V.Pink, fontWeight = FontWeight.Bold,
                    modifier = Modifier.press {
                        if (busy) return@press
                        busy = true
                        Ui.scope.launch {
                            val st = Store.state
                            val r = withContext(Dispatchers.IO) { runCatching { Backend.script(st.brand, ad, st.lang) } }
                            busy = false
                            r.onSuccess { v = it }.onFailure { Ui.toast(it.message ?: "Couldn't write the words.") }
                        }
                    }.padding(vertical = 6.dp))
            }
        },
        confirmButton = { TextButton({ onSave(ad.copy(script = v.trim())); onClose() }) { Text("Save", color = V.Pink, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClose) { Text("Cancel", color = V.Ink2) } },
    )
}
