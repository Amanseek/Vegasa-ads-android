package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.graphics.Canvas
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import java.io.File
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * The website's designs (tools/jingle-web/src/designs/templates.js), drawn on the phone with the same numbers:
 * the 16 extra designs and the Aesthetic pack. Each draws at any size from the ad's words, photos, logo and colours.
 * t (0..1) animates it for videos; 1 = the finished ad.
 */
object WebDesigns {
    val KEYS = setOf("festival", "weekday", "package", "photo", "collage", "reasons", "tour", "features", "location", "rating", "guestphoto",
        "beforeafter", "timings", "text", "story", "reel",
        "vintage", "bows", "filmstrip", "nowplaying", "daisies", "postphone", "linen", "pixelstars", "cinema", "hanging")

    class P(val a: String, val b: String, val c: String, val ink: String, val light: String)
    class D(val big: String, val small: String, val badge: String, val accent: String, val cta: String, val phone: String, val qr: String,
            val name: String, val area: String, val handle: String, val season: String, val quote: String, val rating: String, val reviews: Int,
            val points: List<String>, val photos: List<Bitmap>, val logo: Bitmap?, val showLogo: Boolean)

    private val VIBES = listOf(
        P("#FF5A5F", "#FF9F1C", "#FFE066", "#2B1D3A", "#FFF4E8"), P("#0096FF", "#00C2A8", "#FFD60A", "#0B1D51", "#E8F7FF"),
        P("#E4258F", "#7B3FF2", "#4CC9F0", "#24103F", "#FFF0F8"), P("#FF7A00", "#C1121F", "#FFD23F", "#3A0F0F", "#FFF7E3"),
        P("#00B894", "#6C5CE7", "#C6F432", "#0F2A24", "#EAFBF5"), P("#1F6E48", "#E8A33D", "#F7D774", "#10291D", "#F4EFE4"),
        P("#1E3B2F", "#B8925A", "#E9D8B4", "#1E1E1E", "#F6F1E9"), P("#2F4A6D", "#7FA6D3", "#DCE9F5", "#16233A", "#F4F8FC"))
    private val OCEAN = VIBES[1]
    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)

    /** Draws [ad] in its website design. False if it isn't one of these. */
    fun draw(cv: Canvas, W: Int, H: Int, ad: Ad, s: AppState, t: Float): Boolean {
        if (ad.tpl !in KEYS) return false
        val b = s.brand
        val pal = if (ad.pal == -1 && s.theme != null && s.theme.size >= 2) AdRenderer.colours(ad, s).let { P(hex(it[1]), hex(it[2]), "#FFD23F", "#1E1A2A", "#FFF7EC") }
            else VIBES[((ad.pal % VIBES.size) + VIBES.size) % VIBES.size]
        // the ad's photo first, then the photos of its scenes (for designs with several photos)
        val paths = (listOf(ad.bg) + ad.sceneList.map { it.bg }).filter { it.isNotBlank() }.distinct().take(4)
        val photos = paths.mapNotNull { AdRenderer.photo(it, 1400) }
        val logo = if (b.badge && b.logo.isNotBlank() && File(b.logo).exists()) AdRenderer.photo(b.logo, 400) else null
        val act = if (ad.btn) ad.action(b)?.first.orEmpty() else ""
        val d = D(ad.title, AdRenderer.withCity(ad.sub, b.city), ad.badge, ad.accent, act, "", b.phone,
            if (b.badge) b.name else "", listOf(b.area, b.city).filter { it.isNotBlank() }.distinct().joinToString(", "),
            b.insta.trim().let { if (it.isBlank()) "" else if (it.startsWith("@")) it else "@$it" },
            ad.season.lowercase().replace(" ", "").ifBlank { "none" }, ad.quote, b.rating, b.reviews, ad.pointList, photos, logo, b.badge)
        val x = Cx(cv)
        x.save()
        Pen(x, W.toDouble(), H.toDouble(), d, pal, if (t < 0f) 1.0 else t.toDouble().coerceIn(0.0, 1.0)).run(ad.tpl)
        x.restore()
        return true
    }

    private class Pen(val ctx: Cx, val W: Double, val H: Double, val d: D, val p: P, val t: Double) {
        val PI = Math.PI
        fun ease(x: Double) = 1 - Math.pow(1 - x.coerceIn(0.0, 1.0), 3.0)
        fun on(t: Double, s: Double, dd: Double = 0.22) = ease((t - s) / dd)
        fun rnd(i: Double): Double { val x = sin(i * 127.1 + 311.7) * 43758.5453; return x - floor(x) }
        fun rnd(i: Int) = rnd(i.toDouble())
        val T get() = H / W > 1.3
        fun ph(i: Int = 0): Bitmap? = if (d.photos.isEmpty()) null else d.photos[i % d.photos.size]
        val ctaOf get() = listOf(d.cta, d.phone).filter { it.isNotBlank() }.joinToString(" · ")
        val line2 get() = listOf(d.name, d.small.ifBlank { d.badge }).filter { it.isNotBlank() }.joinToString(" · ")
        val ctaLine get() = listOf(d.name, d.cta.ifBlank { "Contact us" }).filter { it.isNotBlank() }.joinToString(" · ")

        // ---------- shapes ----------
        fun rr(x: Double, y: Double, w: Double, h: Double, r: Double) { ctx.beginPath(); ctx.roundRect(x, y, w, h, r) }
        fun fillR(x: Double, y: Double, w: Double, h: Double, r: Double, c: String) { ctx.fillStyle = c; rr(x, y, w, h, r); ctx.fill() }
        val archP: (Double, Double, Double, Double) -> Unit = { x, y, w, h -> val r = w / 2; ctx.beginPath(); ctx.moveTo(x, y + h); ctx.lineTo(x, y + r); ctx.arc(x + r, y + r, r, PI, 0.0); ctx.lineTo(x + w, y + h); ctx.closePath() }
        val circP: (Double, Double, Double, Double) -> Unit = { x, y, w, h -> ctx.beginPath(); ctx.ellipse(x + w / 2, y + h / 2, w / 2, h / 2, 0.0, 0.0, 7.0) }
        fun rectP(r: Double): (Double, Double, Double, Double) -> Unit = { x, y, w, h -> rr(x, y, w, h, r) }

        // ---------- words ----------
        class Fit(val size: Double, val lines: List<String>, val h: Double)
        fun fit(text: String, fam: String, wt: Int, maxW: Double, maxH: Double, maxSize: Double, minSize: Double = 20.0, lh: Double = 1.08): Fit {
            val tx = text.trim(); if (tx.isEmpty()) return Fit(maxSize, emptyList(), 0.0)
            val words = tx.split(Regex("\\s+"))
            var size = maxSize
            while (size >= minSize) {
                ctx.font = "$wt ${size}px $fam"
                val lines = ArrayList<String>(); var cur = ""
                for (w in words) { val tst = if (cur.isNotEmpty()) "$cur $w" else w; if (ctx.measureText(tst) <= maxW || cur.isEmpty()) cur = tst else { lines.add(cur); cur = w } }
                if (cur.isNotEmpty()) lines.add(cur)
                val widest = lines.maxOf { ctx.measureText(it) }; val h = lines.size * size * lh
                if (widest <= maxW && h <= maxH) return Fit(size, lines, h)
                size -= 2
            }
            ctx.font = "$wt ${minSize}px $fam"
            return Fit(minSize, listOf(tx), minSize * lh)
        }
        class O(val family: String = "sans", val weight: Int = 800, val lh: Double = 1.08, val align: String = "left", val valign: String = "top", val shadow: Boolean = false, val min: Double = 18.0)
        fun text(s: String, x: Double, y: Double, maxW: Double, maxH: Double, size: Double, color: String, o: O = O()): Double {
            val f = fit(s, o.family, o.weight, maxW, maxH, size, o.min, o.lh)
            val yy = when (o.valign) { "bottom" -> y - f.h; "middle" -> y - f.h / 2; else -> y }
            ctx.save(); ctx.font = "${o.weight} ${f.size}px ${o.family}"; ctx.fillStyle = color; ctx.textAlign = o.align; ctx.textBaseline = "top"
            if (o.shadow) { ctx.shadowColor = "rgba(0,0,0,.45)"; ctx.shadowBlur = f.size * 0.25; ctx.shadowOffsetY = f.size * 0.05 }
            f.lines.forEachIndexed { i, l -> ctx.fillText(l, x, yy + i * f.size * o.lh) }
            ctx.restore(); return f.h
        }
        fun measure(s: String, fam: String, wt: Int, maxW: Double, maxH: Double, size: Double, lh: Double = 1.08) = fit(s, fam, wt, maxW, maxH, size, 18.0, lh).h
        fun script(s: String, x: Double, y: Double, size: Double, color: String, align: String = "left", rot: Double = -4.0) {
            if (s.isBlank()) return; ctx.save(); ctx.translate(x, y); ctx.rotate(rot * PI / 180); ctx.font = "400 ${size}px script"; ctx.fillStyle = color; ctx.textAlign = align; ctx.textBaseline = "alphabetic"; ctx.fillText(s, 0.0, 0.0); ctx.restore()
        }
        fun scriptFit(s: String, x: Double, y: Double, size: Double, maxW: Double, color: String, align: String, rot: Double) {
            if (s.isBlank()) return; var z = size; ctx.save(); ctx.font = "400 ${z}px script"
            while (z > size * 0.45 && ctx.measureText(s) > maxW) { z -= 2; ctx.font = "400 ${z}px script" }
            ctx.restore(); script(s, x, y, z, color, align, rot)
        }
        fun pill(s: String, x: Double, y: Double, size: Double, bg: String, fg: String, align: String = "left"): Double {
            if (s.isBlank()) return 0.0; ctx.save(); ctx.font = "800 ${size}px sans"; val w = ctx.measureText(s) + size * 1.3; val h = size * 1.75
            val xx = when (align) { "right" -> x - w; "center" -> x - w / 2; else -> x }
            fillR(xx, y, w, h, h / 2, bg); ctx.fillStyle = fg; ctx.textBaseline = "middle"; ctx.textAlign = "center"; ctx.fillText(s, xx + w / 2, y + h / 2 + size * 0.04); ctx.restore(); return w
        }
        fun burst(cx: Double, cy: Double, r: Double, s: String, bg: String, fg: String, rot: Double = -12.0) {
            if (s.isBlank()) return; ctx.save(); ctx.translate(cx, cy); ctx.rotate(rot * PI / 180)
            ctx.shadowColor = "rgba(0,0,0,.22)"; ctx.shadowBlur = r * 0.18; ctx.shadowOffsetY = r * 0.06
            ctx.fillStyle = bg; ctx.beginPath(); val n = 18; for (i in 0 until n * 2) { val a = i * PI / n; val q = if (i % 2 == 1) r * 0.84 else r; ctx.lineTo(q * cos(a), q * sin(a)) }; ctx.closePath(); ctx.fill()
            ctx.shadowColor = "transparent"; ctx.strokeStyle = fg; ctx.globalAlpha = 0.35; ctx.lineWidth = r * 0.025; ctx.beginPath(); ctx.arc(0.0, 0.0, r * 0.7, 0.0, 7.0); ctx.stroke(); ctx.globalAlpha = 1.0
            text(s.uppercase(), 0.0, 0.0, r * 1.2, r * 1.05, r * 0.36, fg, O(align = "center", valign = "middle", lh = 1.0))
            ctx.restore()
        }

        // ---------- photos ----------
        fun cover(img: Bitmap?, x: Double, y: Double, w: Double, h: Double, z: Double = 1.0, shape: ((Double, Double, Double, Double) -> Unit)? = null) {
            ctx.save(); if (shape != null) shape(x, y, w, h) else { ctx.beginPath(); ctx.rect(x, y, w, h) }; ctx.clip()
            if (img != null) { val iw = img.width.toDouble(); val ih = img.height.toDouble(); val s = max(w / iw, h / ih) * z; val dw = iw * s; val dh = ih * s; ctx.drawImage(img, x + (w - dw) / 2, y + (h - dh) / 2, dw, dh) }
            else scene(x, y, w, h, z)
            ctx.restore()
        }
        fun scene(x: Double, y: Double, w: Double, h: Double, z: Double = 1.0) {   // a bright drawn landscape when there's no photo
            val g = ctx.createLinearGradient(0.0, y, 0.0, y + h); g.addColorStop(0.0, p.b); g.addColorStop(0.65, p.light); ctx.fillStyle = g; ctx.fillRect(x, y, w, h)
            ctx.fillStyle = p.c; ctx.beginPath(); ctx.arc(x + w * 0.72, y + h * 0.3, min(w, h) * 0.11 * z, 0.0, 7.0); ctx.fill()
            fun hill(base: Double, peaks: List<Pair<Double, Double>>, col: String) { ctx.fillStyle = col; ctx.beginPath(); ctx.moveTo(x, y + h); peaks.forEach { (px, py) -> ctx.lineTo(x + w * px, y + h * (base - py * z)) }; ctx.lineTo(x + w, y + h); ctx.closePath(); ctx.fill() }
            hill(0.75, listOf(0.0 to 0.05, 0.2 to 0.3, 0.38 to 0.12, 0.58 to 0.4, 0.78 to 0.15, 1.0 to 0.28), p.a)
            hill(0.92, listOf(0.0 to 0.1, 0.25 to 0.28, 0.5 to 0.08, 0.75 to 0.26, 1.0 to 0.06), p.ink)
        }
        fun shaped(img: Bitmap?, shape: (Double, Double, Double, Double) -> Unit, x: Double, y: Double, w: Double, h: Double, z: Double, ring: String?, ringW: Double? = null) {
            if (ring != null) { ctx.save(); ctx.fillStyle = ring; val k = ringW ?: (w * 0.025); shape(x - k, y - k, w + 2 * k, h + 2 * k); ctx.fill(); ctx.restore() }
            cover(img, x, y, w, h, z, shape)
        }
        fun polaroid(img: Bitmap?, cx: Double, cy: Double, w: Double, rot: Double, cap: String = "", capColor: String = "#333") {
            val h = w * 1.18; val m = w * 0.06; ctx.save(); ctx.translate(cx, cy); ctx.rotate(rot * PI / 180)
            ctx.shadowColor = "rgba(0,0,0,.28)"; ctx.shadowBlur = w * 0.08; ctx.shadowOffsetY = w * 0.03; ctx.fillStyle = "#FFFFFF"; ctx.fillRect(-w / 2, -h / 2, w, h); ctx.shadowColor = "transparent"
            cover(img, -w / 2 + m, -h / 2 + m, w - 2 * m, w - 2 * m, 1.04)
            if (cap.isNotBlank()) script(cap, 0.0, h / 2 - m * 1.1, w * 0.1, capColor, "center", 0.0)
            ctx.fillStyle = "rgba(255,255,255,.55)"; ctx.fillRect(-w * 0.16, -h / 2 - w * 0.04, w * 0.32, w * 0.09)
            ctx.restore()
        }
        fun tilted(img: Bitmap?, cx: Double, cy: Double, w: Double, h: Double, rot: Double, pad: Double, cap: String = "") {
            ctx.save(); ctx.translate(cx, cy); ctx.rotate(rot * PI / 180)
            ctx.shadowColor = "rgba(0,0,0,.28)"; ctx.shadowBlur = w * 0.06; ctx.shadowOffsetY = w * 0.025; ctx.fillStyle = "#FFFFFF"
            val bh = if (cap.isNotBlank()) h + pad * 3.4 else h + pad * 2; ctx.fillRect(-w / 2 - pad, -h / 2 - pad, w + pad * 2, bh); ctx.shadowColor = "transparent"
            cover(img, -w / 2, -h / 2, w, h, 1.03)
            if (cap.isNotBlank()) script(cap, 0.0, h / 2 + pad * 2.2, pad * 1.6, "#4A3A30", "center", 0.0)
            ctx.restore()
        }
        fun shade(x: Double, y: Double, w: Double, h: Double, from: Double = 0.35, k: Double = 0.72) { val g = ctx.createLinearGradient(0.0, y + h * from, 0.0, y + h); g.addColorStop(0.0, "rgba(0,0,0,0)"); g.addColorStop(1.0, "rgba(0,0,0,$k)"); ctx.fillStyle = g; ctx.fillRect(x, y, w, h) }
        /** The photo, very soft, filling the page, then darkened (drawn small and stretched: a quick blur). */
        fun blurBg(img: Bitmap?, dark: Double = 0.45) {
            if (img != null) { val small = Bitmap.createScaledBitmap(img, max(2, img.width / 24), max(2, img.height / 24), true); cover(small, -40.0, -40.0, W + 80, H + 80, 1.1) }
            else cover(null, 0.0, 0.0, W, H)
            ctx.fillStyle = "rgba(0,0,0,$dark)"; ctx.fillRect(0.0, 0.0, W, H)
        }

        // ---------- small drawings ----------
        fun icon(name: String, cx: Double, cy: Double, s: Double, c: String) {
            ctx.save(); ctx.translate(cx, cy); ctx.strokeStyle = c; ctx.fillStyle = c; ctx.lineWidth = s * 0.09; ctx.lineCap = "round"; ctx.lineJoin = "round"; val k = s / 2
            ctx.beginPath()
            when (name) {
                "wifi" -> { for (r in listOf(0.85, 0.55)) { ctx.moveTo(-k * r, -k * r * 0.1); ctx.arc(0.0, k * 0.55, k * r * 1.05, PI * 1.22, PI * 1.78) }; ctx.stroke(); ctx.beginPath(); ctx.arc(0.0, k * 0.5, k * 0.12, 0.0, 7.0); ctx.fill() }
                "cup" -> { rr(-k * 0.6, -k * 0.3, k * 0.95, k * 0.9, k * 0.15); ctx.stroke(); ctx.beginPath(); ctx.arc(k * 0.42, k * 0.12, k * 0.22, -PI / 2, PI / 2); ctx.stroke(); ctx.beginPath(); ctx.moveTo(-k * 0.3, -k * 0.55); ctx.quadraticCurveTo(-k * 0.1, -k * 0.75, -k * 0.3, -k * 0.95); ctx.moveTo(k * 0.05, -k * 0.55); ctx.quadraticCurveTo(k * 0.25, -k * 0.75, k * 0.05, -k * 0.95); ctx.stroke() }
                "bed" -> { ctx.moveTo(-k * 0.9, k * 0.6); ctx.lineTo(-k * 0.9, -k * 0.5); ctx.moveTo(-k * 0.9, k * 0.15); ctx.lineTo(k * 0.9, k * 0.15); ctx.lineTo(k * 0.9, k * 0.6); ctx.moveTo(-k * 0.15, k * 0.15); ctx.lineTo(-k * 0.15, -k * 0.25); ctx.lineTo(k * 0.6, -k * 0.25); ctx.quadraticCurveTo(k * 0.9, -k * 0.25, k * 0.9, k * 0.05); ctx.stroke(); ctx.beginPath(); ctx.arc(-k * 0.52, -k * 0.12, k * 0.2, 0.0, 7.0); ctx.stroke() }
                "fire" -> { ctx.moveTo(0.0, -k * 0.95); ctx.bezierCurveTo(k * 0.7, -k * 0.3, k * 0.65, k * 0.75, 0.0, k * 0.8); ctx.bezierCurveTo(-k * 0.65, k * 0.75, -k * 0.75, -k * 0.1, -k * 0.25, -k * 0.35); ctx.bezierCurveTo(-k * 0.2, -k * 0.05, 0.0, k * 0.05, 0.0, -k * 0.95); ctx.stroke() }
                "car" -> { rr(-k * 0.9, -k * 0.1, k * 1.8, k * 0.6, k * 0.15); ctx.stroke(); ctx.beginPath(); ctx.moveTo(-k * 0.6, -k * 0.1); ctx.lineTo(-k * 0.35, -k * 0.55); ctx.lineTo(k * 0.35, -k * 0.55); ctx.lineTo(k * 0.6, -k * 0.1); ctx.stroke(); ctx.beginPath(); ctx.arc(-k * 0.5, k * 0.55, k * 0.17, 0.0, 7.0); ctx.arc(k * 0.5, k * 0.55, k * 0.17, 0.0, 7.0); ctx.fill() }
                "mountain" -> { ctx.moveTo(-k, k * 0.7); ctx.lineTo(-k * 0.3, -k * 0.5); ctx.lineTo(0.0, -k * 0.05); ctx.lineTo(k * 0.35, -k * 0.75); ctx.lineTo(k, k * 0.7); ctx.closePath(); ctx.stroke() }
                "snow" -> { for (i in 0 until 3) { val a = i * PI / 3; ctx.moveTo(cos(a) * k, sin(a) * k); ctx.lineTo(-cos(a) * k, -sin(a) * k) }; ctx.stroke() }
                "food" -> { ctx.arc(0.0, k * 0.1, k * 0.75, 0.0, 7.0); ctx.stroke(); ctx.beginPath(); ctx.arc(0.0, k * 0.1, k * 0.42, 0.0, 7.0); ctx.stroke() }
                "heart" -> { ctx.moveTo(0.0, k * 0.8); ctx.bezierCurveTo(-k * 1.2, -k * 0.1, -k * 0.5, -k * 1.0, 0.0, -k * 0.35); ctx.bezierCurveTo(k * 0.5, -k * 1.0, k * 1.2, -k * 0.1, 0.0, k * 0.8); ctx.stroke() }
                "laptop" -> { rr(-k * 0.7, -k * 0.6, k * 1.4, k * 0.95, k * 0.08); ctx.stroke(); ctx.beginPath(); ctx.moveTo(-k, k * 0.55); ctx.lineTo(k, k * 0.55); ctx.stroke() }
                "pin" -> { ctx.arc(0.0, -k * 0.2, k * 0.55, PI * 0.85, PI * 2.15); ctx.lineTo(0.0, k * 0.95); ctx.closePath(); ctx.stroke(); ctx.beginPath(); ctx.arc(0.0, -k * 0.2, k * 0.2, 0.0, 7.0); ctx.fill() }
                "clean" -> { for ((x, y, r) in listOf(Triple(-k * 0.3, k * 0.1, 0.55), Triple(k * 0.45, -k * 0.45, 0.32))) { val R = k * r; ctx.moveTo(x, y - R); ctx.quadraticCurveTo(x, y, x + R, y); ctx.quadraticCurveTo(x, y, x, y + R); ctx.quadraticCurveTo(x, y, x - R, y); ctx.quadraticCurveTo(x, y, x, y - R) }; ctx.fill() }
                else -> { ctx.arc(0.0, 0.0, k * 0.4, 0.0, 7.0); ctx.fill() }
            }
            ctx.restore()
        }
        val ICONS = listOf(Regex("wi-?fi|internet", RegexOption.IGNORE_CASE) to "wifi", Regex("chai|tea|coffee|cup", RegexOption.IGNORE_CASE) to "cup",
            Regex("food|khana|meal|breakfast|dinner|lunch|menu|thali|pakora", RegexOption.IGNORE_CASE) to "food", Regex("park", RegexOption.IGNORE_CASE) to "car",
            Regex("bonfire|fire|aag|heater|warm|garam", RegexOption.IGNORE_CASE) to "fire", Regex("snow|baraf|winter|thand", RegexOption.IGNORE_CASE) to "snow",
            Regex("view|valley|mountain|pahad|hill", RegexOption.IGNORE_CASE) to "mountain", Regex("room|kamr|bed|stay|suite", RegexOption.IGNORE_CASE) to "bed",
            Regex("clean|saaf", RegexOption.IGNORE_CASE) to "clean", Regex("host|staff|family|love|pyaar", RegexOption.IGNORE_CASE) to "heart",
            Regex("work|laptop|desk", RegexOption.IGNORE_CASE) to "laptop", Regex("near|km|min|road|location", RegexOption.IGNORE_CASE) to "pin")
        fun iconFor(s: String) = ICONS.firstOrNull { it.first.containsMatchIn(s) }?.second ?: "clean"
        fun snowflake(x: Double, y: Double, r: Double, c: String, a: Double) { ctx.save(); ctx.translate(x, y); ctx.rotate(a); ctx.strokeStyle = c; ctx.lineWidth = r * 0.16; ctx.lineCap = "round"; ctx.beginPath()
            for (i in 0 until 6) { val tt = i * PI / 3; ctx.moveTo(0.0, 0.0); ctx.lineTo(cos(tt) * r, sin(tt) * r); val bx = cos(tt) * r * 0.55; val by = sin(tt) * r * 0.55
                ctx.moveTo(bx, by); ctx.lineTo(bx + cos(tt + 0.6) * r * 0.3, by + sin(tt + 0.6) * r * 0.3); ctx.moveTo(bx, by); ctx.lineTo(bx + cos(tt - 0.6) * r * 0.3, by + sin(tt - 0.6) * r * 0.3) }
            ctx.stroke(); ctx.restore() }
        fun diya(x: Double, y: Double, s: Double) { ctx.save(); ctx.translate(x, y); ctx.fillStyle = "#B5541B"; ctx.beginPath(); ctx.ellipse(0.0, 0.0, s, s * 0.45, 0.0, 0.0, PI); ctx.fill(); ctx.fillStyle = p.c
            val f = 0.85 + 0.15 * sin(t * 20 + x); ctx.beginPath(); ctx.moveTo(0.0, -s * 1.1 * f); ctx.quadraticCurveTo(s * 0.35, -s * 0.3, 0.0, 0.0); ctx.quadraticCurveTo(-s * 0.35, -s * 0.3, 0.0, -s * 1.1 * f); ctx.fill(); ctx.restore() }
        fun sparkle(x: Double, y: Double, r: Double, c: String) { ctx.save(); ctx.fillStyle = c; ctx.beginPath(); ctx.moveTo(x, y - r); ctx.quadraticCurveTo(x, y, x + r, y); ctx.quadraticCurveTo(x, y, x, y + r); ctx.quadraticCurveTo(x, y, x - r, y); ctx.quadraticCurveTo(x, y, x, y - r); ctx.fill(); ctx.restore() }
        fun leaf(x: Double, y: Double, s: Double, a: Double, c: String) { ctx.save(); ctx.translate(x, y); ctx.rotate(a); ctx.fillStyle = c; ctx.beginPath(); ctx.moveTo(0.0, -s); ctx.quadraticCurveTo(s * 0.7, 0.0, 0.0, s); ctx.quadraticCurveTo(-s * 0.7, 0.0, 0.0, -s); ctx.fill(); ctx.restore() }
        /** Seasonal decorations, kept to the edges so they never cover the words. light = on dark/photo, dark = on a pale background. */
        fun decor(season: String, light: Boolean, amount: Double = 1.0) {
            val n = Math.round(14 * amount).toInt(); val col = if (light) "rgba(255,255,255,.85)" else p.b; val fall = t * 60
            fun edge(i: Int): Pair<Double, Double> { val side = i % 4; val r = rnd(i); return when (side) { 0 -> W * r to H * 0.02 + rnd(i + 9) * H * 0.12; 1 -> W * (0.02 + rnd(i + 3) * 0.1) to H * r; 2 -> W * (0.88 + rnd(i + 5) * 0.1) to H * r; else -> W * r to H * (0.86 + rnd(i + 7) * 0.12) } }
            when (season) {
                "winter", "christmas" -> for (i in 0 until n) { val (x, y) = edge(i); snowflake(x, (y + fall * (0.5 + rnd(i))) % H, W * (0.01 + rnd(i + 1) * 0.018), col, rnd(i) * 6 + t) }
                "diwali" -> { for (i in 0 until 5) diya(W * (0.12 + i * 0.19), H * 0.965, W * 0.035); for (i in 0 until n) { val (x, y) = edge(i); sparkle(x, min(y, H * 0.85), W * (0.008 + rnd(i) * 0.012) * (0.6 + 0.4 * Math.abs(sin(t * 8 + i))), p.c) } }
                "holi" -> { val cs = listOf("#FF3D7F", "#FFD23F", "#2EC4B6", "#7B3FF2", "#FF7A00"); for (i in 0 until (n * 1.5).toInt()) { val (x, y) = edge(i); ctx.fillStyle = cs[i % 5]; ctx.globalAlpha = 0.75; ctx.beginPath(); ctx.arc(x, y, W * (0.008 + rnd(i) * 0.03), 0.0, 7.0); ctx.fill() }; ctx.globalAlpha = 1.0 }
                "lohri" -> for (i in 0 until 4) { val x = W * (0.1 + rnd(i) * 0.8); val y = H * (0.04 + rnd(i + 2) * 0.1) + sin(t * 6 + i) * W * 0.01; ctx.save(); ctx.translate(x, y); ctx.rotate(PI / 4); ctx.fillStyle = listOf(p.a, p.c, p.b, "#FF3D7F")[i]; ctx.fillRect(-W * 0.02, -W * 0.02, W * 0.04, W * 0.04); ctx.restore() }
                "wedding", "spring" -> for (i in 0 until n) { val (x, y) = edge(i); leaf(x, (y + fall * 0.4) % H, W * (0.012 + rnd(i) * 0.012), rnd(i) * 6 + t * 2, if (i % 2 == 1) "#FF8A3D" else "#FFC233") }
                "monsoon" -> { ctx.strokeStyle = if (light) "rgba(255,255,255,.55)" else "rgba(47,74,109,.4)"; ctx.lineWidth = W * 0.003; for (i in 0 until n * 2) { val (x, y) = edge(i); val yy = (y + fall * 3) % H; ctx.beginPath(); ctx.moveTo(x, yy); ctx.lineTo(x - W * 0.008, yy + W * 0.03); ctx.stroke() } }
                "summer" -> for (i in 0 until (n * 0.7).toInt()) { val (x, y) = edge(i); leaf(x, y, W * (0.015 + rnd(i) * 0.015), rnd(i) * 6, if (i % 2 == 1) "#3BB273" else "#7ED957") }
                "newyear" -> for (i in 0 until n) { val (x, y) = edge(i); sparkle(x, y, W * (0.008 + rnd(i) * 0.016) * (0.5 + 0.5 * Math.abs(sin(t * 7 + i))), if (i % 2 == 1) p.c else "#FFFFFF") }
                else -> for (i in 0 until (5 * amount).toInt()) { val (x, y) = edge(i * 3); sparkle(x, y, W * (0.008 + rnd(i) * 0.01), if (light) "rgba(255,255,255,.8)" else p.b) }
            }
        }
        fun logo(x: Double, y: Double, s: Double) {
            if (!d.showLogo) return   // the brand kit switch is off: no name, no logo
            val lg = d.logo
            if (lg != null) { val k = min(s * 2.4 / lg.width, s / lg.height); val w = lg.width * k; val h = lg.height * k; fillR(x - s * 0.15, y - s * 0.15, w + s * 0.3, h + s * 0.3, s * 0.25, "rgba(255,255,255,.92)"); ctx.drawImage(lg, x, y, w, h); return }
            val n = d.name.ifBlank { "Your logo" }.replace(Regex("[^A-Za-z\\u0900-\\u097F ]"), "").trim()
            val ini = n.split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.uppercase().ifBlank { "J" }
            fillR(x, y, s, s, s * 0.28, p.ink); ctx.fillStyle = p.c; ctx.font = "800 ${s * 0.42}px sans"; ctx.textAlign = "center"; ctx.textBaseline = "middle"; ctx.fillText(ini, x + s / 2, y + s / 2 + 2)
        }
        fun footer(light: Boolean, a: Double = 1.0) {
            ctx.save(); ctx.globalAlpha = a; val s = W * 0.034; val m = W * 0.06
            pill(ctaOf, m, H - m - s * 1.75, s, if (light) p.ink else "#FFFFFF", if (light) "#FFFFFF" else p.ink)
            if (d.handle.isNotBlank()) { ctx.font = "700 ${s * 0.85}px sans"; ctx.fillStyle = if (light) p.ink else "#FFFFFF"; ctx.textAlign = "right"; ctx.textBaseline = "middle"; ctx.fillText(d.handle, W - m, H - m - s * 0.87) }
            ctx.restore()
        }
        fun star(cx: Double, cy: Double, r: Double, c: String) { ctx.fillStyle = c; ctx.beginPath(); for (i in 0 until 10) { val a = -PI / 2 + i * PI / 5; val q = if (i % 2 == 1) r * 0.45 else r; ctx.lineTo(cx + q * cos(a), cy + q * sin(a)) }; ctx.closePath(); ctx.fill() }
        fun iconRow(pts: List<String>, x: Double, y: Double, w: Double, size: Double, color: String) {
            val list = pts.take(4); if (list.isEmpty()) return; val cw = w / list.size
            list.forEachIndexed { i, pt -> val cx = x + cw * i + cw / 2; icon(iconFor(pt), cx, y, size, color)
                text(pt.split(Regex("\\s+")).take(3).joinToString(" "), cx, y + size * 1.25, cw * 0.92, size * 1.1, size * 0.36, color, O(align = "center", weight = 600)) }
        }
        fun arrive(s: Double, fn: () -> Unit) { val k = on(t, s); if (k <= 0) return; ctx.save(); ctx.globalAlpha = k; ctx.translate(0.0, (1 - k) * 40); fn(); ctx.restore() }
        fun daisy(x: Double, y: Double, r: Double, rot: Double = 0.0, petal: String = "#FFFFFF", mid: String = "#F2B705") {
            ctx.save(); ctx.translate(x, y); ctx.rotate(rot); ctx.fillStyle = petal
            for (i in 0 until 12) { ctx.rotate(PI / 6); ctx.beginPath(); ctx.ellipse(0.0, -r * 0.62, r * 0.17, r * 0.42, 0.0, 0.0, 7.0); ctx.fill() }
            ctx.fillStyle = mid; ctx.beginPath(); ctx.arc(0.0, 0.0, r * 0.26, 0.0, 7.0); ctx.fill(); ctx.restore()
        }
        fun flower5(x: Double, y: Double, r: Double, petal: String, mid: String, rot: Double = 0.0) {
            ctx.save(); ctx.translate(x, y); ctx.rotate(rot); ctx.fillStyle = petal
            for (i in 0 until 6) { ctx.rotate(PI / 3); ctx.beginPath(); ctx.ellipse(0.0, -r * 0.55, r * 0.34, r * 0.5, 0.0, 0.0, 7.0); ctx.fill() }
            ctx.fillStyle = mid; ctx.beginPath(); ctx.arc(0.0, 0.0, r * 0.3, 0.0, 7.0); ctx.fill(); ctx.restore()
        }
        fun bow(x: Double, y: Double, s: Double, c: String, rot: Double = 0.0) {
            ctx.save(); ctx.translate(x, y); ctx.rotate(rot); ctx.fillStyle = c
            for (k in listOf(-1.0, 1.0)) { ctx.beginPath(); ctx.moveTo(0.0, 0.0); ctx.quadraticCurveTo(k * s * 0.9, -s * 0.7, k * s, 0.0); ctx.quadraticCurveTo(k * s * 0.9, s * 0.5, 0.0, 0.0); ctx.fill()
                ctx.beginPath(); ctx.moveTo(k * s * 0.05, s * 0.05); ctx.lineTo(k * s * 0.45, s * 0.9); ctx.lineTo(k * s * 0.2, s * 0.8); ctx.closePath(); ctx.fill() }
            ctx.beginPath(); ctx.arc(0.0, 0.0, s * 0.16, 0.0, 7.0); ctx.fill(); ctx.restore()
        }
        fun heartIcons(x: Double, y: Double, s: Double, ink: String) {
            ctx.save(); ctx.fillStyle = "#ED4956"; ctx.beginPath(); ctx.moveTo(x, y + s * 0.35); ctx.bezierCurveTo(x - s * 0.6, y - s * 0.1, x - s * 0.2, y - s * 0.55, x, y - s * 0.2); ctx.bezierCurveTo(x + s * 0.2, y - s * 0.55, x + s * 0.6, y - s * 0.1, x, y + s * 0.35); ctx.fill()
            ctx.strokeStyle = ink; ctx.lineWidth = s * 0.09; ctx.beginPath(); ctx.arc(x + s * 1.1, y, s * 0.28, 0.0, 7.0); ctx.stroke()
            ctx.fillStyle = ink; ctx.beginPath(); ctx.moveTo(x + s * 1.9, y - s * 0.3); ctx.lineTo(x + s * 2.4, y); ctx.lineTo(x + s * 1.9, y + s * 0.3); ctx.closePath(); ctx.fill(); ctx.restore()
        }
        /** A WhatsApp QR code for their number (scan to chat). False when there's no number. */
        fun waQR(x: Double, y: Double, s: Double): Boolean {
            val num = d.qr.filter { it.isDigit() }.takeLast(10); if (num.length < 10) return false
            val m = runCatching { com.google.zxing.qrcode.encoder.Encoder.encode("https://wa.me/91$num", com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M).matrix }.getOrNull() ?: return false
            val n = m.width; val cell = s / (n + 4)
            ctx.fillStyle = "#FFFFFF"; ctx.fillRect(x, y, s, s); ctx.fillStyle = "#000000"
            for (r in 0 until n) for (c in 0 until n) if (m.get(c, r).toInt() == 1) ctx.fillRect(x + (c + 2) * cell, y + (r + 2) * cell, ceil(cell), ceil(cell))
            return true
        }
        fun clockIcon(cx: Double, cy: Double, s: Double, c: String) { ctx.save(); ctx.strokeStyle = c; ctx.lineWidth = s * 0.1; ctx.lineCap = "round"; ctx.beginPath(); ctx.arc(cx, cy, s * 0.45, 0.0, 7.0); ctx.stroke(); ctx.beginPath(); ctx.moveTo(cx, cy - s * 0.25); ctx.lineTo(cx, cy); ctx.lineTo(cx + s * 0.2, cy + s * 0.12); ctx.stroke(); ctx.restore() }
        fun phoneIcon(cx: Double, cy: Double, s: Double, c: String) { ctx.save(); ctx.strokeStyle = c; ctx.lineWidth = s * 0.1; rr(cx - s * 0.24, cy - s * 0.42, s * 0.48, s * 0.84, s * 0.1); ctx.stroke(); ctx.beginPath(); ctx.arc(cx, cy + s * 0.28, s * 0.04, 0.0, 7.0); ctx.fillStyle = c; ctx.fill(); ctx.restore() }
        fun shortLabel(s: String?, n: Int = 14): String { val x = (s ?: "").trim(); return if (x.isNotEmpty() && x.length <= n) x else "" }

        fun run(id: String) {
            when (id) {
                "festival" -> festival(); "weekday" -> weekday(); "package" -> pack(); "photo" -> photo(); "collage" -> collage(); "reasons" -> reasons()
                "tour" -> tour(); "features" -> features(); "location" -> location(); "rating" -> rating(); "guestphoto" -> guestphoto()
                "beforeafter" -> beforeafter(); "timings" -> timings(); "text" -> bigWords(); "story" -> story(); "reel" -> reel()
                "vintage" -> vintage(); "bows" -> bows(); "filmstrip" -> filmstrip(); "nowplaying" -> nowplaying(); "daisies" -> daisies()
                "postphone" -> postphone(); "linen" -> linen(); "pixelstars" -> pixelstars(); "cinema" -> cinema(); "hanging" -> hanging()
            }
        }

        // ================= the designs =================

        // Full photo in an arch, thin frame, script accent over a big serif line, starburst sticker, seasonal decorations
        fun festival() {
            ctx.fillStyle = p.ink; ctx.fillRect(0.0, 0.0, W, H)
            val m = W * 0.045; ctx.strokeStyle = p.c; ctx.lineWidth = W * 0.005; rr(m, m, W - 2 * m, H - 2 * m, W * 0.03); ctx.stroke(); ctx.setLineDash(listOf(W * 0.01, W * 0.012)); rr(m * 1.6, m * 1.6, W - 3.2 * m, H - 3.2 * m, W * 0.025); ctx.stroke(); ctx.setLineDash(emptyList())
            for ((cx, cy, a) in listOf(Triple(m * 1.6, m * 1.6, 0.0), Triple(W - m * 1.6, m * 1.6, 1.0), Triple(m * 1.6, H - m * 1.6, 3.0), Triple(W - m * 1.6, H - m * 1.6, 2.0))) {
                ctx.save(); ctx.translate(cx, cy); ctx.rotate(a * PI / 2); for (i in 0 until 3) leaf(W * 0.03 + i * W * 0.02, W * 0.012, W * 0.016, PI / 2, if (i % 2 == 1) p.a else p.c); ctx.restore() }
            val aw = W * (if (T) 0.56 else 0.3); val ah = aw * (if (T) 1.25 else 1.2); val ax = (W - aw) / 2; val ay = H * (if (T) 0.2 else 0.14)
            shaped(ph(), archP, ax, ay, aw, ah, 1.06 - 0.06 * t, p.c, W * 0.01)
            decor(if (d.season == "none") "newyear" else d.season, true, 1.0)
            arrive(0.15) { script(d.accent.ifBlank { "Celebrate" }, W / 2, ay + ah + W * (if (T) 0.1 else 0.085), W * (if (T) 0.11 else 0.09), p.c, "center", -3.0) }
            arrive(0.25) { text(d.big, W / 2, ay + ah + W * (if (T) 0.13 else 0.1), W * 0.78, H * (if (T) 0.14 else 0.12), W * (if (T) 0.07 else 0.06), "#FFFFFF", O(family = "serif", align = "center")) }
            arrive(0.4) { pill(d.badge, W / 2, ay - W * 0.07, W * 0.03, p.c, p.ink, "center") }
            arrive(0.5) { pill(ctaOf, W / 2, H - m * 2 - W * 0.1, W * 0.034, p.a, "#FFFFFF", "center") }
            logo(m * 2.4, m * 2.4, W * 0.075)
        }
        // Calendar strip with Mon-Thu lit up, a tilted polaroid, small icons
        fun weekday() {
            ctx.fillStyle = p.light; ctx.fillRect(0.0, 0.0, W, H); val m = W * 0.08
            ctx.fillStyle = p.b; ctx.globalAlpha = 0.12; ctx.beginPath(); ctx.arc(W * 0.9, H * 0.85, W * 0.4, 0.0, 7.0); ctx.fill(); ctx.globalAlpha = 1.0
            logo(m, m, W * 0.075)
            arrive(0.05) { script(d.accent, m, m + W * 0.2, W * 0.09, p.b) }
            val cw = (W * (if (T) 0.84 else 0.52) - 6 * W * 0.012) / 7; val y = m + W * 0.25
            "MTWTFSS".forEachIndexed { i, ch -> arrive(0.1 + i * 0.03) {
                val hot = i < 4; val x = m + i * (cw + W * 0.012); fillR(x, y, cw, cw * 1.2, W * 0.018, if (hot) p.a else "rgba(0,0,0,.06)")
                ctx.fillStyle = if (hot) "#FFFFFF" else "rgba(0,0,0,.3)"; ctx.font = "800 ${cw * 0.4}px sans"; ctx.textAlign = "center"; ctx.textBaseline = "middle"; ctx.fillText(ch.toString(), x + cw / 2, y + cw * 0.6) } }
            val tw = if (T) W * 0.84 else W * 0.5; val ty = y + cw * 1.2 + W * 0.05
            val bh = measure(d.big, "sans", 800, tw, H * 0.16, W * 0.07)
            arrive(0.3) { text(d.big, m, ty, tw, H * 0.16, W * 0.07, p.ink) }
            arrive(0.4) { text(d.small, m, ty + bh + W * 0.02, tw, H * 0.08, W * 0.034, p.ink, O(weight = 500)) }
            if (d.points.isNotEmpty()) arrive(0.5) { iconRow(d.points, m, ty + bh + W * (if (T) 0.2 else 0.17), tw, W * 0.05, p.a) }
            val pw = if (T) W * 0.5 else W * 0.36; polaroid(ph(), if (T) W * 0.62 else W * 0.75, if (T) H * 0.74 else H * 0.42, pw, 6 - 2 * (1 - t), d.badge.ifBlank { "This week" }, p.ink)
            arrive(0.6) { footer(true) }
        }
        // Three round photos joined with plus signs
        fun pack() {
            ctx.fillStyle = p.c; ctx.fillRect(0.0, 0.0, W, H); val m = W * 0.08
            ctx.fillStyle = p.light; ctx.fillRect(0.0, H * (if (T) 0.5 else 0.55), W, H)
            decor(d.season, false, 0.5)
            logo(m, m, W * 0.075)
            arrive(0.05) { script(d.accent, W / 2, m + W * 0.12, W * 0.085, p.a, "center", -3.0) }
            arrive(0.1) { text(d.big, W / 2, m + W * 0.14, W * 0.84, H * 0.16, W * 0.075, p.ink, O(align = "center", lh = 1.03)) }
            val pts = (if (d.points.isNotEmpty()) d.points else listOf("Stay", "Meals", "Something special")).take(3); val r = W * (if (T) 0.14 else 0.12); val cy = H * (if (T) 0.5 else 0.55)
            pts.forEachIndexed { i, pt -> arrive(0.2 + i * 0.12) {
                val cx = W * (0.2 + i * 0.3); shaped(ph(i), circP, cx - r, cy - r, r * 2, r * 2, 1.05, "#FFFFFF", W * 0.012)
                text(pt, cx, cy + r + W * 0.035, W * 0.27, W * 0.12, W * 0.034, p.ink, O(align = "center", weight = 700))
                if (i < 2) { ctx.fillStyle = p.a; ctx.beginPath(); ctx.arc(cx + W * 0.15, cy, W * 0.035, 0.0, 7.0); ctx.fill(); ctx.fillStyle = "#FFFFFF"; ctx.font = "800 ${W * 0.05}px sans"; ctx.textAlign = "center"; ctx.textBaseline = "middle"; ctx.fillText("+", cx + W * 0.15, cy + W * 0.004) } } }
            arrive(0.5) { burst(W - m - W * 0.05, m + W * 0.05, W * 0.085, d.badge, p.a, "#FFFFFF") }
            arrive(0.6) { footer(true) }
        }
        // Calm, premium: arch window photo on a pale background
        fun photo() {
            ctx.fillStyle = p.light; ctx.fillRect(0.0, 0.0, W, H)
            decor(d.season, false, 0.4)
            val aw = W * (if (T) 0.72 else 0.48); val ah = if (T) H * 0.5 else H * 0.62; val ax = (W - aw) / 2; val ay = if (T) H * 0.08 else H * 0.07
            ctx.strokeStyle = p.b; ctx.lineWidth = W * 0.003; archP(ax - W * 0.025, ay - W * 0.025, aw + W * 0.05, ah + W * 0.05); ctx.stroke()
            cover(ph(), ax, ay, aw, ah, 1.06 - 0.06 * t, archP)
            logo(W * 0.06, W * 0.06, W * 0.07)
            val y = ay + ah + W * (if (T) 0.08 else 0.045)
            arrive(0.15) { script(d.accent, W / 2, y + W * 0.03, W * 0.09, p.b, "center", -2.0) }
            arrive(0.25) { text(d.big, W / 2, y + W * 0.045, W * 0.84, H * (if (T) 0.1 else 0.09), W * 0.06, p.ink, O(family = "serif", align = "center")) }
            if (T) arrive(0.4) { iconRow(d.points, W * 0.1, y + W * 0.27, W * 0.8, W * 0.055, p.a) }
            arrive(0.5) { footer(true) }
        }
        // One big photo and two small ones in rounded frames, colour blocks behind
        fun collage() {
            ctx.fillStyle = p.light; ctx.fillRect(0.0, 0.0, W, H); val m = W * 0.06
            fillR(W * 0.5, H * 0.08, W * 0.46, H * 0.5, W * 0.04, p.c); fillR(W * 0.04, H * (if (T) 0.48 else 0.42), W * 0.4, H * 0.34, W * 0.04, p.a)
            val bw = W * 0.55; val bh = if (T) H * 0.42 else H * 0.5
            arrive(0.0) { shaped(ph(0), rectP(W * 0.03), m, m + W * 0.05, bw, bh, 1.05, "#FFFFFF", W * 0.01) }
            val sw = W * 0.32; val sh = if (T) H * 0.17 else H * 0.28
            arrive(0.1) { shaped(ph(1), rectP(W * 0.03), W - m - sw, m + W * 0.12, sw, sh, 1.05, "#FFFFFF", W * 0.01) }
            arrive(0.2) { shaped(ph(2), circP, W - m - sw * 0.95, m + W * 0.16 + sh, sw * 0.9, sw * 0.9, 1.05, "#FFFFFF", W * 0.01) }
            logo(m + W * 0.02, m + W * 0.07, W * 0.07)
            val y = m + W * 0.05 + bh + W * 0.05
            arrive(0.3) { script(d.accent, m, y + W * 0.06, W * 0.08, p.a, "left", -3.0) }
            arrive(0.35) { text(d.big, m, y + W * 0.08, W * 0.88, H * (if (T) 0.16 else 0.12), W * 0.06, p.ink) }
            arrive(0.55) { footer(true) }
        }
        // A big number with a round photo
        fun reasons() {
            val m = W * 0.07; val k = d.points.size.takeIf { it > 0 } ?: 5
            ctx.fillStyle = p.a; ctx.fillRect(0.0, 0.0, W, H)
            val R = W * (if (T) 0.3 else 0.26); shaped(ph(), circP, W - R * 1.6, H * 0.14, R * 2, R * 2, 1.05, p.c, W * 0.014)
            decor(d.season, true, 0.6)
            logo(m, m, W * 0.08)
            val ny = H * (if (T) 0.16 else 0.17); val ns = W * (if (T) 0.44 else 0.27)
            arrive(0.05) { text(k.toString(), m, ny, W * 0.45, ns * 1.05, ns, p.c, O(family = "punch", weight = 400)) }
            val sy = ny + ns * 1.12 + W * 0.07
            arrive(0.15) { script(d.accent.ifBlank { "reasons" }, m + W * 0.03, sy, W * 0.08, "#FFFFFF", "left", -4.0) }
            val hy = sy + W * 0.03; val hh = measure(d.big, "sans", 800, W * (if (T) 0.86 else 0.5), H * 0.16, W * 0.065, 1.04)
            arrive(0.2) { text(d.big, m, hy, W * (if (T) 0.86 else 0.5), H * 0.16, W * 0.065, "#FFFFFF", O(lh = 1.04)) }
            if (d.points.isNotEmpty()) arrive(0.3) {
                var yy = hy + hh + W * 0.04
                d.points.take(5).forEachIndexed { i, pt -> val r = W * 0.03; ctx.fillStyle = p.c; ctx.beginPath(); ctx.arc(m + r, yy + r, r, 0.0, 7.0); ctx.fill()
                    text((i + 1).toString(), m + r, yy + r, r * 1.6, r * 1.6, r * 1.2, p.ink, O(align = "center", valign = "middle"))
                    yy += max(r * 2, text(pt, m + r * 2.6, yy + r, W * (if (T) 0.8 else 0.46), W * 0.08, W * 0.034, "#FFFFFF", O(weight = 600, valign = "middle"))) + W * 0.02 }
            }
            arrive(0.6) { footer(false) }
        }
        // A fanned stack of polaroids
        fun tour() {
            val m = W * 0.06
            ctx.fillStyle = p.ink; ctx.fillRect(0.0, 0.0, W, H)
            decor(d.season, true, 0.6)
            val pw = W * (if (T) 0.56 else 0.42); val cy = H * (if (T) 0.38 else 0.4)
            listOf(Triple(-14.0, -0.16, 2), Triple(10.0, 0.16, 1), Triple(-2.0, 0.0, 0)).forEachIndexed { j, (rot, dx, i) -> arrive(j * 0.1) { polaroid(ph(i), W / 2 + dx * W, cy + (if (j == 2) W * 0.02 else 0.0), pw, rot * (0.6 + 0.4 * t)) } }
            logo(m, m, W * 0.08)
            arrive(0.35) { script(d.accent.ifBlank { "Come see" }, m, H * (if (T) 0.72 else 0.78), W * 0.085, p.c, "left", -3.0) }
            arrive(0.4) { text(d.big, m, H * (if (T) 0.73 else 0.79), W - 2 * m, H * 0.1, W * 0.06, "#FFFFFF") }
            arrive(0.6) { footer(false) }
        }
        // Photo with rounded corners on top, a grid of small icons below
        fun features() {
            val m = W * 0.07; ctx.fillStyle = "#FFFFFF"; ctx.fillRect(0.0, 0.0, W, H)
            val phh = if (T) H * 0.38 else H * 0.36; shaped(ph(), rectP(W * 0.04), m, m, W - 2 * m, phh, 1.05 - 0.05 * t, null)
            logo(m * 1.5, m * 1.5, W * 0.07)
            arrive(0.1) { burst(W - m * 2.2, m + phh - W * 0.02, W * 0.08, d.badge, p.c, p.ink) }
            val y = m + phh + W * 0.05
            arrive(0.15) { text(d.big, m, y, W - 2 * m, H * 0.12, W * 0.06, p.ink) }
            val pts = (if (d.points.isNotEmpty()) d.points else listOf(d.small).filter { it.isNotBlank() }).take(if (T) 6 else 4); val cols = 2
            val gy = y + measure(d.big, "sans", 800, W - 2 * m, H * 0.12, W * 0.06) + W * 0.04; val cw = (W - 2 * m) / cols; val rh = W * (if (T) 0.13 else 0.085)
            pts.forEachIndexed { i, pt -> arrive(0.2 + i * 0.07) {
                val cx = m + (i % cols) * cw; val cy = gy + (i / cols) * rh; val c = listOf(p.a, p.b, p.ink, p.a, p.b, p.ink)[i]
                ctx.fillStyle = c; ctx.globalAlpha = 0.12; ctx.beginPath(); ctx.arc(cx + W * 0.035, cy + W * 0.033, W * 0.035, 0.0, 7.0); ctx.fill(); ctx.globalAlpha = 1.0; icon(iconFor(pt), cx + W * 0.035, cy + W * 0.033, W * 0.042, c)
                text(pt, cx + W * 0.085, cy + W * 0.033, cw - W * 0.1, W * 0.07, W * 0.032, p.ink, O(weight = 600, valign = "middle")) } }
            arrive(0.6) { footer(true) }
        }
        // Map-style background, a dotted route to a pin, round photo, how far
        fun location() {
            ctx.fillStyle = p.light; ctx.fillRect(0.0, 0.0, W, H); ctx.strokeStyle = "rgba(0,0,0,.06)"; ctx.lineWidth = 2.0
            var gx = 0.0; while (gx < W) { ctx.beginPath(); ctx.moveTo(gx, 0.0); ctx.lineTo(gx, H); ctx.stroke(); gx += W / 12 }
            var gy = 0.0; while (gy < H) { ctx.beginPath(); ctx.moveTo(0.0, gy); ctx.lineTo(W, gy); ctx.stroke(); gy += W / 12 }
            ctx.fillStyle = p.b; ctx.globalAlpha = 0.12; ctx.beginPath(); ctx.ellipse(W * 0.3, H * 0.75, W * 0.35, W * 0.12, -0.3, 0.0, 7.0); ctx.fill(); ctx.globalAlpha = 1.0
            val k = on(t, 0.05, 0.6); ctx.strokeStyle = p.a; ctx.lineWidth = W * 0.012; ctx.setLineDash(listOf(W * 0.03, W * 0.02)); ctx.beginPath()
            val pts = listOf(0.1 to 0.9, 0.25 to 0.78, 0.42 to 0.72, 0.55 to 0.58, 0.66 to 0.46); val nn = max(2, ceil(pts.size * k).toInt())
            pts.take(nn).forEachIndexed { i, (x, y) -> if (i > 0) ctx.lineTo(W * x, H * y) else ctx.moveTo(W * x, H * y) }; ctx.stroke(); ctx.setLineDash(emptyList())
            val R = W * 0.16; shaped(ph(), circP, W * 0.68 - R, H * 0.3 - R, R * 2, R * 2, 1.05, "#FFFFFF", W * 0.014)
            arrive(0.5) { val x = W * 0.68 + R * 0.75; val y = H * 0.3 - R * 0.6; val r = W * 0.05; ctx.fillStyle = p.b; ctx.beginPath(); ctx.arc(x, y - r, r, PI, 0.0); ctx.lineTo(x, y + r * 0.7); ctx.closePath(); ctx.fill(); ctx.fillStyle = "#FFFFFF"; ctx.beginPath(); ctx.arc(x, y - r, r * 0.4, 0.0, 7.0); ctx.fill() }
            logo(W * 0.07, W * 0.07, W * 0.075)
            arrive(0.25) { script(d.accent.ifBlank { "Find us" }, W * 0.07, H * 0.38, W * 0.085, p.a, "left", -3.0) }
            arrive(0.3) { text(d.big, W * 0.07, H * 0.4, W * 0.48, H * 0.22, W * 0.065, p.ink) }
            arrive(0.45) { pill(d.badge.ifBlank { d.area }, W * 0.07, H * 0.64, W * 0.032, p.ink, "#FFFFFF") }
            arrive(0.6) { footer(true) }
        }
        // The Google rating inside a wreath, stars, review count
        fun rating() {
            ctx.fillStyle = p.ink; ctx.fillRect(0.0, 0.0, W, H)
            ctx.save(); ctx.globalAlpha = 0.22; cover(ph(), 0.0, 0.0, W, H, 1.05); ctx.restore()
            decor("newyear", true, 0.5)
            val cx = W / 2; val cy = H * (if (T) 0.38 else 0.4); val R = W * 0.22
            for (side in listOf(-1.0, 1.0)) for (i in 0 until 8) { val a = PI / 2 + side * (0.35 + i * 0.27); leaf(cx + cos(a) * R, cy + sin(a) * R * 0.95, W * 0.03, a + (if (side > 0) 0.0 else PI), p.c) }
            logo(W * 0.07, W * 0.07, W * 0.08)
            val num = d.rating.ifBlank { Regex("""\d(\.\d)?""").find(d.badge)?.value ?: "5.0" }
            arrive(0.1) { text(num, cx, cy - W * 0.02, R * 1.4, R, W * 0.2, "#FFFFFF", O(family = "punch", weight = 400, align = "center", valign = "middle")) }
            arrive(0.25) { for (i in 0 until 5) star(cx + (i - 2) * W * 0.05, cy + R * 0.45, W * 0.02, p.c) }
            arrive(0.35) { text(if (d.reviews > 0) "${d.reviews} Google reviews" else "on Google", cx, cy + R + W * 0.06, W * 0.8, W * 0.07, W * 0.036, p.c, O(weight = 700, align = "center")) }
            arrive(0.45) { text(d.big, cx, cy + R + W * 0.14, W * 0.84, H * 0.12, W * 0.055, "#FFFFFF", O(family = "serif", align = "center")) }
            arrive(0.6) { footer(false) }
        }
        // A taped polaroid with a handwritten caption
        fun guestphoto() {
            ctx.fillStyle = p.light; ctx.fillRect(0.0, 0.0, W, H)
            ctx.fillStyle = p.a; ctx.globalAlpha = 0.12; ctx.beginPath(); ctx.arc(W * 0.15, H * 0.2, W * 0.3, 0.0, 7.0); ctx.fill(); ctx.fillStyle = p.b; ctx.beginPath(); ctx.arc(W * 0.9, H * 0.85, W * 0.28, 0.0, 7.0); ctx.fill(); ctx.globalAlpha = 1.0
            decor(d.season, false, 0.5)
            val pw = W * (if (T) 0.66 else 0.5); polaroid(ph(), W / 2, H * (if (T) 0.38 else 0.42), pw, -5 + 2 * (1 - t), d.accent, p.ink)
            logo(W * 0.06, W * 0.06, W * 0.075)
            arrive(0.3) { text(d.quote.ifBlank { d.big }, W / 2, H * (if (T) 0.72 else 0.8), W * 0.84, H * 0.1, W * 0.05, p.ink, O(family = "serif", align = "center")) }
            arrive(0.55) { footer(true) }
        }
        // Two photos: before and after
        fun beforeafter() {
            val m = W * 0.06; ctx.fillStyle = p.light; ctx.fillRect(0.0, 0.0, W, H)
            logo(m, m, W * 0.07)
            val th = measure(d.big, "sans", 800, W - 2 * m - W * 0.12, H * 0.12, W * 0.06, 1.04)
            arrive(0.05) { text(d.big, m + W * 0.11, m + W * 0.005, W - 2 * m - W * 0.12, H * 0.12, W * 0.06, p.ink, O(lh = 1.04)) }
            val top = max(m + W * 0.1, m + th + W * 0.04); val bottom = H - m - W * 0.16; val gap = W * 0.025
            val ok = shortLabel(d.points.getOrNull(0)).isNotEmpty() && shortLabel(d.points.getOrNull(1)).isNotEmpty()
            val l1 = if (ok) d.points[0] else "Before"; val l2 = if (ok) d.points[1] else "After"
            val boxes = if (T) listOf(listOf(m, top, W - 2 * m, (bottom - top - gap) / 2), listOf(m, top + (bottom - top + gap) / 2, W - 2 * m, (bottom - top - gap) / 2))
                else listOf(listOf(m, top, (W - 2 * m - gap) / 2, bottom - top), listOf(m + (W - 2 * m + gap) / 2, top, (W - 2 * m - gap) / 2, bottom - top))
            boxes.forEachIndexed { i, (x, y, w, h) -> arrive(0.15 + i * 0.15) { cover(ph(i), x, y, w, h, 1.04, rectP(W * 0.025)); pill(if (i == 1) l2 else l1, x + W * 0.025, y + W * 0.025, W * 0.032, if (i == 1) p.a else p.ink, "#FFFFFF") } }
            val bx = W / 2; val by = top + (bottom - top) / 2
            arrive(0.4) { ctx.fillStyle = p.c; ctx.beginPath(); ctx.arc(bx, by, W * 0.045, 0.0, 7.0); ctx.fill(); ctx.strokeStyle = p.ink; ctx.lineWidth = W * 0.008; ctx.lineCap = "round"; ctx.lineJoin = "round"
                ctx.save(); ctx.translate(bx, by); if (T) ctx.rotate(PI / 2); ctx.beginPath(); ctx.moveTo(-W * 0.018, 0.0); ctx.lineTo(W * 0.016, 0.0); ctx.moveTo(W * 0.004, -W * 0.014); ctx.lineTo(W * 0.018, 0.0); ctx.lineTo(W * 0.004, W * 0.014); ctx.stroke(); ctx.restore() }
            arrive(0.55) { footer(true) }
        }
        // Where, when and how to reach, with big icons
        fun timings() {
            val m = W * 0.08; ctx.fillStyle = p.light; ctx.fillRect(0.0, 0.0, W, H)
            cover(ph(), 0.0, 0.0, W, H * (if (T) 0.3 else 0.34), 1.05); shade(0.0, 0.0, W, H * (if (T) 0.3 else 0.34), 0.2, 0.6)
            logo(m, m * 0.8, W * 0.075)
            val hy = H * (if (T) 0.3 else 0.34); ctx.fillStyle = p.light; rr(0.0, hy - W * 0.05, W, H, W * 0.05); ctx.fill()
            var y = hy + W * 0.03
            val y0 = y; arrive(0.1) { script(d.accent.ifBlank { "Visit us" }, m, y0 + W * 0.05, W * 0.08, p.a, "left", -3.0) }; y += W * 0.08
            val BS = W * (if (T) 0.08 else 0.06); val bh = measure(d.big, "sans", 800, W - 2 * m, H * 0.12, BS, 1.04)
            val y1 = y; arrive(0.18) { text(d.big, m, y1, W - 2 * m, H * 0.12, BS, p.ink, O(lh = 1.04)) }; y += bh + W * 0.06
            val rows = listOf("pin" to d.area, "clock" to d.badge, "phone" to d.phone.ifBlank { d.cta }).filter { it.second.isNotBlank() }
            val rh = min(W * (if (T) 0.2 else 0.13), (H - y - W * 0.12) / max(1, rows.size)); val y2 = y
            rows.forEachIndexed { i, (ic, s) -> arrive(0.3 + i * 0.1) { val yy = y2 + i * rh; val r = min(W * (if (T) 0.06 else 0.045), rh * 0.38)
                ctx.fillStyle = p.a; ctx.beginPath(); ctx.arc(m + r, yy + r, r, 0.0, 7.0); ctx.fill()
                when (ic) { "pin" -> icon("pin", m + r, yy + r, r * 1.2, "#FFFFFF"); "clock" -> clockIcon(m + r, yy + r, r * 1.3, "#FFFFFF"); else -> phoneIcon(m + r, yy + r, r * 1.3, "#FFFFFF") }
                text(s, m + r * 2 + W * 0.03, yy + r, W - 2 * m - r * 2 - W * 0.03, rh * 0.9, W * (if (T) 0.05 else 0.04), p.ink, O(valign = "middle", weight = 700)) } }
            if (d.handle.isNotBlank()) text(d.handle, W / 2, H - W * 0.07, W * 0.8, W * 0.05, W * 0.034, p.ink, O(align = "center", weight = 700))
        }
        // Big words with a script accent, shapes and a small round photo
        fun bigWords() {
            ctx.fillStyle = p.c; ctx.fillRect(0.0, 0.0, W, H)
            fillR(W * 0.72, -W * 0.12, W * 0.45, W * 0.45, W * 0.225, p.a); fillR(-W * 0.14, H - W * 0.3, W * 0.36, W * 0.36, W * 0.18, p.b)
            decor(d.season, false, 0.5)
            val R = W * 0.12; shaped(ph(), circP, W * 0.78 - R, W * 0.14, R * 2, R * 2, 1.05, "#FFFFFF", W * 0.01)
            val m = W * 0.08; logo(m, m, W * 0.075)
            val bh = measure(d.big, "punch", 400, W - 2 * m, H * 0.46, W * 0.15, 1.0)
            arrive(0.05) { text(d.big, m, H * 0.53, W - 2 * m, H * 0.46, W * 0.15, p.ink, O(family = "punch", weight = 400, valign = "middle", lh = 1.0)) }
            arrive(0.2) { script(d.accent, m + W * 0.02, H * 0.53 - bh / 2 - W * 0.01, W * 0.1, p.a, "left", -6.0) }
            arrive(0.35) { text(d.small, m, H * 0.53 + bh / 2 + W * 0.03, W - 2 * m, H * 0.08, W * 0.036, p.ink, O(weight = 600)) }
            arrive(0.5) { footer(true) }
        }
        // Tall photo in an arch, script accent, a big button
        fun story() {
            ctx.fillStyle = p.a; ctx.fillRect(0.0, 0.0, W, H)
            decor(d.season, true, 0.8)
            val aw = W * (if (T) 0.8 else 0.5); val ah = if (T) H * 0.5 else H * 0.62; val ax = (W - aw) / 2; val ay = if (T) H * 0.1 else H * 0.06
            shaped(ph(), archP, ax, ay, aw, ah, 1.08 - 0.08 * t, p.c, W * 0.012)
            logo(W * 0.06, W * 0.06, W * 0.08)
            arrive(0.15) { burst(ax + aw - W * 0.02, ay + ah * 0.12, W * 0.09, d.badge, p.c, p.ink) }
            val y = ay + ah + W * 0.06
            arrive(0.1) { script(d.accent, W / 2, y + W * 0.04, W * 0.09, p.c, "center", -3.0) }
            arrive(0.2) { text(d.big, W / 2, y + W * 0.06, W * 0.86, H * 0.12, W * (if (T) 0.085 else 0.06), "#FFFFFF", O(family = "serif", align = "center")) }
            if (T) arrive(0.35) { text(d.small, W / 2, y + W * 0.06 + measure(d.big, "serif", 800, W * 0.86, H * 0.12, W * 0.085) + W * 0.03, W * 0.8, H * 0.08, W * 0.04, "#FFFFFF", O(weight = 600, align = "center")) }
            arrive(0.5) { val bw = W * (if (T) 0.84 else 0.6); val bh = W * (if (T) 0.12 else 0.085); val by = H - W * (if (T) 0.2 else 0.13); fillR((W - bw) / 2, by, bw, bh, bh / 2, "#FFFFFF")
                text(ctaOf.ifBlank { "Contact us" }, W / 2, by + bh / 2, bw * 0.9, bh * 0.8, W * (if (T) 0.042 else 0.032), p.ink, O(align = "center", valign = "middle"))
                if (d.handle.isNotBlank()) text(d.handle, W / 2, by + bh + W * 0.025, W * 0.8, W * 0.05, W * 0.028, "#FFFFFF", O(align = "center", weight = 700)) }
        }
        // Reel opener: big tilted word blocks over a dark photo, a play button
        fun reel() {
            ctx.fillStyle = "#111111"; ctx.fillRect(0.0, 0.0, W, H)
            ctx.save(); ctx.globalAlpha = 0.5; cover(ph(), 0.0, 0.0, W, H, 1.12 - 0.12 * t); ctx.restore()
            decor(d.season, true, 0.6)
            val k = on(t, 0.05, 0.15)
            ctx.save(); ctx.translate(W / 2, H * 0.45); ctx.scale(0.7 + 0.3 * k, 0.7 + 0.3 * k); ctx.globalAlpha = k
            val f = fit(d.big, "sans", 900, W * 0.8, H * 0.4, W * 0.1, 20.0, 1.12)
            f.lines.forEachIndexed { i, l -> ctx.font = "900 ${f.size}px sans"; val w = ctx.measureText(l); val y = -f.h / 2 + i * f.size * 1.12
                ctx.save(); ctx.rotate((if (i % 2 == 1) 1.5 else -1.5) * PI / 180); fillR(-w / 2 - f.size * 0.25, y - f.size * 0.04, w + f.size * 0.5, f.size * 1.08, f.size * 0.14, if (i % 2 == 1) p.a else p.c)
                ctx.fillStyle = if (i % 2 == 1) "#FFFFFF" else "#111111"; ctx.textAlign = "center"; ctx.textBaseline = "top"; ctx.fillText(l, 0.0, y); ctx.restore() }
            ctx.restore()
            arrive(0.4) { val cx = W / 2; val cy = H * 0.77; val r = W * 0.07; ctx.fillStyle = "rgba(255,255,255,.2)"; ctx.beginPath(); ctx.arc(cx, cy, r * 1.3, 0.0, 7.0); ctx.fill()
                ctx.fillStyle = "#FFFFFF"; ctx.beginPath(); ctx.moveTo(cx - r * 0.45, cy - r * 0.65); ctx.lineTo(cx + r * 0.7, cy); ctx.lineTo(cx - r * 0.45, cy + r * 0.65); ctx.closePath(); ctx.fill() }
            logo(W * 0.06, W * 0.06, W * 0.08)
            arrive(0.55) { footer(false) }
        }

        // ---------- Aesthetic pack ----------
        fun vintage() {
            ctx.fillStyle = "#E9DFC8"; ctx.fillRect(0.0, 0.0, W, H)
            ctx.fillStyle = "#5A4A3A"; for (col in 0 until 3) for (i in 0 until (H / 22).toInt()) { ctx.globalAlpha = 0.1 + 0.08 * rnd(i + col * 50); ctx.fillRect(W * 0.04 + col * W * 0.32, H * 0.02 + i * 22, W * 0.28 * (0.6 + 0.4 * rnd(i * 7 + col)), 8.0) }; ctx.globalAlpha = 1.0
            arrive(0.0) { text(d.name.ifBlank { "The Daily Edit" }.uppercase(), W / 2, H * 0.035, W * 0.9, H * 0.08, W * 0.085, "#2B2118", O(family = "serif", align = "center")) }
            val pw = W * (if (T) 0.5 else 0.36)
            tilted(ph(0), W * (if (T) 0.34 else 0.3), H * (if (T) 0.33 else 0.42), pw, pw * 0.82, -6.0, W * 0.022)
            tilted(ph(1), W * (if (T) 0.66 else 0.7), H * (if (T) 0.57 else 0.55), pw * 0.86, pw * 0.9, 4.0, W * 0.022)
            daisy(W * 0.84, H * 0.24, W * 0.06, 0.3); daisy(W * 0.12, H * (if (T) 0.52 else 0.68), W * 0.07, 1.1)
            arrive(0.3) { script(d.accent.ifBlank { d.big }, W * 0.07, H * 0.86, W * 0.075, "#7A2E2E", "left", -3.0) }
            arrive(0.45) { pill(ctaLine, W * 0.07, H * 0.9, W * 0.03, "#3A2A22", "#FFFFFF") }
        }
        fun bows() {
            ctx.fillStyle = "#EFE0CC"; ctx.fillRect(0.0, 0.0, W, H)
            bow(W * 0.13, H * 0.08, W * 0.07, "#6B4A3E", -0.2); bow(W * 0.86, H * (if (T) 0.82 else 0.86), W * 0.07, "#6B4A3E", 0.25)
            val pw = W * (if (T) 0.5 else 0.36)
            tilted(ph(0), W * (if (T) 0.6 else 0.62), H * (if (T) 0.24 else 0.3), pw, pw * 0.95, 3.0, W * 0.022)
            tilted(ph(1), W * (if (T) 0.38 else 0.33), H * (if (T) 0.56 else 0.62), pw * 0.9, pw * 0.72, -4.0, W * 0.022)
            flower5(W * (if (T) 0.36 else 0.44), H * (if (T) 0.1 else 0.12), W * 0.07, "#F2A7B4", "#8A4A3A", 0.2); flower5(W * (if (T) 0.56 else 0.5), H * (if (T) 0.67 else 0.78), W * 0.05, "#F2A7B4", "#8A4A3A", 0.8)
            arrive(0.3) { scriptFit(d.accent.ifBlank { d.big }, W * 0.95, H * (if (T) 0.47 else 0.74), W * 0.075, W * (if (T) 0.36 else 0.4), "#6B4A3E", "right", -3.0) }
            arrive(0.45) { pill(ctaLine, W * 0.07, H * 0.9, W * 0.03, "#5A3A32", "#FFFFFF") }
        }
        fun filmstrip() {
            val g = ctx.createLinearGradient(0.0, 0.0, 0.0, H); g.addColorStop(0.0, "#EAD3D6"); g.addColorStop(1.0, "#D9AEB6"); ctx.fillStyle = g; ctx.fillRect(0.0, 0.0, W, H)
            val sw = W * (if (T) 0.56 else 0.46); val sx = W * 0.06; val sy = H * 0.04; val sh = H * 0.92
            ctx.save(); ctx.translate(sx + sw / 2, sy + sh / 2); ctx.rotate(-2 * PI / 180); ctx.translate(-sw / 2, -sh / 2)
            ctx.fillStyle = "#1A1416"; ctx.fillRect(0.0, 0.0, sw, sh)
            val hole = sw * 0.06; ctx.fillStyle = "#F3E6E8"; var hy = hole; while (hy < sh - hole) { ctx.fillRect(hole * 0.5, hy, hole, hole * 0.8); ctx.fillRect(sw - hole * 1.5, hy, hole, hole * 0.8); hy += hole * 2 }
            val fx = hole * 2.2; val fw = sw - fx * 2; val gap = sh * 0.02; val fh = (sh - gap * 4) / 3
            for (i in 0 until 3) cover(ph(i), fx, gap + i * (fh + gap), fw, fh, 1.04)
            ctx.restore()
            bow(W * 0.84, H * 0.12, W * 0.06, "#B9586E", 0.15); flower5(W * (if (T) 0.62 else 0.53), H * 0.8, W * 0.06, "#E58AA0", "#7A2E44", 0.3)
            val x = W * 0.95; val mw = W - sx - sw - W * 0.06
            arrive(0.2) { scriptFit(d.accent.ifBlank { d.big }, x, H * 0.36, W * 0.08, mw, "#7A2E44", "right", -4.0) }
            arrive(0.35) { text(d.small.ifBlank { d.badge }, x, H * 0.42, mw, H * 0.16, W * 0.034, "#5A2232", O(align = "right", weight = 600)) }
            arrive(0.5) { pill(ctaLine, x, H * 0.9, W * 0.03, "#7A2E44", "#FFFFFF", "right") }
        }
        fun nowplaying() {
            val img = ph(0); blurBg(img, 0.5)
            val cw = W * (if (T) 0.84 else 0.6); val cx = (W - cw) / 2; val cy = H * (if (T) 0.1 else 0.06); val ch = if (T) H * 0.68 else H * 0.84
            ctx.save(); fillR(cx, cy, cw, ch, W * 0.04, "rgba(255,255,255,.12)"); ctx.strokeStyle = "rgba(255,255,255,.25)"; ctx.lineWidth = 2.0; rr(cx, cy, cw, ch, W * 0.04); ctx.stroke(); ctx.restore()
            val m = cw * 0.06; val iw = cw - m * 2; cover(img, cx + m, cy + m, iw, iw * (if (T) 0.95 else 0.6), 1.02, rectP(W * 0.02))
            var y = cy + m + iw * (if (T) 0.95 else 0.6) + m
            text(d.big, cx + m, y, iw, ch * 0.12, W * (if (T) 0.06 else 0.045), "#FFFFFF")
            y += measure(d.big, "sans", 800, iw, ch * 0.12, W * (if (T) 0.06 else 0.045)) + W * 0.01
            text(line2, cx + m, y, iw, ch * 0.06, W * 0.03, "rgba(255,255,255,.8)", O(weight = 500))
            y += W * 0.07; fillR(cx + m, y, iw, W * 0.008, W * 0.004, "rgba(255,255,255,.3)"); fillR(cx + m, y, iw * (0.3 + 0.35 * t), W * 0.008, W * 0.004, "#FFFFFF")
            ctx.fillStyle = "#FFFFFF"; val by = y + W * 0.07; val bx = W / 2; val s = W * 0.028
            ctx.beginPath(); ctx.moveTo(bx - s * 3.2, by); ctx.lineTo(bx - s * 2, by - s * 0.8); ctx.lineTo(bx - s * 2, by + s * 0.8); ctx.fill(); ctx.fillRect(bx - s * 3.5, by - s * 0.8, s * 0.3, s * 1.6)
            ctx.fillRect(bx - s * 0.5, by - s * 0.8, s * 0.35, s * 1.6); ctx.fillRect(bx + s * 0.15, by - s * 0.8, s * 0.35, s * 1.6)
            ctx.beginPath(); ctx.moveTo(bx + s * 3.2, by); ctx.lineTo(bx + s * 2, by - s * 0.8); ctx.lineTo(bx + s * 2, by + s * 0.8); ctx.fill(); ctx.fillRect(bx + s * 3.2, by - s * 0.8, s * 0.3, s * 1.6)
            if (T) arrive(0.4) { script(d.accent.ifBlank { d.cta.ifBlank { "on repeat this weekend" } }, W / 2, H * 0.88, W * 0.07, "#F6D7A7", "center", -3.0) }
        }
        fun daisies() {
            ctx.fillStyle = "#5E7A3E"; ctx.fillRect(0.0, 0.0, W, H)
            ctx.strokeStyle = "#3E5A2A"; ctx.lineWidth = 3.0; ctx.globalAlpha = 0.6
            for (i in 0 until 60) { val x = rnd(i) * W; val h = H * (0.15 + 0.3 * rnd(i + 9)); ctx.beginPath(); ctx.moveTo(x, H); ctx.quadraticCurveTo(x + (rnd(i + 4) - 0.5) * 40, H - h / 2, x + (rnd(i + 2) - 0.5) * 20, H - h); ctx.stroke() }; ctx.globalAlpha = 1.0
            for (i in 0 until 46) { val x = rnd(i * 5 + 1) * W; val y = rnd(i * 5 + 2) * H; if (x > W * 0.14 && x < W * 0.86 && y > H * 0.28 && y < H * 0.78) continue; daisy(x, y, W * (0.025 + 0.025 * rnd(i)), rnd(i + 3) * 6) }
            val cw = W * (if (T) 0.8 else 0.6); val cx = (W - cw) / 2; val cy = H * (if (T) 0.31 else 0.2); val m = cw * 0.05; val iw = cw - 2 * m; val ih = iw * (if (T) 0.72 else 0.62)
            ctx.save(); ctx.shadowColor = "rgba(0,0,0,.25)"; ctx.shadowBlur = 30.0; fillR(cx, cy, cw, ih + m * 2 + W * 0.16, 6.0, "#EFE4D2"); ctx.restore()
            cover(ph(0), cx + m, cy + m, iw, ih, 1.03)
            arrive(0.2) { script(d.accent.ifBlank { d.big }, W / 2, cy + m + ih + W * 0.08, W * 0.06, "#4A3A2A", "center", -2.0) }
            arrive(0.35) { text(line2, W / 2, cy + m + ih + W * 0.105, iw, W * 0.05, W * 0.03, "#5A4A2A", O(align = "center", weight = 700)) }
        }
        fun postphone() {
            val img = ph(0); blurBg(img, 0.35)
            val pw = W * (if (T) 0.66 else 0.46); val px = (W - pw) / 2; val py = H * (if (T) 0.07 else 0.04); val phh = if (T) H * 0.82 else H * 0.92
            ctx.save(); ctx.strokeStyle = "#FFFFFF"; ctx.lineWidth = W * 0.008; rr(px, py, pw, phh, pw * 0.14); ctx.stroke(); fillR(W / 2 - pw * 0.18, py, pw * 0.36, pw * 0.07, pw * 0.035, "#FFFFFF"); ctx.restore()
            val m = pw * 0.07; val iw = pw - 2 * m; val ih = iw * 1.2; val iy = py + pw * 0.14
            cover(img, px + m, iy, iw, ih, 1.02, rectP(W * 0.02))
            fillR(px + m, iy + ih - W * 0.02, iw, W * 0.2, W * 0.02, "#FFFFFF"); heartIcons(px + m * 1.8, iy + ih + W * 0.03, W * 0.022, "#222222")
            text(listOf(d.name, d.big).filter { it.isNotBlank() }.joinToString(" "), px + m * 1.4, iy + ih + W * 0.07, iw - m, W * 0.1, W * 0.028, "#222222", O(weight = 600))
            val sy = py + phh - W * (if (T) 0.16 else 0.13); val sw2 = pw * 1.15
            arrive(0.3) { ctx.save(); ctx.shadowColor = "rgba(0,0,0,.25)"; ctx.shadowBlur = 20.0; fillR(W / 2 - sw2 / 2, sy, sw2, W * 0.08, W * 0.015, "#FFFFFF"); ctx.restore()
                ctx.strokeStyle = "#555555"; ctx.lineWidth = 4.0; ctx.beginPath(); ctx.arc(W / 2 - sw2 / 2 + W * 0.045, sy + W * 0.038, W * 0.012, 0.0, 7.0); ctx.stroke()
                val tag = d.big.ifBlank { d.name.ifBlank { "new arrivals" } }.lowercase().replace(Regex("[^a-z0-9\\u0900-\\u0D7F]+"), "").take(22).ifBlank { "newarrivals" }
                text("#$tag", W / 2 - sw2 / 2 + W * 0.075, sy + W * 0.04, sw2 * 0.8, W * 0.06, W * 0.032, "#222222", O(valign = "middle", weight = 600)) }
        }
        fun linen() {
            ctx.fillStyle = "#C8AE8C"; ctx.fillRect(0.0, 0.0, W, H)
            ctx.strokeStyle = "rgba(255,255,255,.12)"; ctx.lineWidth = 2.0; var x = 0.0; while (x < W) { ctx.beginPath(); ctx.moveTo(x, 0.0); ctx.lineTo(x, H); ctx.stroke(); x += 8 }
            ctx.strokeStyle = "rgba(90,60,30,.1)"; var y = 0.0; while (y < H) { ctx.beginPath(); ctx.moveTo(0.0, y); ctx.lineTo(W, y); ctx.stroke(); y += 8 }
            flower5(W * 0.06, H * 0.05, W * 0.14, "#F6EEDC", "#D8A23A", 0.2); flower5(W * 0.92, H * 0.93, W * 0.13, "#F6EEDC", "#D8A23A", 0.6)
            val pw = W * (if (T) 0.74 else 0.56); tilted(ph(0), W / 2, H * (if (T) 0.4 else 0.42), pw, pw * 0.88, 2.0, W * 0.025, d.accent.ifBlank { d.big })
            arrive(0.35) { text(line2.ifBlank { d.cta }, W / 2, H * (if (T) 0.84 else 0.88), W * 0.8, W * 0.06, W * 0.034, "#4A3A22", O(align = "center", weight = 600)) }
        }
        fun pixelstars() {
            ctx.fillStyle = "#000000"; ctx.fillRect(0.0, 0.0, W, H)
            val by = H * (if (T) 0.2 else 0.08); val bh = H * (if (T) 0.6 else 0.78); ctx.fillStyle = "#7E57B5"; ctx.fillRect(0.0, by, W, bh)
            val fw = W * (if (T) 0.7 else 0.54); val fh = bh * 0.68; val fx = (W - fw) / 2; val fy = by + bh * 0.07
            fillR(fx - 6, fy - 6, fw + 12, fh + 12, 0.0, "#FFFFFF"); cover(ph(0), fx, fy, fw, fh, 1.02)
            fun px(x: Double, y: Double, s: Double) { ctx.fillStyle = "#FFFFFF"; ctx.fillRect(x - s * 2, y - s / 2, s * 4, s); ctx.fillRect(x - s / 2, y - s * 2, s, s * 4) }
            listOf(0.06 to 0.2, 0.94 to 0.24, 0.06 to 0.62, 0.94 to 0.66).forEachIndexed { i, (a, b) -> px(W * a, by + bh * b, W * 0.008 + (i % 2) * 3) }
            arrive(0.2) { text(d.big.uppercase(), W / 2, fy + fh + bh * 0.06, W * 0.86, bh * 0.16, W * 0.08, "#F1E6FF", O(family = "punch", align = "center")) }
            arrive(0.4) { text(line2, W / 2, by + bh + (H - by - bh) * 0.3, W * 0.86, W * 0.06, W * 0.034, "#C9A8FF", O(align = "center", weight = 700)) }
        }
        fun cinema() {
            ctx.fillStyle = "#000000"; ctx.fillRect(0.0, 0.0, W, H)
            ctx.save(); ctx.font = "600 ${W * 0.028}px sans"; ctx.fillStyle = "#DDDDDD"; ctx.textAlign = "center"; ctx.textBaseline = "middle"
            val ttl = listOf(d.name, d.area).filter { it.isNotBlank() }.joinToString("  ·  ").uppercase().toCharArray().joinToString(" "); ctx.fillText(ttl, W / 2, H * 0.07, W * 0.92); ctx.restore()
            val py = H * (if (T) 0.17 else 0.13); val phh = H * (if (T) 0.45 else 0.5); cover(ph(0), 0.0, py, W, phh, 1.04)
            val g = ctx.createLinearGradient(0.0, 0.0, W * 0.6, 0.0); g.addColorStop(0.0, "rgba(0,0,0,.55)"); g.addColorStop(1.0, "rgba(0,0,0,0)"); ctx.fillStyle = g; ctx.fillRect(0.0, py, W, phh)
            arrive(0.2) { text(d.big.uppercase(), W * 0.05, py + phh * 0.1, W * 0.48, phh * 0.8, W * 0.11, "#FFFFFF", O(family = "punch", lh = 1.0)) }
            val qs = W * (if (T) 0.3 else 0.2); val qy = py + phh + (H - py - phh - qs) * 0.32
            if (waQR(W / 2 - qs / 2, qy, qs)) text("Scan to WhatsApp us", W / 2, qy + qs + W * 0.03, W * 0.8, W * 0.05, W * 0.03, "#DDDDDD", O(align = "center", weight = 600))
            else pill(ctaOf.ifBlank { "Contact us" }, W / 2, qy + qs * 0.3, W * 0.04, "#FFFFFF", "#000000", "center")
        }
        fun hanging() {
            val g = ctx.createLinearGradient(0.0, 0.0, 0.0, H); g.addColorStop(0.0, "#E9E9EE"); g.addColorStop(1.0, "#D3D3DA"); ctx.fillStyle = g; ctx.fillRect(0.0, 0.0, W, H)
            val cw = W * (if (T) 0.72 else 0.54); val cx = (W - cw) / 2; val cy = H * (if (T) 0.13 else 0.1); val m = cw * 0.05; val iw = cw - 2 * m; val ih = iw * (if (T) 1.0 else 0.82); val chh = ih + m * 2 + W * 0.18
            ctx.strokeStyle = "#222222"; ctx.lineWidth = 3.0; for (k in listOf(0.2, 0.8)) { ctx.beginPath(); ctx.moveTo(cx + cw * k, 0.0); ctx.lineTo(cx + cw * k, cy); ctx.stroke(); fillR(cx + cw * k - W * 0.015, cy - W * 0.03, W * 0.03, W * 0.05, 4.0, "#222222") }
            ctx.save(); ctx.shadowColor = "rgba(0,0,0,.2)"; ctx.shadowBlur = 30.0; ctx.shadowOffsetY = 12.0; fillR(cx, cy, cw, chh, 2.0, "#FFFFFF"); ctx.restore()
            text("• " + d.name.ifBlank { "yourshop" }.lowercase().replace(Regex("\\s+"), ""), cx + m, cy + m * 0.6, iw * 0.8, W * 0.05, W * 0.032, "#111111", O(weight = 700))
            cover(ph(0), cx + m, cy + m * 2.2, iw, ih, 1.02)
            val yb = cy + m * 2.2 + ih + W * 0.035; heartIcons(cx + m * 1.2, yb, W * 0.022, "#222222")
            text(listOf(d.big, d.badge).filter { it.isNotBlank() }.joinToString(" · "), cx + m, yb + W * 0.04, iw, W * 0.08, W * 0.026, "#333333", O(weight = 500))
            if (T || H > W) arrive(0.4) { script(d.accent.ifBlank { d.cta.ifBlank { "see you soon" } }, W / 2, min(H * 0.92, cy + chh + W * 0.14), W * 0.065, "#555555", "center", -2.0) }
        }
    }
}
