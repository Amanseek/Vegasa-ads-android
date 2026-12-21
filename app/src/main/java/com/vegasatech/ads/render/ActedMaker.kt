package com.vegasatech.ads.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.media.MediaMetadataRetriever
import com.vegasatech.ads.data.Acted
import com.vegasatech.ads.data.Backend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/*
 * Puts an acted ad together on the phone, the same way the website does (tools/jingle-web/src/video/acted.ts):
 * the presenter's 4 moving scenes (never played backwards: a little slower, then the last moment holds), their voice
 * line by line, music under it, the opening title word by word, scene tags, the price sticker, the offer stamp,
 * word-by-word captions, sound effects and the end card (the last scene blurred, its own colour as the accent).
 */
object ActedMaker {
    private const val W = 720
    private const val H = 1280
    private const val FPS = 30
    private const val END = 2.8
    private const val LEAD = 0.25
    private const val PINK = "#FF3D8B"; private const val GOLD = "#FFC94D"; private const val INK = "#1B1420"

    private fun ease(x: Double): Double { val k = x.coerceIn(0.0, 1.0); return 1 - (1 - k).pow(3) }
    private fun pop(x: Double): Double { val k = x.coerceIn(0.0, 1.0); return if (k < 0.6) ease(k / 0.6) * 1.12 else 1.12 - 0.12 * ease((k - 0.6) / 0.4) }
    private fun lighten(hex: String): String { val n = hex.removePrefix("#").toInt(16); fun f(c: Int) = (c + (255 - c) * 0.35).toInt()
        return String.format("#%02X%02X%02X", f(n shr 16), f((n shr 8) and 255), f(n and 255)) }
    private val INDIAN = Regex("[\\u0900-\\u0D7F]")

    /** A moving scene: frames read from the clip file when needed. */
    private class Clip(file: File) {
        val r = MediaMetadataRetriever().apply { setDataSource(file.absolutePath) }
        val dur = (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toDoubleOrNull() ?: 3000.0) / 1000.0
        private var lastT = -1.0; private var last: Bitmap? = null
        fun at(t: Double): Bitmap? {
            if (last != null && abs(t - lastT) < 0.02) return last
            val b = runCatching { r.getFrameAtTime((t * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) }.getOrNull() ?: return last
            last = b; lastT = t; return b
        }
        fun release() = runCatching { r.release() }
    }

    class Progress(val part: Float, val frame: Bitmap? = null)

