package com.vegasatech.ads.ui

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.ui.platform.testTag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.automirrored.rounded.Send
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.Canvas
import com.vegasatech.ads.render.AdRenderer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Scene
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.Photos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.absoluteValue

/*
 * The Create flow, one simple question per page:
 *   Create (what to make) -> Pick (AI made 3, pick one) -> Music (videos only) -> Making -> Ready -> Post
 */

/** What can be made: the app's size key, the name, the small line. */
data class SizeOption(val key: String, val name: String, val sub: String)
val SIZES = listOf(
    SizeOption("video", "Video ad", "8 seconds, with music"),
    SizeOption("reel", "Reel", "15 seconds, for Instagram"),
    SizeOption("carousel", "Carousel", "3 to 5 slides people swipe"),
    SizeOption("post", "Photo post", "one picture for the feed"),
    SizeOption("story", "Status or story", "WhatsApp and Instagram"),
    SizeOption("flyer", "Poster to print", "for your shop or events"),
)

/** The 20 background moods (the same as the website), with a few plain words about each. An ad's music can be a mood or one of its versions ("festive-2"). */
data class Track(val id: String, val name: String, val sub: String)
val TRACKS = listOf(
    Track("business", "Clean business", "modern, steady beat"), Track("upbeat", "Happy & upbeat", "claps and guitar"),
    Track("cinematic", "Cinematic", "big and inspiring"), Track("lofi", "Chill lo-fi", "soft and cool"),
    Track("bollywood", "Bollywood pop", "tabla and synths"), Track("bhangra", "Punjabi bhangra", "dhol and tumbi"),
    Track("festive", "Indian festive", "dhol and shehnai"), Track("luxury", "Luxury", "smooth and classy"),
    Track("calm", "Calm", "soft piano"), Track("devotional", "Peaceful", "flute and temple bells"),
    Track("hills", "Hills and nature", "flute and guitar"), Track("playful", "Fun and playful", "ukulele and bells"),
    Track("shaadi", "Shaadi", "shehnai and baraat dhol"), Track("garba", "Garba & Navratri", "dandiya beat"),
    Track("sufi", "Sufi", "harmonium and claps"), Track("xmas", "Christmas & New Year", "sleigh bells and piano"),
    Track("sale", "Sale hype", "fast and exciting"), Track("kids", "Kids & school", "happy and bouncy"),
    Track("south", "South Indian", "nadaswaram and veena"), Track("gym", "Gym & workout", "heavy drums, high energy"),
)
/** The mood of a track id: "festive-2" -> "festive". */
fun moodOf(id: String) = id.substringBefore("-")
fun trackOf(id: String) = TRACKS.firstOrNull { it.id == moodOf(id) }

/** The Create flow's state: what they asked for, the size, and the 3 ads the AI made. */
object Flow {
    var want by mutableStateOf("")
    var fmt by mutableStateOf("video")
    var understood by mutableStateOf("")
    val made = mutableStateListOf<Ad>()
    var busy by mutableStateOf(false)
    var unseen by mutableStateOf(false)   // the 3 ads finished (or failed) while they were away from that page: Home shows it
    var error by mutableStateOf<String?>(null)
    var step by mutableStateOf(0)          // 0 reading, 1 writing, 2 pictures (while busy)
    var scenesN by mutableStateOf(5)       // story videos: 3 (quick) or 5 (full story) scenes
    var voice by mutableStateOf("woman")  // who reads video ads: "none" (music only), "woman" or "man" (picked on "What should we make?")
    var premium by mutableStateOf(false)   // "Premium video": every scene of the ad they pick becomes real AI moving video
    var checking by mutableStateOf(false)  // asking the AI if anything important is missing
    /** The questions for this ad (0-3), asked one by one, and where we are. */
    var questions by mutableStateOf<List<Backend.Ask>>(emptyList())
    var qi by mutableStateOf(0)
    private val answers = mutableStateListOf<String>()
    val question: Backend.Ask? get() = questions.getOrNull(qi)
    fun answerAt(i: Int) = answers.getOrNull(i) ?: ""
    private var extra = ""                 // their answer to the quick question, added to what they asked
    val drafts = mutableStateListOf<String>()   // the 3 ads' headlines, shown while their pictures are made
    val mine = mutableStateListOf<Mine>()      // their own photos and videos (Home's +): these go into the ads first
    var homeText by mutableStateOf("")         // what they typed on Home (kept while they move around)
    var fmtPicked by mutableStateOf(false)     // they chose the kind themselves: stop guessing it from their words
    var picsDone by mutableStateOf(0)
    var startedAt by mutableStateOf(0L)
    private var run = 0
    /** The scene pictures being made for a story video, by ad. Making waits for them. */
    val storyJobs = mutableMapOf<String, kotlinx.coroutines.Deferred<Unit>>()
    var storyDone by mutableStateOf(0)

    /** "Make 3 ads": first check if one important thing is missing (asked once), then make. */
    /** How far the 3 ads are, for the strip on Home. */
    fun progress(): Float = when { !busy -> 1f; step == 0 -> 0.15f; step == 1 -> 0.35f; else -> 0.35f + 0.6f * (picsDone / 3f).coerceAtMost(1f) }

    /** Back to the page with the 3 ads (still being made, or ready). */
    fun reopen() { unseen = false; Ui.stack.removeAll { it is Route.Pick }; Ui.go(Route.Pick) }

    /** They left the page: tell them when the ads are ready (or if it didn't work). */
    private fun finished() {
        if (Ui.route == Route.Pick) return
        unseen = true
        if (error != null) Ui.toast("Couldn't make your 3 ads. Open them from Home to try again.") else { Ui.toast("Your 3 ads are ready ✓"); Sfx.sparkle() }
    }

    fun begin(ctx: Context) {
        // Still making the last 3: show those, never start another set by mistake
        if (busy) { Ui.toast("Your 3 ads are still being made"); reopen(); return }
        if (checking || want.isBlank()) return
        extra = ""
        if (Ui.demo) { make(ctx); return }
        checking = true
        Ui.scope.launch {
            val st = Store.state
            val qs = withContext(Dispatchers.IO) { Backend.asks(st.brand, want, fmt, st.lang) }
            checking = false
            if (qs.isNotEmpty()) { questions = qs; qi = 0; answers.clear(); repeat(qs.size) { answers.add("") }; Ui.go(Route.Ask) } else make(ctx)
        }
    }

    /** Their answer to this question (blank = skip): the next question, or make once the last is answered. */
    fun answer(ctx: Context, a: String) {
        val q = question ?: return
        if (qi < answers.size) answers[qi] = a.trim()
        // Where they are, when they're open and their number are kept with the business, so the AI never asks again
        if (a.isNotBlank()) when (q.key) {
            "landmark" -> Store.brand { it.copy(landmark = a.trim().take(80)) }
            "hours" -> Store.brand { it.copy(hours = a.trim().take(40)) }
            "phone" -> if (Store.state.brand.phone.isBlank()) Store.brand { it.copy(phone = a.trim().take(20)) }
        }
        if (qi < questions.size - 1) { qi += 1; return }
        extra = questions.indices.filter { answerAt(it).isNotBlank() }.joinToString("") { "\n${questions[it].q} ${answerAt(it)}" }
        Ui.stack.removeAll { it is Route.Ask }
        make(ctx)
    }

    /** Back on the questions page: the question before, or leave. */
    fun askBack() { if (qi > 0) qi -= 1 else Ui.back() }

    /** Make with answers already given (the first-time path asks its own questions). */
    fun makeWith(ctx: Context, answers: String) { extra = answers; make(ctx) }

    /** Opens Create with these words (empty = they type on the page) and maybe a size already picked. */
    fun start(words: String = "", kind: String? = null) {
        // One place to ask: everything that starts an ad (reminders, ideas, empty pages) opens Home with the words filled in
        homeText = words.trim()
        if (kind != null) { fmt = kind; fmtPicked = true } else fmtPicked = false
        Ui.sheet = Sheet.None
        Ui.stack.clear(); Ui.tab = 0
    }

    /** The size the AI suggests from the words (they can change it). */
    fun suggest(words: String): String {
        val w = words.lowercase()
        return when {
            Regex("poster|print|flyer|pamphlet|banner").containsMatchIn(w) -> "flyer"
            Regex("carousel|slides|steps|reasons|tips").containsMatchIn(w) -> "carousel"
            Regex("status|story|wish|greeting|happy ").containsMatchIn(w) -> "story"
            Regex("reel").containsMatchIn(w) -> "reel"
            else -> "video"
        }
    }

