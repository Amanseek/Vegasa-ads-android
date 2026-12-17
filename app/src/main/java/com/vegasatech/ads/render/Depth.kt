package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.sin

/**
 * Free motion made on the phone (no AI video, no cost) for scenes that only have a still picture:
 * the main thing in the picture (a glass, a person, a product) is cut out and moves a little faster than the
 * background behind it, so the camera seems to move into a real 3D scene. Plus a soft light that sweeps across
 * and a few floating sparkles. If the cut-out isn't possible on this phone, the usual slow zoom is used.
 */
object Depth {
    /** For each picture: (the cut-out thing with see-through around it, the background with the thing softened away). */
    private val layers = ConcurrentHashMap<String, Pair<Bitmap, Bitmap>>()
    private val failed = ConcurrentHashMap.newKeySet<String>()

    fun has(path: String) = layers.containsKey(path)

    /** Prepares the layers for one picture. Call off the main thread (it waits up to a few seconds for the phone's AI). */
    fun prepare(path: String, photo: Bitmap) {
        if (path.isBlank() || layers.containsKey(path) || path in failed) return
        runCatching {
            val small = scaled(photo, 720)
            val seg = SubjectSegmentation.getClient(SubjectSegmenterOptions.Builder().enableForegroundBitmap().build())
            val res = try { Tasks.await(seg.process(InputImage.fromBitmap(small, 0)), 6, TimeUnit.SECONDS) } finally { seg.close() }
            val fg = res.foregroundBitmap ?: error("no subject")
            // a subject that fills almost nothing or almost everything gives no depth: skip
            val cover = coverage(fg)
            if (cover < 0.04f || cover > 0.75f) error("subject too small or too big")
            // background: the picture with the subject area replaced by a very soft blur of itself (so it never shows twice)
            val blur = Bitmap.createScaledBitmap(Bitmap.createScaledBitmap(small, small.width / 24 + 1, small.height / 24 + 1, true), small.width, small.height, true)
            val hole = Bitmap.createBitmap(small.width, small.height, Bitmap.Config.ARGB_8888)
            Canvas(hole).apply {
                drawBitmap(blur, 0f, 0f, null)
                // the subject's shape, grown a few pixels each way so its edges are covered too
                val mask = Bitmap.createBitmap(small.width, small.height, Bitmap.Config.ARGB_8888)
                Canvas(mask).apply { val d = small.width * 0.012f; for (ox in -1..1) for (oy in -1..1) drawBitmap(fg, ox * d, oy * d, null) }
                drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })
                mask.recycle()
            }
            val bg = small.copy(Bitmap.Config.ARGB_8888, true)
            Canvas(bg).drawBitmap(hole, 0f, 0f, null)
            hole.recycle(); blur.recycle()
            layers[path] = fg to bg
        }.onFailure { failed.add(path) }
    }

    /**
     * Draws the picture with depth motion into the whole frame. [z] runs 0..1 through the scene.
     * Returns false if there are no layers for it (the caller draws the usual zoom).
     */
    fun draw(c: Canvas, W: Int, H: Int, path: String, z: Float, alpha: Int, p: Paint): Boolean {
        val (fg, bg) = layers[path] ?: return false
        val e = z * z * (3 - 2 * z)
        fun place(b: Bitmap, zoom: Float, dx: Float, dy: Float) {
            val sc = max(W / b.width.toFloat(), H / b.height.toFloat()) * zoom
            val iw = b.width * sc; val ih = b.height * sc
            c.drawBitmap(b, null, RectF((W - iw) / 2 + dx, (H - ih) / 2 + dy, (W + iw) / 2 + dx, (H + ih) / 2 + dy), p)
        }
        p.alpha = alpha
        place(bg, 1.04f + 0.04f * e, -W * 0.015f * e, 0f)                  // the background drifts slowly
        place(fg, 1.04f + 0.13f * e, -W * 0.045f * e, -H * 0.012f * e)      // the thing comes towards you, faster
        p.alpha = 255
        return true
    }

    /** A soft light that sweeps across once per scene, and a few sparkles floating up. Very light, never over the words' contrast. */
    fun glow(c: Canvas, W: Int, H: Int, z: Float, seed: Int, p: Paint) {
        val x = -W * 0.6f + W * 2.2f * z
        p.shader = LinearGradient(x - W * 0.35f, 0f, x + W * 0.35f, H * 0.25f,
            intArrayOf(Color.argb(0, 255, 255, 255), Color.argb(34, 255, 246, 220), Color.argb(0, 255, 255, 255)), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        p.shader = null
        val r = java.util.Random(seed.toLong())
        repeat(9) {
            val bx = r.nextFloat() * W; val by = r.nextFloat() * H; val sp = 0.06f + r.nextFloat() * 0.10f; val rad = (3 + r.nextFloat() * 6) * W / 1080f
            val y = ((by - H * sp * z * 3) % H + H) % H
            val a = (40 + 60 * (0.5f + 0.5f * sin((z * 6 + it) * 1.7f))).toInt()
            p.color = Color.argb(a, 255, 240, 200)
            c.drawCircle(bx + sin(z * 4 + it) * 12f, y, rad, p)
        }
    }

    fun clear() { layers.values.forEach { (a, b) -> runCatching { a.recycle(); b.recycle() } }; layers.clear(); failed.clear() }

    private fun scaled(b: Bitmap, side: Int): Bitmap {
        val s = side / max(b.width, b.height).toFloat()
        return if (s >= 1f) b.copy(Bitmap.Config.ARGB_8888, false) else Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true)
    }
    private fun coverage(fg: Bitmap): Float {
        var n = 0; var t = 0
        val row = IntArray(fg.width)
        var y = 0
        while (y < fg.height) { fg.getPixels(row, 0, fg.width, 0, y, fg.width, 1); var x = 0; while (x < fg.width) { t++; if (Color.alpha(row[x]) > 128) n++; x += 6 }; y += 6 }
        return if (t == 0) 0f else n / t.toFloat()
    }
}
