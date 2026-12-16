package com.vegasatech.ads.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.util.LruCache
import androidx.palette.graphics.Palette
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import kotlin.math.max

/*
 * The AI's text designs. For each ad the AI picks a look (bold, elegant, festive, fun, clean, neon, stamp, hand),
 * one word to show in colour, and whether the words sit at the top or the bottom (so they don't cover the product).
 * The colour for that word comes from the photo, so it always matches. Real letters are drawn here (never by an
 * image AI), so Hindi, Punjabi and prices are always spelled right. Designed on a 1080-wide canvas and scaled.
 */
object TextLooks {
    data class Look(val key: String, val name: String)
    val ALL = listOf(
        Look("bold", "Bold"), Look("elegant", "Elegant"), Look("festive", "Festive"), Look("fun", "Fun"),
        Look("clean", "Clean"), Look("neon", "Neon"), Look("stamp", "Stamp"), Look("hand", "Handwritten"),
    )
    fun name(key: String) = ALL.firstOrNull { it.key == key }?.name ?: "Classic"

    private val PRICE = Regex("₹\\s?\\d[\\d,]*(\\s?/-)?")
    private val accents = LruCache<String, Int>(40)

    /** A bright colour from the photo for the highlighted word (or [fallback] without a photo). */
    private fun accent(path: String, fallback: Int): Int {
        if (path.isBlank()) return fallback
        accents.get(path)?.let { return it }
        val b = AdRenderer.photo(path, 300) ?: return fallback
        val p = Palette.from(b).generate()
        val c = p.lightVibrantSwatch?.rgb ?: p.vibrantSwatch?.rgb ?: fallback
        val hsv = FloatArray(3); Color.colorToHSV(c, hsv); hsv[1] = max(hsv[1], 0.55f); hsv[2] = max(hsv[2], 0.92f)
        val out = Color.HSVToColor(hsv)
        accents.put(path, out); return out
    }

    private fun tf(family: String, style: Int) = Typeface.create(family, style)

