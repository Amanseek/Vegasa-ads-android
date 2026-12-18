package com.vegasatech.ads.render

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

/** Mixes the voice and the music into one sound track and turns it into AAC for the MP4. */
object Sound {
    const val RATE = 44_100

    class Pcm(val data: ShortArray, val rate: Int, val channels: Int) {
        val seconds: Float get() = data.size / channels / rate.toFloat()
    }

    /** Ready-to-mux sound: format plus encoded pieces with their timing. */
    class Encoded(val format: MediaFormat, val samples: List<Pair<ByteBuffer, MediaCodec.BufferInfo>>)

    /** Reads a WAV file (16-bit). */
    fun readWav(f: File): Pcm {
        val b = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        var ch = 1; var rate = 24_000; var bits = 16
        var pos = 12
        while (pos + 8 <= b.limit()) {
            val id = String(ByteArray(4) { b.get(pos + it) })
            val size = b.getInt(pos + 4)
            if (id == "fmt ") { ch = b.getShort(pos + 10).toInt(); rate = b.getInt(pos + 12); bits = b.getShort(pos + 22).toInt() }
            if (id == "data") {
                val n = min(size, b.limit() - pos - 8)
                require(bits == 16) { "Unsupported voice format" }
                val out = ShortArray(n / 2)
                b.position(pos + 8); b.asShortBuffer().get(out, 0, out.size)
                return Pcm(out, rate, ch)
            }
            pos += 8 + size + (size and 1)
        }
        error("No sound in voice file")
    }

    /** Decodes an MP3 (or any audio the phone can play) to 16-bit PCM. */
    fun decode(f: File): Pcm {
        val ex = MediaExtractor()
        ex.setDataSource(f.absolutePath)
        val track = (0 until ex.trackCount).first { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true }
        ex.selectTrack(track)
        val fmt = ex.getTrackFormat(track)
        val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
        dec.configure(fmt, null, null, 0); dec.start()
        var rate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        val chunks = ArrayList<ShortArray>(); var total = 0
        val info = MediaCodec.BufferInfo(); var inDone = false; var outDone = false
        try {
            while (!outDone) {
                if (!inDone) {
                    val i = dec.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val buf = dec.getInputBuffer(i)!!
                        val n = ex.readSampleData(buf, 0)
                        if (n < 0) { dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { dec.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = dec.dequeueOutputBuffer(info, 10_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    rate = dec.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = dec.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else if (o >= 0) {
                    val buf = dec.getOutputBuffer(o)!!
                    buf.position(info.offset); buf.limit(info.offset + info.size)
                    val s = ShortArray(info.size / 2); buf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(s)
                    chunks.add(s); total += s.size
                    dec.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                }
            }
        } finally { runCatching { dec.stop() }; dec.release(); ex.release() }
        val all = ShortArray(total); var p = 0
        chunks.forEach { System.arraycopy(it, 0, all, p, it.size); p += it.size }
        return Pcm(all, rate, ch)
    }

    /** Sample of [pcm] at time [t] seconds on channel [c] (simple resampling). */
    private fun at(pcm: Pcm, t: Double, c: Int): Float {
        val pos = t * pcm.rate
        val i = pos.toInt(); if (i < 0) return 0f
        val frames = pcm.data.size / pcm.channels
        if (i + 1 >= frames) return 0f
        val cc = if (c < pcm.channels) c else 0
        val a = pcm.data[i * pcm.channels + cc]; val b = pcm.data[(i + 1) * pcm.channels + cc]
        val f = (pos - i).toFloat()
        return a + (b - a) * f
    }

    /**
     * Voice on top, music underneath. The music gets quieter while the voice speaks,
     * fades in at the start and out at the end. Stereo, 44.1 kHz.
     */
    /** [musicStart]: where in the music to begin (its first beat), so the scene changes land on the beat. */
    fun mix(voice: Pcm?, music: Pcm?, seconds: Float, voiceStart: Float = 0.6f, musicStart: Float = 0f): ShortArray {
        val frames = (seconds * RATE).toInt()
        val out = ShortArray(frames * 2)
        val vEnd = voice?.let { voiceStart + it.seconds } ?: 0f
        for (i in 0 until frames) {
            val t = i / RATE.toDouble()
            val talking = voice != null && t >= voiceStart - 0.3 && t <= vEnd + 0.3
            var mv = if (music == null) 0f else if (talking) 0.22f else 0.6f
            val fadeIn = if (musicStart > 0f) 0.12 else 0.8   // starting on a beat: a very short fade so the first beat is heard
            if (t < fadeIn) mv *= (t / fadeIn).toFloat()
            if (t > seconds - 1.2) mv *= ((seconds - t) / 1.2).toFloat().coerceAtLeast(0f)
            for (c in 0..1) {
                var v = 0f
                if (music != null) v += at(music, (t + musicStart) % music.seconds.toDouble(), c) * mv
                if (voice != null && t >= voiceStart) v += at(voice, t - voiceStart, c) * 1.0f
                out[i * 2 + c] = v.toInt().coerceIn(-32768, 32767).toShort()
            }
        }
        return out
    }

    /** Encodes stereo 44.1 kHz PCM to AAC. */
    fun encodeAac(pcm: ShortArray): Encoded {
        val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RATE, 2).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start()
        val bytes = ByteBuffer.allocate(pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        bytes.asShortBuffer().put(pcm); val raw = bytes.array()
        val samples = ArrayList<Pair<ByteBuffer, MediaCodec.BufferInfo>>()
        var outFormat: MediaFormat? = null
        val info = MediaCodec.BufferInfo()
        var off = 0; var inDone = false; var outDone = false
        try {
            while (!outDone) {
                if (!inDone) {
                    val i = enc.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val buf = enc.getInputBuffer(i)!!; buf.clear()
                        val n = min(buf.remaining(), raw.size - off) and 3.inv()
                        val pts = (off / 4L) * 1_000_000L / RATE
                        if (n <= 0) { enc.queueInputBuffer(i, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else { buf.put(raw, off, n); enc.queueInputBuffer(i, 0, n, pts, 0); off += n }
                    }
                }
                val o = enc.dequeueOutputBuffer(info, 10_000)
                if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) outFormat = enc.outputFormat
                else if (o >= 0) {
                    val buf = enc.getOutputBuffer(o)!!
                    if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0) {
                        buf.position(info.offset); buf.limit(info.offset + info.size)
                        val copy = ByteBuffer.allocate(info.size); copy.put(buf); copy.flip()
                        val bi = MediaCodec.BufferInfo(); bi.set(0, info.size, info.presentationTimeUs, info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM.inv())
                        samples.add(copy to bi)
                    }
                    enc.releaseOutputBuffer(o, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                }
            }
        } finally { runCatching { enc.stop() }; enc.release() }
        return Encoded(outFormat ?: error("No sound format"), samples)
    }
}
