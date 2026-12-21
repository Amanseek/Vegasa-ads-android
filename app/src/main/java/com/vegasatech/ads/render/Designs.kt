package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import com.vegasatech.ads.data.Catalog
import kotlin.math.max
import kotlin.math.min

/**
 * The ad designs (same family as the website's templates). "big" is drawn by [AdRenderer] itself;
 * every other design is drawn here. All sizes are designed on a 1080-wide canvas and scaled.
 */
object Designs {
    data class D(val key: String, val name: String)

    val ALL = listOf(
        D("big", "Big photo"), D("price", "Price card"), D("countdown", "Countdown"), D("greeting", "Festival greeting"),
        D("coupon", "Coupon"), D("menu", "Menu or price list"), D("newarrival", "New arrival"), D("review", "Star review"),
        D("split", "Half photo, half colour"), D("minimal", "Clean and simple"),
        // the website's designs (render/WebDesigns.kt)
        D("festival", "Festival"), D("weekday", "Weekday deal"), D("package", "Package"), D("photo", "Arch window"), D("collage", "Collage"),
        D("reasons", "5 reasons"), D("tour", "Photo stack"), D("features", "What you get"), D("location", "Location"), D("rating", "Star rating"),
        D("guestphoto", "Polaroid"), D("beforeafter", "Before & after"), D("timings", "Timings & address"), D("text", "Big words"),
        D("story", "Story offer"), D("reel", "Reel opener"),
        // the Aesthetic pack
        D("vintage", "Vintage paper"), D("bows", "Bows & blooms"), D("filmstrip", "Film strip"), D("nowplaying", "Now playing"),
        D("daisies", "Daisy meadow"), D("postphone", "Post on a phone"), D("linen", "Linen & flowers"), D("pixelstars", "Pixel stars"),
        D("cinema", "Cinema + QR"), D("hanging", "Hanging post"),
    )
    /** The design panel's groups (after "For you", the AI's picks). */
    val GROUPS = listOf(
        "Offers" to listOf("big", "price", "countdown", "festival", "weekday", "package", "coupon", "menu"),
        "Show off" to listOf("photo", "collage", "reasons", "tour", "features", "location", "newarrival", "split", "beforeafter"),
        "Trust and video" to listOf("review", "rating", "guestphoto", "story", "reel", "text", "timings", "minimal"),
        "Festivals" to listOf("greeting"),
        "Aesthetic" to listOf("vintage", "bows", "filmstrip", "nowplaying", "daisies", "postphone", "linen", "pixelstars", "cinema", "hanging"),
    )
    private val KEYS = ALL.map { it.key }.toSet()
    fun name(key: String) = ALL.firstOrNull { it.key == key }?.name ?: "Big photo"

    /** The website AI's template names, turned into the app's designs. */
    private val WEB = mapOf(
        "big" to "big", "price" to "price", "countdown" to "countdown", "greeting" to "greeting",
        "ticket" to "coupon", "menu" to "menu", "newarrival" to "newarrival", "review" to "review", "split" to "split", "minimal" to "minimal",
        // the site designs have no website here: the closest ones
        "phone" to "big", "laptop" to "big", "zoom" to "big",
    ) + WebDesigns.KEYS.associateWith { it }
    fun fromWebsite(list: List<String>): List<String> = list.mapNotNull { WEB[it.lowercase()] }.distinct()

    /** Designs to swipe through for this ad: the AI's picks first, then the rest. */
    fun order(ad: Ad): List<String> = (ad.tpls.split("|") + ALL.map { it.key }).filter { it in KEYS }.distinct()

    /** Draws [ad] in its design. Returns false for "big" (AdRenderer draws that one). */
    fun draw(c: Canvas, W: Int, H: Int, ad: Ad, s: AppState, t: Float, z: Float): Boolean {
        val r = Pen(c, W, H, ad, s, t, z)
        when (ad.tpl) {
            "price" -> r.price()
            "countdown" -> r.countdown()
            "greeting" -> r.greeting()
            "coupon" -> r.coupon()
            "menu" -> r.menu()
            "newarrival" -> r.newArrival()
            "review" -> r.review()
            "split" -> r.split()
            "minimal" -> r.minimal()
            else -> return WebDesigns.draw(c, W, H, ad, s, t)
        }
        return true
    }