    /** AI reads what they want and makes 3 different ads, each with its own picture. One AI ad (and one AI picture). */
    fun make(ctx: Context) {
        if (busy || want.isBlank()) return
        val n = ++run
        unseen = false
        busy = true; error = null; step = 0; made.clear(); drafts.clear(); picsDone = 0; startedAt = System.currentTimeMillis()
        Ui.stack.removeAll { it is Route.Pick }
        Ui.go(Route.Pick)
        Ui.scope.launch {
            val st = Store.state
            val brandPal = if (st.theme != null) -1 else null
            if (Ui.demo) { delay(400); made.addAll(demoAds()); understood = "An ad for your AI ad app"; busy = false; return@launch }
            val moving = fmt == "video" || fmt == "reel"
            val own = mine.toList()
            val note = if (own.isEmpty()) "" else "\n(They add ${own.count { it.video }} of their own videos and ${own.count { !it.video }} photos of their shop or product; the first scenes show those.)"
            val r = withContext(Dispatchers.IO) { runCatching { Backend.make3(st.brand, want + extra + note, fmt, st.lang, if (moving) scenesN else 0) } }
            if (n != run) return@launch
            r.onFailure { if (it !is com.vegasatech.ads.data.Backend.Problem) com.vegasatech.ads.data.Report.problem("make 3 ads", it); error = it.message ?: "Couldn't reach the AI. Please try again."; busy = false; Ui.refreshUsage(); finished(); return@launch }
            val res = r.getOrThrow()
            understood = res.understood; step = 1
            drafts.addAll(res.ads.map { m -> (m.scenes.firstOrNull()?.words ?: m.big).ifBlank { m.big } })
            val base = (0 until Catalog.PAL.size).shuffled()
            val asked = (want + extra).trim().take(400)
            val ads = res.ads.mapIndexed { i, m -> Backend.toAd(m, fmt, brandPal ?: base[i % base.size], st.brand.phone, st.brand).copy(want = asked) }
            step = 2
            val pics = withContext(Dispatchers.IO) {
                res.ads.mapIndexed { i, m ->
                    async {
                        val pic = when {
                            // Their own photo or video first: no AI picture needed
                            own.isNotEmpty() -> own[i % own.size].still
                            // Story videos: every cover is an AI picture of scene 1 (the other scenes are made for the one they pick)
                            m.scenes.size > 1 -> runCatching { Backend.aiProduct(ctx, m.scenes[0].pic, "life", m.season, i, tall = true) }.getOrNull()
                                ?: runCatching { Backend.photoFor(ctx, res.subject, tall = true, n = i) }.getOrNull() ?: ""
                            m.look == "bold" -> ""
                            m.look == "photo" -> runCatching { Backend.aiProduct(ctx, m.picture.ifBlank { res.subject }, "studio", m.season, i) }.getOrNull()
                                ?: runCatching { Backend.photoFor(ctx, m.picture.ifBlank { res.subject }, tall = true, n = i) }.getOrNull() ?: ""
                            else -> runCatching { Backend.photoFor(ctx, m.picture.ifBlank { res.subject }, tall = true, n = i) }.getOrNull()
                                ?: Photos.forSeason(m.season, i) ?: ""
                        }
                        withContext(Dispatchers.Main) { picsDone++ }
                        pic
                    }
                }.map { it.await() }
            }
            if (n != run) return@launch
            made.addAll(ads.mapIndexed { i, a ->
                val bg = pics.getOrElse(i) { "" }
                val sc = a.sceneList
                // their own media fills the first scenes (no stock clip there: clip words cleared); the rest stay for clips and AI pictures
                val withMine = sc.mapIndexed { k, c ->
                    val m = own.getOrNull(k)
                    when { m != null -> c.copy(bg = m.still, video = if (m.video) m.path else "", clip = ""); k == 0 -> c.copy(bg = bg); else -> c }
                }
                a.copy(bg = bg, scenes = if (sc.size > 1) Scene.write(withMine) else a.scenes)
            })
            busy = false
            Sfx.sparkle()
            Ui.refreshUsage()
            finished()
        }
    }

    /** Screenshot builds: 3 ready ads, no AI. */
    private fun demoAds(): List<Ad> {
        val slides = if (fmt == "carousel") "No designer? No problem.|Type what you need|AI makes 3 ads|Try it free today" else ""
        val sc = if (fmt == "video" || fmt == "reel") Scene.write(listOf(
            Scene("hook", "No time to design?", "Your shop needs ads every day", "", "res:stock_any_0"),
            Scene("product", "Just say what you want", "In your own language", "", "res:stock_shop_0"),
            Scene("offer", "AI makes 3 ads", "Pictures, words and music", "", "res:fest_newyear_0"),
            Scene("trust", "Made in Pathankot", "For small shops like yours", "", "res:stock_food_0"),
            Scene("action", "Try Jingle free", "Download today", "", "res:stock_event_0"),
        ).take(scenesN)) else ""
        return listOf(
            Ad(title = "Ads in 30 seconds.", sub = "Made by AI.", badge = "NEW", cta = "Get Jingle", pal = 1, fmt = fmt, bg = "res:stock_any_0", music = "business", slides = slides, scenes = sc, voiceOn = false, why = "Short and clear, shows the app working"),
            Ad(title = "No designer? No problem.", sub = "AI makes your ads", badge = "", cta = "Try free", pal = 3, fmt = fmt, bg = "", music = "upbeat", slides = slides, voiceOn = false, tpls = "big|minimal|split", why = "Big words people read in one second"),
            Ad(title = "New year, new ads.", sub = "Make yours today", badge = "2027", cta = "Get Jingle", pal = 0, fmt = fmt, bg = "res:fest_newyear_0", music = "cinematic", slides = slides, voiceOn = false, season = "newyear", why = "Uses the New Year mood"),
        )
    }

    /** They picked one: keep it, then music (videos) or straight to ready. */
    fun use(ctx: Context, adIn: Ad) {
        val v = if (adIn.isVideo) adIn.copy(voiceOn = voice != "none", voiceWho = if (voice == "man") "man" else "woman") else adIn
        val ad = if (premium && v.isStory) v.copy(alive = true) else v
        Store.keep(ad)
        homeText = ""; mine.clear(); fmtPicked = false   // Home starts fresh for the next ad
        if (ad.isStory) makeScenePictures(ctx, ad)
        if (ad.isVideo) Ui.go(Route.Music(ad.id)) else Ui.openReady(ad.id)
    }

    /** While they pick the music: a real moving clip for each scene that has clip words (free stock video),
     *  then AI pictures only for the scenes still without a picture (one AI video). */
    fun makeScenePictures(ctx: Context, ad: Ad) {
        if (storyJobs[ad.id]?.isActive == true) return
        storyDone = 0
        storyJobs[ad.id] = Ui.scope.async {
            if (Ui.demo) return@async
            // 1) clips, all at once; two scenes never get the same clip
            val sc0 = ad.sceneList
            val used = mutableSetOf<String>()
            val clips = withContext(Dispatchers.IO) {
                sc0.mapIndexed { k, c ->
                    async {
                        // a scene that already has a picture (the one they saw and picked, or their own) keeps it: no stock clip swap
                        if (c.clip.isBlank() || c.video.isNotBlank() || c.bg.isNotBlank()) null
                        else runCatching { Backend.clipFor(ctx, c.clip, scene = "${c.words}. ${c.pic}", n = 0) }.getOrNull()
                    }
                }.map { it.await() }
            }
            val withClips = sc0.mapIndexed { k, c ->
                val got = clips[k]?.takeIf { used.add(it.first) }
                if (got == null) c else c.copy(video = got.first, bg = c.bg.ifBlank { got.second })
            }
            Store.keep((Store.ad(ad.id) ?: ad).copy(scenes = Scene.write(withClips)))
            storyDone = withClips.count { it.bg.isNotBlank() || it.video.isNotBlank() }
            // 2) AI pictures for the rest (their own product and shop scenes, and any clip that wasn't found)
            val need = withClips.withIndex().filter { it.value.bg.isBlank() && it.value.video.isBlank() }
            if (need.isEmpty()) return@async
            val got = withContext(Dispatchers.IO) { runCatching { Backend.story(ctx, need.map { it.value.pic }, ad.season) } }
            got.onFailure { Ui.toast(it.message ?: "Couldn't make all the scene pictures. The video will use the pictures it has.") }
            val pics = got.getOrDefault(emptyList())
            val latest = Store.ad(ad.id) ?: ad
            val fixed = latest.sceneList.mapIndexed { k, c ->
                val j = need.indexOfFirst { it.index == k }
                if (j >= 0) c.copy(bg = pics.getOrNull(j) ?: "") else c
            }
            Store.keep(latest.copy(scenes = Scene.write(fixed)))
            storyDone = fixed.count { it.bg.isNotBlank() || it.video.isNotBlank() }
            Ui.refreshUsage()
        }
    }
}

// ---------------- Page: What should we make? ----------------

