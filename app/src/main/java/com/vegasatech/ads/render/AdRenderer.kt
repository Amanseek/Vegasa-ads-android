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

    fun photo(path: String, maxSide: Int = 1600): Bitmap? {
        if (path.isEmpty()) return null
        val key = "$path@$maxSide"
        cache.get(key)?.let { return it }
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

    private fun face(weight: Int): Typeface =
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
            val zoom = if (anim) 1f + 0.10f * ease(z) else 1f
            val sc = max(W / photo.width.toFloat(), H / photo.height.toFloat()) * zoom
            val iw = photo.width * sc; val ih = photo.height * sc
            val dx = if (anim) -W * 0.03f * z else 0f
            p.alpha = 235
            c.drawBitmap(photo, null, RectF((W - iw) / 2 + dx, (H - ih) / 2, (W + iw) / 2 + dx, (H + ih) / 2), p)
            p.alpha = 255
            p.shader = LinearGradient(0f, H * 0.3f, 0f, H.toFloat(), Color.argb(0, 10, 6, 30), Color.argb(217, 10, 6, 30), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
            p.shader = null
        } else {
            p.color = Color.argb(20, 255, 255, 255)
            val drift = if (anim) 60 * k * z else 0f
            c.drawCircle(W * 0.85f - drift, H * 0.18f + drift, 260 * k, p)
            c.drawCircle(W * 0.10f + drift, H * 0.55f, 180 * k, p)
            c.drawCircle(W * 0.70f, H * 0.62f - drift, 110 * k, p)
        }

        // Header: logo + business name
        var lx = 70 * k
        photo(s.brand.logo, 400)?.let { lg ->
            c.save()
            val path = Path().apply { addCircle(118 * k, 100 * k, 48 * k, Path.Direction.CW) }
            c.clipPath(path)
            c.drawBitmap(lg, null, RectF(70 * k, 52 * k, 166 * k, 148 * k), p)
            c.restore()
            lx = 190 * k
        }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.color = Color.WHITE; tp.typeface = face(800); tp.textSize = 42 * k
        val name = (s.brand.name.ifBlank { "Your Business" }).uppercase().take(26)
        c.drawText(ellipsize(name, tp, W - lx - 60 * k), lx, 116 * k, tp)

        // Sticker / badge
        if (ad.badge.isNotBlank()) {
            val pop = if (anim) springIn(((t - 0.12f) / 0.18f).coerceIn(0f, 1f)) else 1f
            if (pop > 0f) {
                c.save()
                c.translate(W - 210 * k, 260 * k)
                c.rotate(7f)
                c.scale(pop, pop)
                tp.typeface = face(900); tp.textSize = 52 * k
                val bw = max(240 * k, tp.measureText(ad.badge) + 70 * k)
                p.color = Color.rgb(0xFF, 0xD5, 0x4F)
                p.setShadowLayer(18 * k, 0f, 8 * k, Color.argb(70, 0, 0, 0))
                c.drawRoundRect(RectF(-bw / 2, -55 * k, bw / 2, 55 * k), 26 * k, 26 * k, p)
                p.clearShadowLayer()
                tp.color = Color.rgb(0x4A, 0x2C, 0x00); tp.textAlign = Paint.Align.CENTER
                c.drawText(ad.badge, 0f, 18 * k, tp)
                tp.textAlign = Paint.Align.LEFT
                c.restore()
            }
        }

        // Big line (title), wraps up to 3 lines and shrinks if still too long
        val titleIn = if (anim) ease(((t - 0.02f) / 0.2f).coerceIn(0f, 1f)) else 1f
        tp.color = Color.WHITE; tp.typeface = face(900)
        val maxW = (W - 140 * k).toInt()
        var fs = 118 * k * ad.size
        val maxLines = if (H < W * 1.1f) 2 else 3
        var layout: StaticLayout
        while (true) {
            tp.textSize = fs
            layout = staticLayout(ad.title.ifBlank { " " }, tp, maxW)
            if (layout.lineCount <= maxLines || fs < 50 * k) break
            fs *= 0.9f
        }
        val bottomBlock = H - 430 * k
        val top = bottomBlock - layout.height + fs * 0.25f
        c.save()
        c.translate(70 * k + (1 - titleIn) * -80 * k, top + (1 - titleIn) * 40 * k)
        tp.alpha = (255 * titleIn).toInt()
        tp.setShadowLayer(20 * k, 0f, 6 * k, Color.argb(64, 0, 0, 0))
        layout.draw(c)
        tp.clearShadowLayer()
        c.restore()
        tp.alpha = 255

        // Small line + city
        val subIn = if (anim) ease(((t - 0.18f) / 0.2f).coerceIn(0f, 1f)) else 1f
        tp.typeface = face(600); tp.textSize = 46 * k
        tp.color = Color.argb((235 * subIn).toInt(), 255, 255, 255)
        val sub = ad.sub + if (s.brand.city.isNotBlank()) " · " + s.brand.city else ""
        c.drawText(ellipsize(sub, tp, W - 140 * k), 70 * k, H - 340 * k + (1 - subIn) * 30 * k, tp)

        // WhatsApp button (gentle pulse in video)
        val pulse = if (anim) 1f + 0.03f * kotlin.math.sin(z * 6.283f * 5).toFloat() * (if (t > 0.6f) 1f else 0f) else 1f
        val btnIn = if (anim) ease(((t - 0.3f) / 0.2f).coerceIn(0f, 1f)) else 1f
        if (btnIn > 0f) {
            c.save()
            val cx = W / 2f; val cy = H - 210 * k
            c.translate(cx, cy + (1 - btnIn) * 60 * k); c.scale(pulse, pulse)
            p.color = Color.rgb(0x25, 0xD3, 0x66); p.alpha = (255 * btnIn).toInt()
            c.drawRoundRect(RectF(-(W - 140 * k) / 2, -60 * k, (W - 140 * k) / 2, 60 * k), 32 * k, 32 * k, p)
            p.alpha = 255
            tp.typeface = face(900); tp.textSize = 50 * k; tp.color = Color.rgb(0x06, 0x3B, 0x1E)
            tp.textAlign = Paint.Align.CENTER
            val label = if (s.brand.phone.isNotBlank()) "WhatsApp " + s.brand.phone else "Order on WhatsApp"
            c.drawText(ellipsize(label, tp, W - 200 * k), 0f, 18 * k, tp)
            tp.textAlign = Paint.Align.LEFT
            c.restore()
        }

        // Free plan mark
        if (s.plan == "free") {
            tp.typeface = face(700); tp.textSize = 30 * k; tp.color = Color.argb(217, 255, 255, 255)
            tp.textAlign = Paint.Align.RIGHT
            c.drawText("Made with Vegasa Ads", W - 50 * k, H - 60 * k, tp)
            tp.textAlign = Paint.Align.LEFT
        }
    }

    @Suppress("DEPRECATION")
    private fun staticLayout(text: String, tp: TextPaint, width: Int): StaticLayout =
        if (Build.VERSION.SDK_INT >= 23) StaticLayout.Builder.obtain(text, 0, text.length, tp, width)
            .setLineSpacing(0f, 0.95f).setIncludePad(false).build()
        else StaticLayout(text, tp, width, Layout.Alignment.ALIGN_NORMAL, 0.95f, 0f, false)

    private fun ellipsize(s: String, p: Paint, w: Float): String {
        if (p.measureText(s) <= w) return s
        var e = s
        while (e.isNotEmpty() && p.measureText("$e…") > w) e = e.dropLast(1)
        return "$e…"
    }

    private fun ease(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)
    private fun springIn(x: Float): Float {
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
