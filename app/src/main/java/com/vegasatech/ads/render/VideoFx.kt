package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.text.TextPaint
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Scene changes and the end card for story videos. Timings follow film-editing habits:
 * fast moves that settle softly, nothing moving at an even speed, the important words left still long enough to read.
 */
object VideoFx {
    private fun clamp(x: Float) = x.coerceIn(0f, 1f)
    private fun easeOut(x: Float) = 1f - (1f - clamp(x)).let { it * it * it }

    /** Fast swipe to the next scene: speeds up, blurs with the speed, lands exactly at the end ([u] 0..1). */
    fun whip(c: Canvas, cur: Bitmap, next: Bitmap, mc: Canvas, mix: Bitmap, u: Float, frames: Float) {
        fun pos(x: Float) = (1 - cos(PI * clamp(x))).toFloat() / 2f   // slow, fast, slow
        val w = cur.width.toFloat()
        val x = w * pos(u)
        val step = w * (pos(u) - pos(u - 1f / frames.coerceAtLeast(1f)))   // how far it moved this frame
        mc.drawColor(Color.BLACK)
        val p = Paint(Paint.FILTER_BITMAP_FLAG)
        // motion blur: a few fainter copies along the move
        val copies = if (step > 8f) 4 else 1
        for (i in copies - 1 downTo 0) {
            val back = step * i / copies
            p.alpha = if (i == 0) 255 else (110 / (i + 1))
            mc.drawBitmap(cur, -x + back, 0f, p)
            mc.drawBitmap(next, w - x + back, 0f, p)
        }
        c.drawBitmap(mix, 0f, 0f, null)
    }