@Composable
fun CreateScreen() {
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf(Flow.want.isBlank()) }
    var text by remember { mutableStateOf(Flow.want) }
    val steps = if (Fmt.of(Flow.fmt).let { it == Fmt.VIDEO || it == Fmt.REEL }) 3 else 2
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() }, step = 1, steps = steps)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                Spacer(Modifier.height(16.dp))
                if (editing) {
                    Text("What is it about?", color = V.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 22.dp))
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().height(58.dp).clip(RoundedCornerShape(19.dp))
                        .background(Color.White.copy(alpha = 0.06f)).border(1.dp, V.Purple.copy(alpha = 0.45f), RoundedCornerShape(19.dp)).padding(start = 16.dp, end = 7.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (text.isEmpty()) Text("e.g. Diwali sale on watches", color = Color.White.copy(alpha = 0.35f), fontSize = 15.sp)
                            BasicTextField(text, { text = it.take(300); Flow.want = text }, singleLine = true, cursorBrush = SolidColor(V.Pink),
                                textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = Jakarta), modifier = Modifier.fillMaxWidth())
                        }
                        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(AiBrush).press(scaleTo = 0.88f) {
                            Ui.listen { heard -> text = heard; Flow.want = heard; Flow.fmt = Flow.suggest(heard) }
                        }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(20.dp)) }
                    }
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickIdeas()) { idea -> DkChip(idea) { text = idea; Flow.want = idea; Flow.fmt = Flow.suggest(idea) } }
                    }
                } else {
                    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("✦", color = V.Lilac, fontSize = 14.sp); Spacer(Modifier.width(10.dp))
                        Text(Flow.want, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text("Change", color = V.Lilac, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.press { editing = true }.padding(start = 10.dp))
                    }
                }
                Spacer(Modifier.height(22.dp))
                DkTitle("What should\nwe make?")
                Spacer(Modifier.height(16.dp))
                val suggested = remember(Flow.want) { Flow.suggest(Flow.want) }
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SIZES.forEachIndexed { i, k ->
                        ChoiceRow(k.name, k.sub, selected = Flow.fmt == k.key, suggested = k.key == suggested, modifier = Modifier.enterUp(i),
                            lead = { KindShape(k.key) }) { Flow.fmt = k.key; Sfx.pop(i) }
                    }
                }
                AnimatedVisibility(Flow.fmt == "video" || Flow.fmt == "reel", enter = fadeIn(), exit = fadeOut()) {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp)) {
                        Text("How many scenes?", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, bottom = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(3 to "Quick · 3 pictures", 5 to "Full story · 5 pictures").forEach { (n, sub) ->
                                val on = Flow.scenesN == n
                                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (on) Color.White.copy(alpha = 0.09f) else Color.Transparent)
                                    .border(1.dp, if (on) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                    .press(scaleTo = 0.97f) { Flow.scenesN = n }.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("$n scenes", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                        TickCircle(on)
                                    }
                                    Text(sub, color = V.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        DkFooter {
            AiGlowButton(if (Flow.checking) "Reading what you want…" else "Make 3 ads for me", Modifier.weight(1f), enabled = Flow.want.isNotBlank() && !Flow.checking) { Flow.begin(ctx) }
        }
    }
}

/** Ideas to tap when the box is empty, without spending AI: the next festival and what they sell. */
private fun quickIdeas(): List<String> {
    if (Ui.suggestions.isNotEmpty()) return Ui.suggestions.toList()
    val s = Store.state
    val fest = Catalog.festsSorted().first().first.name
    return (listOf("$fest sale") + s.brand.sellList.take(2).map { "New ${it.lowercase()} arrived" } + listOf("Weekend offer", "Shop opening", "Thank you, customers"))
        .distinctBy { it.lowercase() }.take(6)
}

/** A small outline of each size: a wide video, a tall reel, stacked slides, a square, a tall status, a poster. */
@Composable
fun KindShape(key: String) {
    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(V.Glass), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.size(30.dp)) {
            val st = Stroke(2.dp.toPx()); val r = CornerRadius(4.dp.toPx())
            fun box(w: Float, h: Float, dx: Float = 0f, dy: Float = 0f, a: Float = 1f) =
                drawRoundRect(Color.White.copy(alpha = a), Offset((size.width - w) / 2 + dx, (size.height - h) / 2 + dy), androidx.compose.ui.geometry.Size(w, h), r, style = st)
            fun play(cx: Float, cy: Float) {
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(cx - 3.dp.toPx(), cy - 4.dp.toPx()); lineTo(cx + 4.dp.toPx(), cy); lineTo(cx - 3.dp.toPx(), cy + 4.dp.toPx()); close() }
                drawPath(p, Color.White)
            }
            val u = size.width
            when (key) {
                "video" -> { box(u, u * 0.66f); play(u / 2, u / 2) }
                "reel" -> { box(u * 0.62f, u); play(u / 2, u / 2) }
                "carousel" -> { box(u * 0.62f, u * 0.62f, u * 0.14f, -u * 0.12f, 0.45f); box(u * 0.62f, u * 0.62f, -u * 0.1f, u * 0.08f) }
                "post" -> box(u * 0.84f, u * 0.84f)
                "story" -> box(u * 0.56f, u)
                else -> { box(u * 0.66f, u * 0.92f); drawLine(Color.White, Offset(u * 0.38f, u * 0.5f), Offset(u * 0.62f, u * 0.5f), 2.dp.toPx()) }
            }
        }
    }
}

/** Rows rise and settle one after another when a page opens. */
@Composable
fun Modifier.enterUp(i: Int): Modifier {
    val calm = LocalMotion.current.calm
    val a = remember { Animatable(if (calm) 1f else 0f) }
    LaunchedEffect(Unit) { if (!calm) { delay(40L + i * 55L); a.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 300f)) } }
    return this.graphicsLayer { alpha = a.value.coerceIn(0f, 1f); translationY = (1f - a.value) * 50f }
}

// ---------------- Page: one quick question ----------------

@Composable
fun AskScreen() {
    val ctx = LocalContext.current
    val q = Flow.question ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    val n = Flow.questions.size
    val last = Flow.qi >= n - 1
    var text by remember(Flow.qi) { mutableStateOf(Flow.answerAt(Flow.qi)) }
    BackHandler { Flow.askBack() }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    DkPage(Modifier.imePadding()) {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Flow.askBack() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(AiBrush), contentAlignment = Alignment.Center) { Text("✦", color = Color.White, fontSize = 13.sp) }
                    Spacer(Modifier.width(10.dp))
                    Text(if (n > 1) "Question ${Flow.qi + 1} of $n" else "One quick question", color = V.Lilac, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                DkTitle(q.q, "So your ad says the right thing.", size = 28)
                Spacer(Modifier.height(18.dp))
                AnswerBox(text, { text = it.take(120) }, "Your answer", focus) { Ui.listen { heard -> text = heard } }
                Examples(q.options)
            }
        }
        DkFooter {
            GhostButton("Skip", Modifier.weight(0.7f)) { Flow.answer(ctx, "") }
            WhiteButton(if (last) "Make my ads" else "Next", Modifier.weight(1.6f), enabled = text.isNotBlank()) { Flow.answer(ctx, text) }
        }
    }
}

// ---------------- Page: Which one do you like? ----------------

@Composable
fun PickScreen() {
    val ctx = LocalContext.current
    val video = Fmt.of(Flow.fmt).let { it == Fmt.VIDEO || it == Fmt.REEL }
    var leave by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { Flow.unseen = false }
    LaunchedEffect(Flow.busy) { if (!Flow.busy) leave = false }
    // Back while the 3 ads are being made: say they'll keep being made
    BackHandler(enabled = Flow.busy) { leave = !leave }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ if (Flow.busy) leave = true else Ui.back() }, step = 2, steps = if (video) 3 else 2)
            Spacer(Modifier.height(18.dp))
            DkTitle(if (Flow.busy) "Making your\n3 ads" else "Which one do\nyou like?", glow = if (Flow.busy) "3 ads" else "like?", sub = if (Flow.busy) null else if (Flow.error != null) null else
                (if (Flow.understood.isNotBlank()) "✦ ${Flow.understood}. " else "") + "Swipe to see all 3.")
            Spacer(Modifier.height(18.dp))
            // scrolls, and leaves room at the bottom, so the scene cards are never hidden behind the buttons
            // edits made from "Want to change anything?" come back into the 3 choices
            LaunchedEffect(Unit) { Flow.made.indices.forEach { i -> Store.ad(Flow.made[i].id)?.let { if (it != Flow.made[i]) Flow.made[i] = it } } }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                when {
                    Flow.error != null -> PickError()
                    Flow.busy || Flow.made.isEmpty() -> PickLoading()
                    else -> PickPager()
                }
            }
        }
        if (!Flow.busy && Flow.error == null && Flow.made.isNotEmpty()) DkFooter {
            CircleButton(Icons.Rounded.Refresh, "Show me 3 new ones") { Flow.make(ctx) }
            WhiteButton("I like this one", Modifier.weight(1f), icon = Icons.Rounded.Favorite) { Flow.made.getOrNull(Ui.pickIndex)?.let { Flow.use(ctx, it) } }
        }
        LeaveSheet(leave, onStay = { leave = false }) { leave = false; Ui.back() }
    }
}

