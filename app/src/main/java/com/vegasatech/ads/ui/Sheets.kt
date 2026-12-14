package com.vegasatech.ads.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Brain
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.LANG_GLYPH
import com.vegasatech.ads.data.LANG_NAMES
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.render.Media
import com.vegasatech.ads.work.Reminders
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheets() {
    val sheet = Ui.sheet
    if (sheet == Sheet.None) return
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { Ui.sheet = Sheet.None },
        sheetState = state,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding()) {
            when (sheet) {
                Sheet.Type -> TypeSheet()
                Sheet.Voice -> VoiceSheet()
                Sheet.Schedule -> ScheduleSheet()
                Sheet.Lang -> LangSheet()
                Sheet.Snap -> SnapSheet()
                Sheet.Music -> MusicSheet()
                Sheet.None -> {}
            }
        }
    }
}

@Composable
private fun SheetHead(title: String, sub: String) {
    Text(title, style = Type.h1.copy(fontSize = 24.sp))
    Text(sub, style = Type.body)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun TypeSheet() {
    SheetHead(tr("whatMake"), tr("whatMakeS"))
    val rows = listOf(
        Triple(Fmt.VIDEO, tr("fVideo"), tr("fVideoS")),
        Triple(Fmt.POST, tr("fPost"), tr("fPostS")),
        Triple(Fmt.SQUARE, tr("fSquare"), tr("fSquareS")),
        Triple(Fmt.STORY, tr("fStory"), tr("fStoryS")),
        Triple(Fmt.FLYER, tr("fFlyer"), tr("fFlyerS")),
    )
    rows.forEach { (f, name, sub) ->
        val best = f == Fmt.VIDEO
        Row(
            Modifier.fillMaxWidth().padding(vertical = 5.dp)
                .shadow(if (best) 10.dp else 3.dp, RoundedCornerShape(20.dp), ambientColor = V.Pink, spotColor = V.Pink)
                .clip(RoundedCornerShape(20.dp))
                .background(if (best) Brush.linearGradient(listOf(Color(0xFFFFF0F7), Color(0xFFF1EBFF))) else Brush.linearGradient(listOf(Color.White, Color.White)))
                .border(if (best) 2.dp else 1.dp, if (best) V.Pink else V.Line, RoundedCornerShape(20.dp))
                .press(scaleTo = 0.97f) { Ui.startWithFormat(f) }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon3D(f.icon, 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = Type.h3)
                    if (best) {
                        Spacer(Modifier.width(8.dp))
                        Text(tr("best"), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(V.ctaBrush()).padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                Text(sub, style = Type.small)
                Text(f.sizeLabel, style = Type.small.copy(fontSize = 11.sp, color = V.Purple))
            }
            Text("›", fontSize = 26.sp, color = V.Muted)
        }
    }
}

@Composable
private fun VoiceSheet() {
    SheetHead(tr("voiceH"), tr("voiceS"))
    var text by remember { mutableStateOf("") }
    val calm = LocalMotion.current.calm
    val inf = rememberInfiniteTransition(label = "mic")
    val pulse by inf.animateFloat(1f, 1.12f, infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    fun go(t: String) {
        if (t.isBlank()) { Ui.toast("Tell us a little about your business"); return }
        val h = Brain.understand(t, Ui.nextFmt)   // picks out city, phone and business type on the phone
        Ui.makeWithAi(Ui.nextFmt, own = t, firstStep = h.summary)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(110.dp).graphicsLayer { if (!calm) { scaleX = pulse; scaleY = pulse } }
                .shadow(24.dp, CircleShape, ambientColor = V.Pink, spotColor = V.Pink)
                .clip(CircleShape).background(V.ctaBrush())
                .press(scaleTo = 0.9f) { Ui.listen { heard -> text = heard; go(heard) } },
            contentAlignment = Alignment.Center,
        ) { Icon3D("mic", 64.dp) }
    }
    Spacer(Modifier.height(10.dp))
    Text("Tap the mic and speak", style = Type.small, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(10.dp))
    Text(tr("voiceEx"), style = Type.body.copy(fontSize = 14.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(14.dp)).background(Color(0xFFF7F3FF)).padding(12.dp))
    Spacer(Modifier.height(16.dp))
    Text(tr("orType"), style = Type.label)
    Spacer(Modifier.height(6.dp))
    OutlinedTextField(
        value = text, onValueChange = { text = it.take(200) },
        placeholder = { Text(tr("voicePh"), color = V.Muted) },
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { go(text) }),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Pink, unfocusedBorderColor = V.Line),
    )
    Spacer(Modifier.height(12.dp))
    GradientButton(tr("makeMy"), Modifier.fillMaxWidth()) { go(text) }
}

