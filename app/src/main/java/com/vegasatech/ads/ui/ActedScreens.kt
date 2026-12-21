package com.vegasatech.ads.ui

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Acted
import com.vegasatech.ads.data.ActedAd
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Presenter
import com.vegasatech.ads.data.Report
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.ActedMaker
import com.vegasatech.ads.render.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/*
 * Acted ads in the app (the same as on the website):
 *  the "Acted ad" card on "What should we make?" -> pick a presenter (they say hello in your language), add up to 5 photos
 *  -> the free preview (the 4 pictures and the lines) -> "Make the full video" -> the phone puts it together -> share.
 */
object ActedFlow {
    var offer by mutableStateOf("")                      // what the ad is about (from Home)
    var lang by mutableStateOf("Hindi")
    val photos = mutableStateListOf<String>()           // their own photos for the ad (up to 5)
    var busy by mutableStateOf(false)
    // the job being made, its latest status from the server, and the video being put together on the phone
    var status by mutableStateOf<JSONObject?>(null)
    var error by mutableStateOf<String?>(null)
    var putting by mutableStateOf(false)
    var part by mutableStateOf(0f)
    var frame by mutableStateOf<Bitmap?>(null)
    private var job: Job? = null

    /** Opens the presenter page for [said]. */
    fun open(ctx: Context, said: String) {
        if (said.trim().length < 3) { Ui.toast("Type what your ad is about on Home first, like \"Gym, first week free\"."); return }
        offer = said.trim(); lang = Acted.langOf(Store.state.lang); photos.clear(); error = null
        // still making the last one: show that, never start another by mistake
        Acted.job(ctx)?.let { Ui.go(Route.ActedMaking(it)); return }
        Ui.go(Route.ActedPick)
    }

    /** Starts the ad with presenter [p]: the server writes the scenes and makes the 4 preview pictures. */
    fun start(ctx: Context, p: Presenter) {
        if (busy) return
        busy = true; error = null
        Ui.scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { Acted.start(ctx, p.id, lang, Store.state.brand.name, offer, photos.toList()) } }
            busy = false
            r.onSuccess { id -> Acted.setJob(ctx, id); status = null; Ui.stack.removeAll { it is Route.ActedPick }; Ui.go(Route.ActedMaking(id)) }
                .onFailure { e -> if (e !is Backend.Problem) Report.problem("acted start", e); Ui.toast((e as? Backend.Problem)?.message ?: "We couldn't start your acted ad. Please try again.") }
        }
    }

    /** Follows job [id] until the preview, then (after "Make the full video") until it's done, and puts the video together. */
    private var following: String? = null
    fun follow(ctx: Context, id: String) {
        // another ad than the one shown last: start clean
        if (following != id) { job?.cancel(); status = null; error = null; part = 0f; frame = null; following = id }
        if (job?.isActive == true) return
        job = Ui.scope.launch {
            while (true) {
                val r = withContext(Dispatchers.IO) { runCatching { Acted.status(id) } }
                val o = r.getOrNull()
                if (o == null) {
                    val m = r.exceptionOrNull()?.message.orEmpty()
                    if (m.contains("not found", true)) { Acted.setJob(ctx, null); error = "This ad isn't on our server any more. Please make a new one."; return@launch }
                    delay(4000); continue
                }
                status = o
                o.optJSONObject("look")?.let { Acted.setLast(ctx, it) }
                when (o.optString("stage")) {
                    "failed" -> { error = o.optString("error").ifBlank { "We couldn't make your acted ad this time. Please try again." }; return@launch }
                    "preview" -> return@launch            // waiting for "Make the full video"
                    "done" -> { o.optJSONObject("ready")?.let { put(ctx, id, it, o) }; return@launch }
                }
                delay(3500)
            }
        }
    }

    /** "Make the full video". The server says if it can be made now (payments for acted ads are opening soon). */
    fun go(ctx: Context, id: String) {
        if (busy) return
        busy = true
        Ui.scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { Acted.go(id) } }
            busy = false
            r.onSuccess { o -> status = o; job?.cancel(); follow(ctx, id) }
                .onFailure { e -> Ui.toast((e as? Backend.Problem)?.message ?: "Something went wrong. Please try again.") }
        }
    }

    /** Try again after a failure: carries on from where it stopped, keeping what's already made. */
    fun retry(ctx: Context, id: String) {
        Ui.scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { Acted.retry(id) } }
            val o = r.getOrNull()
            if (o != null && o.optString("stage") != "failed") { error = null; status = o; job?.cancel(); follow(ctx, id) }
            else { Acted.setJob(ctx, null); error = null; status = null; Ui.stack.removeAll { it is Route.ActedMaking }; Ui.go(Route.ActedPick) }
        }
    }

    private suspend fun put(ctx: Context, id: String, ready: JSONObject, o: JSONObject) {
        if (putting) return
        putting = true; part = 0f; frame = null
        val pics = o.optJSONArray("pics")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
        val out = File(Store.mediaDir(ctx), "acted_$id.mp4")
        val r = runCatching { ActedMaker.make(ctx, ready, pics, out) { p -> Ui.scope.launch { part = p.part; p.frame?.let { frame = it } } } }
        putting = false
        r.onSuccess {
            val cover = runCatching { withContext(Dispatchers.IO) { Acted.file(ctx, pics.firstOrNull() ?: "/ads/presenter/${ready.optInt("presenter")}-0.jpg", "jpg").absolutePath } }.getOrDefault("")
            Acted.keep(ctx, ActedAd(id, ready.optInt("presenter"), ready.optString("pname"), ready.optString("name"), out.absolutePath, cover))
            Acted.setJob(ctx, null)
        }.onFailure { e -> if (e !is Backend.Problem) Report.problem("acted video", e); error = (e as? Backend.Problem)?.message ?: "We couldn't put your video together. Please try again." }
    }
}