/** "Your 3 ads are still being made": keep watching, or go back and be told when they're ready. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.LeaveSheet(open: Boolean, onStay: () -> Unit, onGo: () -> Unit) {
    androidx.compose.animation.AnimatedVisibility(open, Modifier.matchParentSize(), enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).press(scaleTo = 1f) { onStay() })
    }
    androidx.compose.animation.AnimatedVisibility(open, Modifier.align(Alignment.BottomCenter),
        enter = androidx.compose.animation.slideInVertically { it } + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { it } + androidx.compose.animation.fadeOut()) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)).background(Color(0xFF17121F))
            .border(1.dp, Color(0xFF2E2640), RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
            .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 20.dp)) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF3A3350)))
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(18.dp)).background(AiBrush), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("Your 3 ads are still being made", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text("You can go back. We'll keep making them and tell you when they're ready.", color = Color(0xFFA9A3BC), fontSize = 14.sp, lineHeight = 20.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
            Text("Keep watching", color = Color(0xFF17121F), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)).background(Color.White).testTag("leave-stay").press { onStay() }.padding(vertical = 15.dp))
            Spacer(Modifier.height(10.dp))
            Text("Go back, tell me when ready", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp)).border(1.dp, Color(0xFF4A4262), RoundedCornerShape(99.dp)).testTag("leave-go")
                    .press { onGo() }.padding(vertical = 15.dp))
        }
    }
}

/** On Home: the 3 ads still being made (with how far), or ready / didn't work. Tap to open them. */
@Composable
fun MakingStrip(modifier: Modifier = Modifier) {
    val show = Flow.busy || Flow.unseen
    androidx.compose.animation.AnimatedVisibility(show, modifier, enter = androidx.compose.animation.expandVertically() + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()) {
        val ok = !Flow.busy && Flow.error == null
        val failed = !Flow.busy && Flow.error != null
        val p by androidx.compose.animation.core.animateFloatAsState(Flow.progress(), androidx.compose.animation.core.tween(600), label = "strip")
        val spin = fxClock(4000)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).drawBehind {
            val c = if (failed) listOf(Color(0xFFFF6B6B), Color(0xFFFF6B6B)) else listOf(Color(0xFF7B2FF7), Color(0xFFE0308F), Color(0xFFFFB547), Color(0xFF4FD1FF), Color(0xFF7B2FF7))
            rotate(spin() * 360f) { drawCircle(Brush.sweepGradient(c, center), size.maxDimension, center) }
        }.padding(1.5.dp).testTag("making-strip")) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if (ok) Color(0xFF0F2A1F) else Color(0xFF17121F))
                .press { Flow.reopen() }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(if (ok) Color(0x337CF5B0) else Color(0x33FF4D8D)), contentAlignment = Alignment.Center) {
                    if (Flow.busy) CircularProgressIndicator(Modifier.size(18.dp), color = V.Pink, strokeWidth = 2.dp)
                    else Icon(if (ok) Icons.Rounded.Check else Icons.Rounded.Refresh, null, tint = if (ok) Color(0xFF7CF5B0) else Color(0xFFFF9C9C), modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(when { Flow.busy -> "Making your 3 ads…"; ok -> "Your 3 ads are ready"; else -> "Couldn't make your 3 ads" },
                        color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    if (Flow.busy) Box(Modifier.padding(top = 7.dp).fillMaxWidth().height(5.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xFF2E2640))) {
                        Box(Modifier.fillMaxWidth(p.coerceIn(0.05f, 1f)).fillMaxHeight().clip(RoundedCornerShape(5.dp))
                            .background(Brush.horizontalGradient(listOf(Color(0xFFFF4D8D), Color(0xFF8B5CF6)))))
                    } else if (failed) Text("Tap to try again", color = Color(0xFFA9A3BC), fontSize = 12.sp)
                }
                Spacer(Modifier.width(10.dp))
                Text(if (ok) "See ads" else "See", color = if (ok) Color(0xFF0B2A1C) else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(99.dp)).background(if (ok) Color(0xFF7CF5B0) else Color.White.copy(alpha = 0.1f)).padding(horizontal = 13.dp, vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun PickLoading() {
    // Real steps, the 3 headlines as soon as they're written, pictures counted, and the time left
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val n = Flow.drafts.size.coerceAtLeast(3)
    val left = (38 - ((now - Flow.startedAt) / 1000).toInt() - Flow.picsDone * 4).coerceAtLeast(0)
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
        Box(Modifier.fillMaxWidth().padding(bottom = 18.dp), contentAlignment = Alignment.Center) {
            Orb(112.dp) { Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(38.dp)) }
        }
        LoadStep(if (Flow.step >= 1) 2 else 1, if (Flow.step >= 1) "Understood: ${Flow.understood.ifBlank { "what you want" }}" else "Understanding what you want")
        LoadStep(if (Flow.step >= 1) 2 else 0, if (Flow.step >= 1) "Wrote 3 different ads" else "Writing 3 different ads")
        LoadStep(when { Flow.step < 2 -> 0; Flow.picsDone >= n -> 2; else -> 1 }, if (Flow.step < 2) "Making the pictures" else "Making the pictures · ${Flow.picsDone.coerceAtMost(n)} of $n")
        Spacer(Modifier.height(16.dp))
        Flow.drafts.forEachIndexed { i, t ->
            val ready = i < Flow.picsDone
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).enterUp(i).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.06f))
                .border(1.dp, if (ready) V.Lilac.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp)).then(if (ready) Modifier else Modifier.shimmerSweep())
                .padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Ad ${i + 1}", color = V.Lilac, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(t, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(if (ready) "✓" else "picture…", color = if (ready) V.Lilac else V.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(if (left > 3) "About $left seconds left" else "Almost done…", color = V.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun LoadStep(state: Int, text: String) {   // 0 waiting, 1 working, 2 done
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(if (state == 2) Color.White else Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
            when (state) {
                2 -> Icon(Icons.Rounded.Check, null, tint = V.OnBtn, modifier = Modifier.size(15.dp))
                1 -> androidx.compose.material3.CircularProgressIndicator(Modifier.size(14.dp), color = Color.White, strokeWidth = 2.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(text, color = if (state == 0) V.Muted else Color.White, fontSize = 15.sp, fontWeight = if (state == 1) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun PickError() {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(Flow.error ?: "", color = Color.White, fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
        Spacer(Modifier.height(18.dp))
        WhiteButton("Try again", Modifier.fillMaxWidth(0.7f)) { Flow.make(ctx) }
        if (Flow.error?.contains("today", true) == true) {
            Spacer(Modifier.height(10.dp))
            GhostButton("See plans", Modifier.fillMaxWidth(0.7f)) { Ui.go(Route.Plans) }
        }
    }
}

@Composable
private fun PickPager() {
    val list = Flow.made
    val pager = rememberPagerState { list.size }
    LaunchedEffect(pager.currentPage) { Ui.pickIndex = pager.currentPage }
    val tall = Fmt.of(Flow.fmt).let { it.h > it.w * 1.4f }
    Column(Modifier.fillMaxWidth()) {
        val story = list.firstOrNull()?.isStory == true
        HorizontalPager(pager, contentPadding = PaddingValues(horizontal = if (story) 100.dp else if (tall) 72.dp else 46.dp), pageSpacing = 12.dp, modifier = Modifier.fillMaxWidth()) { i ->
            val off = ((pager.currentPage - i) + pager.currentPageOffsetFraction)
            val ad = list[i]
            Box(Modifier.then(if (off.absoluteValue < 0.5f) Modifier.glowEdge(radius = 22.dp, width = 2.dp) else Modifier).graphicsLayer {
                val f = off.absoluteValue.coerceIn(0f, 1f)
                scaleX = 1f - 0.12f * f; scaleY = 1f - 0.12f * f; alpha = 1f - 0.5f * f
                rotationY = off.coerceIn(-1f, 1f) * -14f; cameraDistance = 14f * density
            }.shadow(24.dp, RoundedCornerShape(22.dp), ambientColor = V.Purple, spotColor = V.Purple).clip(RoundedCornerShape(22.dp))
                .drawWithContentShine(if (off.absoluteValue < 0.05f) shineOffset() else -1f)) {
                AdPreview(if (ad.isCarousel) ad.slide(0) else ad, Modifier.fillMaxWidth(), scale = 0.42f, corner = 22.dp, showKind = ad.isVideo)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center) {
            list.indices.forEach { k ->
                Box(Modifier.padding(horizontal = 3.dp).height(6.dp).width(if (k == pager.currentPage) 18.dp else 6.dp).clip(CircleShape)
                    .background(if (k == pager.currentPage) Color.White else Color.White.copy(alpha = 0.3f)))
            }
        }
        val cur = list.getOrNull(pager.currentPage)
        if (cur != null) {
            if (cur.isStory) {
                // Each scene: what it will show (YOURS = their own, CLIP = a real moving clip, AI = an AI picture). Tap to put your own in.
                LazyRow(contentPadding = PaddingValues(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    items(cur.sceneList.withIndex().toList()) { (k, c) ->
                        val own = Flow.mine.any { it.still == c.bg }
                        val kind = when { own -> "YOURS"; c.clip.isNotBlank() -> "CLIP"; else -> "AI" }
                        val bmp = remember(c.bg) { if (c.bg.isNotBlank() && !c.bg.startsWith("res:")) AdRenderer.photo(c.bg, 300) else null }
                        Column(Modifier.width(100.dp)) {
                            Box(Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Color(0xFF3B1E6E), Color(0xFF7E22CE))))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).press {
                                    Ui.pickMedia { got -> got.firstOrNull()?.let { m ->
                                        val i = pager.currentPage
                                        Flow.made.getOrNull(i)?.let { ad ->
                                            Flow.mine.add(m)
                                            val sc = ad.sceneList.mapIndexed { j, x -> if (j == k) x.copy(bg = m.still, video = if (m.video) m.path else "", clip = "") else x }
                                            Flow.made[i] = ad.copy(scenes = Scene.write(sc), bg = if (k == 0) m.still else ad.bg)
                                        }
                                    } }
                                }) {
                                if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), null, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                Text(kind, color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(6.dp).clip(RoundedCornerShape(99.dp))
                                    .background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 6.dp, vertical = 2.dp))
                                Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).size(22.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.SwapHoriz, "Swap", tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                            Text(c.words, color = Color(0xFFB9B3CC), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 5.dp))
                        }
                    }
                }
            }
            if (cur.isCarousel) {
                LazyRow(contentPadding = PaddingValues(horizontal = 22.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
                    items(cur.slideList.indices.toList()) { k ->
                        Box(Modifier.width(58.dp).clip(RoundedCornerShape(10.dp))) { AdPreview(cur.slide(k), Modifier.fillMaxWidth(), scale = 0.1f, corner = 10.dp, showKind = false) }
                    }
                }
            }
            Text((if (cur.why.isNotBlank()) "✦ " + cur.why else "") + (if (cur.isCarousel) "  ·  ${cur.slideList.size} slides" else "") +
                (if (cur.isStory) "  ·  ${cur.sceneList.size} scenes · tap one to use your own" else ""),
                color = V.Lilac, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 10.dp))
            ChangeCard(cur, Modifier.padding(horizontal = 22.dp, vertical = 4.dp))
        }
    }
}