    /** [ready] is the server's "ready" (plan, clips, voices, presenter, name); [pics] the 4 preview pictures (for any scene without a clip). */
    suspend fun make(ctx: Context, ready: JSONObject, pics: List<String>, out: File, onProgress: (Progress) -> Unit) = withContext(Dispatchers.Default) {
        val plan = ready.optJSONObject("plan") ?: throw Backend.Problem("We couldn't put your video together. Please try again.")
        val sc = plan.optJSONArray("scenes") ?: throw Backend.Problem("We couldn't put your video together. Please try again.")
        val scenes = (0 until sc.length()).map { sc.getJSONObject(it) }
        val hook = plan.optString("hook"); val price = plan.optString("price"); val stamp = plan.optString("stamp")
        val tagline = plan.optString("tagline"); val cta = plan.optString("cta"); val phone = plan.optString("phone"); val mood = plan.optString("mood").ifBlank { "upbeat" }
        val name = ready.optString("name"); val presenter = ready.optInt("presenter")
        val allText = (listOf(hook, tagline, cta) + scenes.map { it.optString("line") + " " + it.optString("caption") }).joinToString(" ")
        val latin = !INDIAN.containsMatchIn(allText)
        onProgress(Progress(0.02f))

        // ---- sound: voices, music, effects ----
        val vArr = ready.optJSONArray("voices")
        val voices = (0 until (vArr?.length() ?: 0)).map { i -> withContext(Dispatchers.IO) { runCatching { Sound.decode(Acted.file(ctx, vArr!!.getString(i), "mp3")) }.getOrNull() } }
        if (voices.isEmpty() || voices.any { it == null || it.seconds < 0.2f }) throw Backend.Problem("We couldn't load the voice. Please try again.")
        val vd = voices.map { it!!.seconds.toDouble() }
        val sceneLen = vd.map { max(2.6, it + LEAD + 0.45) }
        val starts = ArrayList<Double>(); var acc = 0.0; for (s in sceneLen) { starts.add(acc); acc += s }
        val dur = acc + END
        val music = withContext(Dispatchers.IO) { runCatching { Sound.decode(Backend.music(ctx, mood)) }.getOrNull() ?: runCatching { Sound.decode(Backend.music(ctx, "upbeat")) }.getOrNull() }
        fun sfx(n: String): Sound.Pcm? = runCatching {
            val f = File(ctx.cacheDir, "acted/sfx_$n.wav"); if (!f.exists()) { f.parentFile?.mkdirs(); ctx.assets.open("tale/sfx/$n.wav").use { i -> f.outputStream().use { i.copyTo(it) } } }
            Sound.readWav(f) }.getOrNull()
        val sWhoosh = sfx("whoosh"); val sPop = sfx("pop"); val sCash = sfx("cash"); val sStamp = sfx("stamp"); val sSparkle = sfx("sparkle"); val sChime = sfx("chime"); val sSwoosh = sfx("swoosh")
        onProgress(Progress(0.08f))

        // ---- clips and pictures ----
        val cArr = ready.optJSONArray("clips")
        val clips = scenes.indices.map { i -> val u = cArr?.optString(i).orEmpty().takeIf { it.isNotBlank() && it != "null" }
            if (u == null) null else withContext(Dispatchers.IO) { runCatching { Clip(Acted.file(ctx, u, "mp4")) }.getOrNull() } }
        val stills = scenes.indices.map { i -> if (clips[i] != null) null else withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(Acted.file(ctx, pics.getOrNull(i) ?: "/ads/presenter/$presenter-0.jpg", "jpg").absolutePath) }.getOrNull() } }
        // the end card's background (the last scene, blurred and darkened) and its accent colour (the most vivid colour there, usually the hero object)
        val lastSrc: Bitmap? = clips.lastOrNull()?.let { it.at(max(0.0, it.dur - 0.1)) } ?: stills.lastOrNull()
        val endBg = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        var accent = PINK
        run {
            val x = Cx(Canvas(endBg)); x.fillStyle = INK; x.fillRect(0.0, 0.0, W.toDouble(), H.toDouble())
            if (lastSrc != null) {
                val small = Bitmap.createScaledBitmap(lastSrc, 24, 42, true)
                cover(x, small, 1.15); x.fillStyle = "rgba(0,0,0,.58)"; x.fillRect(0.0, 0.0, W.toDouble(), H.toDouble())
                val sm = Bitmap.createScaledBitmap(lastSrc, 36, 64, true); var best = 0.0; var rgb = intArrayOf(255, 61, 139)
                for (yy in 0 until 64) for (xx in 0 until 36) { val c = sm.getPixel(xx, yy); val r = (c shr 16) and 255; val g = (c shr 8) and 255; val b = c and 255
                    val mx = maxOf(r, g, b); val mn = minOf(r, g, b); val sat = if (mx > 0) (mx - mn) / mx.toDouble() else 0.0; val score = sat * (mx / 255.0)
                    if (score > best && mx > 90) { best = score; rgb = intArrayOf(r, g, b) } }
                if (best > 0.35) accent = String.format("#%02X%02X%02X", rgb[0], rgb[1], rgb[2])
            }
        }
        onProgress(Progress(0.14f))

        // ---- when each thing happens (for the sounds too) ----
        val hookWords = hook.split(Regex("\\s+")).filter { it.isNotBlank() }.take(5)
        fun hookAt(i: Int) = 0.15 + i * 0.28
        val priceScene = if (price.isNotBlank()) 2 else -1; val stampScene = if (stamp.isNotBlank()) 3 else -1
        val cues = ArrayList<Triple<Double, Sound.Pcm?, Double>>()
        hookWords.indices.forEach { cues.add(Triple(hookAt(it), sPop, 0.5)) }
        starts.drop(1).forEach { cues.add(Triple(it - 0.06, sWhoosh, 0.55)) }
        if (priceScene in starts.indices) { cues.add(Triple(starts[priceScene] + 0.35, sCash, 0.6)); cues.add(Triple(starts[priceScene] + 0.5, sSparkle, 0.35)) }
        if (stampScene in starts.indices) cues.add(Triple(starts[stampScene] + 0.45, sStamp, 0.7))
        cues.add(Triple(acc - 0.05, sSwoosh, 0.55)); cues.add(Triple(acc + 0.5, sChime, 0.6))

