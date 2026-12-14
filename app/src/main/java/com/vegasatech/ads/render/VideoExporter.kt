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
    fun export(ad: Ad, s: AppState, out: File, seconds: Float = 6f, audio: Sound.Encoded? = null, onProgress: (Float) -> Unit) {
        val frames = (FPS * seconds).toInt()
        val format = MediaFormat.createVideoFormat(MIME, W, H).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, 3_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MIME)
        var muxer: MediaMuxer? = null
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
            var frame = 0
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val idx = codec.dequeueInputBuffer(10_000)
                    if (idx >= 0) {
                        val pts = frame * 1_000_000L / FPS
                        if (frame >= frames) {
                            codec.queueInputBuffer(idx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            // Words fly in over the first 4 seconds; the slow zoom runs the whole video.
                            val sec = frame / FPS.toFloat()
                            AdRenderer.draw(canvas, W, H, ad, s, (sec / 4f).coerceAtMost(1f), sec / seconds)
                            bmp.getPixels(argb, 0, W, 0, 0, W, H)
                            val image = codec.getInputImage(idx)
                            val size: Int
                            if (image != null) {
                                fillImage(image, argb)
                                size = W * H * 3 / 2
                            } else {
                                val buf = codec.getInputBuffer(idx)!!
                                size = fillI420(buf, argb)
                            }
                            codec.queueInputBuffer(idx, 0, size, pts, 0)
                            frame++
                            onProgress(frame / frames.toFloat())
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
            bmp.recycle()
        } finally {
            runCatching { codec.stop() }
            runCatching { codec.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun yuv(c: Int, out: IntArray) {
        val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
        out[0] = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
        out[1] = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
        out[2] = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
    }

    private fun fillImage(img: android.media.Image, argb: IntArray) {
        val planes = img.planes
        val yP = planes[0]; val uP = planes[1]; val vP = planes[2]
        val yBuf = yP.buffer; val yRow = yP.rowStride; val yPix = yP.pixelStride
        val row = ByteArray(W)
        for (y in 0 until H) {
            val base = y * W
            for (x in 0 until W) {
                val c = argb[base + x]
                val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                row[x] = (((66 * r + 129 * g + 25 * b + 128) shr 8) + 16).toByte()
            }
            if (yPix == 1) { yBuf.position(y * yRow); yBuf.put(row, 0, W) }
            else for (x in 0 until W) yBuf.put(y * yRow + x * yPix, row[x])
        }
        val cw = W / 2; val ch = H / 2
        val uBuf = uP.buffer; val vBuf = vP.buffer
        val uRow = uP.rowStride; val vRow = vP.rowStride
        val uPix = uP.pixelStride; val vPix = vP.pixelStride
        val tmp = IntArray(3)
        val uLine = ByteArray(cw); val vLine = ByteArray(cw)
        for (y in 0 until ch) {
            for (x in 0 until cw) {
                yuv(argb[(y * 2) * W + x * 2], tmp)
                uLine[x] = tmp[1].toByte(); vLine[x] = tmp[2].toByte()
            }
            if (uPix == 1 && vPix == 1) {
                uBuf.position(y * uRow); uBuf.put(uLine, 0, cw)
                vBuf.position(y * vRow); vBuf.put(vLine, 0, cw)
            } else {
                for (x in 0 until cw) {
                    uBuf.put(y * uRow + x * uPix, uLine[x])
                    vBuf.put(y * vRow + x * vPix, vLine[x])
                }
            }
        }
    }

    /** Fallback for encoders without image input: planar I420. */
    private fun fillI420(buf: ByteBuffer, argb: IntArray): Int {
        buf.clear()
        val tmp = IntArray(3)
        val ySize = W * H; val cSize = ySize / 4
        val bytes = ByteArray(ySize + cSize * 2)
        for (i in 0 until ySize) { yuv(argb[i], tmp); bytes[i] = tmp[0].toByte() }
        var u = ySize; var v = ySize + cSize
        for (y in 0 until H / 2) for (x in 0 until W / 2) {
            yuv(argb[(y * 2) * W + x * 2], tmp)
            bytes[u++] = tmp[1].toByte(); bytes[v++] = tmp[2].toByte()
        }
        buf.put(bytes, 0, minOf(bytes.size, buf.remaining()))
        return bytes.size
    }
}
