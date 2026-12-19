package com.vegasatech.ads.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import java.io.File
import java.nio.ByteBuffer

/**
 * Turns an ad into a short MP4 (9:16, 720x1280, 6 seconds, 30 fps).
 * Frames are drawn with the same renderer as the still ad, so they always match.
 */
object VideoExporter {
    const val W = 720
    const val H = 1280
    private const val FPS = 30
    private const val MIME = MediaFormat.MIMETYPE_VIDEO_AVC

    /** [seconds] long; [audio] = ready sound track (voice + music) or null for a silent video. */
    /** [sceneSeconds]: the part with the scenes (the rest is the end card when [endCard]); [soft]: gentle scene changes for calm music. */
    fun export(ad: Ad, s: AppState, out: File, seconds: Float = 6f, audio: Sound.Encoded? = null, sceneSeconds: Float = seconds, endCard: Boolean = false,
               soft: Boolean = false, onPreview: ((Bitmap, Int) -> Unit)? = null, onProgress: (Float) -> Unit) {
        val frames = (FPS * seconds).toInt()
        var lastPreview = 0L   // a small copy of the frame for the making screen, about twice a second
        val format = MediaFormat.createVideoFormat(MIME, W, H).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 3_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MIME)
        var muxer: MediaMuxer? = null
        val opened = mutableListOf<ClipFrames>()   // every clip opened, closed at the end whatever happens
        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()
            out.parentFile?.mkdirs()
            muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var track = -1
            var muxing = false
            val info = MediaCodec.BufferInfo()
            val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val argb = IntArray(W * H)
            val yP = ByteArray(W * H); val uP = ByteArray(W * H / 4); val vP = ByteArray(W * H / 4)
            // Story video: each scene is the same design with its own picture and words, about 2.6 seconds each
            val scenes = ad.sceneList
            val story = scenes.size > 1
            val sceneAds = if (story) scenes.indices.map { ad.scene(it) } else emptyList()
            val per = if (story) sceneSeconds / scenes.size else seconds
            val fade = if (soft) 0.5f else 0.32f   // seconds of change from one scene to the next; it ends exactly on the next scene's start (a beat)
            val mix = if (story) Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888) else null
            val mixCanvas = mix?.let { Canvas(it) }
            var endBg: Bitmap? = null; var lastScene: Bitmap? = null
            // the warm look goes on the scene pictures only (never on logos or words)
            AdRenderer.grade = (scenes.map { it.bg } + ad.bg).filter { it.isNotBlank() }.toSet()
            val next = if (story) Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888) else null
            val nextCanvas = next?.let { Canvas(it) }
            val fadePaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
            // Scenes with a real moving clip: its frames go behind the words (each scene's still picture is the stand-in).
            // A scene's clip is opened when the scene starts and closed when it ends, so only one is open at a time.
            val sceneList = scenes
            var clipK = -1
            var clipNow: ClipFrames? = null
            var clipNext: ClipFrames? = null
            fun clipOf(k: Int): ClipFrames? {
                val v = sceneList.getOrNull(k)?.video ?: return null
                if (v.isBlank() || !File(v).exists()) return null
                // come-alive clips start on the scene's own picture (from 0); stock clips skip their first second
                return ClipFrames(v, if (File(v).name.startsWith("alive_")) 0f else 1f).also { opened.add(it) }.takeIf { it.ok }
            }
            var liveG: Bitmap? = null
            fun liveFor(k: Int, c: ClipFrames?, t: Float) {
                val b = c?.at(t)
                AdRenderer.live = if (b != null) {
                    // moving clips get the same warm look as the pictures
                    val g = liveG?.takeIf { it.width == b.width && it.height == b.height } ?: Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888).also { liveG?.recycle(); liveG = it }
                    Canvas(g).drawBitmap(b, 0f, 0f, AdRenderer.gradePaint)
                    sceneAds[k].bg.ifBlank { "clip:$k" } to g
                } else null
            }
            var frame = 0
            var inputDone = false
            var outputDone = false
            var lastMove = System.currentTimeMillis()   // the phone's video maker must keep moving

            while (!outputDone) {
                if (System.currentTimeMillis() - lastMove > 15_000) throw IllegalStateException("The phone's video maker stopped responding")
                if (!inputDone) {
                    val idx = codec.dequeueInputBuffer(10_000)
                    if (idx >= 0) {
                        lastMove = System.currentTimeMillis()
                        val pts = frame * 1_000_000L / FPS
                        if (frame >= frames) {
                            codec.queueInputBuffer(idx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            // Words fly in over the first 4 seconds; the slow zoom runs the whole video.
                            // Fast movement needs every frame, slow movement doesn't: the first 1.5 seconds are drawn
                            // at 30 a second, then 15 a second while the words settle, then 10 a second for the slow
                            // zoom (each step is under a pixel, so it looks the same). About 2.3x faster to make.
                            val sec = frame / FPS.toFloat()
                            val ending = story && endCard && sec >= sceneSeconds
                            val k = if (story) (sec / per).toInt().coerceAtMost(scenes.lastIndex) else 0
                            val local = if (ending) per else sec - k * per
                            val fading = story && !ending && k < scenes.lastIndex && local > per - fade
                            if (story && k != clipK) {
                                clipNow?.close(); clipNow = clipNext?.takeIf { clipK == k - 1 } ?: clipOf(k); clipNext = null; clipK = k
                            }
                            val every = when {
                                ending -> if (sec - sceneSeconds < 1.4f) 1 else 2
                                fading -> 1
                                story && clipNow != null -> 2   // real clips move all the time: 15 pictures a second
                                story -> if (local < 1.0f || fading) 1 else 2
                                sec < 1.5f -> 1; sec < 4.2f -> 2; else -> 3
                            }
                            if (frame == 0 || frame % every == 0) {
                                if (ending) {
                                    // End card: the last scene softly blurs away, the shop's name and how to reach them come in
                                    val last = lastScene ?: bmp.copy(Bitmap.Config.ARGB_8888, false).also { lastScene = it }
                                    val bg = endBg ?: VideoFx.endBackground(last).also { endBg = it }
                                    VideoFx.endCard(canvas, W, H, ad, s, sec - sceneSeconds, last, bg)
                                } else if (story) {
                                    // Words fly in fast at the start of each scene, the picture zooms slowly
                                    liveFor(k, clipNow, local)
                                    AdRenderer.draw(canvas, W, H, sceneAds[k], s, (local / 0.9f).coerceAtMost(1f), (local / per).coerceIn(0f, 1f) * (if (clipNow != null) 0.4f else 1f))
                                    if (fading && next != null && nextCanvas != null && mix != null && mixCanvas != null) {
                                        if (clipNext == null && clipK == k) clipNext = clipOf(k + 1)
                                        liveFor(k + 1, clipNext, 0f)
                                        AdRenderer.draw(nextCanvas, W, H, sceneAds[k + 1], s, 0f, 0f)
                                        val u = ((local - (per - fade)) / fade).coerceIn(0f, 1f)
                                        // calm music: soft change with a little warm light; lively: fast swipe and warm light, taking turns
                                        when {
                                            soft -> VideoFx.softChange(canvas, bmp, next, mixCanvas, mix, u, fadePaint)
                                            k % 2 == 0 -> VideoFx.whip(canvas, bmp, next, mixCanvas, mix, u, fade * FPS)
                                            else -> VideoFx.warmLight(canvas, bmp, next, u, 1f)
                                        }
                                    }
                                } else AdRenderer.draw(canvas, W, H, ad, s, (sec / 4f).coerceAtMost(1f), sec / seconds)
                                bmp.getPixels(argb, 0, W, 0, 0, W, H)
                                toPlanes(argb, yP, uP, vP)
                                if (onPreview != null && System.currentTimeMillis() - lastPreview > 500) {
                                    lastPreview = System.currentTimeMillis()
                                    runCatching { onPreview(Bitmap.createScaledBitmap(bmp, W / 4, H / 4, true), k) }
                                }
                            }
                            val image = codec.getInputImage(idx)
                            val size: Int
                            if (image != null) {
                                fillImage(image, yP, uP, vP)
                                size = W * H * 3 / 2
                            } else {
                                val buf = codec.getInputBuffer(idx)!!
                                buf.clear(); buf.put(yP); buf.put(uP); buf.put(vP)
                                size = W * H * 3 / 2
                            }
                            codec.queueInputBuffer(idx, 0, size, pts, 0)
                            frame++
                            if (frame % 3 == 0 || frame == frames) onProgress(frame / frames.toFloat())
                        }
                    }
                }
                var draining = true
                while (draining) {
                    val o = codec.dequeueOutputBuffer(info, 10_000)
                    when {
                        o == MediaCodec.INFO_TRY_AGAIN_LATER -> draining = false
                        o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            track = muxer.addTrack(codec.outputFormat)
                            val aTrack = audio?.let { muxer.addTrack(it.format) }
                            muxer.start(); muxing = true
                            if (audio != null && aTrack != null) audio.samples.forEach { (buf, bi) ->
                                if (bi.presentationTimeUs <= (seconds * 1_000_000).toLong()) { buf.rewind(); muxer.writeSampleData(aTrack, buf, bi) }
                            }
                        }
                        o >= 0 -> {
                            lastMove = System.currentTimeMillis()
                            val data = codec.getOutputBuffer(o)
                            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                            if (info.size > 0 && muxing && data != null) {
                                data.position(info.offset); data.limit(info.offset + info.size)
                                muxer.writeSampleData(track, data, info)
                            }
                            codec.releaseOutputBuffer(o, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) { outputDone = true; draining = false }
                        }
                        else -> {}
                    }
                }
            }
            bmp.recycle(); next?.recycle(); mix?.recycle(); endBg?.recycle(); lastScene?.recycle(); liveG?.recycle()
        } finally {
            AdRenderer.live = null
            AdRenderer.grade = emptySet()
            opened.forEach { runCatching { it.close() } }
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    /** ARGB pixels to the encoder's Y, U and V planes (U and V at half size). */
    internal fun toPlanes(argb: IntArray, yP: ByteArray, uP: ByteArray, vP: ByteArray) {
        for (i in 0 until W * H) {
            val c = argb[i]
            val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
            yP[i] = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).toByte()
        }
        val cw = W / 2
        var k = 0
        for (y in 0 until H / 2) {
            val row = (y * 2) * W
            for (x in 0 until cw) {
                val c = argb[row + x * 2]
                val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                uP[k] = (((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128).toByte()
                vP[k] = (((112 * r - 94 * g - 18 * b + 128) shr 8) + 128).toByte()
                k++
            }
        }
    }

    /** Copies the planes into the encoder's picture, whatever its row layout. */
    internal fun fillImage(img: android.media.Image, yP: ByteArray, uP: ByteArray, vP: ByteArray) {
        val planes = img.planes
        copyPlane(planes[0], yP, W, H)
        copyPlane(planes[1], uP, W / 2, H / 2)
        copyPlane(planes[2], vP, W / 2, H / 2)
    }

    private fun copyPlane(p: android.media.Image.Plane, src: ByteArray, w: Int, h: Int) {
        val buf = p.buffer; val row = p.rowStride; val pix = p.pixelStride
        if (pix == 1) {
            if (row == w) { buf.position(0); buf.put(src, 0, minOf(src.size, buf.remaining())); return }
            for (y in 0 until h) { buf.position(y * row); buf.put(src, y * w, w) }
        } else {
            for (y in 0 until h) { val o = y * row; val so = y * w; for (x in 0 until w) buf.put(o + x * pix, src[so + x]) }
        }
    }
}
