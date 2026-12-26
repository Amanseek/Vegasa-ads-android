package com.vegasatech.ads.ui

import com.vegasatech.ads.data.Scene

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.render.Media
import com.vegasatech.ads.render.Sound
import com.vegasatech.ads.render.VideoExporter
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Catalog
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Route {
    data class Editor(val id: String) : Route
    data object Help : Route
    data object Support : Route
    data object About : Route
    data object Plans : Route
    data object Festivals : Route
    data object Privacy : Route
    data object Terms : Route
    /** "Have a photo?" then AI pictures, for what they asked for in [text]. */
    data class Make(val text: String, val forAd: String? = null) : Route
    /** "Your ad, ready": the new ad with the AI's design and other designs to try. */
    data class Ready(val id: String) : Route
    /** "Where will you post it?" */
    data class Post(val id: String) : Route
    /** Create: what should we make? (the words are in [Flow]) */
    data object Create : Route
    /** AI made 3: which one do you like? */
    data object Pick : Route
    /** One quick question before making (something important is missing). */
    data object Ask : Route
    /** "What should we make?" after Home. */
    data object Choose : Route
    /** Pick the music (videos). */
    data class Music(val id: String) : Route
    /** Making the video. */
    data class Making(val id: String) : Route
    data class AdPage(val id: String) : Route
    data object BrandKit : Route
    data object Reviews : Route
    data class Sizes(val id: String) : Route   // one saved ad: save, post again, edit, make more like it
    /** The AI gets to know the business: one question at a time, with suggested answers. */
    data object Learn : Route
    /** Your business: card, plan, reminders, help. */
    data object Business : Route
    /** Change your business details. */
    data object EditBusiness : Route
    /** Story video: the AI's story (lines to change), style, voice, music. */
    data class TaleScript(val id: String) : Route
    /** Story video: being made. */
    data class TaleMaking(val id: String) : Route
    /** Story video: ready to share, try another style, change photos or words. */
    data class TaleReady(val id: String) : Route
    /** Acted ad: pick a presenter (and add photos). */
    data object ActedPick : Route
    /** Acted ad: being made, the free preview, then the finished video. */
    data class ActedMaking(val id: String) : Route
}

enum class Sheet { None, Type, Size, Voice, Schedule, Lang, Snap, Music }

/** Everything the screens share: where we are, sheets, overlays, toasts. */
object Ui {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    var tab by mutableStateOf(0)
    var demoOnboardingStep by mutableStateOf(0)
    /** Screenshot builds: words typed into "Tell us" automatically. */
    var demoText = ""
    /** The owner's first photo from setup, used for their first ad. */
    var firstPhoto: String? = null
    val stack = mutableStateListOf<Route>()
    var sheet by mutableStateOf(Sheet.None)

    var makingSteps by mutableStateOf<List<String>>(emptyList())
    var makingIndex by mutableStateOf(0)
    var makingPhoto by mutableStateOf<String?>(null)
    var revealId by mutableStateOf<String?>(null)
    var confetti by mutableStateOf(0)

    var toast by mutableStateOf<String?>(null)
    private var toastN = 0

    /** 0..1 while a video is being made, null otherwise. */
    var exporting by mutableStateOf<Float?>(null)
    /** The frame being made right now (small) and its scene, for the making screen. */
    var exportFrame by mutableStateOf<android.graphics.Bitmap?>(null)
    var exportScene by mutableStateOf(0)
    var exportMsg by mutableStateOf("")
    /** Name of the AI job running in the editor ("" = none). */
    var aiBusy by mutableStateOf("")

    /** Format chosen in the "What do you want to make?" sheet; used by voice and snap too. */
    var nextFmt by mutableStateOf("video")

    // Hooks set by MainActivity (they need the Activity to open other apps).
    var listen: (onText: (String) -> Unit) -> Unit = {}
    var pickPhoto: (onPath: (String) -> Unit) -> Unit = {}
    /** Pick up to 5 of their own photos and videos at once; each comes back as a [Mine]. */
    var pickMedia: (onList: (List<Mine>) -> Unit) -> Unit = {}
    var takePhoto: (onPath: (String) -> Unit) -> Unit = {}
    var askNotify: (onResult: (Boolean) -> Unit) -> Unit = { it(true) }
    var askStorage: (onResult: (Boolean) -> Unit) -> Unit = { it(true) }
    var askMic: (onResult: (Boolean) -> Unit) -> Unit = { it(false) }