@Composable
private fun SnapSheet() {
    SheetHead(tr("snap"), "Take a photo of your shop board. We read your shop name and number and put the photo in your ad.")
    val ctx = LocalContext.current
    fun handle(path: String) {
        Ui.sheet = Sheet.None
        Ui.makingPhoto = path
        Ui.makingSteps = listOf(tr("reading"))
        Ui.makingIndex = 0
        Ui.scope.launch {
            val text = runCatching { Media.readText(ctx, path) }.getOrDefault("")
            val (name, phone) = Brain.nameFromBoard(text)
            Store.brand { b -> b.copy(name = name.ifBlank { b.name }, phone = phone ?: b.phone) }
            Ui.makingSteps = emptyList()
            Ui.toast(if (name.isNotBlank()) "Found: $name" + (phone?.let { " · $it" } ?: "") else "Couldn't read the name. Photo added — add your name in Brand.")
            Ui.makingPhoto = path
            Ui.makeWithAi(Ui.nextFmt, own = null, photo = path)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BigChoice("cam", "Take photo", Modifier.weight(1f)) { Ui.takePhoto(::handle) }
        BigChoice("post", "From gallery", Modifier.weight(1f)) { Ui.pickPhoto(::handle) }
    }
}

@Composable
private fun BigChoice(icon: String, text: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.shadow(8.dp, RoundedCornerShape(22.dp), ambientColor = V.Purple, spotColor = V.Purple)
            .clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFFFFF0F7), Color(0xFFF1EBFF))))
            .tilt().press(onClick = onClick).padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon3D(icon, 60.dp)
        Spacer(Modifier.height(8.dp))
        Text(text, style = Type.h3)
    }
}

@Composable
private fun LangSheet() {
    SheetHead(tr("language"), tr("langS"))
    LangGrid { Ui.sheet = Sheet.None }
}

