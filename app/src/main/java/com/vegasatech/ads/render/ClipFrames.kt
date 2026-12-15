package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.os.Build

/**
 * Frames of a real video clip, read in order while a scene is drawn.
 * New phones (Android 9+) read small runs of frames in one go (fast); older ones read one picture at a time.
 * Only a few frames are kept at once (as small 16-bit pictures), so even a big clip doesn't fill the phone's memory.
 */
class ClipFrames(path: String, private val startSec: Float) : AutoCloseable {
    private val r = MediaMetadataRetriever()
    private val durSec: Float
    private val count: Int
    private val fps: Float
    private var batchStart = -1
    private var batch: List<Bitmap> = emptyList()
    private var last: Bitmap? = null
    val ok: Boolean

    init {
        var good = false; var d = 0f; var n = 0
        runCatching {
            r.setDataSource(path)
            d = (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toFloatOrNull() ?: 0f) / 1000f
            if (Build.VERSION.SDK_INT >= 28) n = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toIntOrNull() ?: 0
            good = d > 0.5f
        }
        durSec = d; count = n; fps = if (n > 0 && d > 0f) n / d else 25f; ok = good
    }

    /** The picture at [t] seconds into this scene (the clip loops if the scene is longer than what's left of it). */
    fun at(t: Float): Bitmap? {
        if (!ok) return last
        val span = (durSec - startSec).coerceAtLeast(0.5f)
        val sec = startSec + (t % span)
        if (Build.VERSION.SDK_INT >= 28 && count > 0) {
            val i = (sec * fps).toInt().coerceIn(0, count - 1)
            if (batchStart < 0 || i < batchStart || i >= batchStart + batch.size) {
                val take = minOf(BATCH, count - i)
                val p = MediaMetadataRetriever.BitmapParams().apply { preferredConfig = Bitmap.Config.RGB_565 }
                val got = runCatching { r.getFramesAtIndex(i, take, p) }.getOrNull()
                if (!got.isNullOrEmpty()) { batch.forEach { if (it !== last) it.recycle() }; batch = got; batchStart = i }
            }
            val b = batch.getOrNull(i - batchStart)
            if (b != null) { last = b; return b }
            return last
        }
        val b = runCatching { r.getFrameAtTime((sec * 1_000_000).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) }.getOrNull()
        if (b != null) { last?.recycle(); last = b }
        return last
    }

    override fun close() {
        runCatching { r.release() }
        batch.forEach { runCatching { it.recycle() } }
        batch = emptyList(); last = null
    }

    companion object { private const val BATCH = 8 }
}
