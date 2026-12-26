package com.vegasatech.ads.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Report
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.Tale
import com.vegasatech.ads.data.TalePart
import com.vegasatech.ads.data.Tales
import com.vegasatech.ads.render.Media
import com.vegasatech.ads.render.TaleMaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/*
 * Story video screens:
 *  "Your story"  - the AI's lines, each can be changed; style (Auto or one of 3), voice, music; "Make my video".
 *  "Making"      - the steps, a progress bar and a small live picture; they can go back, the video keeps being made.
 *  "Ready"       - the video, "Try another style", change a photo, change words, share or save, "Start again".
 * "Start again": the first time on a video that hasn't been shared or saved it is free and replaces the video;
 * otherwise it is a new video (uses one of the month's videos). The server keeps the monthly count of free ones.
 */
object TaleFlow {
    var writing by mutableStateOf<String?>(null)        // the tale id whose story is being written
    var making by mutableStateOf<String?>(null)          // the tale id whose video is being made
    var step by mutableStateOf(0)                        // 1 voice, 2 photos, 3 putting together
    var progress by mutableStateOf(0f)
    var frame by mutableStateOf<Bitmap?>(null)
    private var job: Job? = null

    private fun newId() = "t" + System.currentTimeMillis().toString(36)

    /** Writes a new story for [offer] (or again for [again]) and opens "Your story". */
    fun start(ctx: Context, offer: String, again: Tale? = null) {
        if (writing != null) return
        Tales.load(ctx)
        val free = again != null && !again.shared && !again.retried
        val id = if (free) again!!.id else newId()
        writing = id
        Ui.stack.removeAll { taleOf(it) == id }
        Ui.go(Route.TaleScript(id))
        Ui.scope.launch {
            val st = Store.state
            val r = withContext(Dispatchers.IO) { runCatching { Backend.storyScript(st.brand, offer, st.lang, "", retry = free, id = id) } }
            writing = null
            r.onSuccess { t ->
                // a free "Start again" replaces the old video (one video, not two)
                if (free) again!!.video.takeIf { it.isNotBlank() }?.let { runCatching { File(it).delete() } }
                Tales.keep(ctx, if (free) t.copy(retried = true) else t)
                Ui.refreshUsage()
            }.onFailure { e ->
                if (e !is Backend.Problem) Report.problem("story script", e)
                Ui.toast((e as? Backend.Problem)?.message ?: "We couldn't write your story just now. Please try again.")
                if (Ui.route == Route.TaleScript(id) && Tales.get(id) == null) Ui.back()
            }
        }
    }

    /** Makes (or makes again) the video for tale [id] and opens the making screen. */
    fun make(ctx: Context, id: String, undo: Tale? = null) {
        val t = Tales.get(id) ?: return
        if (making != null) { Ui.toast("Another story video is being made. Please wait a moment."); return }
        making = id; step = 1; progress = 0f; frame = null
        Ui.stack.removeAll { it is Route.TaleMaking || it is Route.TaleReady }
        Ui.go(Route.TaleMaking(id))
        job = Ui.scope.launch {
            val old = t.video
            val r = runCatching {
                TaleMaker.make(ctx, t, onStep = { s -> Ui.scope.launch { step = s.n } }, onProgress = { p -> Ui.scope.launch { progress = p } },
                    onFrame = { b -> Ui.scope.launch { frame = b } })
            }
            making = null; frame = null
            r.onSuccess { done ->
                if (old.isNotBlank() && old != done.video) runCatching { File(old).delete() }
                Tales.keep(ctx, done.copy(shared = if (old.isNotBlank()) t.shared else false))
                Tales.remember(ctx, done)
                if (Ui.route == Route.TaleMaking(id)) {
                    Ui.stack.removeAll { it is Route.TaleMaking }
                    Ui.go(Route.TaleReady(id))
                } else Ui.toast("Your story video is ready! Find it in Your ads.")
            }.onFailure { e ->
                if (undo != null) Tales.keep(ctx, undo)   // a change that didn't work: keep the video as it was
                if (e is kotlinx.coroutines.CancellationException) return@onFailure
                if (e !is Backend.Problem) Report.problem("story video", e)
                Ui.toast((e as? Backend.Problem)?.message ?: "We couldn't make the video this time. Please try again.")
                if (Ui.route == Route.TaleMaking(id)) Ui.back()
            }
        }
    }

