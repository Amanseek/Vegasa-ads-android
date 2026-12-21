package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface

/*
 * A small drawing helper that works like the browser's canvas, so the website's designs (designs/templates.js)
 * can be drawn on the phone with the same numbers. Only the parts the designs use.
 */
class Grad(val x0: Double, val y0: Double, val x1: Double, val y1: Double) {
    val stops = ArrayList<Pair<Float, Int>>()
    fun addColorStop(at: Double, color: String) { stops.add(at.toFloat() to Cx.color(color)) }
}

class Cx(val c: Canvas) {
    private class St(var fill: Any, var stroke: Any, var lw: Double, var alpha: Double, var cap: String, var join: String, var font: String,
                     var align: String, var base: String, var shadow: String, var blur: Double, var offY: Double, var dash: FloatArray?)

    private var s = St("#000000", "#000000", 1.0, 1.0, "butt", "miter", "400 10px sans", "left", "alphabetic", "transparent", 0.0, 0.0, null)
    private val stack = ArrayList<St>()
    var path = Path()

    var fillStyle: Any get() = s.fill; set(v) { s.fill = v }
    var strokeStyle: Any get() = s.stroke; set(v) { s.stroke = v }
    var lineWidth: Double get() = s.lw; set(v) { s.lw = v }
    var globalAlpha: Double get() = s.alpha; set(v) { s.alpha = v.coerceIn(0.0, 1.0) }
    var lineCap: String get() = s.cap; set(v) { s.cap = v }
    var lineJoin: String get() = s.join; set(v) { s.join = v }
    var font: String get() = s.font; set(v) { s.font = v }
    var textAlign: String get() = s.align; set(v) { s.align = v }
    var textBaseline: String get() = s.base; set(v) { s.base = v }
    var shadowColor: String get() = s.shadow; set(v) { s.shadow = v }
    var shadowBlur: Double get() = s.blur; set(v) { s.blur = v }
    var shadowOffsetY: Double get() = s.offY; set(v) { s.offY = v }

    fun save() { stack.add(St(s.fill, s.stroke, s.lw, s.alpha, s.cap, s.join, s.font, s.align, s.base, s.shadow, s.blur, s.offY, s.dash)); c.save() }
    fun restore() { if (stack.isNotEmpty()) s = stack.removeAt(stack.lastIndex); c.restore() }
    fun translate(x: Double, y: Double) = c.translate(x.toFloat(), y.toFloat())
    fun rotate(a: Double) = c.rotate(Math.toDegrees(a).toFloat())
    fun scale(x: Double, y: Double) = c.scale(x.toFloat(), y.toFloat())
    fun setLineDash(d: List<Double>) { s.dash = if (d.isEmpty()) null else d.map { it.toFloat() }.toFloatArray() }