/** A moving rainbow line around the edge (the AI is working). The moving value is read only while drawing. */
@Composable
fun Modifier.rainbowEdge(corner: androidx.compose.ui.unit.Dp): Modifier {
    val calm = LocalMotion.current.calm
    val t = rememberInfiniteTransition(label = "edge").animateFloat(0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "e")
    val cols = intArrayOf(0xFFFF3D8B.toInt(), 0xFFFFB547.toInt(), 0xFF7B5CFF.toInt(), 0xFF4FD1FF.toInt(), 0xFFFF3D8B.toInt())
    return this.drawBehind {
        val w = 3.dp.toPx()
        val cx = size.width / 2; val cy = size.height / 2
        val sh = android.graphics.SweepGradient(cx, cy, cols, null).apply { setLocalMatrix(android.graphics.Matrix().apply { setRotate(if (calm) 0f else t.value, cx, cy) }) }
        drawRoundRect(ShaderBrush(sh), topLeft = Offset(-w, -w), size = androidx.compose.ui.geometry.Size(size.width + 2 * w, size.height + 2 * w),
            cornerRadius = CornerRadius(corner.toPx() + w))
    }
}

/** A soft shine that keeps sweeping across (while waiting). Read only while drawing. */
@Composable
fun Modifier.shimmerSweep(): Modifier {
    if (LocalMotion.current.calm) return this
    val t = rememberInfiniteTransition(label = "sweep").animateFloat(-0.4f, 1.4f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "s")
    return this.drawWithContent {
        drawContent()
        val v = t.value
        if (v in 0f..1f) {
            val x = -size.width * 0.4f + v * size.width * 1.8f
            rotate(18f, Offset(x, size.height / 2)) {
                drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent), startX = x - 70f, endX = x + 70f),
                    topLeft = Offset(x - 70f, -size.height * 0.4f), size = androidx.compose.ui.geometry.Size(140f, size.height * 1.8f))
            }
        }
    }
}

// ---------------- Page: Pick the music ----------------

@Composable
fun MusicScreen(id: String) {
    val ctx = LocalContext.current
    val ad = Store.ad(id) ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    val suggested = remember(id) { moodOf(ad.music) }
    var pick by remember(id) { mutableStateOf(ad.music.ifBlank { "business" }) }
    var voice by remember(id) { mutableStateOf(ad.voiceOn) }

    var all by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf<String?>(null) }
    val player = remember { mutableStateOf<MediaPlayer?>(null) }
    fun stop() { runCatching { player.value?.stop(); player.value?.release() }; player.value = null; playing = null }
    DisposableEffect(Unit) { onDispose { stop() } }
    fun play(t: String) {
        if (playing == t) { stop(); return }
        stop()
        if (Ui.demo) { playing = t; return }
        loading = t
        Ui.scope.launch {
            val f = withContext(Dispatchers.IO) { runCatching { Backend.music(ctx, t) }.getOrNull() }
            if (loading != t) return@launch
            loading = null
            if (f == null) { Ui.toast("Couldn't play that music just now."); return@launch }
            runCatching {
                MediaPlayer().apply { setDataSource(f.path); setOnCompletionListener { stop() }; prepare(); start() }
            }.onSuccess { player.value = it; playing = t }.onFailure { Ui.toast("Couldn't play that music just now.") }
        }
    }
    val tracks = remember(suggested) { TRACKS.sortedBy { if (it.id == suggested) 0 else 1 } }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() }, step = 3, steps = 3)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                Spacer(Modifier.height(18.dp))
                DkTitle("Pick the music", "Tap ▶ to listen.", glow = "music")
                if (Store.ad(id)?.sceneList?.any { it.clip.isNotBlank() } == true)
                    Text("✦ Real moving clips for your scenes are being added. Videos from Pexels and Pixabay.", color = V.Lilac, fontSize = 12.5.sp,
                        lineHeight = 17.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp))
                Spacer(Modifier.height(16.dp))
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    (if (all) tracks else tracks.take(6)).forEachIndexed { i, t ->
                        val on = moodOf(pick) == t.id
                        val tune = if (on) pick else t.id   // keep the version the AI picked for this ad
                        ChoiceRow(t.name, t.sub, selected = on, suggested = t.id == suggested, modifier = Modifier.enterUp(i), lead = {
                            Box(Modifier.size(44.dp).clip(CircleShape).background(if (playing == t.id) Color.White else V.Glass).press(scaleTo = 0.88f) { pick = tune; play(tune) },
                                contentAlignment = Alignment.Center) {
                                when {
                                    loading == tune -> androidx.compose.material3.CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                                    playing == tune -> Icon(Icons.Rounded.Pause, "Stop", tint = V.OnBtn, modifier = Modifier.size(20.dp))
                                    else -> Icon(Icons.Rounded.PlayArrow, "Play", tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }, trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (playing == tune) { SoundBars(); Spacer(Modifier.width(10.dp)) }
                                TickCircle(on)
                            }
                        }) {
                            pick = tune; Sfx.pop(i)
                        }
                    }
                    ChoiceRow("No music", null, selected = pick == "", lead = { IconBox(Icons.Rounded.Pause) }) { pick = ""; stop() }
                }
                if (!all) Text("See all ${tracks.size}", color = V.Lilac, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().press { all = true }.padding(12.dp))
                // the voice is chosen on "What should we make?" (and can be changed in Edit)
            }
        }
        DkFooter {
            WhiteButton("Make my video", Modifier.weight(1f), icon = Icons.Rounded.Movie) {
                stop()
                Store.keep((Store.ad(id) ?: ad).copy(music = pick, voiceOn = voice))
                Ui.go(Route.Making(id))
            }
        }
    }
}

// ---------------- Page: Making your video ----------------