    fun update(ctx: Context, t: Tale) = Tales.keep(ctx, t)

    /** The story video a page belongs to (null for other pages). */
    private fun taleOf(r: Route): String? = when (r) { is Route.TaleScript -> r.id; is Route.TaleMaking -> r.id; is Route.TaleReady -> r.id; else -> null }
}

private val PartIcons = mapOf("hook" to Icons.Rounded.HelpOutline, "pain1" to Icons.Rounded.SentimentDissatisfied, "pain2" to Icons.Rounded.SentimentDissatisfied,
    "turn" to Icons.Rounded.AutoAwesome, "shop" to Icons.Rounded.Storefront, "items" to Icons.Rounded.Restaurant, "offer" to Icons.Rounded.LocalOffer, "cta" to Icons.Rounded.Campaign)
private val PartNames = mapOf("hook" to "HOOK", "pain1" to "PROBLEM", "pain2" to "PROBLEM", "turn" to "THE TURN", "shop" to "YOUR SHOP",
    "items" to "WHAT YOU GET", "offer" to "OFFER", "cta" to "ASK THEM TO")

// ------------------------------------------------------------------ Your story

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaleScriptScreen(id: String) {
    val ctx = LocalContext.current
    val t = Tales.get(id)
    var editing by remember { mutableStateOf<TalePart?>(null) }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() }) {
                if (t != null && TaleFlow.writing == null) Row(Modifier.clip(RoundedCornerShape(99.dp)).press { TaleFlow.start(ctx, t.offer, again = t) }
                    .padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Refresh, null, tint = V.Pink, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(5.dp))
                    Text(if (!t.shared && !t.retried) "New story · free" else "New story", color = V.Pink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (t == null || TaleFlow.writing == id) {
                Column(Modifier.fillMaxWidth().padding(top = 120.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = V.Pink, strokeWidth = 3.dp, modifier = Modifier.size(42.dp))
                    Text("Writing your story…", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta, modifier = Modifier.padding(top = 18.dp))
                    Text("A short story for your ad, in your language", color = V.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
                return@Column
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, bottom = 110.dp)) {
                Text("Your story", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta, modifier = Modifier.padding(top = 10.dp))
                Text("Jingle wrote this for you. Tap any line to change it.", color = V.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
                t.parts.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(16.dp)).background(V.Card).border(1.dp, V.Border, RoundedCornerShape(16.dp))
                        .press(scaleTo = 0.98f) { editing = p }.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(V.Glass), contentAlignment = Alignment.Center) {
                            Icon(PartIcons[p.id] ?: Icons.Rounded.Edit, null, tint = if (p.id == "offer") V.Gold else if (p.id == "cta") V.Green else Color(0xFFFF7AC6), modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(PartNames[p.id] ?: "", color = V.Muted, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                            Text(p.text, color = Color.White, fontSize = 14.5.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
                        }
                        Icon(Icons.Rounded.Edit, "Change", tint = V.Muted, modifier = Modifier.padding(start = 6.dp, top = 6.dp).size(16.dp))
                    }
                }
                if (t.why.isNotBlank()) Text("✦ ${t.why}", color = V.Lilac, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 14.dp))
                Text("STYLE", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    // the AI's own look for this ad (fonts, colours, movement) when it made one, else the style it picked
                    if (t.look.isNotBlank()) DkChip("Made for you", on = t.ownLook, ai = true) { TaleFlow.update(ctx, t.copy(ownLook = true, style = t.aiStyle, music = Tale.MUSIC_FOR[t.aiStyle]!!.first())) }
                    else DkChip("Auto · ${Tale.styleName(t.aiStyle)}", on = t.style == t.aiStyle, ai = true) { TaleFlow.update(ctx, t.copy(style = t.aiStyle, music = Tale.MUSIC_FOR[t.aiStyle]!!.first())) }
                    Tale.STYLES.filter { t.look.isNotBlank() || it.first != t.aiStyle }.forEach { (k, name) ->
                        DkChip(name, on = !t.usesLook && t.style == k) { TaleFlow.update(ctx, t.copy(style = k, ownLook = false, music = Tale.MUSIC_FOR[k]!!.first())) } }
                }
                Text("VOICE AND MUSIC", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Tale.VOICES.forEach { (k, name) -> DkChip(name, on = t.voice == k) { TaleFlow.update(ctx, t.copy(voice = k)) } }
                    val pool = Tale.MUSIC_FOR[t.style] ?: listOf("bollywood")
                    DkChip("♫ " + (trackOf(t.music)?.name ?: "Music") + " · change") {
                        val i = pool.indexOf(t.music); TaleFlow.update(ctx, t.copy(music = pool[(i + 1).mod(pool.size)]))
                    }
                }
            }
        }
        if (t != null && TaleFlow.writing == null) DkFooter {
            WhiteButton("Make my video", Modifier.weight(1f), icon = Icons.Rounded.PlayArrow) { TaleFlow.make(ctx, id) }
        }
    }
    val e = editing
    if (e != null && t != null) {
        var text by remember(e) { mutableStateOf(e.text) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(PartNames[e.id]?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Change", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(text, { text = it.take(140) }, modifier = Modifier.fillMaxWidth(), minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedBorderColor = V.Pink, cursorColor = V.Pink))
            },
            confirmButton = { TextButton({
                val clean = text.trim()
                if (clean.length >= 2) TaleFlow.update(ctx, t.copy(parts = t.parts.map { if (it.id == e.id) it.copy(text = clean) else it }))
                editing = null
            }) { Text("Save", color = V.Pink, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton({ editing = null }) { Text("Cancel", color = V.Ink2) } },
            containerColor = V.Card, titleContentColor = Color.White,
        )
    }
}

// ------------------------------------------------------------------ Making

@Composable
fun TaleMakingScreen(id: String) {
    val t = Tales.get(id)
    val inf = rememberInfiniteTransition(label = "tm")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "spin")
    DkPage {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            DkTop({ Ui.back() })
            Text("Making your", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta, modifier = Modifier.padding(top = 18.dp))
            Text("story video", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta,
                style = androidx.compose.ui.text.TextStyle(brush = Brush.linearGradient(listOf(V.Pink, V.Purple))))
            Spacer(Modifier.height(16.dp))
            val steps = listOf("Wrote your story", "Making the voice", "Picking photos", "Putting it all together")
            steps.forEachIndexed { i, s ->
                val done = i == 0 || TaleFlow.step > i; val now = !done && TaleFlow.step == i && TaleFlow.making == id
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (done) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF7CF5B0), modifier = Modifier.size(20.dp))
                    else if (now) CircularProgressIndicator(color = Color(0xFFFF7AC6), strokeWidth = 2.5.dp, modifier = Modifier.size(18.dp))
                    else Box(Modifier.size(20.dp).clip(CircleShape).border(2.dp, V.Border, CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Text(s, color = if (done || now) Color.White else V.Muted, fontSize = 15.sp)
                }
            }
            Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF221C30))) {
                Box(Modifier.fillMaxWidth(if (TaleFlow.step >= 3) TaleFlow.progress.coerceIn(0.02f, 1f) else 0.06f + 0.1f * TaleFlow.step).height(8.dp).background(Brush.horizontalGradient(listOf(V.Pink, V.Purple))))
            }
            Text(if (TaleFlow.step >= 3) "Almost there" else "This takes about a minute", color = V.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            Box(Modifier.padding(top = 22.dp).align(Alignment.CenterHorizontally).width(170.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(18.dp)).background(V.Card)) {
                val f = TaleFlow.frame
                if (f != null) Image(f.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else t?.photos?.firstOrNull()?.let { PhotoBox(it, Modifier.fillMaxSize()) }
            }
            Text("You can go back. We'll tell you when it's ready.", color = V.Muted, fontSize = 12.5.sp, modifier = Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally))
        }
    }
}

