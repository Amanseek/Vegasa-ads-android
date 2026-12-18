package com.vegasatech.ads.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.LruCache
import androidx.palette.graphics.Palette
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import org.json.JSONObject
import kotlin.math.max

/*
 * The words on an ad, designed by the AI and drawn here with real fonts.
 *
 * For every video scene the AI decides: the font (heavy, modern, friendly, elegant, script), the size, where the words
 * sit (top, middle or bottom, so they don't cover the product), left or centre, ONE word to make stand out and how
 * (a colour, a highlighter box, a white price stamp, a glow), and how the words come in (word by word, typed, sliding,
 * stamping in). The colour comes from the photo. Posts get the same engine from their "look".
 *
 * The letters are always drawn by the app (never painted by an image AI), so Hindi, Punjabi and prices are spelled right.
 * Designed on a 1080-wide canvas and scaled; on tall videos the words stay in the middle area that Status and Reels
 * don't cover.
 */
object TextLooks {
    data class Look(val key: String, val name: String)
    val ALL = listOf(
        Look("bold", "Bold"), Look("elegant", "Elegant"), Look("festive", "Festive"), Look("fun", "Fun"),
        Look("clean", "Clean"), Look("neon", "Neon"), Look("stamp", "Stamp"), Look("hand", "Handwritten"),
    )
    fun name(key: String) = ALL.firstOrNull { it.key == key }?.name ?: "Classic"
    /** The font a look uses (when the owner picks a look, every scene takes its font). */
    fun fontOf(look: String) = when (look) { "elegant" -> "elegant"; "hand" -> "script"; "clean" -> "modern"; "fun", "festive" -> "friendly"; else -> "heavy" }

    /** One scene's design. */
    data class D(val font: String, val size: String, val pos: String, val align: String, val hl: String, val mark: String, val anim: String)

    private val PRICE = Regex("₹\\s?\\d[\\d,]*(\\s?/-)?")

    private fun design(ad: Ad): D {
        val o = runCatching { if (ad.td.isNotBlank()) JSONObject(ad.td) else null }.getOrNull()
        val look = ad.look
        // Without the AI's scene design, the look decides (posts, older ads)
        val price = PRICE.find(ad.title)?.value?.trim()
        val dflt = when (look) {
            "elegant" -> D("elegant", "l", "", "center", ad.hl, "color", "type")
            "festive" -> D("friendly", "l", "", "center", ad.hl, "color", "pop")
            "fun" -> D("friendly", "xl", "", "left", price ?: ad.hl, if (price != null) "stamp" else "color", "pop")
            "clean" -> D("modern", "m", "", "left", ad.hl, "color", "type")
            "neon" -> D("heavy", "l", "", "center", ad.hl, "glow", "pop")
            "stamp" -> D("heavy", "l", "", "left", ad.hl, "color", "slide")
            "hand" -> D("script", "l", "", "left", ad.hl, "color", "type")
            else -> D("heavy", "l", "", "left", price ?: ad.hl, if (price != null) "stamp" else "color", "pop")
        }
        if (o == null) return dflt.copy(pos = ad.pos.ifBlank { "bottom" })
        fun g(k: String, d: String) = o.optString(k).ifBlank { d }
        // A look the owner picked sets the font for every scene; otherwise the AI's font
        return D(if (look.isNotBlank() && o.optBoolean("own")) fontOf(look) else g("font", dflt.font), g("size", "l"), g("pos", "middle"),
            g("align", dflt.align), o.optString("hl"), g("mark", dflt.mark), g("anim", "pop"))
    }