@Composable
fun MakingScreen(id: String) {
    val ctx = LocalContext.current
    val ad = remember(id) { Store.ad(id) } ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    var demoP by remember { mutableStateOf(0f) }
    var waitingPics by remember { mutableStateOf(Flow.storyJobs[id]?.isActive == true) }
    LaunchedEffect(id) {
        if (Ui.demo) { while (demoP < 0.43f) { delay(120); demoP += 0.03f }; return@LaunchedEffect }
        if (Ui.readyVideo(Store.ad(id) ?: ad) != null) { Ui.openReady(id); return@LaunchedEffect }
        Ui.scope.launch {
            Flow.storyJobs[id]?.let { job -> waitingPics = true; runCatching { job.await() }; waitingPics = false }
            val f = Ui.videoFor(ctx, Store.ad(id) ?: ad)
            when {
                Ui.route == Route.Making(id) -> { if (f == null) Ui.toast("Couldn't make the video on this phone. You can still post it as a picture."); Ui.openReady(id) }
                f != null -> { Ui.toast("Your video is ready. Find it in My ads."); Sfx.sparkle() }
                else -> Ui.toast("Couldn't make the video this time. Open it in My ads to try again.")
            }
        }
    }
    // Real progress: the music or voice first, then the phone draws the video
    val p = if (Ui.demo) demoP else (Ui.exporting ?: 0f)
    val msg = if (Ui.demo) "Making your video…" else Ui.exportMsg
    val drawing = msg.startsWith("Making")
    val steps = buildList {
        if (ad.isStory) add("pics" to "Making the ${ad.sceneList.size} scene pictures")
        if (ad.alive && ad.isStory) add("alive" to "Making it a Premium video")
        if (ad.voiceOn) add("voice" to "Recording the voice")
        if (ad.music.isNotBlank()) add("music" to "Getting the music")
        add("draw" to "Making the video")
        add("done" to "Finishing")
    }
    val current = when {
        waitingPics -> "pics"
        p >= 0.99f -> "done"
        drawing -> "draw"
        msg.contains("Premium", true) || msg.contains("ready clips", true) || msg.contains("scene pictures", true) && ad.alive -> "alive"
        msg.contains("music", true) -> "music"
        msg.contains("voice", true) || msg.contains("words", true) -> "voice"
        else -> steps.first().first
    }
    val ci = steps.indexOfFirst { it.first == current }.coerceAtLeast(0)
    // Live: the scenes as their pictures arrive, and the frame the phone is drawing right now
    val live = Store.ad(id) ?: ad
    val scs = live.sceneList
    val frame = Ui.exportFrame
    val sceneNow = when {
        drawing && scs.size > 1 -> Ui.exportScene.coerceIn(0, scs.lastIndex)
        waitingPics -> scs.indexOfFirst { it.bg.isBlank() && it.video.isBlank() }.coerceAtLeast(0)
        else -> -1
    }
    // One smooth bar for the whole job: steps before drawing fill the first part, drawing fills the rest
    val before = steps.indexOfFirst { it.first == "draw" }.coerceAtLeast(1)
    val target = if (drawing) 0.3f + 0.7f * p else (ci.coerceAtMost(before) / before.toFloat()) * 0.3f + 0.03f
    val bar by androidx.compose.animation.core.animateFloatAsState(target.coerceIn(0f, 1f), tween(600), label = "bar")
    val title = when (current) {
        "pics" -> "Drawing your scenes"; "alive" -> "Bringing your scenes to life"; "voice" -> "Recording the voice"
        "music" -> "Adding the music"; "done" -> "Finishing"; else -> "Putting your video together"
    }
    val sub = when {
        current == "pics" && scs.size > 1 -> "Scene ${(Flow.storyDone + 1).coerceAtMost(scs.size)} of ${scs.size}"
        drawing && scs.size > 1 && sceneNow >= 0 -> "Scene ${sceneNow + 1} of ${scs.size}  ·  “${scs[sceneNow].words.take(40)}”"
        drawing -> "You're watching it being made"
        current == "music" -> trackOf(live.music)?.name ?: ""
        current == "alive" -> msg.removeSuffix("…")
        else -> ""
    }
    val tips = listOf("Post in the evening, 7 to 9 pm, when most people scroll.", "Share it on your WhatsApp status too.",
        "After it's ready you can change any scene's picture.", "Short videos get watched till the end.")
    val tipAt = fxClock(tips.size * 4500)
    DkPage {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            DkTop({ Ui.back() }, close = true)
            // The big preview: the real frame being drawn; before that, the ad itself with a light scanning down it
            Box(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(200.dp).glowEdge(radius = 24.dp, width = 2.dp).clip(RoundedCornerShape(24.dp))) {
                    if (frame != null) androidx.compose.animation.Crossfade(frame, label = "frame") { b ->
                        androidx.compose.foundation.Image(b.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(b.width / b.height.toFloat()),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    } else Box(Modifier.scanLight()) { AdPreview(live, Modifier.fillMaxWidth(), scale = 0.32f, corner = 24.dp, showKind = false) }
                    if (sceneNow >= 0 && scs.size > 1) Text("Scene ${sceneNow + 1} of ${scs.size}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(99.dp)).background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
            // The scenes: each fills in with its real picture and words; the one being worked on glows
            if (scs.size > 1) Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                scs.forEachIndexed { i, c -> SceneCard(c, i, now = i == sceneNow, done = drawing && i < sceneNow || current == "done", alive = live.alive && current == "alive", Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(16.dp))
            androidx.compose.animation.AnimatedContent(title, label = "title") { t ->
                Text(t, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta, letterSpacing = (-0.5).sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp, start = 24.dp, end = 24.dp).height(22.dp)) {
                Text(sub, color = Color(0xFFB9B3CC), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                if (current == "music" || (drawing && live.music.isNotBlank())) { Spacer(Modifier.width(8.dp)); MusicBars(Modifier.height(16.dp).width(34.dp), bars = 5) }
            }
            // one smooth bar instead of a seconds counter
            Box(Modifier.padding(top = 12.dp, start = 32.dp, end = 32.dp).fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.08f))) {
                Box(Modifier.fillMaxWidth(bar).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF7B2FF7), Color(0xFFFF7AC6)))))
            }
            // the real steps as small chips: done (tick pops in), working (spinning), still to come
            Row(Modifier.padding(top = 14.dp, start = 16.dp, end = 16.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                steps.filter { it.first != "done" }.forEachIndexed { i, (_, t) ->
                    val state = if (i < ci) 2 else if (i == ci) 1 else 0
                    Row(Modifier.clip(RoundedCornerShape(99.dp)).background(if (state == 1) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                        .border(1.dp, Color.White.copy(alpha = if (state == 1) 0.25f else 0.08f), RoundedCornerShape(99.dp)).padding(horizontal = 11.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        when (state) {
                            2 -> {
                                val pop = remember { Animatable(0.4f) }
                                LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f)) }
                                Box(Modifier.size(16.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }.clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Check, null, tint = V.OnBtn, modifier = Modifier.size(11.dp))
                                }
                            }
                            1 -> androidx.compose.material3.CircularProgressIndicator(Modifier.size(13.dp), color = Color(0xFFFF7AC6), strokeWidth = 2.dp)
                            else -> Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(chipName(t), color = if (state > 0) Color.White else Color(0xFF8C86A0), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            // a short tip that changes every few seconds
            val tip = tips[(tipAt() * tips.size).toInt().coerceIn(0, tips.lastIndex)]
            androidx.compose.animation.AnimatedContent(tip, transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(400)) }, label = "tip") { t ->
                Text("Tip: $t", color = Color(0xFF8C86A0), fontSize = 12.5.sp, lineHeight = 17.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 14.dp, start = 28.dp, end = 28.dp).fillMaxWidth())
            }
            Spacer(Modifier.height(14.dp))
            Text("Do something else, we'll tell you", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                modifier = Modifier.navigationBarsPadding().padding(start = 22.dp, end = 22.dp, bottom = 22.dp).fillMaxWidth().clip(RoundedCornerShape(99.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.05f))
                    .press { Ui.stack.clear(); Ui.tab = 0 }.padding(vertical = 16.dp))
        }
    }
}

/** One scene on the making screen: a soft glow while it waits, then its real picture fades in with its words. */
@Composable
private fun SceneCard(c: Scene, i: Int, now: Boolean, done: Boolean, alive: Boolean, modifier: Modifier) {
    val has = c.bg.isNotBlank()
    val show by androidx.compose.animation.core.animateFloatAsState(if (has) 1f else 0f, tween(700), label = "in")
    val pulse = fxClock(1400)
    val drift = fxClock(4800)
    val edge = when { now -> Color(0xFFFF7AC6); alive -> Color(0xFFFFD27A); done -> Color.White.copy(alpha = 0.35f); else -> Color.White.copy(alpha = 0.10f) }
    Box(modifier.aspectRatio(9f / 16f).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.06f))
        .border(if (now) 2.dp else 1.dp, if (now) edge.copy(alpha = 0.55f + 0.45f * kotlin.math.abs(kotlin.math.sin(pulse() * Math.PI.toFloat()))) else edge, RoundedCornerShape(10.dp))) {
        if (!has) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 0.35f + 0.35f * kotlin.math.abs(kotlin.math.sin(pulse() * Math.PI.toFloat() + i)) }
            .background(Brush.verticalGradient(listOf(Color(0xFF3A2160), Color(0xFF1A1230)))))
        if (has) PhotoBox(c.bg, Modifier.fillMaxSize().graphicsLayer {
            alpha = show; val z = 1.15f - 0.15f * show + (if (alive || c.video.isNotBlank()) 0.08f * kotlin.math.sin(drift() * 2f * Math.PI.toFloat()) else 0f)
            scaleX = z; scaleY = z
        })
        if (has && c.words.isNotBlank()) Text(c.words, color = Color.White, fontSize = 8.5.sp, lineHeight = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 3,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))).padding(horizontal = 4.dp, vertical = 4.dp).graphicsLayer { alpha = show })
        if (done) Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(14.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Check, null, tint = V.OnBtn, modifier = Modifier.size(10.dp))
        }
    }
}

private fun chipName(step: String) = when {
    step.contains("scene", true) -> "Scenes"; step.contains("voice", true) -> "Voice"; step.contains("music", true) -> "Music"; else -> "Video"
}