// ------------------------------------------------------------------ Ready

@Composable
fun TaleReadyScreen(id: String) {
    val ctx = LocalContext.current
    val t = Tales.get(id)
    var photoFor by remember { mutableStateOf<Int?>(null) }
    var askAgain by remember { mutableStateOf(false) }
    if (t == null) { LaunchedEffect(Unit) { Ui.back() }; return }
    fun markShared() { if (!t.shared) TaleFlow.update(ctx, t.copy(shared = true)); Grow.won(ctx) }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() }) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(V.Glass).press {
                    val f = File(t.video)
                    Ui.scope.launch {
                        val ok = f.exists() && withContext(Dispatchers.IO) { Media.saveToGallery(ctx, f) }
                        if (ok) { markShared(); Ui.toast("Saved to your gallery (Movies › Jingle)") } else Ui.toast("Couldn't save the video. Please try again.")
                    }
                }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Download, "Save", tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 18.dp, end = 18.dp, bottom = 110.dp)) {
                Text("Your story video", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta, modifier = Modifier.padding(top = 8.dp))
                Box(Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally).fillMaxWidth(0.7f).aspectRatio(9f / 16f).clip(RoundedCornerShape(20.dp)).background(Color.Black)) {
                    if (t.video.isNotBlank() && File(t.video).exists()) androidx.compose.runtime.key(t.video) { VideoPlayer(t.video, Modifier.fillMaxSize()) }
                    else Text("The video isn't on this phone any more. Tap a style below to make it again.", color = V.Muted, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center).padding(20.dp))
                }
                Text("TRY ANOTHER STYLE", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                // all the styles in one row that scrolls sideways; "Made for you" first when the AI made its own look
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (t.look.isNotBlank()) {
                        val on = t.usesLook
                        Column(Modifier.width(112.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color.White else V.Card)
                            .border(1.dp, if (on) Color.White else V.Border, RoundedCornerShape(14.dp))
                            .press { if (!on && TaleFlow.making == null) { TaleFlow.update(ctx, t.copy(ownLook = true, style = t.aiStyle, music = Tale.MUSIC_FOR[t.aiStyle]!!.first())); TaleFlow.make(ctx, id, undo = t) } }
                            .padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("✦ Made for you", color = if (on) V.OnBtn else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(if (on) "This one" else "Free", color = if (on) V.OnBtn.copy(alpha = 0.6f) else V.Muted, fontSize = 11.sp)
                        }
                    }
                    Tale.STYLES.forEach { (k, name) ->
                        val on = !t.usesLook && k == t.style
                        Column(Modifier.width(112.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color.White else V.Card)
                            .border(1.dp, if (on) Color.White else V.Border, RoundedCornerShape(14.dp))
                            .press { if (!on && TaleFlow.making == null) { TaleFlow.update(ctx, t.copy(style = k, ownLook = false, music = Tale.MUSIC_FOR[k]!!.first())); TaleFlow.make(ctx, id, undo = t) } }
                            .padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(name, color = if (on) V.OnBtn else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(if (on) "This one" else "Free", color = if (on) V.OnBtn.copy(alpha = 0.6f) else V.Muted, fontSize = 11.sp)
                        }
                    }
                }
                Text("PHOTOS · TAP ONE TO CHANGE IT", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    t.photos.take(4).forEachIndexed { i, p ->
                        Box(Modifier.width(74.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(12.dp)).press { photoFor = i }) {
                            PhotoBox(p, Modifier.fillMaxSize())
                            Box(Modifier.align(Alignment.BottomEnd).padding(5.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Edit, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton("Change words", Modifier.weight(1f), icon = Icons.Rounded.Edit) { Ui.stack.removeAll { it is Route.TaleScript && it.id == id }; Ui.go(Route.TaleScript(id)) }
                    GhostButton("Start again", Modifier.weight(1f), icon = Icons.Rounded.Refresh) { askAgain = true }
                }
                // the same video straight to Instagram or Facebook (WhatsApp is the big button below)
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((label, ig) in listOf("Instagram" to true, "Facebook" to false)) GhostButton(label, Modifier.weight(1f), icon = Icons.Rounded.Share) {
                        val f = File(t.video)
                        if (!f.exists()) { Ui.toast("Please make the video again first."); return@GhostButton }
                        if (Media.share(ctx, f, Store.state.brand.name, whatsApp = false, instagram = ig, facebook = !ig)) markShared()
                    }
                }
            }
        }
        DkFooter {
            Row(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(999.dp)).background(V.Green).press(scaleTo = 0.97f) {
                val f = File(t.video)
                if (!f.exists()) { Ui.toast("Please make the video again first."); return@press }
                if (Media.share(ctx, f, Store.state.brand.name, whatsApp = true)) markShared()
            }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Share, null, tint = Color(0xFF06301A), modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp))
                Text("Share on WhatsApp", color = Color(0xFF06301A), fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
    val pi = photoFor
    if (pi != null) AlertDialog(
        onDismissRequest = { photoFor = null },
        title = { Text("Change this photo", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                PhotoChoice(Icons.Rounded.PhotoLibrary, "My photo", "Pick one from your gallery") {
                    photoFor = null
                    Ui.pickPhoto { path -> val l = t.photos.toMutableList(); if (pi < l.size) l[pi] = path else l.add(path); TaleFlow.update(ctx, t.copy(photos = l)); TaleFlow.make(ctx, id, undo = t) }
                }
                PhotoChoice(Icons.Rounded.Image, "Another free photo", "A different photo that fits") {
                    photoFor = null
                    Ui.scope.launch {
                        val q = t.queries.getOrNull(pi) ?: t.queries.firstOrNull()
                        val got = withContext(Dispatchers.IO) { runCatching {
                            q?.let { Backend.photoFor(ctx, it, tall = true, n = t.photoN + 1 + pi) } ?: Backend.webPhoto(ctx, Store.state.brand.cat, true, t.photoN + 5 + pi)
                        }.getOrNull() }
                        if (got == null || got in t.photos) { Ui.toast("Couldn't find another photo just now. Try your own photo."); return@launch }
                        val l = t.photos.toMutableList(); if (pi < l.size) l[pi] = got else l.add(got)
                        TaleFlow.update(ctx, t.copy(photos = l, photoN = t.photoN + 1)); TaleFlow.make(ctx, id, undo = t.copy(photoN = t.photoN + 1))
                    }
                }
            }
        },
        confirmButton = { TextButton({ photoFor = null }) { Text("Cancel", color = V.Ink2) } },
        containerColor = V.Card, titleContentColor = Color.White,
    )
    if (askAgain) {
        val free = !t.shared && !t.retried
        val left = Ui.aiLeft?.let { (u, m) -> if (m >= 999) null else (m - u).coerceAtLeast(0) }
        AlertDialog(
            onDismissRequest = { askAgain = false },
            title = { Text("Start again?", fontWeight = FontWeight.Bold) },
            text = { Text(if (free) "Jingle writes a new story and makes a new video. It's free, and it replaces this video."
                else (if (t.shared) "You've already shared or saved this video, so a new one uses 1 of your videos" else "A new story uses 1 of your videos") + (left?.let { " ($it left this month)." } ?: "."),
                color = V.Ink2) },
            confirmButton = { TextButton({ askAgain = false; TaleFlow.start(ctx, t.offer, again = t) }) { Text(if (free) "Start again – free" else "Start again", color = V.Pink, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton({ askAgain = false }) { Text("Keep this one", color = V.Ink2) } },
            containerColor = V.Card, titleContentColor = Color.White,
        )
    }
}

@Composable
private fun PhotoChoice(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(V.Glass).press(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = V.Pink, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp))
        Column { Text(title, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold); Text(sub, color = V.Muted, fontSize = 12.sp) }
    }
}

/** "Your story videos": a small row of the ones made (for My ads). */
@Composable
fun TaleRow() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Tales.load(ctx) }
    val list = Tales.list.filter { it.video.isNotBlank() || TaleFlow.making == it.id }
    if (list.isEmpty()) return
    Text("STORY VIDEOS", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        list.forEach { t ->
            Box(Modifier.width(96.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(14.dp)).background(V.Card)
                .press { if (TaleFlow.making == t.id) Ui.go(Route.TaleMaking(t.id)) else Ui.go(Route.TaleReady(t.id)) }) {
                t.photos.firstOrNull()?.let { PhotoBox(it, Modifier.fillMaxSize()) }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))))
                Text(if (TaleFlow.making == t.id) "Making…" else if (t.usesLook) "Made for you" else Tale.styleName(t.style), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(7.dp))
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(26.dp))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
}

/** The big "Story video" card at the top of "What should we make?". */
@Composable
fun StoryVideoCard(said: String) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF3A1240), Color(0xFF1E1440))))
        .border(1.dp, Color(0xFF6A3FD0), RoundedCornerShape(18.dp))
        .press(scaleTo = 0.98f) {
            val offer = said.trim()
            if (offer.length < 3) { Ui.toast("Type what your ad is about on Home first, like \"Thali only ₹199\"."); return@press }
            TaleFlow.start(ctx, offer)
        }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(V.Pink, V.Purple))), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Story video", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta)
                Spacer(Modifier.width(7.dp))
                Text("NEW", color = Color(0xFF3A2A00), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(V.Gold).padding(horizontal = 6.dp, vertical = 2.dp))
            }
            Text("A short reel that tells a story with voice and music. No photos needed.", color = V.Ink2, fontSize = 12.5.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
