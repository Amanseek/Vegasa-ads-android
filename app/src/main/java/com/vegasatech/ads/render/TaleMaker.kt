package com.vegasatech.ads.render

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.webkit.WebViewAssetLoader
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.Tale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/*
 * Makes a story video on the phone:
 *  1. every line's voice (one call to our server), with the quiet bits at the ends cut off;
 *  2. the photos (theirs or free ones), cropped tall;
 *  3. the style (a small web page in assets/tale) is played frame by frame in a hidden WebView and recorded;
 *  4. voice + music + sound effects are mixed and put in the MP4.
 * The web page says what happens at each moment (R(t)); this file only feeds it the words and timings and records it.
 */
object TaleMaker {
    private const val W = 720
    private const val H = 1280
    private const val FPS = 30
    private const val LEAD = 0.35f      // quiet before the first line
    private const val GAP = 0.28f       // pause between lines
    private const val TAIL = 1.8f       // the end card stays this long after the last line

    /** The activity the hidden WebView is put in (set by MainActivity). */
    @Volatile var host: WeakReference<Activity>? = null

    /** A line's voice placed in the video: [start]..[end] seconds, and its sound. */
    private class Line(val id: String, val text: String, val start: Float, val end: Float, val pcm: Sound.Pcm, val from: Int, val to: Int)

    // ---------------------------------------------------------------- voices

    private fun loudEnds(p: Sound.Pcm): Pair<Int, Int> {
        val ch = p.channels; val n = p.data.size / ch; val win = max(1, p.rate / 50)   // 20 ms windows
        val e = FloatArray(n / win + 1)
        for (w in e.indices) { var s = 0L; val a = w * win; val b = min(n, a + win); for (i in a until b) s += abs(p.data[i * ch].toInt()); e[w] = if (b > a) s / (b - a).toFloat() else 0f }
        val th = max(300f, (e.maxOrNull() ?: 0f) * 0.06f)
        val first = e.indexOfFirst { it > th }; val last = e.indexOfLast { it > th }
        if (first < 0) return 0 to n
        val from = max(0, first * win - p.rate / 25); val to = min(n, (last + 1) * win + p.rate / 16)
        return from to to
    }

    private fun lines(voices: Map<String, File>, tale: Tale): List<Line> {
        var t = LEAD
        return tale.parts.mapNotNull { part ->
            val f = voices[part.id] ?: return@mapNotNull null
            val pcm = runCatching { Sound.readWav(f) }.getOrNull() ?: return@mapNotNull null
            val (a, b) = loudEnds(pcm)
            val len = (b - a) / pcm.rate.toFloat()
            Line(part.id, part.text, t, t + len, pcm, a, b).also { t += len + GAP }
        }
    }

    // ---------------------------------------------------------------- photos

    /** Photos for the video: the ones already chosen, then the AI's own pictures for the main scenes (first video only),
     *  then free ones from the AI's searches that the picture check says fit this business, then ones that suit the business. */
    fun photos(ctx: Context, tale: Tale): List<String> {
        val got = tale.photos.filter { File(it).exists() }.toMutableList()
        if (got.isNotEmpty()) return got
        // pictures made just for this ad: opening, business, offer (null where one couldn't be made)
        if (tale.pictures.isNotEmpty()) runCatching { Backend.story(ctx, tale.pictures, if (tale.kind == "festival") "festive" else "none") }
            .getOrNull()?.filterNotNull()?.forEach { if (it !in got) got.add(it) }
        // free photos: a few for each of the AI's searches, checked by the AI, the first that fits each search
        val b = Store.state.brand
        val cand = tale.queries.map { q -> Backend.photoList(q, tall = true).let { l -> if (l.isEmpty()) l else (0 until minOf(4, l.size)).map { l[(tale.photoN + it) % minOf(4, l.size)] }.distinct() } }
        val all = cand.flatten().distinct().take(12)
        val fit = all.zip(Backend.photoCheck(listOf(b.name, b.sellList.joinToString(", ")).filter { it.isNotBlank() }.joinToString(", "), all)).toMap()
        for (c in cand) { if (got.size >= 6) break
            val u = c.firstOrNull { fit[it] != false } ?: continue
            Backend.keepPhoto(ctx, u)?.takeIf { it !in got }?.let { got.add(it) } }
        var n = tale.photoN
        while (got.size < 3 && n < tale.photoN + 4) {
            runCatching { Backend.webPhoto(ctx, Store.state.brand.cat, true, n) }.getOrNull()?.takeIf { it !in got }?.let { got.add(it) }
            n++
        }
        return got
    }