        // ---- the mix (stereo, 44.1 kHz) ----
        val rate = Sound.RATE; val n = ceil(dur * rate).toInt(); val mix = FloatArray(n * 2)
        fun sample(p: Sound.Pcm, t: Double, c: Int): Float { val pos = t * p.rate; val i = pos.toInt(); val frames = p.data.size / p.channels
            if (i < 0 || i >= frames - 1) return 0f; val ch = min(c, p.channels - 1); val fr = (pos - i).toFloat()
            val a = p.data[i * p.channels + ch]; val b = p.data[(i + 1) * p.channels + ch]; return a + (b - a) * fr }
        fun lay(p: Sound.Pcm?, at: Double, gain: Double) { if (p == null) return; val a = (max(0.0, at) * rate).toInt(); val len = (p.seconds * rate).toInt()
            for (k in 0 until len) { val j = a + k; if (j >= n) break; val t = k / rate.toDouble(); mix[j * 2] += sample(p, t, 0) * gain.toFloat(); mix[j * 2 + 1] += sample(p, t, 1) * gain.toFloat() } }
        voices.forEachIndexed { i, v -> lay(v, starts[i] + LEAD, 1.0) }
        cues.forEach { (at, b, g) -> lay(b, at, g) }
        if (music != null && music.data.isNotEmpty()) {
            val ms = music.seconds.toDouble(); var g = 0.0; val k = 1 - exp(-1.0 / (rate * 0.1))
            for (i in 0 until n) { val t = i / rate.toDouble()
                var want = if (t < 0.4) 0.32 * t / 0.4 else 0.3
                if (voices.indices.any { v -> val a = starts[v] + LEAD; t >= a - 0.1 && t <= a + vd[v] }) want = 0.13
                if (t > dur - 0.6) want = 0.0
                g += (want - g) * k
                mix[i * 2] += sample(music, t % ms, 0) * g.toFloat(); mix[i * 2 + 1] += sample(music, t % ms, 1) * g.toFloat() }
        }
        var peak = 1f; for (v in mix) { val a = abs(v); if (a > peak) peak = a }
        val kk = if (peak > 30000f) 30000f / peak else 1f
        val audio = runCatching { Sound.encodeAac(ShortArray(mix.size) { (mix[it] * kk).toInt().coerceIn(-32768, 32767).toShort() }) }.getOrNull()
        onProgress(Progress(0.2f))