    // ---- paths ----
    fun beginPath() { path = Path() }
    fun moveTo(x: Double, y: Double) = path.moveTo(x.toFloat(), y.toFloat())
    fun lineTo(x: Double, y: Double) { if (path.isEmpty) path.moveTo(x.toFloat(), y.toFloat()) else path.lineTo(x.toFloat(), y.toFloat()) }
    fun closePath() = path.close()
    fun rect(x: Double, y: Double, w: Double, h: Double) = path.addRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), Path.Direction.CW)
    fun quadraticCurveTo(cx: Double, cy: Double, x: Double, y: Double) = path.quadTo(cx.toFloat(), cy.toFloat(), x.toFloat(), y.toFloat())
    fun bezierCurveTo(a: Double, b: Double, c2: Double, d: Double, x: Double, y: Double) = path.cubicTo(a.toFloat(), b.toFloat(), c2.toFloat(), d.toFloat(), x.toFloat(), y.toFloat())
    fun roundRect(x: Double, y: Double, w: Double, h: Double, r: Double) {
        val rr = minOf(r, w / 2, h / 2).coerceAtLeast(0.0).toFloat()
        path.addRoundRect(RectF(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()), rr, rr, Path.Direction.CW)
    }
    /** The browser's arc: clockwise from a0 to a1 (radians), or the other way with [ccw]. */
    fun arc(x: Double, y: Double, r: Double, a0: Double, a1: Double, ccw: Boolean = false) = ellipse(x, y, r, r, 0.0, a0, a1, ccw)
    fun ellipse(x: Double, y: Double, rx: Double, ry: Double, rot: Double, a0: Double, a1: Double, ccw: Boolean = false) {
        val box = RectF((x - rx).toFloat(), (y - ry).toFloat(), (x + rx).toFloat(), (y + ry).toFloat())
        val full = Math.PI * 2
        var sweep = if (!ccw) a1 - a0 else a0 - a1
        sweep = if (sweep >= full) full else ((sweep % full) + full) % full
        val dir = if (ccw) -1.0 else 1.0
        val target = if (rot == 0.0) path else Path()
        val start = Math.toDegrees(a0).toFloat()
        if (sweep >= full - 1e-6) { target.arcTo(box, start, 180f, false); target.arcTo(box, start + 180f, 180f, false) }
        else target.arcTo(box, start, (Math.toDegrees(sweep) * dir).toFloat(), false)
        if (rot != 0.0) { val m = Matrix(); m.setRotate(Math.toDegrees(rot).toFloat(), x.toFloat(), y.toFloat()); target.transform(m); path.addPath(target) }
    }

    // ---- paint ----
    private fun paint(style: Any, stroke: Boolean): Paint {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        when (style) {
            is Grad -> { p.shader = LinearGradient(style.x0.toFloat(), style.y0.toFloat(), style.x1.toFloat(), style.y1.toFloat(),
                style.stops.map { it.second }.toIntArray(), style.stops.map { it.first }.toFloatArray(), Shader.TileMode.CLAMP); p.alpha = (255 * s.alpha).toInt() }
            else -> { val col = color(style.toString()); p.color = col; p.alpha = (Color.alpha(col) * s.alpha).toInt() }
        }
        if (stroke) {
            p.style = Paint.Style.STROKE; p.strokeWidth = s.lw.toFloat()
            p.strokeCap = when (s.cap) { "round" -> Paint.Cap.ROUND; "square" -> Paint.Cap.SQUARE; else -> Paint.Cap.BUTT }
            p.strokeJoin = when (s.join) { "round" -> Paint.Join.ROUND; "bevel" -> Paint.Join.BEVEL; else -> Paint.Join.MITER }
            s.dash?.let { p.pathEffect = DashPathEffect(it, 0f) }
        }
        val sh = color(s.shadow)
        if (s.blur > 0 && Color.alpha(sh) > 0) p.setShadowLayer(s.blur.toFloat().coerceAtLeast(0.1f), 0f, s.offY.toFloat(), sh)
        return p
    }
    fun fill() = c.drawPath(path, paint(s.fill, false))
    fun stroke() = c.drawPath(path, paint(s.stroke, true))
    fun clip() { c.clipPath(path) }
    fun fillRect(x: Double, y: Double, w: Double, h: Double) = c.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), paint(s.fill, false))
    fun drawImage(b: Bitmap, x: Double, y: Double, w: Double, h: Double) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG); p.alpha = (255 * s.alpha).toInt()
        c.drawBitmap(b, null, RectF(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat()), p)
    }
    fun createLinearGradient(x0: Double, y0: Double, x1: Double, y1: Double) = Grad(x0, y0, x1, y1)

    // ---- words ----
    /** font is "<weight> <size>px <family>"; families: sans, serif, punch, script (Indian letters get a font that has them). */
    private fun textPaint(str: String): Paint {
        val parts = s.font.trim().split(Regex("\\s+"))
        val weight = parts.getOrNull(0)?.toIntOrNull() ?: 400
        val size = parts.getOrNull(1)?.removeSuffix("px")?.toDoubleOrNull() ?: 10.0
        val fam = parts.getOrNull(2) ?: "sans"
        val p = paint(s.fill, false)
        p.typeface = face(fam, weight, str); p.textSize = size.toFloat()
        p.textAlign = when (s.align) { "center" -> Paint.Align.CENTER; "right", "end" -> Paint.Align.RIGHT; else -> Paint.Align.LEFT }
        return p
    }
    fun measureText(str: String): Double = textPaint(str).measureText(str).toDouble()
    fun fillText(str: String, x: Double, y: Double, maxW: Double = 0.0) {
        val p = textPaint(str)
        val fm = p.fontMetrics
        val yy = when (s.base) { "top", "hanging" -> y - fm.ascent; "middle" -> y - (fm.ascent + fm.descent) / 2; "bottom" -> y - fm.descent; else -> y }
        val w = p.measureText(str)
        if (maxW > 0 && w > maxW) { c.save(); c.translate(x.toFloat(), 0f); c.scale((maxW / w).toFloat(), 1f); c.drawText(str, 0f, yy.toFloat(), p); c.restore() }
        else c.drawText(str, x.toFloat(), yy.toFloat(), p)
    }

    companion object {
        private val cache = HashMap<String, Int>()
        /** A colour written the browser's way: #rgb, #rrggbb, #rrggbbaa, rgb(), rgba(), transparent. */
        fun color(v: String): Int = cache.getOrPut(v) {
            val t = v.trim().lowercase()
            runCatching {
                when {
                    t == "transparent" || t.isEmpty() -> Color.TRANSPARENT
                    t.startsWith("rgb") -> {
                        val n = t.substringAfter("(").substringBefore(")").split(",").map { it.trim() }
                        val a = n.getOrNull(3)?.toFloat() ?: 1f
                        Color.argb((a * 255).toInt().coerceIn(0, 255), n[0].toFloat().toInt(), n[1].toFloat().toInt(), n[2].toFloat().toInt())
                    }
                    t.startsWith("#") && t.length == 4 -> Color.parseColor("#" + t[1] + t[1] + t[2] + t[2] + t[3] + t[3])
                    t.startsWith("#") && t.length == 9 -> { val rgb = Color.parseColor(t.substring(0, 7)); Color.argb(t.substring(7, 9).toInt(16), Color.red(rgb), Color.green(rgb), Color.blue(rgb)) }
                    t == "white" -> Color.WHITE
                    t == "black" -> Color.BLACK
                    else -> Color.parseColor(t)
                }
            }.getOrDefault(Color.BLACK)
        }

        private val faces = HashMap<String, Typeface>()
        private fun asset(file: String): Typeface = faces.getOrPut(file) {
            runCatching { Typeface.createFromAsset(Photos.context().assets, "fonts/$file") }.getOrDefault(Typeface.DEFAULT_BOLD)
        }
        private val INDIAN = Regex("[\\u0900-\\u0D7F]")
        fun face(fam: String, weight: Int, str: String): Typeface = when {
            INDIAN.containsMatchIn(str) -> TextLooks.typeface("friendly", str)
            fam == "serif" -> asset("PlayfairDisplay-Italic.ttf")
            fam == "punch" -> asset("Anton-Regular.ttf")
            fam == "script" -> asset("KaushanScript-Regular.ttf")
            weight >= 700 -> asset("Poppins-ExtraBold.ttf")
            else -> asset("Poppins-SemiBold.ttf")
        }
    }
}