/** A server picture, shown once it's on the phone. */
@Composable
private fun ServerPic(path: String, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val f by produceState<String?>(null, path) { value = withContext(Dispatchers.IO) { runCatching { Acted.file(ctx, path, "jpg").absolutePath }.getOrNull() } }
    Box(modifier.background(V.Card)) { f?.let { PhotoBox(it, Modifier.fillMaxSize()) } }
}

/** The "Acted ad" card on "What should we make?": the highlighted, premium option. */
@Composable
fun ActedCard(said: String) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(18.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF40210A), Color(0xFF2A1440))))
        .border(1.5.dp, V.Gold, RoundedCornerShape(18.dp))
        .press(scaleTo = 0.98f) { ActedFlow.open(ctx, said) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).clip(RoundedCornerShape(14.dp))) { ServerPic("/ads/presenter/0-0.jpg", Modifier.fillMaxSize()) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Acted ad", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta)
                Spacer(Modifier.width(7.dp))
                Text("PREMIUM", color = Color(0xFF3A2A00), fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(V.Gold).padding(horizontal = 6.dp, vertical = 2.dp))
            }
            Text("A presenter acts in your ad and speaks your language. Free preview first, then ₹${Acted.PRICE}.", color = Color(0xFFE6E0F2), fontSize = 12.5.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Pick a presenter: they say hello in the chosen language. Up to 5 of their own photos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActedPickScreen() {
    val ctx = LocalContext.current
    val list by produceState<List<Presenter>?>(null) { value = withContext(Dispatchers.IO) { runCatching { Acted.presenters() }.getOrDefault(emptyList()) } }
    var picked by remember { mutableStateOf<Presenter?>(null) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { runCatching { player[0]?.release() } } }
    fun hello(p: Presenter) {
        Ui.scope.launch {
            val f = withContext(Dispatchers.IO) { Acted.hello(ctx, p.id, ActedFlow.lang) } ?: return@launch
            runCatching { player[0]?.release(); player[0] = MediaPlayer().apply { setDataSource(f.absolutePath); prepare(); start() } }
        }
    }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 18.dp, end = 18.dp, bottom = 118.dp)) {
                DkTitle("Pick your\npresenter", "Tap one to hear them say hello. They act in your ad and speak every line.", glow = "presenter", size = 28)
                Text("LANGUAGE", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Acted.LANGS.forEach { (k, label) -> DkChip(label, on = ActedFlow.lang == k) { ActedFlow.lang = k; picked?.let { hello(it) } } }
                }
                Spacer(Modifier.height(14.dp))
                when {
                    list == null -> Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = V.Pink) }
                    list!!.isEmpty() -> Text("Couldn't load the presenters. Please check your internet and try again.", color = V.Muted, fontSize = 14.sp)
                    else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = 3) {
                        list!!.forEach { p ->
                            val on = picked?.id == p.id
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(if (on) Color(0x33FF3D8B) else V.Card)
                                .border(if (on) 2.dp else 1.dp, if (on) V.Pink else V.Border, RoundedCornerShape(16.dp))
                                .press(scaleTo = 0.97f) { picked = p; hello(p) }.padding(6.dp)) {
                                ServerPic("/ads/presenter/${p.id}-0.jpg", Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp)))
                                Row(Modifier.padding(top = 6.dp, start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(p.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    if (on) Icon(Icons.Rounded.VolumeUp, null, tint = V.Pink, modifier = Modifier.size(15.dp))
                                }
                                Text(p.tags.take(2).joinToString(" · "), color = V.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
                            }
                        }
                    }
                }
                picked?.let { p -> p.text[ActedFlow.lang]?.let { Text("“$it”", color = V.Lilac, fontSize = 13.5.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 14.dp)) } }
                Text("YOUR PHOTOS (UP TO 5, IF YOU HAVE THEM)", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(top = 18.dp, bottom = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActedFlow.photos.forEachIndexed { i, ph ->
                        Box(Modifier.size(70.dp).clip(RoundedCornerShape(12.dp))) {
                            PhotoBox(ph, Modifier.fillMaxSize())
                            Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).press { ActedFlow.photos.removeAt(i) }, contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Close, "Remove", tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                    if (ActedFlow.photos.size < 5) Box(Modifier.size(70.dp).clip(RoundedCornerShape(12.dp)).border(1.5.dp, V.Border, RoundedCornerShape(12.dp))
                        .press { Ui.pickPhoto { if (ActedFlow.photos.size < 5) ActedFlow.photos.add(it) } }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, "Add a photo", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                Text("Your place, products or team. The AI puts each one in the scene where it fits. No photos? It makes every picture.", color = V.Muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        DkFooter {
            WhiteButton(if (ActedFlow.busy) "Starting…" else if (picked == null) "Pick a presenter" else "Make my free preview", Modifier.weight(1f), enabled = picked != null && !ActedFlow.busy) {
                picked?.let { ActedFlow.start(ctx, it) }
            }
        }
    }
}

/** The acted ad being made: steps, then the free preview, then the video put together on the phone and shared. */
@Composable
fun ActedMakingScreen(id: String) {
    val ctx = LocalContext.current
    LaunchedEffect(id) { Acted.load(ctx); if (Acted.get(id)?.video.isNullOrBlank()) ActedFlow.follow(ctx, id) }
    val made = Acted.get(id)?.takeIf { it.video.isNotBlank() && File(it.video).exists() }
    BackHandler { Ui.back() }
    DkPage {
        if (made != null) { ActedReady(made); return@DkPage }
        val s = ActedFlow.status
        val pname = s?.optString("pname").orEmpty().ifBlank { "Your presenter" }
        val stage = s?.optString("stage").orEmpty()
        val pics = s?.optJSONArray("pics")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 130.dp)) {
                val err = ActedFlow.error
                if (err != null) {
                    DkTitle("Something went wrong", null, size = 26)
                    Text(err, color = Color(0xFFFF9BB0), fontSize = 14.5.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 10.dp))
                } else if (stage == "preview" && !ActedFlow.putting) {
                    Text("Your free preview is ready", color = Color(0xFF2BD4B0), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
                    DkTitle("Here's $pname\nin your ad", null, size = 28)
                    val lines = s?.optJSONObject("words")?.optJSONArray("lines")
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        pics.chunked(2).forEachIndexed { r, two ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                two.forEachIndexed { c, u ->
                                    val i = r * 2 + c
                                    Box(Modifier.weight(1f).aspectRatio(9f / 16f).clip(RoundedCornerShape(16.dp))) {
                                        ServerPic(u, Modifier.fillMaxSize())
                                        lines?.optString(i)?.takeIf { it.isNotBlank() }?.let {
                                            Text(it, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 15.sp,
                                                modifier = Modifier.align(Alignment.BottomCenter).padding(6.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 8.dp, vertical = 5.dp))
                                        }
                                    }
                                }
                                if (two.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    Text("In the full video these 4 scenes move, $pname speaks every line in your language, with music, effects and your price.",
                        color = V.Muted, fontSize = 13.5.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 14.dp))
                } else {
                    DkTitle("$pname is making\nyour ad", null, size = 28)
                    val step = s?.optInt("step") ?: 0
                    val rows = listOf("Writing 4 scenes and the words", "Taking the 4 pictures",
                        "Bringing the scenes to life" + (if (stage == "clips") " · ${s?.optInt("clipsDone") ?: 0} of 4" else ""), "Adding voice", "Putting your video together")
                    val doneAt = listOf(1, 2, 4, 5, 6)
                    rows.forEachIndexed { i, t ->
                        val done = if (i == 4) ActedFlow.part >= 1f else step >= doneAt[i]
                        val now = !done && (if (i == 4) ActedFlow.putting else step == doneAt[i] - 1 || (i == 2 && step == 3))
                        Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (done) Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF2BD4B0), modifier = Modifier.size(21.dp))
                            else if (now) CircularProgressIndicator(color = V.Pink, strokeWidth = 2.5.dp, modifier = Modifier.size(19.dp))
                            else Box(Modifier.size(21.dp).clip(CircleShape).border(2.dp, V.Border, CircleShape))
                            Spacer(Modifier.width(12.dp))
                            Text(t, color = if (done || now) Color.White else V.Muted, fontSize = 15.sp, fontWeight = if (now) FontWeight.ExtraBold else FontWeight.Medium)
                        }
                        if (i == 1 && pics.isNotEmpty()) Row(Modifier.padding(start = 33.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pics.forEach { u -> ServerPic(u, Modifier.width(48.dp).height(66.dp).clip(RoundedCornerShape(8.dp))) }
                        }
                    }
                    val total = ((s?.optInt("step") ?: 0) + (if (ActedFlow.putting) ActedFlow.part else 0f)) / 6f
                    Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(8.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFF221C30))) {
                        Box(Modifier.fillMaxWidth(total.coerceIn(0.04f, 1f)).height(8.dp).background(Brush.horizontalGradient(listOf(V.Pink, V.Gold))))
                    }
                    Text(when { ActedFlow.putting -> "Almost done"; step >= 3 -> "About 2 minutes left"; else -> "Your free preview: about 1 minute" },
                        color = V.Gold, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                    ActedFlow.frame?.let { f ->
                        Image(f.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally).width(150.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(16.dp)))
                    }
                    Text("You can leave this page and come back. We'll carry on from where it got to.", color = V.Muted, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 14.dp))
                }
            }
        }
        val err = ActedFlow.error
        if (err != null) DkFooter {
            GhostButton("New ad", Modifier.weight(0.8f)) { Acted.setJob(ctx, null); ActedFlow.error = null; ActedFlow.status = null; Ui.stack.removeAll { it is Route.ActedMaking }; Ui.go(Route.ActedPick) }
            WhiteButton("Try again", Modifier.weight(1.2f), icon = Icons.Rounded.Refresh) { ActedFlow.retry(ctx, id) }
        } else if (stage == "preview" && !ActedFlow.putting) DkFooter {
            GhostButton("Other presenter", Modifier.weight(0.9f)) { Acted.setJob(ctx, null); ActedFlow.status = null; Ui.stack.removeAll { it is Route.ActedMaking }; Ui.go(Route.ActedPick) }
            Text(if (ActedFlow.busy) "Starting…" else "Make full video · ₹${Acted.PRICE}", color = Color(0xFF3A2A00), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1.4f).clip(RoundedCornerShape(99.dp)).background(Brush.horizontalGradient(listOf(Color(0xFFFFB547), V.Gold)))
                    .press(enabled = !ActedFlow.busy) { ActedFlow.go(ctx, id) }.padding(vertical = 16.dp))
        }
    }
}