/** Glowing scene cards flying into the middle, one after another, and coloured dots circling it. Drawn only, no rebuilds. */
@Composable
fun VideoMagic(modifier: Modifier, scenes: Int) {
    if (LocalMotion.current.calm) return
    val t = fxClock(3000)
    val orbit = fxClock(9000)
    val cols = listOf(Color(0xFF7B2FF7), Color(0xFFE0308F), Color(0xFFFFB547), Color(0xFF4FD1FF), Color(0xFF7CF5B0))
    Canvas(modifier) {
        val c = center
        // halo
        drawCircle(Brush.radialGradient(listOf(Color(0xFFE0308F).copy(alpha = 0.35f), Color.Transparent), c, size.minDimension * 0.55f), size.minDimension * 0.55f, c)
        // orbit ring and dots
        val R = size.minDimension * 0.47f
        drawCircle(Color(0x30C9B8FF), R, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 10f))))
        for (i in 0 until 5) {
            val ang = (orbit() + i / 5f) * 2f * Math.PI.toFloat()
            val p = Offset(c.x + R * kotlin.math.cos(ang), c.y + R * kotlin.math.sin(ang))
            drawCircle(cols[i].copy(alpha = 0.35f), 9.dp.toPx(), p); drawCircle(cols[i], 3.5.dp.toPx(), p)
        }
        // scene cards flying in
        val starts = listOf(Offset(-150f, -40f), Offset(150f, -80f), Offset(-140f, 160f), Offset(150f, 170f), Offset(0f, -240f))
        for (i in 0 until scenes.coerceAtMost(5)) {
            val ph = (t() * 5f / scenes.coerceAtMost(5) - i * 0.2f * 5f / scenes.coerceAtMost(5) + 5f) % 1f
            if (ph > 0.6f) continue
            val k = ph / 0.6f
            val e = 1f - (1f - k) * (1f - k)
            val st = starts[i]
            val x = c.x + st.x.dp.toPx() * (1 - e); val y = c.y + st.y.dp.toPx() * (1 - e)
            val sc = 0.55f + (0.3f - 0.55f) * e
            val w = 70.dp.toPx() * sc * 1.6f; val h = 120.dp.toPx() * sc * 1.6f
            val a = (if (k < 0.2f) k / 0.2f else 1f) * (1f - e * 0.9f)
            drawRoundRect(cols[i].copy(alpha = 0.35f * a), Offset(x - w / 2 - 6f, y - h / 2 - 6f), androidx.compose.ui.geometry.Size(w + 12f, h + 12f), CornerRadius(16.dp.toPx()))
            drawRoundRect(Brush.linearGradient(listOf(cols[i].copy(alpha = a), Color(0xFF1B1030).copy(alpha = a)), Offset(x, y - h / 2), Offset(x, y + h / 2)),
                Offset(x - w / 2, y - h / 2), androidx.compose.ui.geometry.Size(w, h), CornerRadius(12.dp.toPx()))
        }
    }
}

/** A bright line scanning down the picture again and again, as if the video is being printed. */
@Composable
fun Modifier.scanLight(): Modifier {
    if (LocalMotion.current.calm) return this
    val t = fxClock(2200)
    return this.drawWithContent {
        drawContent()
        val y = -size.height * 0.1f + t() * size.height * 1.15f
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent), y - 40.dp.toPx(), y + 4.dp.toPx()),
            Offset(0f, y - 40.dp.toPx()), androidx.compose.ui.geometry.Size(size.width, 44.dp.toPx()))
        drawRect(Color.White, Offset(0f, y), androidx.compose.ui.geometry.Size(size.width, 2.dp.toPx()))
    }
}

/** Music bars dancing (pink to purple). */
@Composable
fun MusicBars(modifier: Modifier, bars: Int = 22) {
    val t = fxClock(1000)
    Canvas(modifier) {
        val gap = 3.dp.toPx(); val w = (size.width - gap * (bars - 1)) / bars
        for (i in 0 until bars) {
            val ph = (t() * (1f + (i % 5) * 0.2f) + i * 0.07f) % 1f
            val hh = size.height * (0.25f + 0.75f * kotlin.math.abs(kotlin.math.sin(ph * Math.PI.toFloat())))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFF7AC6), Color(0xFF7B2FF7)), size.height - hh, size.height),
                Offset(i * (w + gap), size.height - hh), androidx.compose.ui.geometry.Size(w, hh), CornerRadius(w / 2))
        }
    }
}

// ---------------- Page: Your ad is ready ----------------

@Composable
fun ReadyScreen(id: String) {
    val ad = Store.ad(id) ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    val f = Fmt.of(ad.fmt)
    val word = when { ad.isVideo -> if (ad.fmt == "reel") "reel" else "video"; ad.isCarousel -> "carousel"; f == Fmt.FLYER -> "poster"; f == Fmt.STORY -> "status"; else -> "post" }
    val video = Ui.readyVideo(ad)
    val before = if (video == null) Ui.lastVideo[ad.id]?.takeIf { it.exists() } else null
    val ctxR = LocalContext.current
    // What you hear is what gets saved and posted: if the video isn't made yet (or was changed), make it now
    LaunchedEffect(Ui.videoKey(ad)) { if (ad.isVideo && video == null && !Ui.demo) Ui.videoFor(ctxR, ad) }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() }, close = true) {
                Text("✓ Saved in My ads", color = Color(0xFF4ADE80), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(14.dp))
                val w = if (f.h > f.w * 1.4f) 0.6f else 0.8f
                Box(Modifier.fillMaxWidth(w).glowEdge(radius = 24.dp, width = 2.dp).clip(RoundedCornerShape(24.dp))) {
                    when {
                        video != null && !Ui.demo -> VideoPlayer(video.path, Modifier.fillMaxWidth().aspectRatio(f.w / f.h.toFloat()))
                        // after a change: keep playing the video they had until the new one is ready
                        before != null && !Ui.demo -> VideoPlayer(before.path, Modifier.fillMaxWidth().aspectRatio(f.w / f.h.toFloat()))
                        ad.isCarousel -> {
                            val pager = rememberPagerState { ad.slideList.size }
                            HorizontalPager(pager) { k -> AdPreview(ad.slide(k), Modifier.fillMaxWidth(), scale = 0.45f, corner = 22.dp, showKind = false) }
                        }
                        else -> AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.45f, corner = 22.dp, showKind = ad.isVideo)
                    }
                    if (ad.isVideo && video == null && !Ui.demo) Text(if (before != null) "Updating your video…" else "Adding the music…", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).clip(RoundedCornerShape(9.dp)).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 10.dp, vertical = 5.dp))
                }
                if (ad.isVideo) MusicChip(ad, Modifier.padding(top = 12.dp))
                if (ad.isCarousel) Text("Swipe to see all ${ad.slideList.size} slides", color = V.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
                Spacer(Modifier.height(18.dp))
                DkTitle("Your $word is ready", size = 28, glow = "ready", modifier = Modifier.riseIn())
                // one tap to the places they post most, or save to the phone's gallery ("Jingle" album)
                val ctx = LocalContext.current
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp).riseIn(150), horizontalArrangement = Arrangement.SpaceEvenly) {
                    QuickShare("WhatsApp\nStatus", Color(0xFF128C4A)) { postOne(ctx, ad, "status") }
                    QuickShare("Instagram", null) { postOne(ctx, ad, if (ad.isVideo) "reel" else "igpost") }
                    QuickShare("Facebook", Color(0xFF1E4FD8)) { postOne(ctx, ad, "fb") }
                    QuickShare("Save", Color.White.copy(alpha = 0.08f)) { Ui.save(ctx, ad) }
                }
                if (ad.isStory && !ad.alive && !Ui.demo) PremiumOffer(ad, Modifier.padding(start = 18.dp, end = 18.dp, bottom = 12.dp).riseIn(200))
                ChangeCard(ad, Modifier.padding(horizontal = 18.dp).riseIn(250))
                if (ad.why.isNotBlank()) Text("✦ " + ad.why, color = V.Lilac, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 30.dp, vertical = 12.dp))
            }
        }
        DkFooter {
            CircleButton(Icons.Rounded.Download, "Save to phone") { Ui.save(ctxR, ad) }
            WhiteButton("Post now", Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Send) { Ui.go(Route.Post(ad.id)) }
        }
        Confetti(Modifier.fillMaxWidth().height(260.dp))
    }
}