    /** Warm light sweeps across and hides the change at its brightest moment ([strength] 0..1). */
    fun warmLight(c: Canvas, cur: Bitmap, next: Bitmap, u: Float, strength: Float) {
        if (u >= 0.5f) c.drawBitmap(next, 0f, 0f, null) // the cut, hidden in the light
        val i = (sin(PI * clamp(u)).toFloat()).let { it * it } * strength
        if (i <= 0.01f) return
        val w = cur.width.toFloat(); val h = cur.height.toFloat()
        val cx = w * (1.1f - 0.9f * u); val cy = h * (-0.1f + 0.7f * u)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) }
        listOf(1.05f to Color.rgb(255, 90, 31), 0.72f to Color.rgb(255, 179, 71), 0.42f to Color.rgb(255, 232, 190)).forEach { (r, col) ->
            val rad = w * r
            val a = (235 * i).toInt().coerceIn(0, 255)
            p.shader = RadialGradient(cx, cy, rad, intArrayOf(Color.argb(a, Color.red(col), Color.green(col), Color.blue(col)), Color.argb(0, Color.red(col), Color.green(col), Color.blue(col))),
                null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
        }
    }

    /** Calm music: the next scene fades in under a little warm light. */
    fun softChange(c: Canvas, cur: Bitmap, next: Bitmap, mc: Canvas, mix: Bitmap, u: Float, fadePaint: Paint) {
        fadePaint.alpha = (255 * clamp(u)).toInt()
        c.drawBitmap(next, 0f, 0f, fadePaint)
        warmLightOnly(c, cur.width.toFloat(), cur.height.toFloat(), u, 0.45f)
    }

    private fun warmLightOnly(c: Canvas, w: Float, h: Float, u: Float, strength: Float) {
        val i = sin(PI * clamp(u)).toFloat() * strength
        if (i <= 0.01f) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN) }
        p.shader = RadialGradient(w * (1f - 0.6f * u), h * 0.2f, w, intArrayOf(Color.argb((200 * i).toInt(), 255, 170, 80), Color.argb(0, 255, 170, 80)), null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
    }

    /** The end card's background: the last scene, softly blurred and darkened. */
    fun endBackground(last: Bitmap): Bitmap {
        val small = Bitmap.createScaledBitmap(last, (last.width / 14).coerceAtLeast(1), (last.height / 14).coerceAtLeast(1), true)
        val tiny = Bitmap.createScaledBitmap(small, (small.width / 2).coerceAtLeast(1), (small.height / 2).coerceAtLeast(1), true)
        val back = Bitmap.createScaledBitmap(tiny, small.width, small.height, true)
        val big = Bitmap.createScaledBitmap(back, last.width, last.height, true)
        small.recycle(); tiny.recycle(); back.recycle()
        Canvas(big).drawColor(Color.argb(140, 0, 0, 0))
        return big
    }

    /**
     * End card, [t] seconds in: the last scene blurs away, the logo pops, the shop's name slides in letter by letter,
     * then the WhatsApp (or call/visit) button and the town. It holds still at the end so people can read it.
     */
    fun endCard(c: Canvas, W: Int, H: Int, ad: Ad, s: AppState, t: Float, last: Bitmap, bg: Bitmap) {
        val k = W / 1080f
        c.drawBitmap(bg, 0f, 0f, null)
        val sharp = clamp(1f - t / 0.35f)
        if (sharp > 0f) c.drawBitmap(last, 0f, 0f, Paint().apply { alpha = (255 * sharp).toInt() })
        val b = s.brand
        var y = H * 0.42f
        // logo
        // the brand kit switch: with "Shop name and logo" off, the end card shows only the button and the town
        val logo = if (b.badge) AdRenderer.photo(b.logo, 400) else null
        if (logo != null) {
            val p = clamp((t - 0.15f) / 0.35f)
            if (p > 0f) {
                val sc = AdRenderer.springIn(p); val r = 90 * k
                c.save(); c.translate(W / 2f, y - 150 * k); c.scale(sc, sc)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                paint.color = Color.WHITE; c.drawCircle(0f, 0f, r + 6 * k, paint)
                c.clipPath(Path().apply { addCircle(0f, 0f, r, Path.Direction.CW) })
                c.drawBitmap(logo, null, RectF(-r, -r, r, r), paint)
                c.restore()
            }
        }
        // name, letter by letter
        val name = if (b.badge) b.name.trim().take(28) else ""
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.typeface = AdRenderer.face(800); tp.color = Color.WHITE
        tp.textSize = 92 * k
        while (tp.measureText(name) > W - 120 * k && tp.textSize > 46 * k) tp.textSize *= 0.92f
        tp.setShadowLayer(18 * k, 0f, 6 * k, Color.argb(120, 0, 0, 0))
        var x = (W - tp.measureText(name)) / 2f
        name.forEachIndexed { i, ch ->
            val p = clamp((t - 0.2f - i * 0.035f) / 0.45f)
            val e = 1f - (1f - p).let { it * it * it * it * it }
            val cw = tp.measureText(ch.toString())
            if (p > 0f) { tp.alpha = (255 * e).toInt(); c.drawText(ch.toString(), x + (1 - e) * 40 * k, y, tp) }
            x += cw
        }
        tp.clearShadowLayer(); tp.alpha = 255
        // button
        val act = ad.action(b)
        val bp = clamp((t - 0.75f) / 0.5f)
        if (act != null && bp > 0f) {
            val e = easeOut(bp)
            tp.typeface = AdRenderer.face(700); tp.textSize = 46 * k
            val label = AdRenderer.ellipsize(act.first, tp, W - 260 * k)
            val bw = tp.measureText(label) + 130 * k; val bh = 120 * k
            val sc = 0.85f + 0.15f * e
            c.save(); c.translate(W / 2f, y + 150 * k + (1 - e) * 24 * k); c.scale(sc, sc)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = if (act.second) Color.rgb(0x25, 0xD3, 0x66) else Color.WHITE; p.alpha = (255 * e).toInt()
            c.drawRoundRect(RectF(-bw / 2, -bh / 2, bw / 2, bh / 2), bh / 2, bh / 2, p)
            tp.color = if (act.second) Color.WHITE else Color.rgb(0x15, 0x13, 0x1C); tp.alpha = (255 * e).toInt()
            tp.textAlign = Paint.Align.CENTER
            c.drawText(label, 0f, 16 * k, tp)
            tp.textAlign = Paint.Align.LEFT
            c.restore()
        }
        // town
        val town = listOf(b.area, b.city).filter { it.isNotBlank() }.joinToString(", ")
        val cp = clamp((t - 1.0f) / 0.5f)
        if (town.isNotBlank() && cp > 0f) {
            tp.typeface = AdRenderer.face(500); tp.textSize = 40 * k; tp.color = Color.argb((230 * easeOut(cp)).toInt(), 235, 230, 245)
            tp.textAlign = Paint.Align.CENTER
            c.drawText(AdRenderer.ellipsize(town, tp, W - 140 * k), W / 2f, y + 290 * k, tp)
            tp.textAlign = Paint.Align.LEFT
        }
        AdRenderer.mark(c, W, H, s)
    }

    @Suppress("unused") private fun decay(t: Float, tau: Float) = exp(-t / tau)
}