        // ---- frames ----
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val canvas = Canvas(bmp)
        val enc = TaleMaker.Mp4Out(out, audio, dur.toFloat())
        val sparkles = (0 until 14).map { i -> Triple(sin(i * 12.9898) * 0.5 + 0.5, sin(i * 78.233) * 0.5 + 0.5, (i % 5) * 0.09) }
        val N = ceil(dur * FPS).toInt(); var lastPreview = 0L
        val head = if (latin) "punch" else "sans"
        val Wd = W.toDouble(); val Hd = H.toDouble()
        try {
            for (fi in 0 until N) {
                val t = fi / FPS.toDouble()
                val si = starts.indices.firstOrNull { t >= starts[it] && t < starts[it] + sceneLen[it] } ?: -1
                canvas.drawColor(android.graphics.Color.BLACK)
                val x = Cx(canvas)
                if (si >= 0) {
                    val lt = t - starts[si]; val zoom = 1.02 + 0.05 * (lt / sceneLen[si])
                    val v = clips[si]
                    if (v != null) { val speed = max(0.75, min(1.0, v.dur / sceneLen[si])); v.at(min(v.dur - 0.05, max(0.0, lt * speed)))?.let { cover(x, it, zoom) } }
                    else stills[si]?.let { cover(x, it, zoom) }
                    // soft dark bottom for the words
                    val g = x.createLinearGradient(0.0, Hd * 0.55, 0.0, Hd); g.addColorStop(0.0, "rgba(0,0,0,0)"); g.addColorStop(1.0, "rgba(0,0,0,.72)"); x.fillStyle = g; x.fillRect(0.0, Hd * 0.55, Wd, Hd * 0.45)

                    // opening title, word by word
                    if (si == 0 && hookWords.isNotEmpty()) {
                        val endAt = 2.6 + hookWords.size * 0.28
                        val o = if (t > endAt) 1 - ease((t - endAt) / 0.3) else 1.0
                        if (o > 0) {
                            x.save(); x.globalAlpha = o; x.textAlign = "center"; x.textBaseline = "alphabetic"
                            val size = if (latin) 104.0 else 84.0; x.font = "800 ${size}px $head"
                            val lines = wrap(x, if (latin) hook.uppercase() else hook, Wd - 90)
                            var wi = 0
                            lines.forEachIndexed { li, ln ->
                                val y = 700 + li * (size * 1.02); var xx = Wd / 2 - x.measureText(ln) / 2
                                ln.split(" ").forEach { w ->
                                    val k = pop((t - hookAt(wi)) / 0.35); val ww = x.measureText(w)
                                    if (k > 0) { x.save(); x.translate(xx + ww / 2, y); x.scale(k, k); x.fillStyle = PINK; x.fillText(w, 0.0, 6.0); x.fillStyle = if (li == lines.size - 1) GOLD else "#FFFFFF"; x.fillText(w, 0.0, 0.0); x.restore() }
                                    xx += ww + x.measureText(" "); wi++
                                }
                            }
                            x.restore()
                        }
                    }
                    // scene caption as a tag (scenes 2 and 3)
                    val cap = scenes[si].optString("caption")
                    if ((si == 1 || si == 2) && cap.isNotBlank()) {
                        val k = pop((lt - 0.2) / 0.35)
                        if (k > 0) { x.save(); x.font = "800 40px sans"; val w = x.measureText(cap) + 44; x.translate(44 + w / 2, 170.0); x.rotate(-0.05); x.scale(k, k)
                            x.fillStyle = "#FFFFFF"; x.beginPath(); x.roundRect(-w / 2, -36.0, w, 72.0, 20.0); x.fill(); x.fillStyle = INK; x.textAlign = "center"; x.textBaseline = "middle"; x.fillText(cap, 0.0, 2.0); x.restore() }
                    }
                    // price sticker (low on the side, over the body or product, never the face)
                    if (si == priceScene) {
                        val k = pop((lt - 0.3) / 0.4)
                        if (k > 0) {
                            x.save(); x.translate(Wd - 190, Hd - 600); x.rotate(0.1); x.scale(k, k)
                            x.shadowColor = "rgba(0,0,0,.35)"; x.shadowBlur = 20.0; x.fillStyle = GOLD; x.beginPath(); x.roundRect(-150.0, -70.0, 300.0, 140.0, 30.0); x.fill(); x.shadowBlur = 0.0; x.shadowColor = "transparent"
                            x.fillStyle = INK; x.textAlign = "center"; x.textBaseline = "middle"; x.font = "400 64px punch"; x.fillText(price, 0.0, 6.0, 270.0); x.restore()
                            sparkles.forEach { (sx, sy, d) -> val a = sin((lt - d) * 9) * 0.5 + 0.5; if (lt > 0.5) { x.fillStyle = "rgba(255,255,255,$a)"; x.beginPath(); x.arc(Wd - 330 + sx * 290, Hd - 700 + sy * 210, 3 + a * 4, 0.0, 7.0); x.fill() } }
                        }
                    }
                    // offer stamp (always fully on screen, even for long words)
                    if (si == stampScene) {
                        val q = (lt - 0.35) / 0.25
                        if (q > 0) { val k0 = if (q < 1) 2.2 - 1.2 * ease(q) else 1.0
                            x.save(); x.font = "800 58px $head"; val word = if (latin) stamp.uppercase() else stamp; val w = x.measureText(word) + 56
                            val fit = min(1.0, (Wd - 100) / w); val k = k0 * fit; val cx = Wd - 50 - (w * fit) / 2
                            x.translate(cx, Hd - 470); x.rotate(-0.08); x.scale(k, k); x.globalAlpha = min(1.0, q * 2)
                            x.strokeStyle = "#E8213F"; x.lineWidth = 8.0; x.beginPath(); x.roundRect(-w / 2, -54.0, w, 108.0, 16.0); x.stroke(); x.fillStyle = "rgba(232,33,63,.12)"; x.fill()
                            x.fillStyle = "#E8213F"; x.textAlign = "center"; x.textBaseline = "middle"; x.fillText(word, 0.0, 4.0); x.restore() }
                    }
                    // what's being said, word by word
                    val v0 = vd[si]; val line = scenes[si].optString("line").replace(Regex("(\\d)\\s*[।|]"), "$1"); val at = lt - LEAD
                    if (line.isNotBlank() && at > -0.1 && at < v0 + 0.5) {
                        x.save(); x.font = "700 42px sans"; x.textBaseline = "middle"
                        val lines = wrap(x, line, Wd - 140); val total = max(1, line.replace(Regex("\\s"), "").length); var seen = 0
                        val bh = lines.size * 58.0 + 34; val by = Hd - 150 - bh
                        x.fillStyle = "rgba(15,12,24,.66)"; x.beginPath(); x.roundRect(40.0, by, Wd - 80, bh, 28.0); x.fill()
                        lines.forEachIndexed { li, ln ->
                            var xx = Wd / 2 - x.measureText(ln) / 2; val y = by + 17 + 29 + li * 58
                            ln.split(" ").forEach { w -> val s0 = seen.toDouble() / total * v0; val s1 = (seen + w.length).toDouble() / total * v0; seen += w.length
                                x.fillStyle = if (at >= s1) "#FFFFFF" else if (at >= s0) GOLD else "rgba(255,255,255,.4)"; x.fillText(w, xx, y); xx += x.measureText("$w ") }
                        }
                        x.restore()
                    }
                } else {
                    // end card: the last scene blurred behind, the hero object's own colour, big name, deal pills, glowing button
                    val lt = t - acc
                    x.drawImage(endBg, 0.0, 0.0, Wd, Hd)
                    val glow = x.createLinearGradient(0.0, 0.0, 0.0, Hd); glow.addColorStop(0.0, accent + "00"); glow.addColorStop(0.32, accent + "55"); glow.addColorStop(0.7, accent + "00")
                    x.fillStyle = glow; x.fillRect(0.0, 0.0, Wd, Hd)
                    x.textAlign = "center"; x.textBaseline = "alphabetic"
                    fun a(d: Double) = ease((lt - d) / 0.4)
                    fun b(d: Double) = pop((lt - d) / 0.45)
                    val nameLatin = !INDIAN.containsMatchIn(name); val nm = if (nameLatin) name.uppercase() else name
                    x.save(); x.globalAlpha = a(0.0); x.translate(0.0, (1 - a(0.0)) * 50); x.shadowColor = "rgba(0,0,0,.5)"; x.shadowBlur = 30.0
                    x.font = if (nameLatin) "400 150px punch" else "800 96px sans"
                    val nl = wrap(x, nm, Wd - 90).take(2); val lh = if (nameLatin) 142.0 else 110.0; val ny = 470 - (nl.size - 1) * lh / 2
                    nl.forEachIndexed { i, ln -> x.fillStyle = if (i == nl.size - 1 && nl.size > 1) lighten(accent) else "#FFFFFF"; x.fillText(ln, Wd / 2, ny + i * lh, Wd - 60) }
                    x.restore()
                    if (tagline.isNotBlank()) { x.save(); x.globalAlpha = a(0.25); x.fillStyle = "rgba(255,255,255,.9)"; x.font = "700 40px sans"; x.fillText(tagline, Wd / 2, ny + (nl.size - 1) * lh + 90, Wd - 80); x.restore() }
                    // deal pills
                    val pills = ArrayList<List<String>>()
                    if (price.isNotBlank()) pills.add(listOf(price, GOLD, INK, "400 56px punch"))
                    if (stamp.isNotBlank()) pills.add(listOf(stamp, "#FFFFFF", accent, "800 38px $head"))
                    if (pills.isNotEmpty()) { val k = b(0.45); x.save(); x.globalAlpha = k.coerceIn(0.0, 1.0); x.translate(Wd / 2, 760.0); x.scale(max(0.001, k), max(0.001, k)); x.textBaseline = "middle"
                        val ws = pills.map { x.font = it[3]; x.measureText(it[0]) + 56 }; val gap = 16.0; val tot = ws.sum() + gap * (ws.size - 1); val fit = min(1.0, (Wd - 80) / tot)
                        x.scale(fit, fit); var px = -tot / 2
                        pills.forEachIndexed { i, pl -> x.fillStyle = pl[1]; x.beginPath(); x.roundRect(px, -44.0, ws[i], 88.0, 22.0); x.fill(); x.fillStyle = pl[2]; x.font = pl[3]; x.fillText(pl[0], px + ws[i] / 2, 4.0); px += ws[i] + gap }
                        x.restore() }
                    // the button, with a shine
                    if (cta.isNotBlank()) { val k = b(0.8); x.save(); x.globalAlpha = k.coerceIn(0.0, 1.0); x.translate(Wd / 2, 980.0); x.scale(max(0.001, k), max(0.001, k)); x.font = "800 46px sans"; x.textBaseline = "middle"
                        val w = min(Wd - 80, x.measureText(cta) + 120); x.shadowColor = accent; x.shadowBlur = 40.0; x.fillStyle = accent; x.beginPath(); x.roundRect(-w / 2, -54.0, w, 108.0, 54.0); x.fill(); x.shadowBlur = 0.0; x.shadowColor = "transparent"
                        val sh = ((lt * 0.7) % 1.4) - 0.2; x.save(); x.beginPath(); x.roundRect(-w / 2, -54.0, w, 108.0, 54.0); x.clip()
                        val sg = x.createLinearGradient(-w / 2 + sh * w - 70, 0.0, -w / 2 + sh * w + 70, 0.0); sg.addColorStop(0.0, "rgba(255,255,255,0)"); sg.addColorStop(0.5, "rgba(255,255,255,.5)"); sg.addColorStop(1.0, "rgba(255,255,255,0)")
                        x.fillStyle = sg; x.fillRect(-w / 2, -54.0, w, 108.0); x.restore()
                        x.fillStyle = "#FFFFFF"; x.textAlign = "center"; x.fillText(cta, 0.0, 3.0, w - 40); x.restore() }
                    if (phone.isNotBlank()) { x.save(); x.globalAlpha = a(1.0); x.fillStyle = "#FFFFFF"; x.font = "600 44px sans"; x.fillText(phone, Wd / 2, 1110.0); x.restore() }
                }
                enc.frame(bmp, 1)
                val part = 0.2f + 0.78f * (fi + 1) / N
                if (System.currentTimeMillis() - lastPreview > 800) { lastPreview = System.currentTimeMillis(); onProgress(Progress(part, Bitmap.createScaledBitmap(bmp, W / 4, H / 4, true))) }
                else onProgress(Progress(part))
            }
            enc.finish()
        } catch (e: Throwable) { runCatching { enc.release() }; runCatching { out.delete() }; throw e }
        finally { clips.forEach { it?.release() } }
        if (!out.exists() || out.length() < 10_000) throw Backend.Problem("We couldn't put your video together. Please try again.")
        onProgress(Progress(1f))
        out
    }

    /** The picture filling the frame, a little higher than the middle (faces stay in view). */
    private fun cover(x: Cx, b: Bitmap, zoom: Double) {
        val k = max(W / b.width.toDouble(), H / b.height.toDouble()) * zoom; val w = b.width * k; val h = b.height * k
        x.drawImage(b, (W - w) / 2, (H - h) / 2.2, w, h)
    }
    private fun wrap(x: Cx, text: String, maxW: Double): List<String> {
        val out = ArrayList<String>(); var line = ""
        for (w in text.split(Regex("\\s+")).filter { it.isNotEmpty() }) { val t = if (line.isNotEmpty()) "$line $w" else w; if (x.measureText(t) > maxW && line.isNotEmpty()) { out.add(line); line = w } else line = t }
        if (line.isNotEmpty()) out.add(line); return out
    }
}