    /** The big line with [hl] in [hlColor]. */
    private fun spanned(text: String, hl: String, hlColor: Int): CharSequence {
        val sp = SpannableString(text)
        if (hl.isNotBlank()) {
            val i = text.lowercase().indexOf(hl.lowercase())
            if (i >= 0) sp.setSpan(ForegroundColorSpan(hlColor), i, i + hl.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return sp
    }

    private fun layout(text: CharSequence, tp: TextPaint, w: Int, align: Layout.Alignment, spacing: Float = 0.95f): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, tp, w).setAlignment(align).setLineSpacing(0f, spacing).setIncludePad(false).build()

    /** Shrinks the size until the text fits in [maxLines]. */
    private fun fit(text: CharSequence, tp: TextPaint, w: Int, start: Float, minSize: Float, maxLines: Int, align: Layout.Alignment): StaticLayout {
        var fs = start
        while (true) {
            tp.textSize = fs
            val l = layout(text, tp, w, align)
            if (l.lineCount <= maxLines || fs < minSize) return l
            fs *= 0.9f
        }
    }

    /**
     * Draws the sticker, big line and small line in the ad's look, between [top] and [bottom]
     * (bottom = just above the action button). [t] < 0 = still picture; 0..1 animates for video.
     */
    fun draw(c: Canvas, W: Int, H: Int, ad: Ad, s: AppState, t: Float, top: Float, bottom: Float) {
        val k = W / 1080f
        val anim = t >= 0f
        val inT = if (anim) AdRenderer.ease(((t - 0.02f) / 0.22f).coerceIn(0f, 1f)) else 1f
        val inS = if (anim) AdRenderer.ease(((t - 0.18f) / 0.22f).coerceIn(0f, 1f)) else 1f
        val pop = if (anim) AdRenderer.springIn(((t - 0.12f) / 0.18f).coerceIn(0f, 1f)) else 1f
        val look = ad.look
        val atTop = ad.pos == "top"
        val centred = look == "elegant" || look == "festive"
        val align = if (centred) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        val left = 70 * k
        val w = (W - 140 * k).toInt()
        val maxLines = if (H < W * 1.1f) 2 else 3
        val tall = H > W * 1.4f

        // The price gets its own tag in the bold and fun looks
        val priceTag = if (look == "bold" || look == "fun") PRICE.find(ad.title)?.value?.trim() else null
        var title = ad.title.ifBlank { " " }
        if (priceTag != null) title = title.replace(priceTag, "").trim().trim(',', '-', '·', '|', ':').trim().ifBlank { title }
        if (look == "bold") title = title.uppercase()

        val gold = Color.rgb(0xFF, 0xE0, 0x8A)
        val acc = accent(ad.bg, when (look) { "neon" -> Color.rgb(0x4F, 0xF0, 0xFF); "festive", "elegant" -> Color.WHITE; else -> Color.rgb(0xFF, 0xE1, 0x4D) })
        val hlColor = when (look) { "elegant", "festive" -> Color.WHITE; "neon" -> Color.rgb(0x4F, 0xF0, 0xFF); else -> acc }
        val ink = when (look) { "elegant" -> Color.rgb(0xFF, 0xE2, 0xA6); "festive" -> gold; else -> Color.WHITE }

        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.color = ink
        tp.typeface = when (look) {
            "elegant" -> tf("serif", Typeface.BOLD_ITALIC)
            "hand" -> tf("cursive", Typeface.BOLD)
            "clean" -> AdRenderer.face(600)
            "neon", "festive" -> AdRenderer.face(800)
            else -> AdRenderer.face(900)
        }
        val big = when (look) { "fun" -> 140f; "hand" -> 135f; "clean" -> 96f; "elegant" -> 112f; "stamp" -> 104f; else -> 120f } * k * ad.size
        val lay = fit(spanned(title, if (look == "bold") ad.hl.uppercase() else ad.hl, hlColor), tp, if (priceTag != null && look == "fun") w - (230 * k).toInt() else w,
            big, 50 * k, maxLines, align)
        val fsTitle = tp.textSize

        // Small line
        val sp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        sp.typeface = when (look) { "elegant" -> AdRenderer.face(600); "hand" -> tf("cursive", Typeface.NORMAL); "clean" -> AdRenderer.face(400); else -> AdRenderer.face(600) }
        sp.textSize = when (look) { "elegant" -> 34f; "hand" -> 52f; else -> 46f } * k
        if (look == "elegant") sp.letterSpacing = 0.18f
        sp.color = if (look == "elegant" || look == "festive") gold else Color.argb(240, 255, 255, 255)
        val subText = AdRenderer.withCity(ad.sub, s.brand.city).let { if (look == "elegant") it.uppercase() else it }
        val subLay = if (subText.isBlank()) null else layout(subText, sp, w, align, 1.05f).let { l -> if (l.lineCount > 2) layout(subText.take(60) + "…", sp, w, align, 1.05f) else l }
        val subBox = look == "festive" && subLay != null
        val subH = (subLay?.height?.toFloat() ?: 0f) + if (subBox) 44 * k else 0f

        // Sticker
        val badge = when {
            look == "festive" -> (ad.badge.ifBlank { ad.season.takeIf { it.isNotBlank() && it != "none" }?.uppercase().orEmpty() }).let { if (it.isBlank()) "" else "✦  $it  ✦" }
            else -> ad.badge
        }
        val bp = TextPaint(Paint.ANTI_ALIAS_FLAG); bp.typeface = AdRenderer.face(900)
        bp.textSize = (if (look == "festive" || look == "elegant") 34f else 42f) * k
        if (look == "festive" || look == "elegant") bp.letterSpacing = 0.15f
        val badgeH = if (badge.isBlank()) 0f else if (look == "festive" || look == "elegant") 50 * k else 76 * k

        val gap1 = 26 * k; val gap2 = if (look == "elegant") 18 * k else 26 * k
        val tagH = if (priceTag != null && look == "bold") 110 * k else 0f
        val block = badgeH + (if (badgeH > 0) gap1 else 0f) + lay.height + tagH + (if (subH > 0) gap2 else 0f) + subH
        var y = if (atTop) top + (if (tall) 40 * k else 10 * k) else bottom - block
        y = max(y, top)

        // A soft shade behind the words when they sit at the top of a photo, so they always read
        if (atTop && ad.bg.isNotBlank()) {
            val shade = Paint(Paint.ANTI_ALIAS_FLAG)
            shade.shader = android.graphics.LinearGradient(0f, 0f, 0f, y + block + 140 * k, intArrayOf(Color.argb(190, 0, 0, 0), Color.argb(120, 0, 0, 0), Color.argb(0, 0, 0, 0)),
                floatArrayOf(0f, 0.6f, 1f), android.graphics.Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, W.toFloat(), y + block + 140 * k, shade)
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Sticker
        if (badge.isNotBlank() && pop > 0f) {
            val bw = bp.measureText(badge) + 44 * k
            val cx = if (centred) W / 2f else left + bw / 2
            val cy = y + badgeH / 2
            c.save(); c.translate(cx, cy); c.scale(pop, pop)
            bp.textAlign = Paint.Align.CENTER
            when (look) {
                "festive", "elegant" -> { bp.color = gold; c.drawText(badge, 0f, 12 * k, bp) }
                "neon" -> {
                    p.style = Paint.Style.STROKE; p.strokeWidth = 4 * k; p.color = Color.rgb(0xFF, 0x3D, 0x8B)
                    p.setShadowLayer(18 * k, 0f, 0f, Color.rgb(0xFF, 0x3D, 0x8B))
                    c.drawRoundRect(RectF(-bw / 2, -badgeH / 2, bw / 2, badgeH / 2), 38 * k, 38 * k, p)
                    p.clearShadowLayer(); p.style = Paint.Style.FILL
                    bp.color = Color.WHITE; c.drawText(badge, 0f, 15 * k, bp)
                }
                "clean" -> {
                    p.style = Paint.Style.STROKE; p.strokeWidth = 3 * k; p.color = Color.argb(200, 255, 255, 255)
                    c.drawRoundRect(RectF(-bw / 2, -badgeH / 2, bw / 2, badgeH / 2), 38 * k, 38 * k, p); p.style = Paint.Style.FILL
                    bp.color = Color.WHITE; c.drawText(badge, 0f, 15 * k, bp)
                }
                else -> {
                    p.color = if (look == "fun") acc else Color.rgb(0xFF, 0x3D, 0x8B)
                    if (look == "fun") c.rotate(-4f)
                    c.drawRoundRect(RectF(-bw / 2, -badgeH / 2, bw / 2, badgeH / 2), 16 * k, 16 * k, p)
                    bp.color = if (look == "fun") Color.rgb(0x1A, 0x12, 0x08) else Color.WHITE
                    c.drawText(badge, 0f, 15 * k, bp)
                }
            }
            c.restore()
            y += badgeH + gap1
        } else if (badge.isNotBlank()) y += badgeH + gap1

        // 2. Big line
        tp.textSize = fsTitle
        val dx = if (anim) (1 - inT) * (if (centred) 0f else -80 * k) else 0f
        val dy = if (anim) (1 - inT) * 40 * k else 0f
        tp.alpha = (255 * inT).toInt()
        c.save(); c.translate(left + dx, y + dy)
        when (look) {
            "stamp" -> {
                // a solid colour block behind each line
                p.color = Color.rgb(0xFF, 0x3D, 0x8B); p.alpha = (255 * inT).toInt()
                for (i in 0 until lay.lineCount) {
                    val l0 = lay.getLineLeft(i); val r0 = lay.getLineRight(i)
                    c.drawRect(RectF(l0 - 22 * k, lay.getLineTop(i) - 8 * k, r0 + 22 * k, lay.getLineBottom(i) + 10 * k), p)
                }
                p.alpha = 255
            }
            "neon" -> tp.setShadowLayer(26 * k, 0f, 0f, Color.rgb(0xFF, 0x3D, 0x8B))
            "fun" -> tp.setShadowLayer(0.1f, 0f, 9 * k, Color.argb(200, 0x7A, 0x22, 0x08))
            else -> tp.setShadowLayer(20 * k, 0f, 6 * k, Color.argb(80, 0, 0, 0))
        }
        lay.draw(c)
        if (look == "neon") { tp.setShadowLayer(8 * k, 0f, 0f, Color.WHITE); lay.draw(c) }
        tp.clearShadowLayer()
        c.restore()
        tp.alpha = 255
        y += lay.height

        // Price tag (bold: a tilted white tag under the big line; fun: a round badge on the right)
        if (priceTag != null) {
            val pp = TextPaint(Paint.ANTI_ALIAS_FLAG); pp.typeface = AdRenderer.face(900); pp.textAlign = Paint.Align.CENTER
            val tagPop = if (anim) AdRenderer.springIn(((t - 0.2f) / 0.2f).coerceIn(0f, 1f)) else 1f
            if (look == "bold") {
                pp.textSize = 72 * k
                val tw = pp.measureText(priceTag) + 60 * k
                c.save(); c.translate(left + tw / 2, y + 20 * k + 45 * k); c.rotate(-4f); c.scale(tagPop, tagPop)
                p.color = Color.WHITE; c.drawRoundRect(RectF(-tw / 2, -45 * k, tw / 2, 45 * k), 16 * k, 16 * k, p)
                pp.color = Color.rgb(0x1A, 0x12, 0x20); c.drawText(priceTag, 0f, 25 * k, pp)
                c.restore()
                y += tagH
            } else {
                pp.textSize = (if (priceTag.length > 5) 50f else 62f) * k
                val r = 105 * k
                val cx = W - 70 * k - r; val cy = y - lay.height / 2f
                c.save(); c.translate(cx, cy); c.rotate(8f); c.scale(tagPop, tagPop)
                p.color = Color.rgb(0x16, 0xA3, 0x4A); c.drawCircle(0f, 0f, r, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 5 * k; p.color = Color.WHITE; c.drawCircle(0f, 0f, r - 12 * k, p); p.style = Paint.Style.FILL
                pp.color = Color.WHITE; c.drawText(priceTag, 0f, pp.textSize * 0.35f, pp)
                c.restore()
            }
        }

        // 3. Small line
        if (subLay != null) {
            y += gap2
            sp.alpha = (sp.alpha * inS).toInt()
            c.save(); c.translate(left, y + (1 - inS) * 30 * k)
            if (subBox) {
                val lw = (0 until subLay.lineCount).maxOf { subLay.getLineWidth(it) }
                val x0 = (w - lw) / 2 - 30 * k; val x1 = (w + lw) / 2 + 30 * k
                p.style = Paint.Style.STROKE; p.strokeWidth = 3 * k; p.color = gold; p.alpha = (255 * inS).toInt()
                p.pathEffect = DashPathEffect(floatArrayOf(14 * k, 10 * k), 0f)
                c.drawRoundRect(RectF(x0, 0f, x1, subLay.height + 44 * k), 22 * k, 22 * k, p)
                p.pathEffect = null; p.style = Paint.Style.FILL; p.alpha = 255
                c.translate(0f, 22 * k)
            }
            if (look == "neon") sp.setShadowLayer(14 * k, 0f, 0f, Color.rgb(0x4F, 0xF0, 0xFF))
            else sp.setShadowLayer(12 * k, 0f, 4 * k, Color.argb(70, 0, 0, 0))
            subLay.draw(c)
            c.restore()
        }
    }

}