    private fun ease(x: Float) = 1f - (1f - x) * (1f - x) * (1f - x)

    private class Pen(val c: Canvas, val W: Int, val H: Int, val ad: Ad, val s: AppState, val t: Float, val z: Float) {
        val k = W / 1080f
        val Wf = W.toFloat(); val Hf = H.toFloat()
        val anim = t >= 0f
        val tall = H > W * 1.3f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG)
        val col = AdRenderer.colours(ad, s)
        val photo: Bitmap? = AdRenderer.photo(ad.bg)
        // the brand kit switch: with "Shop name and logo" off, no design shows the name
        val showName = s.brand.badge
        val name = if (showName) s.brand.name.ifBlank { "Your Business" } else ""
        val ink = Color.rgb(0x15, 0x13, 0x1C)
        val pink = Color.rgb(0xFF, 0x3D, 0x8B)
        val gold = Color.rgb(0xFF, 0xC9, 0x4D)
        val green = Color.rgb(0x25, 0xD3, 0x66)

        fun face(w: Int): Typeface = if (Build.VERSION.SDK_INT >= 28) Typeface.create(Typeface.DEFAULT, w, false)
            else Typeface.create(Typeface.DEFAULT, if (w >= 600) Typeface.BOLD else Typeface.NORMAL)

        /** 0..1: how far an element has come in (video), 1 for pictures. */
        fun a(delay: Float) = if (!anim) 1f else ease(((t - delay) / 0.22f).coerceIn(0f, 1f))

        /** Draws [block] fading and sliding in after [delay]. */
        fun group(delay: Float, block: () -> Unit) {
            val v = a(delay)
            if (v <= 0f) return
            if (v >= 1f) { block(); return }
            val n = c.saveLayerAlpha(0f, 0f, Wf, Hf, (255 * v).toInt())
            c.translate(0f, (1 - v) * 50 * k)
            block()
            c.restoreToCount(n)
        }

        // ---------- pieces ----------

        fun gradient(rect: RectF, colors: IntArray, diagonal: Boolean = true) {
            p.shader = LinearGradient(rect.left, rect.top, if (diagonal) rect.right * 0.7f else rect.left, rect.bottom, colors, null, Shader.TileMode.CLAMP)
            c.drawRect(rect, p); p.shader = null
        }