    /** Copies a photo into the page's folder, cropped to fill the tall frame. */
    private fun putPhoto(src: String, to: File): Boolean = runCatching {
        val b = AdRenderer.photo(src, 1400) ?: return false
        val k = max(W / b.width.toFloat(), H / b.height.toFloat())
        val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        Canvas(out).apply {
            val dw = b.width * k; val dh = b.height * k
            drawBitmap(b, null, android.graphics.RectF((W - dw) / 2, (H - dh) / 2, (W + dw) / 2, (H + dh) / 2), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
        }
        to.outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        out.recycle(); true
    }.getOrDefault(false)

    // ---------------------------------------------------------------- the page

    /** The page's folder: the styles, fonts and sounds from the app, plus this video's words and photos. */
    private fun runDir(ctx: Context): File {
        val dir = File(ctx.cacheDir, "tale_run").apply { mkdirs() }
        val am = ctx.assets
        fun copy(path: String) {
            val list = am.list(path) ?: emptyArray()
            if (list.isEmpty()) { val to = File(dir, path.removePrefix("tale/").removePrefix("tale")); to.parentFile?.mkdirs(); am.open(path).use { i -> to.outputStream().use { i.copyTo(it) } } }
            else list.forEach { copy("$path/$it") }
        }
        copy("tale")
        return dir
    }

    private fun isLatin(s: String) = s.count { it.isLetter() && it.code > 0x24F } < s.count { it.isLetter() } / 3 + 1

    /** The colour sets of every style (assets/tale/themes.json, the same as the website). */
    private fun themes(dir: File): JSONObject = runCatching { JSONObject(File(dir, "themes.json").readText()) }.getOrDefault(JSONObject())

    /** This video's mix number: keeps the AI's colour set and varies the small touches (as the website does). */
    private fun mixOf(tale: Tale, dir: File): Int {
        val n = themes(dir).optJSONArray(tale.style)?.length()?.coerceAtLeast(1) ?: 1
        return (tale.colours.mod(n)) + n * (tale.seed.coerceAtLeast(0) / n + 1)
    }

    /** The style page with this video's colour set swapped in (the look page has no sets). */
    private fun pageWithColours(dir: File, page: String, mix: Int): String {
        var html = File(dir, "$page.html").readText()
        val list = themes(dir).optJSONArray(page) ?: return html
        val swap = list.optJSONObject(mix.mod(list.length())) ?: return html
        for (from in swap.keys()) if (from != "__css") html = html.replace(from, swap.optString(from), ignoreCase = true)
        swap.optString("__css").takeIf { it.isNotBlank() }?.let { css -> html = html.replaceFirst("</style>", "$css</style>", ignoreCase = true) }
        return html
    }

    private fun dataJs(tale: Tale, lines: List<Line>, dur: Float, photos: Int, beat: Pair<Float, Float>?, mix: Int): String {
        val b = Store.state.brand
        val o = JSONObject()
            .put("name", if (b.badge) b.name.ifBlank { tale.part("shop")?.text ?: "" } else "").put("phone", b.phone)
            .put("dur", dur.toDouble()).put("latin", isLatin(tale.parts.joinToString(" ") { it.text } + b.name)).put("mark", Store.state.plan == "free")
            .put("parts", JSONArray(lines.map { JSONObject().put("id", it.id).put("text", it.text).put("start", it.start.toDouble()).put("end", it.end.toDouble()) }))
            .put("tags", JSONObject().put("pain1", tale.tag1).put("pain2", tale.tag2)).put("items", JSONArray(tale.items))
            .put("badge", tale.badge).put("badgeSub", tale.badgeSub)
            .put("photos", JSONArray((0 until photos).map { "p$it.jpg" }))
            .put("mix", mix).put("kind", tale.kind)
            .put("scenes", if (tale.usesLook) JSONObject() else runCatching { JSONObject(tale.scenes) }.getOrDefault(JSONObject()))
        if (tale.usesLook) runCatching { o.put("look", JSONObject(tale.look)) }
        if (beat != null) o.put("beat", JSONArray(listOf(beat.first.toDouble(), beat.second.toDouble())))
        return "window.D=$o;"
    }

    // ---------------------------------------------------------------- making it

    class Step(val n: Int, val text: String)

    /**
     * Makes the video for [tale] in its style. Returns the tale with its photos and the new video file.
     * [onStep]: 1 voice, 2 photos, 3 putting it together. [onProgress] 0..1 while recording. [onFrame] a small picture now and then.
     */
    suspend fun make(ctx: Context, tale: Tale, onStep: (Step) -> Unit, onProgress: (Float) -> Unit, onFrame: (Bitmap) -> Unit): Tale {
        onStep(Step(1, "Making the voice"))
        val voices = withContext(Dispatchers.IO) { Backend.storyVoices(ctx, tale.parts, tale.voice, tale.lang) }
        val lines = withContext(Dispatchers.Default) { lines(voices, tale) }
        if (lines.none { it.id == "hook" } || lines.size < 3) throw Backend.Problem("We couldn't make the voice just now. Please try again.")
        val dur = lines.last().end + TAIL

        onStep(Step(2, "Picking photos"))
        val photoList = withContext(Dispatchers.IO) { photos(ctx, tale) }
        if (photoList.isEmpty()) throw Backend.Problem("We couldn't find photos for your video. Please check your internet, or add your own photo.")
        val withPhotos = tale.copy(photos = photoList)
        val dir = withContext(Dispatchers.IO) { runDir(ctx) }
        val n = withContext(Dispatchers.IO) { var k = 0; photoList.take(6).forEach { if (putPhoto(it, File(dir, "p$k.jpg"))) k++ }; k }
        if (n == 0) throw Backend.Problem("We couldn't open the photos for your video. Please try again.")
        val beat = withContext(Dispatchers.IO) { runCatching { Backend.beatOf(ctx, tale.music) }.getOrNull() }
        // the AI's own look while they keep it ("Made for you"), else the style they picked, with its colour set
        val page = if (tale.usesLook) "look" else tale.style
        val mix = mixOf(tale, dir)
        withContext(Dispatchers.IO) {
            File(dir, "data.js").writeText(dataJs(withPhotos, lines, dur, n, beat, mix))
            File(dir, "run.html").writeText(pageWithColours(dir, page, mix))
        }

        onStep(Step(3, "Putting it all together"))
        val music = withContext(Dispatchers.IO) { runCatching { Sound.decode(Backend.music(ctx, tale.music)) }.getOrNull() }
        val out = File(Store.mediaDir(ctx), "tale_${tale.id}_${page}_${System.currentTimeMillis() % 100000}.mp4")
        // the first frame is the cover (what phones and WhatsApp show before it plays): the opening line fully shown
        val hook = lines.firstOrNull { it.id == "hook" }
        val cover = min(dur - 0.5f, max(0.8f, (hook?.end ?: 1.2f) - 0.15f))
        record(ctx, dir, "run", dur, out, lines, music, onProgress, onFrame, cover)
        return withPhotos.copy(video = out.absolutePath)
    }

    // ---------------------------------------------------------------- recording

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun record(ctx: Context, dir: File, style: String, dur: Float, out: File, lines: List<Line>, music: Sound.Pcm?,
                               onProgress: (Float) -> Unit, onFrame: (Bitmap) -> Unit, cover: Float = -1f) {
        val act = host?.get() ?: throw Backend.Problem("Please keep Jingle open while your video is made.")
        var web: WebView? = null
        var box: FrameLayout? = null
        var enc: Mp4Out? = null
        try {
            // A hidden WebView behind the app's screens, exactly 720 x 1280 pixels
            val loaded = kotlinx.coroutines.CompletableDeferred<Boolean>()
            withContext(Dispatchers.Main) {
                val root = act.findViewById<ViewGroup>(android.R.id.content)
                val loader = WebViewAssetLoader.Builder().addPathHandler("/run/", WebViewAssetLoader.InternalStoragePathHandler(ctx, dir)).build()
                val w = WebView(act).apply {
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.mediaPlaybackRequiresUserGesture = true
                    settings.textZoom = 100
                    setBackgroundColor(android.graphics.Color.BLACK)
                    isVerticalScrollBarEnabled = false; isHorizontalScrollBarEnabled = false
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? = loader.shouldInterceptRequest(request.url)
                        override fun onPageFinished(view: WebView, url: String) { loaded.complete(true) }
                    }
                }
                val b = FrameLayout(act).apply { addView(w, FrameLayout.LayoutParams(W, H)) }
                root.addView(b, 0, FrameLayout.LayoutParams(W, H))
                web = w; box = b
                w.loadUrl("https://appassets.androidplatform.net/run/$style.html")
            }
            val w = web!!
            withTimeoutOrNull(20_000) { loaded.await() } ?: throw Backend.Problem("The video maker didn't start on this phone. Please try again.")
            // wait for the fonts and photos
            val ready = withTimeoutOrNull(15_000) { while (js(w, "window.READY===true") != "true") delay(150); true }
            if (ready != true) throw Backend.Problem("The video maker didn't start on this phone. Please try again.")
            val width = js(w, "window.innerWidth").toFloatOrNull() ?: 0f
            if (width < 700f || width > 740f) android.util.Log.w("VegasaAds", "tale page width $width")
            val cues = runCatching { JSONArray(JSONArray("[" + js(w, "JSON.stringify(cues())", raw = true) + "]").getString(0)) }.getOrNull()

            // the sound first (it goes in when the video's format is known)
            val audio = withContext(Dispatchers.Default) { runCatching { Sound.encodeAac(mix(ctx, dir, dur, lines, music, cues)) }.onFailure { android.util.Log.e("VegasaAds", "tale sound", it) }.getOrNull() }
            val e = Mp4Out(out, audio, dur)
            enc = e
            val frames = (dur * FPS).toInt()
            val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            var lastPreview = 0L
            var f = 0
            while (f < frames) {
                // every second frame is drawn (15 a second), each kept for two frames: smooth enough, twice as fast to make
                val t = if (f == 0 && cover >= 0f) cover else f / FPS.toFloat()
                js(w, "R(${"%.3f".format(java.util.Locale.US, t)});1")
                withContext(Dispatchers.Main) {
                    withTimeoutOrNull(500) { suspendCancellableCoroutine<Unit> { c -> w.postVisualStateCallback(f.toLong(), object : WebView.VisualStateCallback() { override fun onComplete(id: Long) { if (c.isActive) c.resume(Unit) } }) } }
                    bmp.eraseColor(android.graphics.Color.BLACK)
                    w.draw(canvas)
                }
                if (f == 0 && blank(bmp)) throw Backend.Problem("This phone couldn't draw the story video. Please try a Video ad instead.")
                val repeat = min(2, frames - f)
                withContext(Dispatchers.Default) { e.frame(bmp, repeat) }
                f += repeat
                onProgress(f / frames.toFloat())
                if (System.currentTimeMillis() - lastPreview > 600) { lastPreview = System.currentTimeMillis(); runCatching { onFrame(Bitmap.createScaledBitmap(bmp, W / 4, H / 4, true)) } }
            }
            withContext(Dispatchers.Default) { e.finish() }
            bmp.recycle()
            if (!out.exists() || out.length() < 10_000) throw Backend.Problem("We couldn't make the video this time. Please try again.")
        } catch (e: Throwable) {
            runCatching { enc?.release() }; runCatching { out.delete() }
            throw e
        } finally {
            withContext(Dispatchers.Main + kotlinx.coroutines.NonCancellable) {
                runCatching { box?.let { (it.parent as? ViewGroup)?.removeView(it) } }
                runCatching { web?.stopLoading(); web?.destroy() }
            }
        }
    }