@Composable
fun LangGrid(onPicked: () -> Unit = {}) {
    val s = Store.state
    LANG_NAMES.entries.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 5.dp)) {
            row.forEach { (k, n) ->
                val on = s.lang == k
                val (accent, _) = V.accent()
                Row(
                    Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (on) accent.copy(alpha = 0.07f) else Color.White)
                        .border(if (on) 2.dp else 1.dp, if (on) accent else V.Border, RoundedCornerShape(16.dp))
                        .press { Store.update { it.copy(lang = k) }; onPicked() }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(if (on) accent.copy(alpha = 0.14f) else V.Surface2), contentAlignment = Alignment.Center) {
                        Text(LANG_GLYPH[k] ?: "", fontWeight = FontWeight.ExtraBold, color = if (on) accent else V.Ink2, fontSize = 15.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(n, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = V.Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    if (on) Box(Modifier.size(20.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                        Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleSheet() {
    val ctx = LocalContext.current
    val id = (Ui.route as? Route.Editor)?.id
    val ad: Ad? = id?.let { Store.ad(it) }
    if (ad == null) { Text("Open an ad first.", style = Type.body); return }
    SheetHead(tr("schedH"), tr("schedS"))
    val places = listOf("WhatsApp Status", "Instagram", "Facebook")
    var picked by remember { mutableStateOf(setOf("WhatsApp Status")) }
    var at by remember {
        mutableLongStateOf(Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 10); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis)
    }
    Text(tr("where"), style = Type.label)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        places.forEach { p -> Pill(p, p in picked) { picked = if (p in picked) picked - p else picked + p } }
    }
    Spacer(Modifier.height(16.dp))
    val cal = Calendar.getInstance().apply { timeInMillis = at }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f)) {
            Text(tr("day"), style = Type.label); Spacer(Modifier.height(6.dp))
            SoftButton(SimpleDateFormat("EEE, d MMM", Locale.ENGLISH).format(cal.time), Modifier.fillMaxWidth(), icon = "date") {
                DatePickerDialog(ctx, { _, y, m, d ->
                    at = Calendar.getInstance().apply { timeInMillis = at; set(y, m, d) }.timeInMillis
                }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
                    datePicker.minDate = System.currentTimeMillis() - 1000
                }.show()
            }
        }
        Column(Modifier.weight(1f)) {
            Text(tr("time"), style = Type.label); Spacer(Modifier.height(6.dp))
            SoftButton(SimpleDateFormat("h:mm a", Locale.ENGLISH).format(cal.time), Modifier.fillMaxWidth(), icon = "cal") {
                TimePickerDialog(ctx, { _, h, m ->
                    at = Calendar.getInstance().apply { timeInMillis = at; set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0) }.timeInMillis
                }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    GradientButton(tr("schedGo"), Modifier.fillMaxWidth(), icon = "cal") {
        if (picked.isEmpty()) { Ui.toast("Pick at least one place"); return@GradientButton }
        if (at <= System.currentTimeMillis()) { Ui.toast("Pick a time later than now"); return@GradientButton }
        Ui.askNotify { ok ->
            val where = places.filter { it in picked }.joinToString(", ")
            Store.keep(ad.copy(status = "scheduled", schedAt = at, schedWhere = where))
            Reminders.schedulePost(ctx, ad.id, at, where)
            Ui.sheet = Sheet.None
            val label = SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH).format(at)
            Ui.toast(if (ok) "Planned for $label · We'll remind you" else "Planned for $label. Turn on notifications to get the reminder.")
        }
    }
}

/** Pick background music for the video. Tap a tune to hear it. */
@Composable
private fun MusicSheet() {
    val ctx = LocalContext.current
    val id = (Ui.route as? Route.Editor)?.id
    val ad = id?.let { Store.ad(it) } ?: return
    SheetHead("Music", "Plays softly under the voice. Made for Vegasa Ads, so it's safe to post anywhere.")
    var loading by remember { mutableStateOf("") }
    fun pick(m: String) { Store.keep(ad.copy(music = m)); Player.stop() }
    (listOf("" to "No music") + com.vegasatech.ads.data.Backend.MUSIC).chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 5.dp)) {
            row.forEach { (k, n) ->
                val on = ad.music == k
                val (accent, _) = V.accent()
                Row(
                    Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(16.dp))
                        .background(if (on) accent.copy(alpha = 0.07f) else Color.White)
                        .border(if (on) 2.dp else 1.dp, if (on) accent else V.Border, RoundedCornerShape(16.dp))
                        .press { pick(k) }.padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(n, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = V.Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    if (k.isNotEmpty()) {
                        val playing = Player.now == k
                        Box(Modifier.size(38.dp).clip(CircleShape).background(if (playing) accent else V.Surface2)
                            .press {
                                if (playing) Player.stop() else {
                                    loading = k
                                    Ui.scope.launch {
                                        val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.vegasatech.ads.data.Backend.music(ctx, k) }.getOrNull() }
                                        loading = ""
                                        if (f != null) Player.play(f, k) else Ui.toast("Couldn't load that music. Check your internet.")
                                    }
                                }
                            }, contentAlignment = Alignment.Center) {
                            Text(if (loading == k) "…" else if (playing) "■" else "▶", color = if (playing) Color.White else V.Ink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    GradientButton("Done", Modifier.fillMaxWidth()) { Player.stop(); Ui.sheet = Sheet.None }
}

/** Plays one sound at a time (music or voice preview). */
object Player {
    private var mp: android.media.MediaPlayer? = null
    var now by mutableStateOf("")
    fun play(f: java.io.File, tag: String) {
        stop()
        runCatching {
            mp = android.media.MediaPlayer().apply {
                setDataSource(f.absolutePath); setOnCompletionListener { stop() }; prepare(); start()
            }
            now = tag
        }.onFailure { Ui.toast("Couldn't play that sound.") }
    }
    fun stop() { runCatching { mp?.stop() }; runCatching { mp?.release() }; mp = null; now = "" }
}