    // ---- Fonts (in assets/fonts; free Google fonts) ----
    private val faces = HashMap<String, Typeface>()
    private fun asset(file: String, wght: Int? = null): Typeface = faces.getOrPut(file + wght) {
        runCatching {
            val b = Typeface.Builder(Photos.context().assets, "fonts/$file")
            if (wght != null) b.setFontVariationSettings("'wght' $wght")
            b.build()
        }.getOrNull() ?: Typeface.DEFAULT_BOLD
    }
    private val DEVANAGARI = Regex("[\\u0900-\\u097F]")
    private val GURMUKHI = Regex("[\\u0A00-\\u0A7F]")
    /** The typeface for [font]; Hindi and Punjabi letters always get a font that has them. */
    /** Bengali, Gujarati, Odia, Tamil, Telugu, Kannada, Malayalam: the phone's own font for those letters (every Android phone has them). */
    private val OTHER_INDIAN = Regex("[\\u0980-\\u09FF\\u0A80-\\u0AFF\\u0B00-\\u0B7F\\u0B80-\\u0BFF\\u0C00-\\u0C7F\\u0C80-\\u0CFF\\u0D00-\\u0D7F]")
    fun typeface(font: String, text: String): Typeface = when {
        OTHER_INDIAN.containsMatchIn(text) -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        GURMUKHI.containsMatchIn(text) -> asset("BalooPaaji2.ttf", 800)
        DEVANAGARI.containsMatchIn(text) -> asset("Baloo2.ttf", 800)
        else -> when (font) {
            "heavy" -> asset("Anton-Regular.ttf")
            "modern" -> asset("Poppins-ExtraBold.ttf")
            "friendly" -> asset("Baloo2.ttf", 800)
            "elegant" -> asset("PlayfairDisplay-Italic.ttf", 700)
            "script" -> asset("KaushanScript-Regular.ttf")
            else -> asset("Poppins-ExtraBold.ttf")
        }
    }
    private fun subFace(text: String): Typeface = when {
        OTHER_INDIAN.containsMatchIn(text) -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        GURMUKHI.containsMatchIn(text) -> asset("BalooPaaji2.ttf", 600)
        DEVANAGARI.containsMatchIn(text) -> asset("Baloo2.ttf", 600)
        else -> asset("Poppins-SemiBold.ttf")
    }

    // ---- Colour from the photo ----
    private val accents = LruCache<String, Int>(40)
    private fun accent(path: String, fallback: Int): Int {
        if (path.isBlank()) return fallback
        accents.get(path)?.let { return it }
        val b = AdRenderer.photo(path, 300) ?: return fallback
        val p = Palette.from(b).generate()
        val c = p.lightVibrantSwatch?.rgb ?: p.vibrantSwatch?.rgb ?: fallback
        val hsv = FloatArray(3); Color.colorToHSV(c, hsv); hsv[1] = max(hsv[1], 0.6f); hsv[2] = max(hsv[2], 0.95f)
        val out = Color.HSVToColor(hsv)
        accents.put(path, out); return out
    }