/** The finished acted ad: watch, share, save. */
@Composable
private fun ActedReady(a: ActedAd) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        DkTop({ Ui.back() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 110.dp)) {
            Text("Your acted ad is ready", color = Color(0xFF2BD4B0), fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
            DkTitle(a.name.ifBlank { "With ${a.pname}" }, null, size = 28)
            Box(Modifier.padding(top = 12.dp).align(Alignment.CenterHorizontally).fillMaxWidth(0.72f).aspectRatio(9f / 16f).clip(RoundedCornerShape(20.dp)).background(Color.Black)) {
                androidx.compose.runtime.key(a.video) { VideoPlayer(a.video, Modifier.fillMaxSize()) }
            }
            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("Instagram", Modifier.weight(1f), icon = Icons.Rounded.Share) { Media.share(ctx, File(a.video), a.name, whatsApp = false, instagram = true) }
                GhostButton("Facebook", Modifier.weight(1f), icon = Icons.Rounded.Share) { Media.share(ctx, File(a.video), a.name, whatsApp = false, facebook = true) }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton("Save to phone", Modifier.weight(1f), icon = Icons.Rounded.Download) { Ui.toast(if (Media.saveToGallery(ctx, File(a.video))) "Saved to your gallery ✓" else "Couldn't save it. Please try again.") }
                GhostButton("Make another", Modifier.weight(1f), icon = Icons.Rounded.Refresh) { Ui.stack.removeAll { it is Route.ActedMaking }; Ui.go(Route.ActedPick) }
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        DkFooter {
            Row(Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(999.dp)).background(V.Green).press(scaleTo = 0.97f) { Media.share(ctx, File(a.video), a.name, whatsApp = true) },
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Share, null, tint = Color(0xFF06301A), modifier = Modifier.size(19.dp)); Spacer(Modifier.width(8.dp))
                Text("Share on WhatsApp", color = Color(0xFF06301A), fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** "Acted ads": a small row of the ones made (for My ads). */
@Composable
fun ActedRow() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { Acted.load(ctx) }
    val list = Acted.list.filter { it.video.isNotBlank() && File(it.video).exists() }
    val making = remember { Acted.job(ctx) }
    if (list.isEmpty() && making == null) return
    Text("ACTED ADS", color = V.Muted, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 8.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (making != null) Box(Modifier.width(96.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(14.dp)).background(V.Card).press { Ui.go(Route.ActedMaking(making)) }, contentAlignment = Alignment.Center) {
            Text("Making…", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        list.forEach { a ->
            Box(Modifier.width(96.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(14.dp)).background(V.Card).press { Ui.go(Route.ActedMaking(a.id)) }) {
                if (a.cover.isNotBlank()) PhotoBox(a.cover, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f)))))
                Text("With ${a.pname}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(7.dp))
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(26.dp))
            }
        }
    }
    Spacer(Modifier.height(12.dp))
}