    val route: Route? get() = stack.lastOrNull()
    fun go(r: Route) { stack.add(r) }
    fun back(): Boolean {
        if (sheet != Sheet.None) { sheet = Sheet.None; return true }
        if (revealId != null) { revealId = null; return true }
        if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); return true }
        if (tab != 0) { tab = 0; return true }
        return false
    }

    fun toast(msg: String) {
        val n = ++toastN
        toast = msg
        scope.launch { delay(2300); if (toastN == n) toast = null }
    }

    var nextPanel = ""   // the editor opens with this part open ("text", "photo", "style", "sound")
    fun openEditor(ad: Ad, panel: String = "") {
        nextPanel = panel
        Store.keep(ad)
        sheet = Sheet.None
        revealId = null
        stack.removeAll { it is Route.Editor }
        go(Route.Editor(ad.id))
    }

    /** "Making your ad…" steps, then the 3D reveal with confetti. */
    fun make(ad: Ad, steps: List<String>? = null) {
        sheet = Sheet.None
        val st = steps ?: tr("making").split("|")
        makingSteps = st
        makingIndex = 0
        scope.launch {
            for (i in st.indices) { makingIndex = i; delay(650) }
            delay(250)
            Store.keep(ad)
            makingSteps = emptyList()
            makingPhoto = null
            openReady(ad.id)
        }
    }

    /** The new ad is made: show "Your ad, ready" (the Make steps before it are no longer needed). */
    fun openReady(id: String) {
        stack.removeAll { it is Route.Make || it is Route.Ready || it is Route.Create || it is Route.Pick || it is Route.Music || it is Route.Making || it is Route.Ask }
        go(Route.Ready(id))
        confetti++
    }

    fun startWithFormat(fmt: Fmt) { nextFmt = fmt.key; makeWithAi(fmt.key, null) }

    /**
     * Asks the Vegasa AI for an ad while the "making" steps play.
     * Without internet it still makes a quick ad from the ideas built into the app.
     */
    fun makeWithAi(fmt: String, own: String?, photo: String? = null, firstStep: String? = null) {
        sheet = Sheet.None
        val steps = (listOfNotNull(firstStep) + tr("making").split("|").drop(if (firstStep != null) 1 else 0))
        makingSteps = steps; makingIndex = 0
        scope.launch {
            val st = Store.state
            val brandPal = if (st.theme != null) -1 else null
            val job = async(Dispatchers.IO) { runCatching { Backend.ideas(st.brand, st.lang, own) } }
            var i = 0
            while (!job.isCompleted || i < steps.size) {
                makingIndex = minOf(i, steps.size - 1); delay(700); i++
                if (i > 40) break
            }
            val res = job.await()
            val ad = res.getOrNull()?.let { ideas ->
                val pal = brandPal ?: (0 until Catalog.PAL.size).random()
                val ctx = com.vegasatech.ads.render.Photos.context()
                // Photos that match each idea, found side by side while the "making" steps play
                val pics = withContext(Dispatchers.IO) {
                    ideas.mapIndexed { n, it -> async { if (n == 0 && photo != null) photo else pictureFor(ctx, it, n) } }.map { it.await() }
                }
                val list = ideas.mapIndexed { n, it -> Backend.toAd(it, fmt, pal, st.brand.phone).copy(bg = pics[n]) }
                Store.update { it.copy(aiIdeas = (list.drop(1) + it.aiIdeas).distinctBy { a -> a.title }.take(12)) }
                list.first()
            } ?: run {
                toast("Couldn't reach the AI — made a quick ad instead. You can ask the AI again in the ad.")
                val idea = Catalog.ideasFor(st.brand.cat, st.ideaShift).first()
                Catalog.adFrom(idea, fmt, pal = brandPal)
            }
            val final = if (photo != null) ad.copy(bg = photo) else ad
            Store.keep(final)
            makingSteps = emptyList(); makingPhoto = null
            openReady(final.id)
        }
    }

    /** Videos already made, by ad: kept while the ad hasn't changed, so posting to 3 places makes it once. */
    private val videos = androidx.compose.runtime.mutableStateMapOf<String, Pair<String, java.io.File>>()
    /** The video from before their last change: still played while the new one is made, so nothing goes blank. */
    val lastVideo = androidx.compose.runtime.mutableStateMapOf<String, java.io.File>()
    fun videoKey(ad: Ad) = ad.copy(status = "", taps = 0, schedAt = 0L, schedWhere = "", caption = "").toJson().toString()
    fun readyVideo(ad: Ad): java.io.File? = videos[ad.id]?.takeIf { it.first == videoKey(ad) && it.second.length() > 0 }?.second

    /** The MP4 for this ad: the one already made, else made now (with voice and music). */
    private val making = mutableMapOf<String, kotlinx.coroutines.Deferred<java.io.File?>>()
    var exportStarted = 0L   // when the drawing of the current video began (for "about N seconds left")
    suspend fun videoFor(ctx: Context, ad: Ad): java.io.File? {
        readyVideo(ad)?.let { return it }
        making[ad.id]?.takeIf { it.isActive }?.let { return it.await() }   // already being made: wait for that one
        val job = scope.async {
            // Keep the video they already had (moved aside, so the new one can't write over it while it plays)
            videos[ad.id]?.second?.takeIf { it.length() > 0 }?.let { old ->
                runCatching {
                    val keep = java.io.File(old.parentFile, "before_" + old.name)
                    keep.delete()
                    if (old.renameTo(keep)) lastVideo[ad.id] = keep
                }
            }
            val f = makeVideo(ctx, ad)
            if (f == null) com.vegasatech.ads.data.Report.problem("make video", IllegalStateException("video not made (" + ad.fmt + ")"))
            if (f != null) {
                val latest = Store.ad(ad.id) ?: ad
                videos[ad.id] = videoKey(latest) to f   // the voice words may have been written while making it
                lastVideo.remove(ad.id)?.let { old -> if (old.absolutePath != f.absolutePath) runCatching { old.delete() } }
            }
            f
        }
        making[ad.id] = job
        return try { job.await() } finally { if (making[ad.id] === job) making.remove(ad.id) }
    }

    /** Builds the MP4 with voice and music. Missing pieces are skipped, never blocking the video. */
    private suspend fun makeVideo(ctx: Context, adIn: Ad): java.io.File? {
        var ad = adIn
        val s = Store.state
        exporting = 0f; exportFrame = null; exportScene = 0
        var voice: Sound.Pcm? = null; var music: Sound.Pcm? = null; var beat: Pair<Float, Float>? = null
        // "Premium video": every scene becomes a short real moving clip (about a minute). If it fails, the video is made as usual.
        if (ad.alive && ad.sceneList.size > 1) withContext(Dispatchers.IO) {
            exportMsg = "Making your Premium video…"
            val made = runCatching { Backend.bringAlive(ctx, ad) { exportMsg = it } }
                .onSuccess { sc -> val latest = Store.ad(ad.id) ?: ad; ad = latest.copy(scenes = Scene.write(sc)); Store.keep(ad) }
                .onFailure { android.util.Log.e("VegasaAds", "come alive failed", it); toast(it.message ?: "Couldn't make the Premium video this time. Making a normal video instead.") }
                .isSuccess
            refreshUsage()
            // say what it used, so the count never surprises them (read fresh: refreshUsage is still on its way)
            if (made) runCatching { Backend.usage()?.alive }.getOrNull()?.let { (u, m) -> if (m < 900) toast("Premium video made ✓ ${(m - u).coerceAtLeast(0)} left this month.") }
        }
        withContext(Dispatchers.IO) {
            // Each part gets a time limit: if the internet is slow the video is made without it, never stuck.
            if (ad.voiceOn) runCatching {
                kotlinx.coroutines.withTimeout(25_000) {
                    if (ad.script.isBlank()) {
                        exportMsg = "Writing the words…"
                        ad = ad.copy(script = kotlinx.coroutines.runInterruptible { Backend.script(s.brand, ad, s.lang) }); Store.keep(ad)
                    }
                    exportMsg = "Recording the voice…"
                    voice = kotlinx.coroutines.runInterruptible { Sound.readWav(Backend.voice(ctx, ad.script, ad.voiceWho, s.lang)) }
                }
            }.onFailure { android.util.Log.e("VegasaAds", "voice failed", it); toast("Couldn't add the voice this time. Making the video without it.") }
            if (ad.music.isNotBlank()) runCatching {
                exportMsg = "Adding the music…"
                kotlinx.coroutines.withTimeout(20_000) { music = kotlinx.coroutines.runInterruptible { Sound.decode(Backend.music(ctx, ad.music)) } }
            }.onFailure { android.util.Log.e("VegasaAds", "music failed", it); toast("Couldn't get the music this time. Making the video without it.") }
            // the music's beat, so scenes change on it (if it isn't known, scenes are cut evenly as before)
            if (music != null) beat = runCatching { kotlinx.coroutines.withTimeout(8_000) { kotlinx.coroutines.runInterruptible { Backend.beatOf(ctx, ad.music) } } }.getOrNull()
        }
        exportMsg = "Making your video…"
        exportStarted = System.currentTimeMillis()
        val v = voice; val m = music
        val reel = ad.fmt == "reel"
        val nSc = ad.sceneList.size
        val seconds = when {
            nSc > 1 -> maxOf(nSc * (if (reel) 3f else 2.6f), (v?.seconds ?: 0f) + 1.5f).coerceAtMost(22f)   // story: about 2.6 seconds a scene
            v != null -> (v.seconds + 1.8f).coerceIn(if (reel) 15f else 6f, 20f); reel -> 15f; m != null -> 10f; else -> 6f
        }
        // Story videos: each scene lasts a whole number of beats, so every scene change lands on the beat,
        // and a short end card with the shop's name and how to reach them closes the video
        var sceneSecs = seconds
        val bt = beat
        if (nSc > 1 && bt != null) {
            val per0 = seconds / nSc
            val nb = (if (v != null) kotlin.math.ceil(per0 / bt.first) else kotlin.math.round(per0 / bt.first)).toInt().coerceAtLeast(4)
            sceneSecs = nb * bt.first * nSc
        }
        val endCard = nSc > 1 && s.brand.name.isNotBlank()
        val endSecs = if (!endCard) 0f else if (bt != null) bt.first * (2.0f / bt.first).let { kotlin.math.round(it) }.coerceAtLeast(3f) else 2.2f
        val total = sceneSecs + endSecs
        // calm music gets soft scene changes; lively music gets fast swipes and warm light
        val calmMusic = moodOf(ad.music) in setOf("calm", "luxury", "devotional", "lofi", "hills", "sufi")
        val out = Media.videoFile(ctx, ad)
        val ok = withContext(Dispatchers.Default) {
            runCatching {
                val audio = if (v != null || m != null) runCatching { Sound.encodeAac(Sound.mix(v, m, total, musicStart = if (nSc > 1) bt?.second ?: 0f else 0f)) }
                    .onFailure { android.util.Log.e("VegasaAds", "sound mix failed", it) }.getOrNull() else null
                VideoExporter.export(ad, s, out, total, audio, sceneSeconds = sceneSecs, endCard = endCard, soft = calmMusic, onPreview = { b, k -> scope.launch { exportFrame = b; exportScene = k } }) { p -> scope.launch { exporting = p } }
            }.onFailure { android.util.Log.e("VegasaAds", "video failed", it) }.isSuccess
        }
        exporting = null; exportMsg = ""; exportFrame = null; exportScene = 0
        return if (ok && out.length() > 0) out else null
    }

    // ---- Home ----
    var demo = false   // screenshot build: no network calls on their own
    var pickIndex by mutableStateOf(0)   // which of the 3 ads is showing on "Which one do you like?"
    var demoMakePick = false
    var demoPanel = ""   // screenshot build: editor opens with this panel
    var ideasBusy by mutableStateOf(false)
    var aiLeft by mutableStateOf<Pair<Int, Int>?>(null)       // (used, max) AI ads today
    /** Things to make today, written by the AI for this business (refreshed once a day, kept on the phone). */
    val suggestions = androidx.compose.runtime.mutableStateListOf<String>()
    fun loadSuggestions(ctx: Context, force: Boolean = false) {
        val prefs = ctx.getSharedPreferences("ai", Context.MODE_PRIVATE)
        val day = java.time.LocalDate.now().toString() + "|" + Store.state.brand.name + "|" + Store.state.lang
        if (!force && prefs.getString("suggDay", "") == day) {
            val l = prefs.getString("sugg", "").orEmpty().split("\n").filter { it.isNotBlank() }
            if (l.isNotEmpty()) { suggestions.clear(); suggestions.addAll(l); return }
        }
        if (demo || !Store.state.onboarded) return
        scope.launch {
            val st = Store.state
            val l = withContext(Dispatchers.IO) { runCatching { Backend.suggest(st.brand, st.lang) }.getOrDefault(emptyList()) }
            if (l.isNotEmpty()) {
                suggestions.clear(); suggestions.addAll(l)
                prefs.edit().putString("suggDay", day).putString("sugg", l.joinToString("\n")).apply()
            }
        }
    }
    var story by mutableStateOf<Pair<String, List<Ad>>?>(null)  // open story: title and its ads

    /**
     * The photo for an AI idea, everywhere in the app: their own photo, else a photo of what the idea is
     * about (the AI's first picture words, then what they sell), else a festival photo for festival ideas,
     * else a built-in photo only if it fits this business, else no photo (the design's colours).
     */
    fun pictureFor(ctx: Context, idea: Backend.AiIdea?, n: Int, own: String? = null): String {
        if (!own.isNullOrBlank()) return own
        val st = Store.state
        val sells = st.brand.sellList
        val words = listOfNotNull(idea?.mood?.firstOrNull(), sells.getOrNull(n % maxOf(1, sells.size))).filter { it.isNotBlank() }.distinct()
        for (w in words) runCatching { Backend.photoFor(ctx, w, tall = true, n = n) }.getOrNull()?.let { return it }
        idea?.let { com.vegasatech.ads.render.Photos.forSeason(it.season, n) }?.let { return it }
        return com.vegasatech.ads.render.Photos.builtInIfFits(st.brand.cat, n)
    }

    var picsLeft by mutableStateOf<Pair<Int, Int>?>(null)
    var aliveLeft by mutableStateOf<Pair<Int, Int>?>(null)    // (used, max) Premium videos this month     // (used, max) AI pictures today
    fun refreshUsage() {
        scope.launch {
            val u = withContext(Dispatchers.IO) { Backend.usage() } ?: return@launch
            aiLeft = u.ideas; picsLeft = u.pics; aliveLeft = u.alive
            // the plan card: keep the last paid plan and its end date, so "Ends on" and "Expired" can be shown
            if (u.paid.isNotBlank() && (u.paid != Store.state.paidPlan || u.until != Store.state.paidUntil || u.renews != Store.state.renews))
                Store.update { it.copy(paidPlan = u.paid, paidUntil = u.until, renews = u.renews) }
        }
    }

    // ---- Home: what do you want to do? ----
    var plan by mutableStateOf<Backend.Plan?>(null)
    var planGoal by mutableStateOf("")
    var planBusy by mutableStateOf(false)
    var planError by mutableStateOf<String?>(null)

    /** The owner's goal ("I want to clear old stock"): AI plans a few posts. Uses one AI ad. */
    fun makePlan(goal: String, change: String? = null) {
        if (planBusy) return
        planBusy = true; planError = null; planGoal = goal
        scope.launch {
            val st = Store.state
            val prev = plan
            val r = withContext(Dispatchers.IO) { runCatching { Backend.goal(st.brand, goal, st.lang, change, prev) } }
            planBusy = false
            r.onSuccess { plan = it; com.vegasatech.ads.ui.Sfx.sparkle() }.onFailure { planError = it.message ?: "Couldn't reach the AI. Please try again." }
            refreshUsage()
        }
    }
    fun changePlan(change: String) { plan?.let { makePlan(it.goal, change) } }

    // ---- Create ----
    var createText = ""                                  // words to start the Create box with
    var createPick: String? = null                       // open Create on this kind (screenshots, "Edit" from Make)
    var createFocus by mutableStateOf(false)             // flip to put the cursor in the Create box
    var createListen = false                             // open Create already listening (Home's mic)
    var sizeChosen by mutableStateOf(false)              // false: the AI picks the size

    /** They said what they want: next, "Have a photo?" (their own, or AI makes 3). */
    fun startMake(text: String) {
        sheet = Sheet.None
        createText = ""
        Flow.start(text)
    }

    /** Their own photo: AI reads it and makes the ad. */
    fun photoToAd(path: String, words: String? = null) {
        sheet = Sheet.None
        makingPhoto = path
        makeWithAi(nextFmt, own = words, photo = path, firstStep = "Looking at your photo…")
    }

    /**
     * Fresh ad ideas written by the AI for this business, each with a photo that matches it
     * (searched with the AI's own picture words, then what they sell). Their own photo goes first.
     */
    fun freshIdeas(ctx: Context, more: Boolean = false) {
        if (ideasBusy) return
        ideasBusy = true
        scope.launch {
            val st = Store.state
            val r = withContext(Dispatchers.IO) { runCatching { Backend.ideas(st.brand, st.lang, null, more) } }
            r.onSuccess { ideas ->
                val pal = if (st.theme != null) -1 else null
                val sells = st.brand.sellList
                val ads = withContext(Dispatchers.IO) {
                    ideas.mapIndexed { i, x ->
                        val ad = Backend.toAd(x, "post", pal ?: (i % Catalog.PAL.size), st.brand.phone)
                        val photo = firstPhoto.takeIf { i == 0 && !more } ?: pictureFor(ctx, x, i)
                        ad.copy(bg = photo)
                    }
                }
                firstPhoto = null
                Store.update { it.copy(aiIdeas = (ads + it.aiIdeas).distinctBy { a -> a.title }.take(12)) }
                if (more) toast("${ads.size} fresh ideas for you ✨")
            }.onFailure { toast(it.message ?: "Couldn't reach the AI. Please try again.") }
            ideasBusy = false
            refreshUsage()
        }
    }

    /** Share as picture, or as an MP4 (with voice and music) for video ads. */
    fun share(ctx: Context, ad: Ad, whatsApp: Boolean = true, instagram: Boolean = false, facebook: Boolean = false) {
        if (exporting != null) return
        scope.launch {
            val s = Store.state
            val latest0 = Store.ad(ad.id) ?: ad
            val text = latest0.caption.ifBlank { (if (s.brand.name.isNotBlank()) s.brand.name + " — " else "") + ad.title }
            if (ad.isCarousel) {
                val files = withContext(Dispatchers.IO) { Media.slideFiles(ctx, ad, s) }
                if (Media.shareMany(ctx, files, text, whatsApp, instagram, facebook)) { Store.keep((Store.ad(ad.id) ?: ad).copy(status = "shared")); Grow.won(ctx) }
                else toast("No app found to share with.")
                return@launch
            }
            val file = if (ad.isVideo) {
                videoFor(ctx, ad) ?: run {
                    toast("Couldn't make the video on this phone. Sharing a picture instead.")
                    withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) }
                }
            } else withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) }
            val latest = Store.ad(ad.id) ?: ad
            if (Media.share(ctx, file, text, whatsApp, instagram, facebook)) { Store.keep(latest.copy(status = "shared")); Grow.won(ctx) }
            else toast("No app found to share with.")
        }
    }

    fun save(ctx: Context, ad: Ad) {
        if (exporting != null) return
        askStorage { granted ->
            if (!granted) { toast("Allow storage to save on this phone."); return@askStorage }
            scope.launch {
                val s = Store.state
                val files = when {
                    ad.isCarousel -> withContext(Dispatchers.IO) { Media.slideFiles(ctx, ad, s) }
                    ad.isVideo -> listOf(videoFor(ctx, ad) ?: withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) })
                    else -> listOf(withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) })
                }
                val ok = withContext(Dispatchers.IO) { files.all { Media.saveToGallery(ctx, it) } }
                val tune = if (ad.isVideo) (if (ad.music.isBlank()) " (no music)" else " with music: " + (trackOf(ad.music)?.name ?: "on")) else ""
                toast(if (ok) "Saved to your gallery$tune ✓" else "Couldn't save. Try Share instead.")
                if (ok) Grow.wonHere(ctx)
            }
        }
    }
}

/** One of their own photos or videos, picked to go into an ad: [path] is the file, [still] a picture of it. */
data class Mine(val path: String, val video: Boolean, val still: String)