    private fun layout(text: CharSequence, tp: TextPaint, w: Int, align: Layout.Alignment, spacing: Float): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, tp, w).setAlignment(align).setLineSpacing(0f, spacing).setIncludePad(false).build()

    private fun fit(text: String, tp: TextPaint, w: Int, start: Float, minSize: Float, maxLines: Int, align: Layout.Alignment, spacing: Float): StaticLayout {
        var fs = start
        while (true) {
            tp.textSize = fs
            val l = layout(text, tp, w, align, spacing)
            // never break a word in the middle
            val broken = (0 until l.lineCount).any { i -> val e = l.getLineEnd(i); e in 1 until text.length && text[e - 1].isLetterOrDigit() && text[e].isLetterOrDigit() }
            if ((l.lineCount <= maxLines && !broken) || fs < minSize) return l
            fs *= 0.92f
        }
    }

    private fun clamp(x: Float) = x.coerceIn(0f, 1f)

    /** A marker-pen stroke: thicker in the middle, slightly uneven, rising a little to the right. */
    private fun penLine(c: Canvas, x: Float, y: Float, len: Float, size: Float, color: Int, alpha: Int) {
        if (len < 2f) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; this.color = color }
        listOf(0.11f to 0.45f, 0.08f to 0.75f, 0.05f to 1f).forEachIndexed { j, (wf, af) ->
            p.strokeWidth = size * wf; p.alpha = (alpha * af).toInt()
            val path = android.graphics.Path(); var t = 0f
            path.moveTo(x, y)
            while (t <= len) { path.lineTo(x + t, y - t * 0.04f + kotlin.math.sin(t * 0.08f + j) * size * 0.012f); t += 6f }
            c.drawPath(path, p)
        }
    }

    /**
     * Draws the sticker, the big words and the small line between [top] and [bottom0] (just above the button).
     * [t] < 0 = a still picture (everything shown); 0..1 = the scene's time, for the moving words.
     */
    fun draw(c: Canvas, W: Int, H: Int, ad: Ad, s: AppState, t: Float, top: Float, bottom0: Float) {
        val k = W / 1080f
        val anim = t >= 0f
        val tall = H > W * 1.4f
        val d = design(ad)
        val look = ad.look
        val centred = d.align == "center"
        val align = if (centred) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
        val left = 70 * k
        val w = (W - 140 * k).toInt()
        // on tall videos keep the words above the bottom fifth (Reels and Status put their buttons there)
        val bottom = if (tall) minOf(bottom0, H * 0.80f) else bottom0

        val gold = Color.rgb(0xFF, 0xE0, 0x8A)
        val warm = look == "elegant" || look == "festive" || d.font == "elegant"
        val ink = if (warm) Color.rgb(0xFF, 0xE2, 0xA6) else Color.WHITE
        val acc = accent(ad.bg, if (d.mark == "glow") Color.rgb(0x4F, 0xF0, 0xFF) else Color.rgb(0xFF, 0xE1, 0x4D))
        val hlColor = if (warm && d.mark == "color") Color.WHITE else acc

        // --- Big words ---
        val title = ad.title.trim().ifBlank { " " }.let { if (d.font == "heavy") it.uppercase() else it }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        tp.typeface = typeface(d.font, title)
        tp.color = ink
        val sizeBase = when (d.size) { "xl" -> if (tall) 210f else 160f; "m" -> if (tall) 128f else 104f; else -> if (tall) 165f else 126f }
        val fontScale = when (d.font) { "heavy" -> 1.08f; "script" -> 1.05f; "elegant" -> 0.95f; "modern" -> 0.86f; else -> 1f }
        val spacing = when (d.font) { "friendly" -> 0.9f; "elegant", "modern" -> 0.98f; else -> 1.0f }
        val maxLines = if (tall) 4 else if (H < W * 1.1f) 2 else 3
        val lay = fit(title, tp, w, sizeBase * fontScale * k * ad.size, 54 * k, maxLines, align, spacing)

        // --- Small line ---
        val subText = AdRenderer.withCity(ad.sub, s.brand.city)
        val sp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        sp.typeface = subFace(subText); sp.textSize = (if (tall) 50f else 44f) * k
        sp.color = if (warm) gold else Color.argb(245, 255, 255, 255)
        if (d.font == "elegant") sp.letterSpacing = 0.12f
        val subLay = if (subText.isBlank()) null else layout(subText, sp, w, align, 1.08f).let { l -> if (l.lineCount > 2) layout(subText.take(60) + "…", sp, w, align, 1.08f) else l }

        // --- Sticker ---
        val badge = when {
            look == "festive" -> ad.badge.ifBlank { ad.season.takeIf { it.isNotBlank() && it != "none" }?.uppercase().orEmpty() }.let { if (it.isBlank()) "" else "✦  $it  ✦" }
            else -> ad.badge
        }
        val bp = TextPaint(Paint.ANTI_ALIAS_FLAG); bp.typeface = asset("Poppins-ExtraBold.ttf"); bp.textSize = (if (tall) 46f else 40f) * k
        val badgeH = if (badge.isBlank()) 0f else 84 * k

        val gap1 = 30 * k; val gap2 = 30 * k
        val stampExtra = if (d.mark == "stamp" && d.hl.isNotBlank()) 24 * k else 0f
        val block = badgeH + (if (badgeH > 0) gap1 else 0f) + lay.height + stampExtra + (if (subLay != null) gap2 + subLay.height else 0f)
        var y = when (d.pos) {
            "top" -> top + 20 * k
            "middle" -> (top + bottom) / 2 - block / 2
            else -> bottom - block
        }
        y = y.coerceIn(top, max(top, bottom - block))

        // Timing (a scene is about 2.5 s; 0..1)
        val words = Regex("\\S+").findAll(title).toList()
        val step = if (d.anim == "type") 0.05f else 0.065f
        fun wordStart(i: Int) = 0.04f + i * step
        fun wordP(i: Int) = if (!anim) 1f else clamp((t - wordStart(i)) / 0.30f)
        val lastWord = wordStart(words.size)
        val blockP = if (!anim) 1f else clamp((t - 0.03f) / 0.2f)
        val subP = if (!anim) 1f else clamp((t - lastWord - 0.04f) / 0.15f)
        val badgeP = if (!anim) 1f else AdRenderer.springIn(clamp(t / 0.16f))

        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // A soft dark band behind the words so they read on any photo
        if (ad.bg.isNotBlank() || ad.sceneList.isNotEmpty()) {
            val y0 = y - 150 * k; val y1 = y + block + 150 * k
            p.shader = LinearGradient(0f, y0, 0f, y1, intArrayOf(Color.argb(0, 0, 0, 0), Color.argb(150, 0, 0, 0), Color.argb(150, 0, 0, 0), Color.argb(0, 0, 0, 0)),
                floatArrayOf(0f, 0.28f, 0.72f, 1f), Shader.TileMode.CLAMP)
            p.alpha = (255 * (if (anim) clamp(t / 0.12f) else 1f)).toInt()
            c.drawRect(0f, y0, W.toFloat(), y1, p)
            p.shader = null; p.alpha = 255
        }

        // 1. Sticker
        if (badge.isNotBlank()) {
            val bw = bp.measureText(badge) + 50 * k
            val cx = if (centred) W / 2f else left + bw / 2
            c.save(); c.translate(cx, y + badgeH / 2); c.scale(badgeP, badgeP)
            bp.textAlign = Paint.Align.CENTER
            if (look == "festive") { bp.color = gold; c.drawText(badge, 0f, 16 * k, bp) }
            else {
                c.rotate(-3f)
                p.color = Color.rgb(0xFF, 0x3D, 0x8B)
                c.drawRoundRect(RectF(-bw / 2, -badgeH / 2, bw / 2, badgeH / 2), 18 * k, 18 * k, p)
                bp.color = Color.WHITE; c.drawText(badge, 0f, 16 * k, bp)
            }
            c.restore()
            y += badgeH + gap1
        }

        // 2. Big words, drawn word by word so they can come in one at a time
        val slideX = if (d.anim == "slide") (1 - AdRenderer.ease(blockP)) * (if (centred) 0f else -140 * k) else 0f
        val stampS = if (d.anim == "stamp" && anim) (1.6f - 0.6f * AdRenderer.springIn(blockP)) else 1f
        val ox = left + slideX
        val oy = y
        c.save()
        if (stampS != 1f) c.scale(stampS, stampS, W / 2f, oy + lay.height / 2f)
        // "Stamp" look: a solid colour block behind each line
        if (look == "stamp") {
            p.color = Color.rgb(0xFF, 0x3D, 0x8B); p.alpha = (255 * blockP).toInt()
            for (i in 0 until lay.lineCount) {
                c.drawRect(RectF(ox + lay.getLineLeft(i) - 24 * k, oy + lay.getLineTop(i) - 6 * k, ox + lay.getLineRight(i) + 24 * k, oy + lay.getLineBottom(i) + 8 * k), p)
            }
            p.alpha = 255
        }
        val hlAt = if (d.hl.isBlank()) -1 else title.lowercase().indexOf(d.hl.lowercase())
        val hlEnd = if (hlAt >= 0) hlAt + d.hl.length else -1
        val glowAll = look == "neon" || d.mark == "glow"
        words.forEachIndexed { i, m ->
            val wp = wordP(i)
            if (wp <= 0f) return@forEachIndexed
            val line = lay.getLineForOffset(m.range.first)
            val x = ox + lay.getPrimaryHorizontal(m.range.first)
            val base = oy + lay.getLineBaseline(line)
            val ww = tp.measureText(m.value)
            val isHl = hlAt >= 0 && m.range.first < hlEnd && m.range.last >= hlAt
            val scale = if (d.anim == "pop") 0.35f + 0.65f * AdRenderer.springIn(wp) else 1f
            // video: each word rises out of a soft blur (fast, then settling); "type" keeps its small rise
            val soft = anim && d.anim != "pop" && d.anim != "stamp" && d.anim != "slide"
            val rise = if (d.anim == "type") (1 - AdRenderer.ease(wp)) * 26 * k else if (soft) (1 - AdRenderer.ease(wp)) * tp.textSize * 0.32f else 0f
            val blur = if (soft && wp < 1f) (1 - AdRenderer.ease(wp)) * 16 * k else 0f
            val alpha = if (d.anim == "stamp" || d.anim == "slide") (255 * blockP).toInt() else (255 * clamp(wp * 1.6f)).toInt()
            val cy = base - tp.textSize * 0.35f
            c.save()
            c.translate(0f, rise)
            if (scale != 1f) c.scale(scale, scale, x + ww / 2, cy)
            tp.color = ink; tp.alpha = alpha
            var done = false
            if (isHl) {
                val markP = if (!anim) 1f else clamp((t - wordStart(i) - 0.08f) / 0.14f)
                when (d.mark) {
                    "marker" -> {
                        p.color = acc; p.alpha = alpha
                        val pad = 16 * k
                        c.drawRoundRect(RectF(x - pad, base - tp.textSize * 0.82f, x - pad + (ww + 2 * pad) * AdRenderer.ease(markP), base + tp.textSize * 0.16f), 14 * k, 14 * k, p)
                        tp.color = if (markP > 0.4f) Color.rgb(0x1A, 0x12, 0x08) else ink; tp.alpha = alpha
                    }
                    "stamp" -> {
                        val s2 = if (!anim) 1f else AdRenderer.springIn(markP)
                        c.save(); c.rotate(-4f, x + ww / 2, cy); c.scale(0.6f + 0.4f * s2, 0.6f + 0.4f * s2, x + ww / 2, cy)
                        val pad = 22 * k
                        val r = RectF(x - pad, base - tp.textSize * 0.86f, x + ww + pad, base + tp.textSize * 0.2f)
                        p.color = Color.rgb(0xFF, 0x3D, 0x8B); p.alpha = alpha
                        c.drawRoundRect(RectF(r.left, r.top + 12 * k, r.right, r.bottom + 12 * k), 18 * k, 18 * k, p)
                        p.color = Color.WHITE; p.alpha = alpha
                        c.drawRoundRect(r, 18 * k, 18 * k, p)
                        tp.color = Color.rgb(0x1A, 0x12, 0x20); tp.alpha = alpha
                        c.drawText(m.value, x, base, tp)
                        c.restore()
                        done = true
                    }
                    else -> { tp.color = hlColor; tp.alpha = alpha }
                }
            }
            if (blur > 0.5f) tp.maskFilter = android.graphics.BlurMaskFilter(blur, android.graphics.BlurMaskFilter.Blur.NORMAL)
            if (!done) {
                when {
                    glowAll -> tp.setShadowLayer(28 * k, 0f, 0f, if (isHl) acc else Color.rgb(0xFF, 0x3D, 0x8B))
                    d.font == "heavy" || d.font == "friendly" -> tp.setShadowLayer(0.1f, 0f, 7 * k, Color.argb(150, 0, 0, 0))
                    else -> tp.setShadowLayer(18 * k, 0f, 5 * k, Color.argb(120, 0, 0, 0))
                }
                c.drawText(m.value, x, base, tp)
                if (glowAll) { tp.setShadowLayer(6 * k, 0f, 0f, Color.WHITE); c.drawText(m.value, x, base, tp) }
                tp.clearShadowLayer()
                // the key word gets a hand-drawn pen line under it, slightly rising to the right
                if (isHl && d.mark != "marker" && !glowAll) {
                    val penP = if (!anim) 1f else clamp((t - wordStart(i) - 0.16f) / 0.1f)
                    if (penP > 0f) penLine(c, x, base + tp.textSize * 0.16f, ww * AdRenderer.ease(penP), tp.textSize, acc, alpha)
                }
            }
            tp.maskFilter = null
            c.restore()
        }
        c.restore()
        y += lay.height + stampExtra

        // 3. Small line
        if (subLay != null && subP > 0f) {
            y += gap2
            sp.alpha = (sp.alpha * subP).toInt()
            sp.setShadowLayer(12 * k, 0f, 3 * k, Color.argb(110, 0, 0, 0))
            c.save(); c.translate(left, y + (1 - AdRenderer.ease(subP)) * 24 * k)
            subLay.draw(c)
            c.restore()
        }
    }
}