        /** Photo cropped to fill [rect] (slow zoom in video). Falls back to the colours if there is no photo. */
        fun photoIn(rect: RectF, radius: Float = 0f, alpha: Int = 255) {
            val b = photo
            c.save()
            if (radius > 0f) c.clipPath(Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }) else c.clipRect(rect)
            if (b == null) gradient(rect, col)
            else {
                val zoom = if (anim) 1f + 0.08f * ease(z) else 1f
                val sc = max(rect.width() / b.width, rect.height() / b.height) * zoom
                val iw = b.width * sc; val ih = b.height * sc
                p.alpha = alpha
                c.drawBitmap(b, null, RectF(rect.centerX() - iw / 2, rect.centerY() - ih / 2, rect.centerX() + iw / 2, rect.centerY() + ih / 2), p)
                p.alpha = 255
            }
            c.restore()
        }

        fun shade(fromY: Float, toY: Float, a0: Int, a1: Int) {
            p.shader = LinearGradient(0f, fromY, 0f, toY, Color.argb(a0, 0, 0, 0), Color.argb(a1, 0, 0, 0), Shader.TileMode.CLAMP)
            c.drawRect(0f, fromY, Wf, toY, p); p.shader = null
        }

        fun layout(text: String, size: Float, weight: Int, color: Int, width: Float, maxLines: Int = 3, center: Boolean = false, min: Float = size * 0.45f): StaticLayout {
            var fs = size
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = face(weight); this.color = color }
            while (true) {
                paint.textSize = fs
                val l = staticLayout(text.ifBlank { " " }, paint, width.toInt(), center)
                if (l.lineCount <= maxLines || fs <= min) return l
                fs *= 0.92f
            }
        }

        @Suppress("DEPRECATION")
        fun staticLayout(text: String, paint: TextPaint, width: Int, center: Boolean): StaticLayout {
            val al = if (center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL
            return if (Build.VERSION.SDK_INT >= 23) StaticLayout.Builder.obtain(text, 0, text.length, paint, width).setAlignment(al)
                .setLineSpacing(0f, 0.98f).setIncludePad(false).build()
            else StaticLayout(text, paint, width, al, 0.98f, 0f, false)
        }

        fun place(l: StaticLayout, x: Float, y: Float) { c.save(); c.translate(x, y); l.draw(c); c.restore() }

        fun line(text: String, x: Float, y: Float, size: Float, weight: Int, color: Int, maxW: Float = Wf - x - 60 * k, align: Paint.Align = Paint.Align.LEFT, spacing: Float = 0f) {
            tp.typeface = face(weight); tp.textSize = size; tp.color = color; tp.textAlign = align; tp.letterSpacing = spacing
            c.drawText(fit(text, maxW), x, y, tp)
            tp.textAlign = Paint.Align.LEFT; tp.letterSpacing = 0f
        }

        fun fit(text: String, w: Float): String {
            if (tp.measureText(text) <= w) return text
            var e = text
            while (e.isNotEmpty() && tp.measureText("$e…") > w) e = e.dropLast(1)
            return "$e…"
        }

        fun namePill(x: Float = 60 * k, y: Float = 60 * k) {
            if (!showName) return
            tp.typeface = face(800); tp.textSize = 36 * k
            val tw = min(tp.measureText(name), Wf - 2 * x - 60 * k)
            p.color = Color.argb(242, 255, 255, 255)
            c.drawRoundRect(RectF(x, y, x + tw + 56 * k, y + 80 * k), 22 * k, 22 * k, p)
            line(name, x + 28 * k, y + 52 * k, 36 * k, 800, ink, tw + 1)
        }

        // The ad's action button: WhatsApp (green dot) only when the ad is about contacting them, else the AI's action words
        val waLabel get() = ad.action(s.brand)?.first ?: ""

        /** White (or dark) pill with a green dot. [cx] = centre x when [center]. */
        fun waPill(x: Float, cy: Float, center: Boolean = false, dark: Boolean = false, label: String = waLabel) {
            val act = ad.action(s.brand)
            if (!ad.btn || act == null) return
            tp.typeface = face(800); tp.textSize = 42 * k
            val text = fit(if (act.second) label else act.first, Wf - 320 * k)
            val bw = tp.measureText(text) + 136 * k; val h = 100 * k
            val left = if (center) x - bw / 2 else x
            p.color = if (dark) ink else Color.WHITE
            c.drawRoundRect(RectF(left, cy - h / 2, left + bw, cy + h / 2), h / 2, h / 2, p)
            p.color = if (act.second) green else pink; c.drawCircle(left + 54 * k, cy, 21 * k, p)
            line(text, left + 96 * k, cy + 15 * k, 42 * k, 800, if (dark) Color.WHITE else ink, bw)
        }

        fun greenButton(rect: RectF, label0: String) {
            val act = ad.action(s.brand)
            if (!ad.btn || act == null) return
            val label = if (act.second && (ad.contact == "" || ad.contact == "whatsapp")) label0 else act.first
            p.color = if (act.second) green else ink; c.drawRoundRect(rect, 26 * k, 26 * k, p)
            line(label, rect.centerX(), rect.centerY() + 16 * k, 44 * k, 800, Color.WHITE, rect.width() - 40 * k, Paint.Align.CENTER)
        }

        fun tag(text: String, x: Float, y: Float, bg: Int = pink, fg: Int = Color.WHITE, size: Float = 42 * k) {
            if (text.isBlank()) return
            tp.typeface = face(900); tp.textSize = size
            val w = tp.measureText(text) + 40 * k
            p.color = bg; c.drawRoundRect(RectF(x, y, x + w, y + size * 1.6f), 14 * k, 14 * k, p)
            line(text, x + 20 * k, y + size * 1.15f, size, 900, fg, w)
        }

        fun points(max: Int): List<String> = ad.pointList.take(max).ifEmpty { listOf(ad.sub).filter { it.isNotBlank() } }

        fun subLine() = AdRenderer.withCity(ad.sub, s.brand.city)

        // ---------- designs ----------

        /** Photo with a white card: what it is, the price, what's included, and a WhatsApp button. */
        fun price() {
            photoIn(RectF(0f, 0f, Wf, Hf))
            shade(Hf * 0.45f, Hf, 0, 120)
            namePill()
            group(0.05f) {
                val pad = 44 * k; val cw = Wf - 2 * 50 * k
                val pts = points(if (tall) 4 else 2)
                val title = layout(ad.title, 66 * k * ad.size, 800, ink, cw - 2 * pad, 2)
                val priceText = ad.badge.ifBlank { "Offer" }
                val cardH = pad + 40 * k + 16 * k + title.height + 20 * k + 110 * k + pts.size * 58 * k + 24 * k + 110 * k + pad
                val top = Hf - 60 * k - cardH
                val card = RectF(50 * k, top, Wf - 50 * k, Hf - 60 * k)
                p.color = Color.WHITE; p.setShadowLayer(30 * k, 0f, 10 * k, Color.argb(60, 0, 0, 0))
                c.drawRoundRect(card, 40 * k, 40 * k, p); p.clearShadowLayer()
                var y = top + pad + 34 * k
                line((ad.accent.ifBlank { "Special offer" }).uppercase(), card.left + pad, y, 32 * k, 800, pink, cw, spacing = 0.06f)
                y += 22 * k
                place(title, card.left + pad, y); y += title.height + 100 * k
                line(priceText, card.left + pad, y, 96 * k, 900, ink, cw - 2 * pad)
                y += 30 * k
                pts.forEach { pt -> y += 58 * k; line("✓  $pt", card.left + pad, y, 36 * k, 600, Color.rgb(0x55, 0x55, 0x60), cw - 2 * pad) }
                y += 40 * k
                greenButton(RectF(card.left + pad, y, card.right - pad, y + 110 * k), if (s.brand.phone.isNotBlank()) "Order on WhatsApp" else ad.cta.ifBlank { "Order on WhatsApp" })
            }
        }

        /** A big number of days in a gold ring. */
        fun countdown() {
            photoIn(RectF(0f, 0f, Wf, Hf))
            p.color = Color.argb(120, 10, 8, 30); c.drawRect(0f, 0f, Wf, Hf, p)
            shade(Hf * 0.5f, Hf, 0, 170)
            namePill()
            val days = daysLeft()
            val ring = if (tall) 330 * k else 250 * k
            val cy = if (tall) Hf * 0.34f else Hf * 0.36f
            group(0f) {
                val pulse = if (anim) 1f + 0.03f * kotlin.math.sin(z * 6.283f * 3).toFloat() else 1f
                c.save(); c.scale(pulse, pulse, Wf / 2, cy)
                p.color = Color.argb(90, 0, 0, 0); c.drawCircle(Wf / 2, cy, ring, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 22 * k; p.color = gold
                c.drawCircle(Wf / 2, cy, ring, p); p.style = Paint.Style.FILL
                if (days != null) {
                    line(days.toString(), Wf / 2, cy + ring * 0.22f, ring * 0.9f, 900, Color.WHITE, ring * 1.8f, Paint.Align.CENTER)
                    line(if (days == 1) "DAY LEFT" else "DAYS LEFT", Wf / 2, cy + ring * 0.6f, 44 * k, 800, Color.WHITE, ring * 1.8f, Paint.Align.CENTER, 0.12f)
                } else {
                    val l = layout(ad.badge.ifBlank { "Last days" }, ring * 0.42f, 900, Color.WHITE, ring * 1.6f, 2, true)
                    place(l, Wf / 2 - ring * 0.8f, cy - l.height / 2f)
                }
                c.restore()
            }
            group(0.15f) { bottomWords(center = true) }
        }

        /** Title, small line and WhatsApp at the bottom (shared by several designs). */
        fun bottomWords(center: Boolean, dark: Boolean = false, bottom: Float = Hf - 150 * k) {
            val cw = Wf - 140 * k
            val color = if (dark) ink else Color.WHITE
            waPill(if (center) Wf / 2 else 70 * k, bottom, center, dark)
            val subY = bottom - 100 * k
            line(subLine(), if (center) Wf / 2 else 70 * k, subY, 44 * k, 600, if (dark) Color.rgb(0x55, 0x55, 0x60) else Color.argb(235, 255, 255, 255), cw,
                if (center) Paint.Align.CENTER else Paint.Align.LEFT)
            val l = layout(ad.title, 104 * k * ad.size, 900, color, cw, if (tall) 3 else 2, center)
            place(l, 70 * k, subY - 64 * k - l.height)
        }

        /** Festival wishes card signed by the business. */
        fun greeting() {
            val rect = RectF(0f, 0f, Wf, Hf)
            p.shader = RadialGradient(Wf / 2, Hf * 0.3f, max(Wf, Hf) * 0.85f, intArrayOf(col[0], col[1], col[2]), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            c.drawRect(rect, p); p.shader = null
            if (photo != null) {
                photoIn(rect)
                val m = col[2]
                p.shader = LinearGradient(0f, 0f, 0f, Hf, intArrayOf(Color.argb(150, Color.red(m), Color.green(m), Color.blue(m)), Color.argb(60, 0, 0, 0), Color.argb(200, Color.red(m), Color.green(m), Color.blue(m))),
                    floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
                c.drawRect(rect, p); p.shader = null
            }
            // dashed frame
            p.style = Paint.Style.STROKE; p.strokeWidth = 6 * k; p.color = Color.argb(200, 255, 230, 160)
            p.pathEffect = DashPathEffect(floatArrayOf(26 * k, 18 * k), if (anim) -z * 200 * k else 0f)
            c.drawRoundRect(RectF(36 * k, 36 * k, Wf - 36 * k, Hf - 36 * k), 30 * k, 30 * k, p)
            p.pathEffect = null; p.style = Paint.Style.FILL
            val top = if (tall) Hf * 0.2f else Hf * 0.14f
            group(0f) {
                line((ad.accent.ifBlank { "Happy" }).uppercase(), Wf / 2, top, 50 * k, 700, Color.rgb(0xFF, 0xE3, 0xA3), Wf - 200 * k, Paint.Align.CENTER, 0.25f)
                val acc = ad.accent.ifBlank { "Happy" }
                val main = if (ad.title.startsWith("$acc ", true)) ad.title.substring(acc.length + 1) else ad.title.removePrefix("Happy ")
                val l = layout(main.ifBlank { ad.title }, 150 * k * ad.size, 900, Color.WHITE, Wf - 180 * k, 2, true)
                place(l, 90 * k, top + 40 * k)
                val wish = layout(ad.sub, 50 * k, 600, Color.argb(240, 255, 255, 255), Wf - 260 * k, 4, true)
                place(wish, 130 * k, top + 40 * k + l.height + 60 * k)
            }
            group(0.2f) {
                if (showName) line("With love from", Wf / 2, Hf - 240 * k, 38 * k, 600, Color.argb(220, 255, 255, 255), Wf - 200 * k, Paint.Align.CENTER)
                if (showName) line(name, Wf / 2, Hf - 170 * k, 60 * k, 900, Color.WHITE, Wf - 200 * k, Paint.Align.CENTER)
                if (s.brand.phone.isNotBlank()) line("📞 " + s.brand.phone, Wf / 2, Hf - 105 * k, 38 * k, 700, Color.argb(230, 255, 255, 255), Wf - 200 * k, Paint.Align.CENTER)
            }
        }

        /** Photo on top, a yellow coupon with a tear-off stub. */
        fun coupon() {
            p.color = Color.rgb(0x1D, 0x1B, 0x2E); c.drawRect(0f, 0f, Wf, Hf, p)
            val ph = Hf * (if (tall) 0.5f else 0.46f)
            photoIn(RectF(0f, 0f, Wf, ph))
            namePill()
            val ch = 330 * k
            val top = ph - ch * 0.45f
            group(0.05f) {
                val card = RectF(60 * k, top, Wf - 60 * k, top + ch)
                p.color = gold; p.setShadowLayer(30 * k, 0f, 10 * k, Color.argb(90, 0, 0, 0))
                c.drawRoundRect(card, 36 * k, 36 * k, p); p.clearShadowLayer()
                // notches
                p.color = Color.rgb(0x1D, 0x1B, 0x2E)
                val stubX = card.right - 280 * k
                c.drawCircle(stubX, card.top, 26 * k, p); c.drawCircle(stubX, card.bottom, 26 * k, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 5 * k; p.color = Color.rgb(0x3A, 0x26, 0x00)
                p.pathEffect = DashPathEffect(floatArrayOf(18 * k, 14 * k), 0f)
                c.drawLine(stubX, card.top + 40 * k, stubX, card.bottom - 40 * k, p)
                p.pathEffect = null; p.style = Paint.Style.FILL
                val brown = Color.rgb(0x3A, 0x26, 0x00)
                line("COUPON", card.left + 50 * k, card.top + 70 * k, 34 * k, 800, brown, 400 * k, spacing = 0.1f)
                val big = layout(ad.badge.ifBlank { "OFFER" }, 120 * k, 900, brown, stubX - card.left - 90 * k, 2)
                place(big, card.left + 50 * k, card.top + 95 * k)
                line("CODE", stubX + 140 * k, card.centerY() - 20 * k, 32 * k, 800, brown, 240 * k, Paint.Align.CENTER)
                line(code(), stubX + 140 * k, card.centerY() + 40 * k, 46 * k, 900, brown, 250 * k, Paint.Align.CENTER)
            }
            group(0.18f) {
                val cw = Wf - 140 * k
                val l = layout(ad.title, 80 * k * ad.size, 900, Color.WHITE, cw, 2)
                val y = top + ch + 80 * k
                place(l, 70 * k, y)
                line(subLine(), 70 * k, y + l.height + 70 * k, 42 * k, 600, Color.argb(220, 255, 255, 255), cw)
                waPill(70 * k, min(Hf - 130 * k, y + l.height + 200 * k))
            }
        }

        fun code(): String {
            val letters = name.filter { it.isLetter() }.take(4).uppercase().ifBlank { "SAVE" }
            val digits = ad.badge.filter { it.isDigit() }.take(3).ifBlank { "10" }
            return letters + digits
        }

        /** Dark menu card: photo strip, title and "item ..... ₹price" lines. */
        fun menu() {
            p.color = Color.rgb(0x14, 0x11, 0x0F); c.drawRect(0f, 0f, Wf, Hf, p)
            val ph = Hf * (if (tall) 0.33f else 0.3f)
            photoIn(RectF(0f, 0f, Wf, ph))
            shade(ph * 0.6f, ph, 0, 160)
            namePill()
            val x = 80 * k; val cw = Wf - 160 * k
            group(0.05f) {
                var y = ph + 90 * k
                line((ad.accent.ifBlank { "Today's menu" }).uppercase(), x, y, 36 * k, 800, gold, cw, spacing = 0.15f)
                val l = layout(ad.title, 84 * k * ad.size, 900, Color.WHITE, cw, 2)
                place(l, x, y + 30 * k); y += 30 * k + l.height + 40 * k
                val items = ad.pointList.take(if (tall) 6 else 3).ifEmpty { listOf(ad.sub) }
                val rowH = if (tall) 108 * k else 92 * k
                items.forEach { raw ->
                    val (item, price) = splitPrice(raw)
                    y += rowH
                    line(item, x, y - 30 * k, 46 * k, 600, Color.WHITE, cw - 260 * k)
                    if (price.isNotEmpty()) line(price, Wf - x, y - 30 * k, 46 * k, 900, gold, 260 * k, Paint.Align.RIGHT)
                    p.color = Color.argb(70, 255, 255, 255); p.pathEffect = DashPathEffect(floatArrayOf(6 * k, 10 * k), 0f)
                    p.strokeWidth = 3 * k; c.drawLine(x, y, Wf - x, y, p); p.pathEffect = null
                }
                waPill(x, min(Hf - 130 * k, y + 130 * k))
            }
        }

        fun splitPrice(s0: String): Pair<String, String> {
            val m = Regex("""^(.*?)[\s\-–:·.]*(₹\s?[\d,]+.*|Rs\.?\s?[\d,]+.*)$""").find(s0.trim())
            return if (m != null && m.groupValues[1].isNotBlank()) m.groupValues[1].trim() to m.groupValues[2].trim() else s0 to ""
        }

        /** Colour background, a tilted framed photo and a round NEW sticker. */
        fun newArrival() {
            gradient(RectF(0f, 0f, Wf, Hf), intArrayOf(col[0], col[1], col[2]))
            namePill()
            val fw = Wf * 0.74f; val fh = if (tall) fw * 1.2f else Hf * 0.44f
            val fx = Wf * 0.13f; val fy = if (tall) 200 * k else 170 * k
            group(0f) {
                val rot = if (anim) -5f + 2f * ease(z) else -5f
                c.save(); c.rotate(rot, fx + fw / 2, fy + fh / 2)
                p.color = Color.WHITE; p.setShadowLayer(36 * k, 0f, 14 * k, Color.argb(90, 0, 0, 0))
                c.drawRect(fx - 18 * k, fy - 18 * k, fx + fw + 18 * k, fy + fh + 18 * k, p); p.clearShadowLayer()
                photoIn(RectF(fx, fy, fx + fw, fy + fh))
                c.restore()
            }
            group(0.12f) {
                val r = 120 * k; val cx = Wf - 170 * k; val cy = fy + 10 * k
                c.save(); c.rotate(12f, cx, cy)
                p.color = gold; c.drawCircle(cx, cy, r, p)
                val st = layout(ad.badge.ifBlank { "NEW" }, 60 * k, 900, Color.rgb(0x3A, 0x26, 0x00), r * 1.6f, 2, true, 30 * k)
                place(st, cx - r * 0.8f, cy - st.height / 2f)
                c.restore()
            }
            group(0.2f) { bottomWords(center = false) }
        }

        /** Stars, the rating and one customer line on a darkened photo. */
        fun review() {
            photoIn(RectF(0f, 0f, Wf, Hf))
            p.color = Color.argb(150, 20, 10, 30); c.drawRect(0f, 0f, Wf, Hf, p)
            namePill()
            val rating = if (ad.badge.contains("★") || ad.badge.contains("star", true)) Regex("""\d(\.\d)?""").find(ad.badge)?.value else null
            val top = if (tall) Hf * 0.22f else Hf * 0.2f
            group(0f) {
                line("★★★★★", Wf / 2, top, 90 * k, 900, gold, Wf, Paint.Align.CENTER, 0.1f)
                if (rating != null) line(rating, Wf / 2, top + 190 * k, 170 * k, 900, Color.WHITE, Wf, Paint.Align.CENTER)
                else { val l = layout(ad.title, 84 * k * ad.size, 900, Color.WHITE, Wf - 160 * k, 2, true); place(l, 80 * k, top + 50 * k) }
                if (rating != null) line(ad.title.take(40), Wf / 2, top + 260 * k, 40 * k, 600, Color.argb(225, 255, 255, 255), Wf - 160 * k, Paint.Align.CENTER)
            }
            group(0.15f) {
                val q = ad.quote.ifBlank { ad.sub }
                line("“", Wf / 2, top + 420 * k, 140 * k, 900, pink, Wf, Paint.Align.CENTER)
                val l = layout(q, 56 * k, 700, Color.WHITE, Wf - 200 * k, if (tall) 5 else 3, true)
                place(l, 100 * k, top + 420 * k)
            }
            group(0.25f) { waPill(Wf / 2, Hf - 150 * k, center = true, label = if (s.brand.phone.isNotBlank()) "Book on WhatsApp" else waLabel) }
        }

        /** Photo on top, solid colour below: a clean magazine look. */
        fun split() {
            val ph = Hf * (if (tall) 0.52f else 0.5f)
            p.color = col[1]; c.drawRect(0f, ph, Wf, Hf, p)
            photoIn(RectF(0f, 0f, Wf, ph))
            namePill()
            group(0.05f) {
                val x = 70 * k; val cw = Wf - 140 * k
                var y = ph + 100 * k
                line((ad.badge.ifBlank { ad.accent }).uppercase(), x, y, 40 * k, 800, AdRenderer.lighten(col[0], 0.5f), cw, spacing = 0.15f)
                val l = layout(ad.title, 100 * k * ad.size, 900, Color.WHITE, cw, if (tall) 3 else 2)
                place(l, x, y + 30 * k); y += 30 * k + l.height + 70 * k
                line(subLine(), x, y, 44 * k, 600, Color.argb(235, 255, 255, 255), cw)
                waPill(x, min(Hf - 120 * k, y + 120 * k))
            }
        }

        /** Calm cream page with a round photo: premium and simple. */
        fun minimal() {
            p.color = Color.rgb(0xFA, 0xF7, 0xF2); c.drawRect(0f, 0f, Wf, Hf, p)
            val r = if (tall) 230 * k else 170 * k
            val cy = if (tall) Hf * 0.24f else Hf * 0.25f
            group(0f) {
                photoIn(RectF(Wf / 2 - r, cy - r, Wf / 2 + r, cy + r), radius = r)
            }
            group(0.1f) {
                var y = cy + r + 100 * k
                val top = listOf(name, s.brand.city).filter { it.isNotBlank() }.joinToString(" · ").uppercase()
                line(top, Wf / 2, y, 34 * k, 700, Color.rgb(0x99, 0x99, 0x99), Wf - 160 * k, Paint.Align.CENTER, 0.18f)
                val l = layout(ad.title, 92 * k * ad.size, 800, ink, Wf - 200 * k, 3, true)
                place(l, 100 * k, y + 40 * k); y += 40 * k + l.height + 70 * k
                val sub = layout(ad.sub, 44 * k, 500, Color.rgb(0x66, 0x66, 0x70), Wf - 260 * k, 3, true)
                place(sub, 130 * k, y - 40 * k)
            }
            group(0.2f) { waPill(Wf / 2, Hf - 150 * k, center = true, dark = true) }
        }

        /** Days to the festival this ad is about, or a number written in the sticker ("3 days"). */
        fun daysLeft(): Int? {
            val season = ad.season.lowercase()
            Catalog.FEST.firstOrNull { f -> season.isNotBlank() && season != "none" && (f.name.lowercase().contains(season) || season.contains(f.name.lowercase().split(" ")[0])) }
                ?.let { return it.daysLeft().takeIf { d -> d in 0..60 } }
            Regex("""(\d{1,2})\s*(day|din)""", RegexOption.IGNORE_CASE).find(ad.badge + " " + ad.title)?.let { return it.groupValues[1].toInt() }
            return null
        }
    }
}