    /** True when the frame is one plain colour (the WebView drew nothing). */
    private fun blank(b: Bitmap): Boolean {
        val c0 = b.getPixel(W / 2, H / 2)
        for (y in 0 until H step 97) for (x in 0 until W step 61) if (b.getPixel(x, y) != c0) return false
        return true
    }

    /** Runs [code] in the page and returns its result as text (quotes removed). */
    private suspend fun js(w: WebView, code: String, raw: Boolean = false): String = withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { c -> w.evaluateJavascript(code) { r -> if (c.isActive) c.resume(if (raw) (r ?: "null") else (r ?: "").trim('"')) } }
    }

    // ---------------------------------------------------------------- sound

    private fun sample(p: Sound.Pcm, t: Double, c: Int): Float {
        val pos = t * p.rate; val i = pos.toInt(); val n = p.data.size / p.channels
        if (i < 0 || i >= n - 1) return 0f
        val ch = min(c, p.channels - 1); val fr = (pos - i).toFloat()
        val a = p.data[i * p.channels + ch]; val b = p.data[(i + 1) * p.channels + ch]
        return a + (b - a) * fr
    }

    /** Voice lines at their times, music softly under them, and the small sound effects. Stereo, 44.1 kHz. */
    private fun mix(ctx: Context, dir: File, dur: Float, lines: List<Line>, music: Sound.Pcm?, cues: JSONArray?): ShortArray {
        val rate = Sound.RATE; val frames = (dur * rate).toInt(); val out = FloatArray(frames * 2)
        // music: louder between lines, quieter while someone speaks
        if (music != null && music.data.isNotEmpty()) {
            val ms = music.seconds.toDouble()
            for (i in 0 until frames) {
                val t = i / rate.toDouble()
                val talking = lines.any { t >= it.start - 0.25 && t <= it.end + 0.25 }
                var g = if (talking) 0.2f else 0.45f
                if (t < 0.4) g *= (t / 0.4).toFloat()
                if (t > dur - 1.4) g *= ((dur - t) / 1.4).toFloat().coerceAtLeast(0f)
                for (c in 0..1) out[i * 2 + c] += sample(music, t % ms, c) * g
            }
        }
        // the voice lines
        for (l in lines) {
            val p = l.pcm; val len = (l.to - l.from) / p.rate.toDouble()
            val a = (l.start * rate).toInt(); val b = min(frames, ((l.start + len) * rate).toInt())
            for (i in a until b) {
                val t = l.from / p.rate.toDouble() + (i - a) / rate.toDouble()
                val v = sample(p, t, 0) * 1.05f
                out[i * 2] += v; out[i * 2 + 1] += if (p.channels > 1) sample(p, t, 1) * 1.05f else v
            }
        }
        // sound effects
        if (cues != null) {
            val cache = HashMap<String, Sound.Pcm?>()
            for (k in 0 until cues.length()) {
                val cue = cues.optJSONArray(k) ?: continue
                val at = cue.optDouble(0, -1.0); val name = cue.optString(1)
                if (at < 0 || name.isBlank()) continue
                val p = cache.getOrPut(name) { runCatching { Sound.readWav(File(dir, "sfx/$name.wav")) }.getOrNull() } ?: continue
                val a = (at * rate).toInt(); val n = (p.seconds * rate).toInt()
                for (i in 0 until n) { val j = a + i; if (j >= frames) break
                    val v = sample(p, i / rate.toDouble(), 0) * 0.42f; out[j * 2] += v; out[j * 2 + 1] += v }
            }
        }
        // keep it under the top (a soft limit, no harsh clipping)
        var peak = 1f; for (v in out) { val a = abs(v); if (a > peak) peak = a }
        val k = if (peak > 30000f) 30000f / peak else 1f
        return ShortArray(out.size) { (out[it] * k).toInt().coerceIn(-32768, 32767).toShort() }
    }

    // ---------------------------------------------------------------- the MP4 writer

    /** Writes frames (720 x 1280, 30 a second) and the sound into an MP4. */
    internal class Mp4Out(out: File, private val audio: Sound.Encoded?, private val dur: Float) {
        private val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        private val muxer: MediaMuxer
        private val info = MediaCodec.BufferInfo()
        private val argb = IntArray(W * H)
        private val yP = ByteArray(W * H); private val uP = ByteArray(W * H / 4); private val vP = ByteArray(W * H / 4)
        private var track = -1; private var muxing = false; private var n = 0; private var released = false

        init {
            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, W, H).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }
            codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            out.parentFile?.mkdirs()
            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        }

        /** Adds [bmp] as [times] frames in a row. */
        fun frame(bmp: Bitmap, times: Int) {
            bmp.getPixels(argb, 0, W, 0, 0, W, H)
            VideoExporter.toPlanes(argb, yP, uP, vP)
            repeat(times) {
                val started = System.currentTimeMillis()
                var idx = -1
                while (idx < 0) {
                    idx = codec.dequeueInputBuffer(10_000)
                    if (idx < 0) drain(false)
                    if (System.currentTimeMillis() - started > 15_000) throw IllegalStateException("The phone's video maker stopped responding")
                }
                val img = codec.getInputImage(idx)
                if (img != null) VideoExporter.fillImage(img, yP, uP, vP)
                else { val buf = codec.getInputBuffer(idx)!!; buf.clear(); buf.put(yP); buf.put(uP); buf.put(vP) }
                codec.queueInputBuffer(idx, 0, W * H * 3 / 2, n * 1_000_000L / FPS, 0)
                n++
                drain(false)
            }
        }

        fun finish() {
            val started = System.currentTimeMillis()
            var idx = -1
            while (idx < 0) { idx = codec.dequeueInputBuffer(10_000); if (idx < 0) drain(false); if (System.currentTimeMillis() - started > 15_000) throw IllegalStateException("The phone's video maker stopped responding") }
            codec.queueInputBuffer(idx, 0, 0, n * 1_000_000L / FPS, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            drain(true)
            release()
        }

        private fun drain(toEnd: Boolean) {
            val started = System.currentTimeMillis()
            while (true) {
                val o = codec.dequeueOutputBuffer(info, if (toEnd) 10_000 else 0)
                when {
                    o == MediaCodec.INFO_TRY_AGAIN_LATER -> { if (!toEnd) return; if (System.currentTimeMillis() - started > 15_000) throw IllegalStateException("The phone's video maker stopped responding") }
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        track = muxer.addTrack(codec.outputFormat)
                        val aTrack = audio?.let { muxer.addTrack(it.format) }
                        muxer.start(); muxing = true
                        if (audio != null && aTrack != null) audio.samples.forEach { (buf, bi) ->
                            if (bi.presentationTimeUs <= (dur * 1_000_000).toLong()) { buf.rewind(); muxer.writeSampleData(aTrack, buf, bi) }
                        }
                    }
                    o >= 0 -> {
                        val data = codec.getOutputBuffer(o)
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && muxing && data != null) { data.position(info.offset); data.limit(info.offset + info.size); muxer.writeSampleData(track, data, info) }
                        codec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                    }
                }
            }
        }

        fun release() {
            if (released) return; released = true
            runCatching { codec.stop() }; runCatching { codec.release() }
            runCatching { if (muxing) muxer.stop() }; runCatching { muxer.release() }
        }
    }
}