@Composable
private fun QuickShare(label: String, bg: Color?, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp).press(scaleTo = 0.92f, onClick = onClick)) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(bg?.let { SolidColorBrush(it) } ?: Brush.linearGradient(listOf(Color(0xFF7B2FF7), Color(0xFFE0308F), Color(0xFFFFB547))))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
            Icon(when (label) { "Save" -> Icons.Rounded.Download; "Facebook" -> Icons.Rounded.ThumbUp; "Instagram" -> Icons.Rounded.CameraAlt; else -> Icons.Rounded.Chat },
                label.replace("\n", " "), tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Text(label, color = Color(0xFFCFCADB), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, lineHeight = 14.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

private fun SolidColorBrush(c: Color): Brush = androidx.compose.ui.graphics.SolidColor(c)

/** A little confetti falling for a few seconds when the ad is ready. */
@Composable
fun Confetti(modifier: Modifier) {
    if (LocalMotion.current.calm) return
    var p by remember { mutableStateOf(0f) }
    LaunchedEffect(Unit) { androidx.compose.animation.core.animate(0f, 1f, animationSpec = tween(3200, easing = LinearEasing)) { v, _ -> p = v } }
    if (p >= 1f) return
    val cols = listOf(Color(0xFFFF7AC6), Color(0xFFFFB547), Color(0xFFC9B8FF), Color(0xFF4FD1FF), Color(0xFF7CF5B0))
    Canvas(modifier) {
        for (i in 0 until 26) {
            val x = ((i * 37) % 100) / 100f * size.width
            val y = -20f + (p * (1.1f + (i % 4) * 0.15f) * size.height) + (i % 5) * 12f
            val a = (1f - p).coerceIn(0f, 1f)
            rotate((i * 41f) + p * 360f * (if (i % 2 == 0) 1 else -1), Offset(x, y)) {
                drawRoundRect(cols[i % cols.size].copy(alpha = a), Offset(x - 3.dp.toPx(), y - 5.dp.toPx()), androidx.compose.ui.geometry.Size(6.dp.toPx(), 10.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
        }
    }
}

/** Plays the finished video on a loop, with sound. */
@Composable
fun VideoPlayer(path: String, modifier: Modifier = Modifier) {
    var muted by remember { mutableStateOf(false) }
    var mpRef by remember { mutableStateOf<MediaPlayer?>(null) }
    Box(modifier) {
        AndroidView(factory = { c ->
            android.widget.VideoView(c).apply {
                setVideoPath(path)
                setOnPreparedListener { mp -> mp.isLooping = true; mpRef = mp; if (muted) mp.setVolume(0f, 0f); start() }
            }
        }, modifier = Modifier.matchParentSize(), onRelease = { it.stopPlayback() })
        Box(Modifier.align(Alignment.BottomEnd).padding(10.dp).size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f))
            .press { muted = !muted; runCatching { mpRef?.setVolume(if (muted) 0f else 1f, if (muted) 0f else 1f) } }, contentAlignment = Alignment.Center) {
            Icon(if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, if (muted) "Sound on" else "Mute", tint = Color.White, modifier = Modifier.size(19.dp))
        }
    }
}

/** Shows which music the video has; tap to change it (or pick no music). */
@Composable
fun MusicChip(ad: Ad, modifier: Modifier = Modifier) {
    val name = if (ad.music.isBlank()) "No music" else trackOf(ad.music)?.name ?: "Music"
    Row(modifier.testTag("Music chip").clip(RoundedCornerShape(99.dp)).background(Color.White.copy(alpha = 0.07f))
        .border(1.dp, Color(0x66FF7AB6), RoundedCornerShape(99.dp)).press { Ui.openEditor(Store.ad(ad.id) ?: ad, "sound") }
        .padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.MusicNote, null, tint = V.Pink, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text("  ·  Change", color = V.Lilac, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------- Page: Where will you post it? ----------------

private data class Spot(val key: String, val name: String, val sub: String, val where: Where?)

private fun spotsFor(ad: Ad): List<Spot> = when {
    ad.isVideo -> listOf(Spot("status", "WhatsApp status", "video, 30 seconds max", Where.WHATSAPP), Spot("reel", "Instagram reel", "video", Where.INSTAGRAM),
        Spot("fb", "Facebook", "video post", Where.FACEBOOK), Spot("igpost", "Instagram post", "a picture of the ad", Where.INSTAGRAM))
    ad.isCarousel -> listOf(Spot("igpost", "Instagram post", "all slides, people swipe", Where.INSTAGRAM), Spot("fb", "Facebook", "all slides", Where.FACEBOOK),
        Spot("status", "WhatsApp", "send the slides", Where.WHATSAPP))
    else -> listOf(Spot("status", "WhatsApp status", "tall picture", Where.WHATSAPP), Spot("igpost", "Instagram post", "feed picture", Where.INSTAGRAM),
        Spot("story", "Instagram story", "tall picture", Where.INSTAGRAM), Spot("fb", "Facebook", "feed picture", Where.FACEBOOK))
}

@Composable
fun PostScreen(id: String) {
    val ctx = LocalContext.current
    val ad = Store.ad(id) ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    val spots = remember(id, ad.fmt) { spotsFor(ad) }
    var picked by remember { mutableStateOf(spots.take(2).map { it.key }.toSet()) }
    var caption by remember { mutableStateOf(ad.caption) }
    var showCaption by remember { mutableStateOf(false) }
    val queue = remember { mutableStateListOf<String>() }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME && queue.isNotEmpty()) postOne(ctx, Store.ad(id) ?: ad, queue.removeAt(0)) }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    DkPage {
        Column(Modifier.fillMaxSize().imePadding()) {
            DkTop({ Ui.back() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                Spacer(Modifier.height(18.dp))
                DkTitle("Where will you\npost it?", "Pick all you want. We open each app for you.")
                Spacer(Modifier.height(18.dp))
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    spots.forEachIndexed { i, sp ->
                        val on = sp.key in picked
                        ChoiceRow(sp.name, sp.sub, selected = on, modifier = Modifier.enterUp(i), lead = { if (sp.where != null) PlaceIcon(sp.where, 46.dp) }) {
                            picked = if (on) picked - sp.key else picked + sp.key; Sfx.pop(i)
                        }
                    }
                    ChoiceRow("Save to phone", "keep a copy in your gallery", modifier = Modifier.enterUp(spots.size), lead = { IconBox(Icons.Rounded.Download) }) { Ui.save(ctx, Store.ad(id) ?: ad) }
                    ChoiceRow("Post later", "we remind you at the time you pick", modifier = Modifier.enterUp(spots.size + 1), lead = { IconBox(Icons.Rounded.Schedule) }) {
                        if (caption != ad.caption) Store.keep(ad.copy(caption = caption)); Ui.sheet = Sheet.Schedule
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Caption sent with your ad", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(if (showCaption) "Hide" else "Show", color = V.Lilac, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.press { showCaption = !showCaption }.padding(6.dp))
                    Row(Modifier.press {
                        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("caption", caption)); Ui.toast("Caption copied")
                    }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = V.Lilac, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp))
                        Text("Copy", color = V.Lilac, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                AnimatedVisibility(showCaption, enter = fadeIn(), exit = fadeOut()) {
                    BasicTextField(caption, { caption = it.take(900) }, textStyle = TextStyle(color = Color.White, fontSize = 13.5.sp, lineHeight = 19.sp, fontFamily = Jakarta),
                        cursorBrush = SolidColor(V.Pink), modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.05f)).padding(14.dp))
                }
            }
        }
        DkFooter {
            val n = picked.size
            WhiteButton(if (n == 0) "Pick a place" else if (n == 1) "Post now" else "Post to $n places", Modifier.weight(1f), enabled = n > 0) {
                val a = (Store.ad(id) ?: ad).copy(caption = caption)
                Store.keep(a)
                val order = spots.map { it.key }.filter { it in picked }
                queue.clear(); queue.addAll(order.drop(1))
                postOne(ctx, a, order.first())
            }
        }
    }
}

/** Opens one app with the ad in the right size for it. Videos keep their size so the video is only made once. */
private fun postOne(ctx: Context, ad: Ad, key: String) {
    val a = when {
        ad.isVideo && key == "igpost" -> ad.copy(fmt = "post")
        ad.isVideo || ad.isCarousel -> ad
        key == "status" || key == "story" -> ad.copy(fmt = "story")
        else -> ad.copy(fmt = "post")
    }
    when (key) {
        "status" -> Ui.share(ctx, a, whatsApp = true)
        "reel", "igpost", "story" -> Ui.share(ctx, a, whatsApp = false, instagram = true)
        "fb" -> Ui.share(ctx, a, whatsApp = false, facebook = true)
    }
}

/** How many Premium videos are left this month (null = not known yet). */
fun premiumLeft(): Int? = Ui.aliveLeft?.let { (u, m) -> (m - u).coerceAtLeast(0) }

/** "Make it a Premium video": the same ad, but every scene moves like it was shot on a camera. */
@Composable
fun PremiumOffer(ad: Ad, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) { Ui.refreshUsage() }
    val left = premiumLeft()
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0x1FFFD640)).border(1.5.dp, Color(0xFFFFD640), RoundedCornerShape(18.dp))
        .testTag("premium-offer").padding(14.dp)) {
        Text("✨ Make it a Premium video", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text("Same ad, but every scene moves like it was shot on a camera", color = Color(0xFFE6E0F2), fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 3.dp, bottom = 10.dp))
        Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(99.dp)).background(Color(0xFFFFD640)).press {
            if (left == 0) { Ui.toast("You've used this month's Premium videos."); Ui.go(Route.Plans) }
            else { Store.keep((Store.ad(ad.id) ?: ad).copy(alive = true)); Ui.go(Route.Making(ad.id)) }
        }, contentAlignment = Alignment.Center) {
            Text(when { left == null || left >= 900 -> "Make Premium video"; left == 0 -> "See plans for more"; else -> "Make Premium video · $left left" },
                color = Color(0xFF3A2A00), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}
