package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Fmt
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Draws an ad. All positions are designed on a 1080-wide canvas and scaled, so every
 * standard size (4:5, 1:1, 9:16, A-paper) keeps the same look without odd crops.
 */
object AdRenderer {

    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** While a video is made: the current frame of a moving clip, used in place of the scene's still picture [first]. */
    @Volatile var live: Pair<String, Bitmap>? = null

    /** While a video is made: the scene pictures that get the warm look (never logos or anything else). */
    @Volatile var grade: Set<String> = emptySet()

    /** The warm look: a little more contrast and colour, a touch warmer. */
    val gradePaint: Paint by lazy {
        val m = android.graphics.ColorMatrix().apply { setSaturation(1.12f) }
        val c = 1.08f; val off = (1 - c) * 128
        m.postConcat(android.graphics.ColorMatrix(floatArrayOf(
            c * 1.06f, 0f, 0f, 0f, off + 6f,
            0f, c * 1.01f, 0f, 0f, off + 2f,
            0f, 0f, c * 0.90f, 0f, off,
            0f, 0f, 0f, 1f, 0f)))
        Paint(Paint.FILTER_BITMAP_FLAG).apply { colorFilter = android.graphics.ColorMatrixColorFilter(m) }
    }

    fun photo(path: String, maxSide: Int = 1600): Bitmap? {
        if (path.isEmpty()) return null
        live?.let { (p, b) -> if (p == path && !b.isRecycled) return b }
        if (path in grade) {
            val gk = "$path@$maxSide#warm"
            cache.get(gk)?.let { return it }
            val b = rawPhoto(path, maxSide) ?: return null
            val g = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888)
            Canvas(g).drawBitmap(b, 0f, 0f, gradePaint)
            cache.put(gk, g)
            return g
        }
        return rawPhoto(path, maxSide)
    }

    private fun rawPhoto(path: String, maxSide: Int): Bitmap? {
        val key = "$path@$maxSide"
        cache.get(key)?.let { return it }
        if (Photos.isBuiltIn(path)) return Photos.decode(path, maxSide)?.also { cache.put(key, it) }
        val f = File(path)
        if (!f.exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        var s = 1
        while (max(o.outWidth, o.outHeight) / (s * 2) >= maxSide) s *= 2
        val b = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s }) ?: return null
        cache.put(key, b)
        return b
    }

    fun forget(path: String) {
        cache.snapshot().keys.filter { it.startsWith("$path@") }.forEach { cache.remove(it) }
    }

    /** The small line with the city added, unless it's already in it. */
    fun withCity(sub: String, city: String): String =
        if (city.isBlank() || sub.contains(city, ignoreCase = true)) sub else if (sub.isBlank()) city else "$sub · $city"

    /** Up to 2 lines that fit [w]; the second ends with … if it's still too long. */
    fun twoLines(text: String, tp: android.text.TextPaint, w: Float): List<String> {
        if (text.isBlank()) return emptyList()
        if (tp.measureText(text) <= w) return listOf(text)
        val words = text.split(" ")
        var first = ""
        var i = 0
        while (i < words.size && tp.measureText((first + " " + words[i]).trim()) <= w) { first = (first + " " + words[i]).trim(); i++ }
        if (first.isBlank()) return listOf(ellipsize(text, tp, w))
        val rest = words.drop(i).joinToString(" ")
        return listOf(first, ellipsize(rest, tp, w))
    }

    internal fun face(weight: Int): Typeface =
        if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.DEFAULT, weight, false)
        else Typeface.create(Typeface.DEFAULT, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)

    fun colours(ad: Ad, s: AppState): IntArray {
        val t = s.theme
        if (ad.pal == -1 && t != null && t.size >= 2) {
            return intArrayOf(lighten(t[0], 0.25f), t[0], darken(t[1], 0.35f))
        }
        val p = Catalog.PAL[((ad.pal % Catalog.PAL.size) + Catalog.PAL.size) % Catalog.PAL.size]
        return intArrayOf(p[0].toInt(), p[1].toInt(), p[2].toInt())
    }

    /** Renders [ad] at [scale] of its standard size. */
    fun render(ad: Ad, s: AppState, scale: Float = 1f): Bitmap {
        val f = Fmt.of(ad.fmt)
        val w = max(1, (f.w * scale).toInt()); val h = max(1, (f.h * scale).toInt())
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), w, h, ad, s, -1f)
        return bmp
    }

    /**
     * Draw onto any canvas. [t] in 0..1 animates it for video (zoom, slide-in, pulse);
     * t < 0 draws the still version.
     */
    fun draw(c: Canvas, W: Int, H: Int, ad: Ad, s: AppState, t: Float, z: Float = t) {
        if (Designs.draw(c, W, H, ad, s, t, z)) { mark(c, W, H, s, dark = ad.tpl == "minimal"); return }
        val k = W / 1080f
        val anim = t >= 0f
        val col = colours(ad, s)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Background gradient
        p.shader = LinearGradient(0f, 0f, W * 0.6f, H.toFloat(), col, floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null

        // Photo (Ken Burns zoom in video)
        val photo = photo(ad.bg)
        if (photo != null) {
            run {
                val zoom = if (anim) 1f + 0.10f * ease(z) else 1f
                val sc = max(W / photo.width.toFloat(), H / photo.height.toFloat()) * zoom
                val iw = photo.width * sc; val ih = photo.height * sc
                val dx = if (anim) -W * 0.03f * z else 0f
                p.alpha = 235
                c.drawBitmap(photo, null, RectF((W - iw) / 2 + dx, (H - ih) / 2, (W + iw) / 2 + dx, (H + ih) / 2), p)
                p.alpha = 255
            }
            // Darker towards the bottom so the words always read well on any photo
            p.shader = LinearGradient(0f, H * 0.32f, 0f, H.toFloat(), intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(150, 0, 0, 0), Color.argb(215, 0, 0, 0)),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
            p.shader = null
        } else {
            p.color = Color.argb(20, 255, 255, 255)
            val drift = if (anim) 60 * k * z else 0f
            c.drawCircle(W * 0.85f - drift, H * 0.18f + drift, 260 * k, p)
            c.drawCircle(W * 0.10f + drift, H * 0.55f, 180 * k, p)
            c.drawCircle(W * 0.70f, H * 0.62f - drift, 110 * k, p)
        }

        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        val ink = Color.rgb(0x15, 0x13, 0x1C)

        // Business name in a white pill, top left (with the logo if there is one). Brand kit can turn it off.
        if (s.brand.badge) run {
            val name = s.brand.name.ifBlank { "Your Business" }.take(30)
            tp.typeface = face(800); tp.textSize = 38 * k; tp.color = ink
            val logo = photo(s.brand.logo, 400)
            // on a tall video it sits below where Status and Reels put their progress bar and name
            val pad = 30 * k; val ph = 84 * k; val x0 = 60 * k; val y0 = if (H > W * 1.4f) H * 0.105f else 60 * k
            val logoW = if (logo != null) 64 * k + 14 * k else 0f
            val tw = minOf(tp.measureText(name), W - 2 * x0 - 2 * pad - logoW)
            p.color = Color.argb(240, 255, 255, 255)
            c.drawRoundRect(RectF(x0, y0, x0 + pad * 2 + logoW + tw, y0 + ph), 24 * k, 24 * k, p)
            if (logo != null) {
                c.save()
                c.clipPath(Path().apply { addCircle(x0 + pad + 32 * k, y0 + ph / 2, 32 * k, Path.Direction.CW) })
                c.drawBitmap(logo, null, RectF(x0 + pad, y0 + ph / 2 - 32 * k, x0 + pad + 64 * k, y0 + ph / 2 + 32 * k), p)
                c.restore()
            }
            c.drawText(ellipsize(name, tp, tw + 1), x0 + pad + logoW, y0 + ph / 2 + 13 * k, tp)
        }

        // Layout from the bottom up: button, small line, big line, sticker
        val left = 70 * k
        val ctaH = 104 * k
        val ctaCy = H - 190 * k
        if (ad.look.isNotBlank() || ad.td.isNotBlank()) {
            // The AI's text design (render/TextLooks)
            val top0 = if (H > W * 1.4f) H * 0.105f + 84 * k + 40 * k else if (s.brand.badge) 180 * k else 70 * k
            TextLooks.draw(c, W, H, ad, s, t, top0, ctaCy - ctaH / 2 - 40 * k)
        } else {
            tp.typeface = face(600); tp.textSize = 46 * k
            val subBase = ctaCy - ctaH / 2 - 52 * k
            tp.typeface = face(900)
            val maxW = (W - 140 * k).toInt()
            var fs = 120 * k * ad.size
            val maxLines = if (H < W * 1.1f) 2 else 3
            var layout: StaticLayout
            while (true) {
                tp.textSize = fs
                layout = staticLayout(ad.title.ifBlank { " " }, tp, maxW)
                if (layout.lineCount <= maxLines || fs < 50 * k) break
                fs *= 0.9f
            }
            tp.typeface = face(600); tp.textSize = 46 * k
            val subExtra = (twoLines(withCity(ad.sub, s.brand.city), tp, W - 140 * k).size - 1).coerceAtLeast(0) * 56 * k
            tp.typeface = face(900); tp.textSize = fs
            val titleBottom = subBase - 46 * k - 26 * k - subExtra
            val top = titleBottom - layout.height

            // Sticker: pink tag above the big line
            if (ad.badge.isNotBlank()) {
                val pop = if (anim) springIn(((t - 0.12f) / 0.18f).coerceIn(0f, 1f)) else 1f
                if (pop > 0f) {
                    tp.typeface = face(900); tp.textSize = 46 * k
                    val bw = tp.measureText(ad.badge) + 44 * k; val bh = 76 * k
                    val cy = top - 30 * k - bh / 2
                    c.save()
                    c.translate(left + bw / 2, cy); c.scale(pop, pop)
                    p.color = Color.rgb(0xFF, 0x3D, 0x8B)
                    c.drawRoundRect(RectF(-bw / 2, -bh / 2, bw / 2, bh / 2), 16 * k, 16 * k, p)
                    tp.color = Color.WHITE; tp.textAlign = Paint.Align.CENTER
                    c.drawText(ad.badge, 0f, 16 * k, tp)
                    tp.textAlign = Paint.Align.LEFT
                    c.restore()
                }
            }

            // Big line
            val titleIn = if (anim) ease(((t - 0.02f) / 0.2f).coerceIn(0f, 1f)) else 1f
            tp.color = Color.WHITE; tp.typeface = face(900); tp.textSize = fs
            c.save()
            c.translate(left + (1 - titleIn) * -80 * k, top + (1 - titleIn) * 40 * k)
            tp.alpha = (255 * titleIn).toInt()
            tp.setShadowLayer(20 * k, 0f, 6 * k, Color.argb(70, 0, 0, 0))
            layout.draw(c)
            tp.clearShadowLayer()
            c.restore()
            tp.alpha = 255

            // Small line + city
            val subIn = if (anim) ease(((t - 0.18f) / 0.2f).coerceIn(0f, 1f)) else 1f
            tp.typeface = face(600); tp.textSize = 46 * k
            tp.color = Color.argb((240 * subIn).toInt(), 255, 255, 255)
            val sub = withCity(ad.sub, s.brand.city)
            val subLines = twoLines(sub, tp, W - 140 * k)
            subLines.forEachIndexed { i, l -> c.drawText(l, left, subBase - (subLines.size - 1 - i) * 56 * k + (1 - subIn) * 30 * k, tp) }

        }

        // WhatsApp button: white pill with a green dot (gentle pulse in video)
        val pulse = if (anim) 1f + 0.03f * kotlin.math.sin(z * 6.283f * 5).toFloat() * (if (t > 0.6f) 1f else 0f) else 1f
        val btnIn = if (anim) ease(((t - 0.3f) / 0.2f).coerceIn(0f, 1f)) else 1f
        val act = ad.action(s.brand)
        if (btnIn > 0f && ad.btn && act != null) {
            tp.typeface = face(800); tp.textSize = 44 * k; tp.color = ink
            val label = ellipsize(act.first, tp, W - 300 * k)
            val bw = tp.measureText(label) + 140 * k
            c.save()
            c.translate(left, ctaCy + (1 - btnIn) * 60 * k)
            c.scale(pulse, pulse, bw / 2, 0f)
            p.color = Color.WHITE; p.alpha = (255 * btnIn).toInt()
            c.drawRoundRect(RectF(0f, -ctaH / 2, bw, ctaH / 2), ctaH / 2, ctaH / 2, p)
            p.color = if (act.second) Color.rgb(0x25, 0xD3, 0x66) else Color.rgb(0xFF, 0x3D, 0x8B); p.alpha = (255 * btnIn).toInt()
            c.drawCircle(56 * k, 0f, 22 * k, p)
            p.alpha = 255
            tp.alpha = (255 * btnIn).toInt()
            c.drawText(label, 100 * k, 15 * k, tp)
            tp.alpha = 255
            c.restore()
        }

        mark(c, W, H, s)
    }

    /** "Made with Vegasa Ads" on the Free plan: small, bottom right, with a soft shadow so it reads on any design. */
    fun mark(c: Canvas, W: Int, H: Int, s: AppState, dark: Boolean = false) {
        if (s.plan != "free") return
        val k = W / 1080f
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.typeface = face(700); tp.textSize = 28 * k
        if (dark) tp.color = Color.argb(150, 0, 0, 0)
        else { tp.color = Color.argb(225, 255, 255, 255); tp.setShadowLayer(8 * k, 0f, 2 * k, Color.argb(140, 0, 0, 0)) }
        tp.textAlign = Paint.Align.RIGHT
        c.drawText("Made with Vegasa Ads", W - 46 * k, H - 44 * k, tp)
    }

    @Suppress("DEPRECATION")
    private fun staticLayout(text: String, tp: TextPaint, width: Int): StaticLayout =
        if (Build.VERSION.SDK_INT >= 23) StaticLayout.Builder.obtain(text, 0, text.length, tp, width)
            .setLineSpacing(0f, 0.95f).setIncludePad(false).build()
        else StaticLayout(text, tp, width, Layout.Alignment.ALIGN_NORMAL, 0.95f, 0f, false)

    internal fun ellipsize(s: String, p: Paint, w: Float): String {
        if (p.measureText(s) <= w) return s
        var e = s
        while (e.isNotEmpty() && p.measureText("$e…") > w) e = e.dropLast(1)
        return "$e…"
    }

    internal fun ease(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)
    internal fun springIn(x: Float): Float {
        if (x <= 0f) return 0f
        val c = 1.70158f * 1.4f
        val y = x - 1f
        return 1f + (c + 1) * y * y * y + c * y * y
    }

    fun lighten(c: Int, f: Float) = Color.rgb(
        (Color.red(c) + (255 - Color.red(c)) * f).toInt(),
        (Color.green(c) + (255 - Color.green(c)) * f).toInt(),
        (Color.blue(c) + (255 - Color.blue(c)) * f).toInt())

    fun darken(c: Int, f: Float) = Color.rgb(
        (Color.red(c) * (1 - f)).toInt(), (Color.green(c) * (1 - f)).toInt(), (Color.blue(c) * (1 - f)).toInt())

    fun fit(b: Bitmap, maxSide: Int): Bitmap {
        val s = min(1f, maxSide / max(b.width, b.height).toFloat())
        return if (s >= 1f) b else Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true)
    }
}
