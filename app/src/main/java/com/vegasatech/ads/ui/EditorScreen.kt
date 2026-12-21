package com.vegasatech.ads.ui

import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.ui.platform.testTag
import com.vegasatech.ads.data.Scene
import com.vegasatech.ads.data.LANG_NAMES
import com.vegasatech.ads.data.LANG_EN
import com.vegasatech.ads.data.LANG_WORDS
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Brain
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.render.Designs
import com.vegasatech.ads.render.Photos
import com.vegasatech.ads.work.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.sin

/** What the AI says it did, shown in the note card (typed out). */
private data class Note(val title: String, val text: String, val undo: Boolean = false, val working: Boolean = false)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(id: String) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val calm = LocalMotion.current.calm
    val ad = Store.ad(id) ?: run { Box(Modifier.fillMaxSize().background(V.Card)); return }
    val history = remember(id) { mutableStateListOf<Ad>() }
    var note by remember(id) {
        mutableStateOf(Note(if (ad.why.isNotBlank()) "Why this ad" else "Make it yours",
            ad.why.ifBlank { "Swipe the ad for other designs, tap it to change the words, or tell AI below." }))
    }
    var input by remember { mutableStateOf("") }
    var bump by remember { mutableIntStateOf(0) }
    var edit by remember { mutableStateOf<String?>(null) } // "title" | "badge" | "sub"
    var confirmDelete by remember { mutableStateOf(false) }
    var words by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(Ui.demoPanel.ifBlank { Ui.nextPanel.also { Ui.nextPanel = "" } }) }   // "" | design | photo | text | stickers | sound | more | size
    var holding by remember { mutableStateOf(false) }
    // Pictures panel: which scene, and the "New AI picture" steps ("" | ask | making | show). Nothing is made until they tap "Make 1 picture".
    var picScene by remember(id) { mutableIntStateOf(0) }
    var aiStep by remember(id) { mutableStateOf("") }
    var aiText by remember(id) { mutableStateOf("") }
    var aiWay by remember(id) { mutableStateOf("same") }
    var aiErr by remember(id) { mutableStateOf("") }
    var aiPic by remember(id) { mutableStateOf("") }
    var aiTries by remember(id) { mutableIntStateOf(0) }
    var musicPick by remember(id) { mutableStateOf<String?>(null) }   // the song they are listening to, not yet in the video
    var musicLoading by remember { mutableStateOf("") }
    var stillAsk by remember(id) { mutableStateOf<Triple<Int, String, String>?>(null) }   // Premium scene picture change waiting for "move" or "keep still"

    fun change(next: Ad, reply: String? = null) {
        history.add(ad); if (history.size > 30) history.removeAt(0)
        Store.keep(next); bump++
        reply?.let { note = Note("✦ Done", it.removePrefix("✨ ").removeSuffix(" ✨"), undo = true) }
    }
    fun putScene(k: Int, path: String, said: String, still: Boolean) {
        val l = ad.sceneList
        change(ad.copy(scenes = Scene.write(l.mapIndexed { i, c -> if (i == k) c.copy(bg = path, video = "", clip = "", still = still) else c }), bg = if (k == 0) path else ad.bg), said)
    }
    /** Long or unusual requests go to the Vegasa AI, which rewrites the ad. */
    fun askAi(request: String?) {
        if (Ui.aiBusy.isNotEmpty()) return
        Ui.aiBusy = "write"
        note = Note("AI is working", if (request == null) "Writing new words for the same ad…" else "Changing it: $request", working = true)
        Ui.scope.launch {
            val st = Store.state
            // A change (or fresh words): the AI edits the words the way they asked, keeps the same product, price and offer,
            // and changes every scene of a video together so the video always matches
            val ask = request ?: "say the same ad in a new, different way: rewrite every line with different words, keeping the same product, price and offer"
            val r = withContext(Dispatchers.IO) { runCatching { Backend.rewrite(st.brand, ad, ask, st.lang) } }
            Ui.aiBusy = ""
            r.onSuccess { w ->
                val sc = ad.sceneList
                val scenes = if (sc.size > 1 && w.scenes.size == sc.size) Scene.write(sc.mapIndexed { i, c -> c.copy(words = w.scenes[i].first.ifBlank { c.words }, sub = w.scenes[i].second) })
                    else if (sc.size > 1) Scene.write(sc.mapIndexed { i, c -> if (i == 0) c.copy(words = w.big, sub = w.small) else c }) else ad.scenes
                change(ad.copy(title = w.big, sub = w.small, badge = w.badge.uppercase().take(14), cta = w.cta.ifBlank { ad.cta }, caption = w.caption.ifBlank { ad.caption },
                    hl = w.hl, scenes = scenes, script = ""),
                    w.said.ifBlank { if (request == null) "New words, same ad." else "Changed it the way you asked." })
            }.onFailure { note = Note("The AI couldn't change it", it.message ?: "Please try again in a moment.") }
        }
    }
    fun say(t: String) {
        if (t.isBlank()) return
        val r = Brain.command(t, ad, Store.state.theme != null)
        r.phone?.let { p -> Store.brand { it.copy(phone = p) } }
        if (r.unknown) askAi(t) else change(r.ad.copy(script = if (r.ad.title != ad.title || r.ad.sub != ad.sub) "" else r.ad.script), r.reply)
    }
    fun enhance() {
        if (Ui.aiBusy.isNotEmpty()) return
        Ui.aiBusy = "enhance"
        note = Note("AI is working", "Making your photo look professional…", working = true)
        Ui.scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { Backend.improvePhoto(ctx, ad.bg) } }
            Ui.aiBusy = ""
            r.onSuccess { p -> change(ad.copy(bg = p), "Better light and colour on your photo. Hold the ad to compare.") }
                .onFailure { note = Note("Couldn't do that", it.message ?: "Please try again.") }
        }
    }
    fun undo() {
        if (history.isEmpty()) { Ui.toast("Nothing to undo"); return }
        Store.keep(history.removeAt(history.lastIndex)); bump++
        note = Note("Undone", "Back to how it was.")
    }
    fun tool(p: String) { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); if (panel == "sound") { Player.stop(); musicPick = null }; aiStep = ""; panel = if (panel == p) "" else p }

    // effects: light sweep after each change, a soft glow, a slow 3D tilt, rainbow edge while AI works
    val sweep = remember { Animatable(2f) }
    LaunchedEffect(bump) { sweep.snapTo(-0.5f); sweep.animateTo(1.6f, tween(1100)) }
    val pop = remember { Animatable(1f) }
    LaunchedEffect(bump) { if (bump > 0) { pop.snapTo(0.95f); pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 600f)) } }
    val inf = rememberInfiniteTransition(label = "ed")
    val t by inf.animateFloat(0f, 6.2832f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "t")
    val spin by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "spin")
    val rise by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "rise")
    val working = Ui.aiBusy.isNotEmpty()

    val designs = remember(ad.id, ad.tpls) { Designs.order(ad) }
    LightStatusBar()
    androidx.activity.compose.BackHandler(enabled = panel.isNotEmpty()) { panel = "" }

    Box(Modifier.fillMaxSize().background(V.Card)) {
        // soft glow behind the ad
        Box(Modifier.align(Alignment.TopCenter).padding(top = 90.dp).size(360.dp).graphicsLayer { if (!calm) { val k = 1f + 0.04f * sin(t * 2); scaleX = k; scaleY = k } }
            .background(Brush.radialGradient(listOf(V.Pink.copy(alpha = 0.16f), V.Purple.copy(alpha = 0.10f), Color.Transparent)), CircleShape))
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            // Top: back, title and saved, undo, more, Next
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                SquareIcon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") { Ui.back() }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("Change your ad", color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text("✓ Saved", color = Color(0xFF4ADE80), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                SquareIcon(Icons.Rounded.MoreHoriz, "More") { tool("more") }
            }
            // The ad: swipe for other designs, tap to change words, hold to compare with before
            val pager = rememberPagerState(initialPage = designs.indexOf(ad.tpl).coerceAtLeast(0)) { designs.size }
            LaunchedEffect(pager.settledPage) {
                val k = designs.getOrNull(pager.settledPage) ?: return@LaunchedEffect
                val cur = Store.ad(id) ?: return@LaunchedEffect
                if (cur.tpl != k) { Store.keep(cur.copy(tpl = k)); note = Note("Design: " + Designs.name(k), "Swipe to try more. Everything else stays the same.") }
            }
            LaunchedEffect(ad.tpl) { designs.indexOf(ad.tpl).takeIf { it >= 0 && it != pager.currentPage }?.let { pager.animateScrollToPage(it) } }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp)) {
                val f = Fmt.of(ad.fmt)
                val h = maxHeight - 16.dp
                val w = minOf(h * (f.w.toFloat() / f.h), maxWidth * 0.74f)
                HorizontalPager(pager, Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = (maxWidth - w) / 2), pageSpacing = 16.dp) { i ->
                    val key = designs[i]
                    val current = i == pager.currentPage
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(Modifier.width(w).graphicsLayer {
                            val off = kotlin.math.abs((pager.currentPage - i) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                            val sc = (1f - 0.1f * off) * (if (current) pop.value else 1f)
                            scaleX = sc; scaleY = sc; alpha = 1f - 0.45f * off
                            if (current && !calm) { cameraDistance = 14f * density; rotationY = 2.2f * sin(t); rotationX = -1.4f * kotlin.math.cos(t) }
                        }
                            // rainbow edge while AI works
                            .then(if (current && working) Modifier.clip(RoundedCornerShape(20.dp)).drawBehind {
                                rotate(spin) { drawCircle(Brush.sweepGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple, Color(0xFF4FD1FF), V.Pink)), radius = size.maxDimension) }
                            }.padding(3.dp) else Modifier)
                            .shadow(20.dp, RoundedCornerShape(18.dp), ambientColor = V.Purple, spotColor = V.Purple)
                            .clip(RoundedCornerShape(18.dp))
                            .then(if (current) Modifier.drawWithContentShine(sweep.value) else Modifier)
                            .pointerInput(key) { detectTapGestures(onTap = { panel = "text" }) }
                            .pointerInput(key) { detectDragGesturesAfterLongPress(onDragStart = { if (history.isNotEmpty()) holding = true }, onDragEnd = { holding = false }, onDragCancel = { holding = false }, onDrag = { _, _ -> }) }
                        ) {
                            val shown = if (current && holding && history.isNotEmpty()) history.last() else ad.copy(tpl = key)
                            AdPreview(shown, Modifier.fillMaxWidth(), scale = 0.5f, corner = 18.dp, showKind = false)
                            if (current && holding && history.isNotEmpty()) GlassTag("Before", Modifier.align(Alignment.TopStart).padding(12.dp))
                            // sparkles rising while AI works
                            if (current && working) Canvas(Modifier.matchParentSize()) {
                                repeat(12) { k ->
                                    val ph = (rise + k / 12f) % 1f
                                    val x = size.width * ((k * 37 % 100) / 100f)
                                    drawCircle(Color.White.copy(alpha = sin(ph * 3.1416f) * 0.9f), radius = 2.5f + (k % 3) * 1.5f, center = Offset(x, size.height * (1f - ph)))
                                }
                            }
                        }
                    }
                }
            }
            // design dots
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.Center) {
                designs.indices.forEach { i ->
                    val on = i == pager.currentPage
                    Box(Modifier.padding(horizontal = 2.5.dp).size(if (on) 16.dp else 6.dp, 6.dp).clip(RoundedCornerShape(3.dp)).background(if (on) V.Ink else Color(0xFF3A3546)))
                }
            }
            // What the AI did, in plain words
            NoteCard(note, onUndo = { undo() }, onTyped = { })
            // Ask AI, with ready ideas
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 10.dp).height(54.dp)
                .shadow(10.dp, RoundedCornerShape(18.dp), ambientColor = V.Purple, spotColor = V.Purple)
                .clip(RoundedCornerShape(18.dp)).background(V.Card)
                .border(2.dp, Brush.horizontalGradient(listOf(V.Pink, Color(0xFFFFB547), V.Purple)), RoundedCornerShape(18.dp)).padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (input.isEmpty()) Text("Tell AI what to change…", color = V.Muted, fontSize = 14.sp, maxLines = 1)
                    BasicTextField(input, { input = it.take(160) }, singleLine = true, textStyle = TextStyle(color = V.Ink, fontSize = 15.sp), cursorBrush = SolidColor(V.Purple),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { say(input); input = "" }),
                        modifier = Modifier.fillMaxWidth())
                }
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(if (input.isBlank()) AiBrush else Brush.linearGradient(listOf(V.Purple, V.Purple))).press(scaleTo = 0.88f) {
                    if (input.isBlank()) Ui.listen { say(it) } else { say(input); input = "" }
                }, contentAlignment = Alignment.Center) {
                    Icon(if (input.isBlank()) Icons.Rounded.Mic else Icons.AutoMirrored.Rounded.Send, if (input.isBlank()) "Speak" else "Send", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(listOf("New words", "Catchier", "Shorter", "Language", "Add a sticker")) { c ->
                    Text(c, color = Color(0xFFDCD8E6), fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(V.Card).border(1.dp, Color(0xFF2A2633), RoundedCornerShape(12.dp))
                            .press { when (c) { "New words" -> askAi(null); "Catchier" -> askAi("make the words catchier"); "Shorter" -> askAi("make the words shorter")
                                "Language" -> panel = "lang"
                                else -> askAi("add a short sticker (max 3 words) for this ad, like NAYA, FRESH or AAJ SE; never a price or discount that isn't already in the ad") } }
                            .padding(horizontal = 11.dp, vertical = 7.dp))
                }
            }
            // What to change: big tiles, then undo and Save
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ChangeTile(Icons.Rounded.TextFields, "Words", Color(0xFFFFD27A), panel == "text", Modifier.weight(1f)) { tool("text") }
                ChangeTile(Icons.Rounded.Image, "Pictures", Color(0xFF82DCB4), panel == "photo", Modifier.weight(1f)) { tool("photo") }
                ChangeTile(Icons.Rounded.FormatColorText, "Text style", Color(0xFFC084FC), panel == "style", Modifier.weight(1f)) { tool("style") }
                ChangeTile(Icons.Rounded.Sell, "Sticker", Color(0xFF4FD1FF), panel == "stickers", Modifier.weight(1f)) { tool("stickers") }
                ChangeTile(Icons.Rounded.MusicNote, if (ad.isVideo) "Music" else "Sound", Color(0xFFFF7AB6), panel == "sound", Modifier.weight(1f)) { tool("sound") }
            }
            Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircleButton(Icons.AutoMirrored.Rounded.Undo, "Undo") { undo() }
                WhiteButton("Save changes", Modifier.weight(1f), icon = Icons.Rounded.Check) { Ui.back(); Ui.toast("Saved ✓") }
            }
        }

        // ----- Panels -----
        Panel(panel == "design", "Design", onClose = { panel = "" }) {
            Text("AI's picks come first. Your words and photo stay the same.", color = Color(0xFFB4AFC4), fontSize = 12.5.sp)
            // "For you" (the AI's picks for this ad), then every design in its group
            val forYou = (ad.tpls.split("|") + ad.tpl).filter { it.isNotBlank() && it in designs }.distinct()
            Column(Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState())) {
            for ((title, keys) in listOf("For you" to forYou) + com.vegasatech.ads.render.Designs.GROUPS) {
              if (keys.isEmpty()) continue
              Text(title.uppercase(), color = Color(0xFF9590A8), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(keys.filter { it in designs }) { k ->
                    val on = k == ad.tpl
                    Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().then(if (on) Modifier.border(2.5.dp, V.Ink, RoundedCornerShape(14.dp)).padding(4.dp) else Modifier)
                            .clip(RoundedCornerShape(11.dp)).press { if (!on) change(ad.copy(tpl = k), "Changed the design to ${Designs.name(k)}.") }) {
                            AdPreview(ad.copy(tpl = k, fmt = "post"), Modifier.fillMaxWidth(), scale = 0.16f, corner = 10.dp, showKind = false)
                        }
                        Text(Designs.name(k), color = V.Ink, fontSize = 11.5.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
            }
            }
        }
        Panel(panel == "style", "Text style", onClose = { panel = "" }) {
            Text("How your words look. AI picked one for this ad; tap to try another.", color = Color(0xFFB4AFC4), fontSize = 12.5.sp)
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(listOf("") + com.vegasatech.ads.render.TextLooks.ALL.map { it.key }) { k ->
                    val on = k == ad.look
                    Column(Modifier.width(92.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth().then(if (on) Modifier.border(2.5.dp, V.Ink, RoundedCornerShape(14.dp)).padding(4.dp) else Modifier)
                            .clip(RoundedCornerShape(11.dp)).testTag("look-" + k.ifBlank { "classic" })
                            .press { if (!on) change(withLook(ad, k), "Text style: ${com.vegasatech.ads.render.TextLooks.name(k)}.") }) {
                            AdPreview(withLook(ad, k).copy(fmt = "post"), Modifier.fillMaxWidth(), scale = 0.16f, corner = 10.dp, showKind = false)
                        }
                        Text(com.vegasatech.ads.render.TextLooks.name(k), color = V.Ink, fontSize = 11.5.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1, modifier = Modifier.padding(top = 5.dp))
                    }
                }
            }
        }
        Panel(panel == "photo", "Pictures", onClose = { panel = ""; aiStep = "" }) {
            val scs = ad.sceneList
            val story = scs.size > 1
            val si = picScene.coerceIn(0, (scs.size - 1).coerceAtLeast(0))
            /** Their picture goes into the scene they picked (or the ad, for a single post). A stock or moving clip there is replaced. */
            fun put(path: String, said: String) {
                // A Premium video scene that already moves: ask first, because a new moving clip costs (a still photo is free)
                if (story && ad.alive && java.io.File(scs.getOrNull(si)?.video.orEmpty()).name.startsWith("alive_") && stillAsk == null) { stillAsk = Triple(si, path, said); return }
                if (story) putScene(si, path, said, still = false)
                else change(ad.copy(bg = path), said)
            }
            fun makeOne() {
                val what = aiText.trim()
                if (what.length < 3) { aiErr = "Type what the picture should show"; return }
                val left = Ui.picsLeft?.let { it.second - it.first }
                if (left != null && left <= 0) { aiErr = "No AI pictures left today. Use your own photo, or try tomorrow."; return }
                aiErr = ""; aiStep = "making"; aiTries++
                val n = aiTries
                val extra = if (aiWay == "new") listOf(", in a completely different setting and style", ", a fresh different idea, new background and props", ", shown in a different place, different mood")[n % 3]
                    else listOf("", ", seen from a slightly different angle", ", closer view with soft natural light", ", on a different background")[n % 4]
                Ui.scope.launch {
                    val r = withContext(Dispatchers.IO) {
                        runCatching {
                            // one picture = 1 of their daily AI pictures (scenes too)
                            Backend.aiProduct(ctx, (what + extra).take(110), "studio", ad.season, n, tall = story || ad.fmt == "story" || ad.isVideo)
                        }
                    }
                    Ui.refreshUsage()
                    if (aiStep != "making") return@launch   // they closed it
                    r.onSuccess { aiPic = it; aiStep = "show" }.onFailure { aiErr = it.message ?: "Couldn't make the picture. Please try again."; aiStep = "ask" }
                }
            }
            when (aiStep) {
                "" -> {
                    if (story) {
                        Text("Which scene do you want to change?", color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            scs.forEachIndexed { i, c ->
                                val on = i == si
                                Box(Modifier.size(54.dp, 92.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1B1824))
                                    .border(if (on) 2.5.dp else 1.dp, if (on) V.Pink else Color.White.copy(alpha = 0.10f), RoundedCornerShape(12.dp))
                                    .testTag("scene-${i + 1}").press { picScene = i }) {
                                    if (c.bg.isNotBlank()) PhotoBox(c.bg, Modifier.fillMaxSize())
                                    Text("${i + 1}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.align(Alignment.BottomCenter)
                                        .padding(4.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 6.dp, vertical = 1.dp))
                                }
                            }
                        }
                        val about = scs.getOrNull(si)?.let { it.words.ifBlank { it.pic } } ?: ""
                        if (about.isNotBlank()) Text("Scene ${si + 1}: “${about.take(60)}”", color = Color(0xFF9590A8), fontSize = 12.sp, maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
                        Spacer(Modifier.height(14.dp))
                    }
                    val where = if (story) "scene ${si + 1}" else "your ad"
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PhotoTile(Icons.Rounded.PhotoCamera, "Take photo", dark = true) { Ui.takePhoto { p -> put(p, "Your photo is in $where now.") } }
                        PhotoTile(Icons.Rounded.PhotoLibrary, "Gallery") { Ui.pickPhoto { p -> put(p, "Your photo is in $where now.") } }
                        Column(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF241D3D)).border(1.5.dp, AiBrush, RoundedCornerShape(16.dp))
                            .testTag("new-ai-picture").press {
                                aiText = if (story) scs.getOrNull(si)?.pic.orEmpty() else ad.want
                                aiWay = "same"; aiErr = ""; aiStep = "ask"
                            }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(20.dp))
                            Text("New AI pic", color = Color(0xFFC9B8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
                        }
                        if (!story) {
                            PhotoTile(Icons.Rounded.Refresh, "Free photo") {
                                if (Ui.aiBusy.isNotEmpty()) return@PhotoTile
                                Ui.aiBusy = "photo"; note = Note("Finding a photo", "Looking for a free photo that fits…", working = true)
                                Ui.scope.launch {
                                    val p = withContext(Dispatchers.IO) { Photos.another(ad.bg, Store.state.brand.cat, ad.fmt) }
                                    Ui.aiBusy = ""
                                    if (p != ad.bg) change(ad.copy(bg = p), "Found a free photo that fits. Tap again for another.") else note = Note("No new photo", "Couldn't find another one just now. Try your own photo.")
                                }
                            }
                            if (ad.bg.isNotBlank()) PhotoTile(Icons.Rounded.HideImage, "No photo") { change(ad.copy(bg = ""), "Removed the photo. The design's colours show now.") }
                        }
                    }
                    val cur = if (story) scs.getOrNull(si)?.bg.orEmpty() else ad.bg
                    val own = cur.isNotBlank() && !Photos.isBuiltIn(cur) && !java.io.File(cur).name.startsWith("web_") && !java.io.File(cur).name.startsWith("ai_") && !cur.startsWith("res:")
                    if (own && !story) {
                        Spacer(Modifier.height(12.dp))
                        AiAction("Make my photo look pro", "Better light and colour, nothing else changed", "1 AI pic", ad.bg) { panel = ""; enhance() }
                    }
                    Text("Nothing is made until you ask. Your photo goes into $where.", color = Color(0xFF6E6A7E), fontSize = 11.5.sp, modifier = Modifier.padding(top = 12.dp))
                }
                "ask" -> {
                    Text(if (story) "What should scene ${si + 1} show?" else "What should the picture show?", color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().heightIn(min = 76.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1B1824))
                        .border(1.dp, if (aiErr.isNotBlank()) Color(0xFFFF6B6B) else Color(0x59C8A0FF), RoundedCornerShape(14.dp)).padding(12.dp)) {
                        if (aiText.isEmpty()) Text("Example: mango shake in a tall glass with fresh mango slices", color = Color.White.copy(alpha = 0.35f), fontSize = 14.sp, lineHeight = 20.sp)
                        BasicTextField(aiText, { aiText = it.take(110); aiErr = "" }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, lineHeight = 20.sp),
                            cursorBrush = SolidColor(V.Pink), modifier = Modifier.fillMaxWidth().testTag("ai-pic-words"))
                    }
                    Text(if (aiText.isBlank()) "Tell us what to show, in your own words." else "Change the words if you want something else.",
                        color = Color(0xFF9590A8), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("How should it look?", color = V.Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("same" to "Same idea, fresh look", "new" to "Something different").forEach { (k, l) ->
                            val on = aiWay == k
                            Text(l, color = if (on) V.OnBtn else V.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(if (on) V.Ink else Color(0xFF1B1824)).press { aiWay = k }.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                    if (aiErr.isNotBlank()) Text(aiErr, color = Color(0xFFFF8A8A), fontSize = 12.5.sp, modifier = Modifier.padding(top = 10.dp))
                    Spacer(Modifier.height(14.dp))
                    AiButton("Make 1 picture") { makeOne() }
                    val left = Ui.picsLeft?.let { (it.second - it.first).coerceAtLeast(0) }
                    Text(if (left == null || left >= 900) "Uses 1 AI picture" else "Uses 1 of the $left AI pictures you have left today", color = Color(0xFF6E6A7E), fontSize = 11.5.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
                    Text("Back", color = Color(0xFFB9B3CC), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp).press { aiStep = "" }.padding(8.dp))
                }
                "making" -> {
                    val t = fxClock(1600)
                    Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF3A2160), Color(0xFF7B2FF7).copy(alpha = 0.5f + 0.3f * sin(t() * 6.283f)), Color(0xFF1A1230)))),
                        contentAlignment = Alignment.Center) {
                        Text("Making your picture…", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("“${aiText.take(80)}”", color = Color(0xFF9590A8), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }
                "show" -> {
                    val show = remember(aiPic) { Animatable(0f) }
                    LaunchedEffect(aiPic) { show.animateTo(1f, tween(900)) }
                    Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1B1824))) {
                        PhotoBox(aiPic, Modifier.fillMaxSize().graphicsLayer { alpha = show.value; val z = 1.12f - 0.12f * show.value; scaleX = z; scaleY = z })
                    }
                    Spacer(Modifier.height(12.dp))
                    WhiteButton(if (story) "Use in scene ${si + 1}" else "Use this picture") { put(aiPic, "New picture is in ${if (story) "scene ${si + 1}" else "your ad"}."); aiStep = "" }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DarkButton("Try another look", Modifier.weight(1f), arrow = false) { makeOne() }
                        DarkButton("Keep old one", Modifier.weight(1f), arrow = false) { aiStep = "" }
                    }
                }
            }
        }
        Panel(panel == "text", "Text", onClose = { panel = "" }) {
            val scs = ad.sceneList
            if (scs.size > 1) {
                Text("Words in each scene. AI changes them all together, so the video always matches.", color = Color(0xFF82DCB4), fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp))
                scs.forEachIndexed { i, c ->
                    WordRow("Scene ${i + 1}", c.words) { edit = "s${i}w" }
                    if (c.sub.isNotBlank()) WordRow("Scene ${i + 1} · small line", c.sub) { edit = "s${i}s" }
                }
            } else {
                WordRow("Big line", ad.title) { edit = "title" }
                WordRow("Small line", ad.sub) { edit = "sub" }
            }
            Spacer(Modifier.height(10.dp))
            SectionLabel("✦ AI REWRITE", V.Purple)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Catchier" to "make the words catchier", "Shorter" to "make the words shorter", "Add emoji" to "add one or two fitting emoji to the words").forEach { (l, req) ->
                    AiChip(l) { panel = ""; askAi(req) }
                }
                AiChip("Change language") { panel = "lang" }
            }
        }
        // Language: the words (and the voice) of this ad in another language; it also becomes the language for new ads
        Panel(panel == "lang", "Language", onClose = { panel = "" }) {
            Text("AI rewrites this ad in the language you pick. New ads will use it too.", color = Color(0xFFB4AFC4), fontSize = 12.5.sp)
            Spacer(Modifier.height(10.dp))
            val cur = Store.state.lang
            LANG_NAMES.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    row.forEach { (k, n) ->
                        val on = cur == k
                        Column(Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0xFF2A2140) else Color(0xFF1B1824))
                            .border(if (on) 2.dp else 1.dp, if (on) V.Pink else Color(0xFF2A2438), RoundedCornerShape(14.dp)).testTag("edit-lang-$k")
                            .press {
                                panel = ""
                                if (k != cur) {
                                    Store.update { it.copy(lang = k) }   // the rewrite clears the voice words, so the voice is made again in this language
                                    askAi("write all the words in ${LANG_WORDS[k] ?: "simple English"}; keep the same product, price and offer")
                                }
                            }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(n, color = if (on) V.Pink else V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                            Text(LANG_EN[k] ?: "", color = Color(0xFF9590A8), fontSize = 10.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
        Panel(panel == "stickers", "Stickers", onClose = { panel = "" }) {
            Text("A small label on your ad. Tap one to use it.", color = Color(0xFFB4AFC4), fontSize = 12.5.sp)
            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("SALE", "NEW", "OFFER", "LIMITED", "TODAY ONLY", "FREE DELIVERY", "OPEN NOW", "BOOK NOW").forEach { st ->
                    val on = ad.badge.equals(st, true)
                    Text(st, color = if (on) V.OnBtn else V.Ink, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(if (on) V.Ink else Color(0xFF1B1824))
                            .press { change(ad.copy(badge = st), "Added the “$st” sticker.") }.padding(horizontal = 12.dp, vertical = 9.dp))
                }
                Text("✎ Your own", color = V.Purple, fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, Color(0xFF2E2550), RoundedCornerShape(10.dp)).press { panel = ""; edit = "badge" }.padding(horizontal = 12.dp, vertical = 9.dp))
                if (ad.badge.isNotBlank()) Text("Remove", color = Color(0xFF9590A8), fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).press { change(ad.copy(badge = ""), "Removed the sticker.") }.padding(horizontal = 12.dp, vertical = 9.dp))
            }
            Spacer(Modifier.height(12.dp))
            AiChip("✦ Suggest one for me") { panel = ""; askAi("suggest a short sticker (max 3 words) that fits this ad, without inventing prices or discounts") }
        }
        Panel(panel == "sound", "Music", onClose = { panel = ""; musicPick = null; Player.stop() }) {
            if (!ad.isVideo) {
                Text("Music is for videos and reels. Make this a video to add it.", color = Color(0xFFB4AFC4), fontSize = 13.5.sp)
                Spacer(Modifier.height(12.dp))
                DarkButton("Make it a video") { change(ad.copy(fmt = "video"), "It's a video now. Pick the music below."); }
            } else {
                SectionLabel("BACKGROUND MUSIC", Color(0xFF9590A8))
                Text("Tap a song to listen. It's added only when you tap the button.", color = Color(0xFFB4AFC4), fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
                val pick = musicPick ?: moodOf(ad.music)
                Column(Modifier.fillMaxWidth().heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    (TRACKS.map { it.id to it.name } + ("" to "No music")).forEach { (k, l) ->
                        val on = pick == k
                        val playing = k.isNotBlank() && Player.now == k
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0xFF2A2140) else Color(0xFF1B1824))
                            .border(if (on) 1.5.dp else 0.dp, if (on) V.Pink else Color.Transparent, RoundedCornerShape(14.dp))
                            .testTag("music-$k").press {
                                musicPick = k
                                if (k.isBlank()) Player.stop() else if (playing) Player.stop() else {
                                    musicLoading = k
                                    Ui.scope.launch {
                                        val f = withContext(Dispatchers.IO) { runCatching { Backend.music(ctx, k) }.getOrNull() }
                                        musicLoading = ""
                                        if (f != null && musicPick == k) Player.play(f, k) else if (f == null) Ui.toast("Couldn't load that music. Check your internet.")
                                    }
                                }
                            }.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(if (playing) V.Pink else Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                                when {
                                    k.isBlank() -> Icon(Icons.Rounded.Close, null, tint = V.Ink, modifier = Modifier.size(14.dp))
                                    musicLoading == k -> androidx.compose.material3.CircularProgressIndicator(Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
                                    playing -> Icon(Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    else -> Icon(Icons.Rounded.PlayArrow, null, tint = V.Ink, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(l, color = V.Ink, fontSize = 14.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            if (moodOf(ad.music) == k) Text("In your video", color = Color(0xFF7CF5B0), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            else if (playing) Text("Playing", color = V.Pink, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                val changed = pick != moodOf(ad.music)
                Spacer(Modifier.height(10.dp))
                if (changed) WhiteButton(if (pick.isBlank()) "Use no music" else "Use this music") {
                    Player.stop(); val name = TRACKS.firstOrNull { it.id == pick }?.name
                    change(ad.copy(music = pick), if (pick.isBlank()) "No music." else "Music: $name."); musicPick = null
                }
                Spacer(Modifier.height(14.dp))
                GlassBlock {
                    Column(Modifier.weight(1f)) {
                        Text("Voice reads the words", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                        Text(if (ad.voiceOn) "Pick who reads it" else "Optional", color = V.Muted, fontSize = 12.sp)
                    }
                    DkToggle(ad.voiceOn) { on -> change(ad.copy(voiceOn = on), if (on) "A voice will read your ad." else "No voice.") }
                }
                if (ad.voiceOn) {
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("woman" to "Woman", "man" to "Man").forEach { (k, l) ->
                            val on = ad.voiceWho == k
                            Text(l, color = if (on) V.OnBtn else V.Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(if (on) V.Ink else Color(0xFF1B1824))
                                    .press { change(ad.copy(voiceWho = k), "A ${l.lowercase()}'s voice will read your ad.") }
                                    .padding(vertical = 11.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AiChip("Words it says") { words = true }
                        ListenChip(ad)
                    }
                }
            }
        }
        Panel(panel == "more", null, onClose = { panel = "" }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                Box(Modifier.size(48.dp, 60.dp).clip(RoundedCornerShape(12.dp))) { AdPreview(ad.copy(fmt = "post"), Modifier.fillMaxWidth(), scale = 0.1f, corner = 12.dp, showKind = false) }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(ad.title, color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    Text(fmtShort(Fmt.of(ad.fmt)) + " · " + Fmt.of(ad.fmt).sizeLabel.substringBefore(" ·"), color = Color(0xFF9590A8), fontSize = 12.sp)
                }
            }
            MoreRow(Icons.Rounded.StayCurrentPortrait, Color(0xFF16213A), Color(0xFF7FA6FF), "Size", "Reel, Post, Square, Story, Print", fmtShort(Fmt.of(ad.fmt))) { panel = "size" }
            MoreRow(Icons.Rounded.Download, Color(0xFF14291E), Color(0xFF4ADE80), "Save to phone", "Keeps a copy in your gallery") { panel = ""; Ui.save(ctx, ad) }
            MoreRow(Icons.Rounded.Event, Color(0xFF2E2414), Color(0xFFFFB547), "Post later", "We remind you at the time you pick") { panel = ""; Ui.sheet = Sheet.Schedule }
            MoreRow(Icons.Rounded.ContentCopy, Color(0xFF241D3D), Color(0xFFB9A6FF), "Make a copy", "Try a different version") {
                panel = ""; val c = ad.copy(id = Ad().id, created = System.currentTimeMillis(), status = "draft"); Store.keep(c); Ui.openEditor(c); Ui.toast("Copy made. You're editing the copy.")
            }
            MoreRow(Icons.Rounded.DeleteOutline, Color(0xFF331818), Color(0xFFFF6B6B), "Delete this ad", null, red = true) { panel = ""; confirmDelete = true }
        }
        Panel(panel == "size", "Size", onClose = { panel = "more" }) {
            Fmt.entries.forEach { f ->
                val on = ad.fmt == f.key
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).border(if (on) 2.dp else 1.dp, if (on) V.Ink else Color(0xFF2A2633), RoundedCornerShape(16.dp))
                    .press { panel = ""; if (!on) change(ad.copy(fmt = f.key), "Changed to ${fmtShort(f)}.") }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size((22f * f.w / maxOf(f.w, f.h)).dp, (22f * f.h / maxOf(f.w, f.h)).dp).clip(RoundedCornerShape(4.dp)).border(2.dp, V.Ink, RoundedCornerShape(4.dp)))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(fmtShort(f), color = V.Ink, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        Text(when (f) { Fmt.VIDEO -> "Moving video for Status and Reels"; Fmt.STORY -> "Tall picture for Status and Stories"; Fmt.POST -> "Instagram and Facebook post"; Fmt.SQUARE -> "Square post for any feed"; Fmt.FLYER -> "To print at a print shop"; Fmt.REEL -> "Longer video for Instagram Reels"; Fmt.CAROUSEL -> "Slides people swipe on Instagram" },
                            color = Color(0xFF9590A8), fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (words) WordsDialog(ad, onClose = { words = false }) { n -> change(n, "Updated the words the voice says.") }

    edit?.let { field ->
        val si = if (field.startsWith("s")) field.drop(1).dropLast(1).toIntOrNull() else null
        val sc = ad.sceneList
        var v by remember(field) { mutableStateOf(when {
            si != null -> sc.getOrNull(si)?.let { if (field.endsWith("w")) it.words else it.sub } ?: ""
            field == "badge" -> ad.badge; field == "sub" -> ad.sub; else -> ad.title }) }
        AlertDialog(
            onDismissRequest = { edit = null },
            title = { Text(when { si != null -> "Scene ${si + 1} · " + (if (field.endsWith("w")) "big words" else "small line"); field == "badge" -> "Sticker text"; field == "sub" -> "Small line"; else -> "Big line" }) },
            text = {
                Column {
                    OutlinedTextField(v, { v = it.take(if (field == "badge") 14 else 60) }, singleLine = field == "badge",
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Purple))
                    if (field == "badge") Text("Leave empty to remove the sticker.", style = Type.small, modifier = Modifier.padding(top = 6.dp))
                }
            },
            confirmButton = {
                TextButton({
                    val t = v.trim()
                    fun scene0(a: Ad, words: String? = null, sub: String? = null) = if (sc.size > 1) a.copy(scenes = Scene.write(sc.mapIndexed { i, c -> if (i == 0) c.copy(words = words ?: c.words, sub = sub ?: c.sub) else c })) else a
                    val next = when {
                        si != null -> {
                            val l = sc.mapIndexed { i, c -> if (i != si) c else if (field.endsWith("w")) c.copy(words = t.ifEmpty { c.words }) else c.copy(sub = t) }
                            val a = ad.copy(scenes = Scene.write(l), script = "")
                            if (si == 0) a.copy(title = l[0].words, sub = l[0].sub) else a
                        }
                        field == "badge" -> ad.copy(badge = t)
                        field == "sub" -> scene0(ad.copy(sub = t, script = ""), sub = t)
                        else -> t.ifEmpty { ad.title }.let { nt -> scene0(ad.copy(title = nt, script = ""), words = nt) }
                    }
                    change(next, if (field == "badge" && v.isBlank()) "Removed the sticker." else "Changed the words.")
                    edit = null
                }) { Text("Done", color = V.Purple, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ edit = null }) { Text("Cancel", color = V.Ink2) } },
        )
    }
    stillAsk?.let { (k, path, said) ->
        AlertDialog(
            onDismissRequest = { stillAsk = null },
            title = { Text("Make scene ${k + 1} move too?") },
            text = { Text("Your other scenes keep moving. This scene can move like the others, or stay as a still photo.\n\nEvery 3 scenes you make move again use 1 Premium video. Keeping it still is free.") },
            confirmButton = { TextButton({ stillAsk = null; putScene(k, path, said, still = false) }) { Text("Make it move", color = V.Pink, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton({ stillAsk = null; putScene(k, path, "$said It stays still, free.", still = true) }) { Text("Keep it still", color = V.Ink2) } },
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
                }) { Text("Delete", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text("Keep it", color = V.Ink2) } },
        )
    }
}

/** "✦ Done — Changed the words…", typed out letter by letter, with Undo. */
@Composable
private fun NoteCard(note: Note, onUndo: () -> Unit, onTyped: () -> Unit) {
    var shown by remember(note) { mutableIntStateOf(if (note.undo || note.working) 0 else note.text.length) }
    LaunchedEffect(note) { while (shown < note.text.length) { delay(18); shown++ }; onTyped() }
    val pulse = remember(note) { Animatable(1f) }
    LaunchedEffect(note) { if (note.undo) { pulse.snapTo(1.04f); pulse.animateTo(1f, spring(dampingRatio = 0.5f)) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 10.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
        .clip(RoundedCornerShape(18.dp)).background(Color(0xFF241D3D)).padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(AiBrush), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(note.title, color = V.Ink, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Text(note.text.take(shown) + if (shown < note.text.length) "▍" else "", color = Color(0xFF666666), fontSize = 11.5.sp, lineHeight = 15.sp, maxLines = 2)
        }
        if (note.undo) Text("Undo", color = Color(0xFFB9A6FF), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(11.dp)).background(V.Card).border(1.dp, Color(0xFF2E2550), RoundedCornerShape(11.dp))
                .press(onClick = onUndo).padding(horizontal = 12.dp, vertical = 7.dp))
    }
}

@Composable
private fun SquareIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF1B1824)).press(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, desc, tint = V.Ink, modifier = Modifier.size(20.dp))
    }
}

/** A tool in the bottom dock: fills black and bounces when chosen. */
@Composable
private fun ToolButton(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val b = remember { Animatable(1f) }
    LaunchedEffect(on) { if (on) { b.snapTo(0.8f); b.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f)) } }
    Column(Modifier.width(62.dp).press(scaleTo = 0.9f, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(40.dp).graphicsLayer { scaleX = b.value; scaleY = b.value }.clip(RoundedCornerShape(14.dp)).background(if (on) V.Ink else Color(0xFF1B1824)),
            contentAlignment = Alignment.Center) { Icon(icon, null, tint = if (on) V.OnBtn else V.Ink, modifier = Modifier.size(20.dp)) }
        Text(label, color = if (on) V.Ink else Color(0xFFDCD8E6), fontSize = 11.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SectionLabel(text: String, color: Color) {
    Text(text, color = color, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.5.sp, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun AiAction(title: String, sub: String, cost: String, photo: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(V.Card).border(2.dp, AiBrush, RoundedCornerShape(20.dp)).press(scaleTo = 0.98f, onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp)) {
            PhotoBox(photo, Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)))
            Box(Modifier.align(Alignment.BottomEnd).size(22.dp).clip(RoundedCornerShape(8.dp)).background(AiBrush).border(2.dp, Color.White, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(11.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = V.Ink, fontSize = 14.5.sp, fontWeight = FontWeight.ExtraBold)
            Text(sub, color = Color(0xFFB4AFC4), fontSize = 11.5.sp, lineHeight = 15.sp)
        }
        Text(cost, color = V.Purple, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xFF241D3D)).padding(horizontal = 7.dp, vertical = 3.dp))
    }
}

@Composable
private fun PhotoTile(icon: ImageVector, label: String, dark: Boolean = false, onClick: () -> Unit) {
    Column(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(if (dark) V.Ink else Color(0xFF1B1824)).press(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = if (dark) V.OnBtn else V.Ink, modifier = Modifier.size(20.dp))
        Text(label, color = if (dark) V.OnBtn else V.Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun AiChip(text: String, onClick: () -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFF241D3D)).press(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!text.startsWith("✦")) { Icon(Icons.Rounded.AutoAwesome, null, tint = V.Purple, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(5.dp)) }
        Text(text, color = Color(0xFFC9B8FF), fontSize = 12.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun ListenChip(ad: Ad) {
    val ctx = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    AiChip(if (busy) "Getting ready…" else if (Player.now == "voice") "■ Stop" else "▶ Listen") {
        if (Player.now == "voice") { Player.stop(); return@AiChip }
        if (busy) return@AiChip
        busy = true
        Ui.scope.launch {
            val st = Store.state
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    var a = ad
                    if (a.script.isBlank()) { a = a.copy(script = Backend.script(st.brand, a, st.lang)); Store.keep(a) }
                    Backend.voice(ctx, a.script, a.voiceWho, st.lang)
                }
            }
            busy = false
            r.onSuccess { Player.play(it, "voice") }.onFailure { Ui.toast(it.message ?: "Couldn't make the voice. Please try again.") }
        }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, bg: Color, fg: Color, title: String, sub: String?, value: String? = null, red: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).press(scaleTo = 0.98f, onClick = onClick).padding(vertical = 10.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(bg), contentAlignment = Alignment.Center) { Icon(icon, null, tint = fg, modifier = Modifier.size(19.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (red) Color(0xFFFF6B6B) else V.Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            sub?.let { Text(it, color = Color(0xFF9590A8), fontSize = 11.5.sp) }
        }
        value?.let { Text(it, color = Color(0xFF9590A8), fontSize = 12.5.sp, fontWeight = FontWeight.Bold) }
        if (!red) Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF6E6A7E), modifier = Modifier.size(18.dp))
    }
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
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = V.Purple))
                Spacer(Modifier.height(8.dp))
                Text(if (busy) "✦ Writing…" else "✦ Write with AI", color = V.Purple, fontWeight = FontWeight.Bold,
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
        confirmButton = { TextButton({ onSave(ad.copy(script = v.trim())); onClose() }) { Text("Save", color = V.Purple, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClose) { Text("Cancel", color = V.Ink2) } },
    )
}

@Composable
private fun WordRow(label: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1B1824))
        .press(scaleTo = 0.98f, onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Color(0xFF9590A8), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Text(value.ifBlank { "Tap to add" }, color = V.Ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF6E6A7E), modifier = Modifier.size(18.dp))
    }
}

/** A panel that slides up from the bottom over a dim backdrop, with a title and a close button. */
/** The owner picked a text look: every scene takes that look's font (the AI's places, highlights and movement stay). */
private fun withLook(ad: Ad, k: String): Ad {
    val own = k.isNotBlank()
    fun mark(d: String) = runCatching { org.json.JSONObject(d.ifBlank { "{}" }).put("own", own).toString() }.getOrDefault(d)
    val sc = ad.sceneList
    return ad.copy(look = k, tpl = "big", td = if (ad.td.isBlank()) "" else mark(ad.td),
        scenes = if (sc.size > 1) Scene.write(sc.map { if (it.d.isBlank()) it else it.copy(d = mark(it.d)) }) else ad.scenes, script = "")
}

@Composable
private fun ChangeTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.testTag("tile-$label").clip(RoundedCornerShape(14.dp)).background(if (on) tint.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
        .border(1.dp, if (on) tint else Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp)).press(scaleTo = 0.94f, onClick = onClick).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp))
        Text(label, color = V.Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun Panel(open: Boolean, title: String?, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.animation.AnimatedVisibility(open, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0xFF0F0C19).copy(alpha = 0.78f)).pointerInput(Unit) { detectTapGestures { onClose() } })
    }
    androidx.compose.animation.AnimatedVisibility(open,
        enter = androidx.compose.animation.slideInVertically(spring(dampingRatio = 0.82f, stiffness = 420f)) { it },
        exit = androidx.compose.animation.slideOutVertically { it },
        modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(V.Card)
                .pointerInput(Unit) { detectTapGestures { } }
                .navigationBarsPadding().imePadding().padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 20.dp)) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF3A3546)))
                Spacer(Modifier.height(12.dp))
                if (title != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                        Text(title, color = V.Ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                        Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1B1824)).press(onClick = onClose), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, "Close", tint = V.Ink, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                content()
            }
        }
    }
}
