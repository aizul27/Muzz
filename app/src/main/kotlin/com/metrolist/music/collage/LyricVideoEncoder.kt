/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.collage

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.min

/** Penyandi video (H.264) dan pemotong audio (hasilnya AAC) memakai MediaCodec bawaan Android. */
object LyricVideoEncoder {
    private const val W = 720
    private const val H = 1280
    private const val FPS = 30
    private const val TIMEOUT_US = 10_000L

    /**
     * Ambil bagian [startUs, startUs+durUs] dari [src] (m4a/webm apa pun yang bisa dibaca Android),
     * beri fade masuk/keluar, lalu simpan sebagai AAC di [out]. Mengembalikan true kalau berhasil.
     */
    fun clipAudio(
        src: File,
        startUs: Long,
        durUs: Long,
        out: File,
    ): Boolean =
        runCatching {
            val extractor = MediaExtractor()
            extractor.setDataSource(src.path)
            var track = -1
            var inFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                if ((f.getString(MediaFormat.KEY_MIME) ?: "").startsWith("audio/")) {
                    track = i
                    inFormat = f
                    break
                }
            }
            require(track >= 0 && inFormat != null) { "tidak ada trek audio" }
            extractor.selectTrack(track)
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val decoder = MediaCodec.createDecoderByType(inFormat.getString(MediaFormat.KEY_MIME)!!)
            decoder.configure(inFormat, null, null, 0)
            decoder.start()

            var rate = inFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = inFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            val pcm = java.io.ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inDone = false
            var outDone = false
            var framesKept = 0L
            var framesWanted = Long.MAX_VALUE
            val endUs = startUs + durUs
            while (!outDone) {
                if (!inDone) {
                    val ii = decoder.dequeueInputBuffer(TIMEOUT_US)
                    if (ii >= 0) {
                        val buf = decoder.getInputBuffer(ii)!!
                        val size = extractor.readSampleData(buf, 0)
                        val st = extractor.sampleTime
                        if (size < 0 || st > endUs + 200_000) {
                            decoder.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inDone = true
                        } else {
                            decoder.queueInputBuffer(ii, 0, size, st, 0)
                            extractor.advance()
                        }
                    }
                }
                val oi = decoder.dequeueOutputBuffer(info, TIMEOUT_US)
                when {
                    oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val of = decoder.outputFormat
                        rate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        framesWanted = durUs * rate / 1_000_000L
                    }
                    oi >= 0 -> {
                        if (framesWanted == Long.MAX_VALUE) framesWanted = durUs * rate / 1_000_000L
                        val ob = decoder.getOutputBuffer(oi)!!
                        val frames = info.size / (2 * channels)
                        val bufStart = info.presentationTimeUs
                        val bufEnd = bufStart + frames * 1_000_000L / rate
                        if (info.size > 0 && bufEnd > startUs && framesKept < framesWanted) {
                            val skip = if (bufStart < startUs) ((startUs - bufStart) * rate / 1_000_000L).toInt() else 0
                            val take = min((frames - skip).toLong(), framesWanted - framesKept).toInt()
                            if (take > 0) {
                                val arr = ByteArray(take * 2 * channels)
                                ob.position(info.offset + skip * 2 * channels)
                                ob.get(arr, 0, arr.size)
                                pcm.write(arr)
                                framesKept += take
                            }
                        }
                        decoder.releaseOutputBuffer(oi, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 || framesKept >= framesWanted) outDone = true
                    }
                }
            }
            decoder.stop()
            decoder.release()
            extractor.release()

            val bytes = pcm.toByteArray()
            require(bytes.isNotEmpty()) { "audio kosong" }
            // fade masuk 0,6 detik dan keluar 1,5 detik
            val sb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val totalFrames = bytes.size / (2 * channels)
            val fadeIn = (0.6f * rate).toInt()
            val fadeOut = (1.5f * rate).toInt()
            for (f in 0 until totalFrames) {
                var g = 1f
                if (f < fadeIn) g = f.toFloat() / fadeIn
                if (f > totalFrames - fadeOut) g = min(g, (totalFrames - f).toFloat() / fadeOut)
                if (g < 1f) {
                    for (c in 0 until channels) {
                        val k = f * channels + c
                        sb.put(k, (sb.get(k) * g).toInt().toShort())
                    }
                }
            }
            encodeAac(bytes, rate, channels, out)
            true
        }.onFailure { android.util.Log.e("LyricVideo", "gagal", it) }.getOrDefault(false)

    private fun encodeAac(
        pcm: ByteArray,
        rate: Int,
        channels: Int,
        out: File,
    ) {
        val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, channels)
        fmt.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
        fmt.setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
        fmt.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 65_536)
        val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        enc.start()
        if (out.exists()) out.delete()
        val muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var track = -1
        var started = false
        val info = MediaCodec.BufferInfo()
        var pos = 0
        var inDone = false
        var outDone = false
        val bytesPerFrame = 2 * channels
        while (!outDone) {
            if (!inDone) {
                val ii = enc.dequeueInputBuffer(TIMEOUT_US)
                if (ii >= 0) {
                    val buf = enc.getInputBuffer(ii)!!
                    buf.clear()
                    val n = min(buf.remaining(), pcm.size - pos)
                    if (n <= 0) {
                        enc.queueInputBuffer(ii, 0, 0, (pos / bytesPerFrame) * 1_000_000L / rate, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inDone = true
                    } else {
                        val aligned = n - (n % bytesPerFrame)
                        buf.put(pcm, pos, aligned)
                        enc.queueInputBuffer(ii, 0, aligned, (pos / bytesPerFrame) * 1_000_000L / rate, 0)
                        pos += aligned
                    }
                }
            }
            val oi = enc.dequeueOutputBuffer(info, TIMEOUT_US)
            when {
                oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    track = muxer.addTrack(enc.outputFormat)
                    muxer.start()
                    started = true
                }
                oi >= 0 -> {
                    val ob = enc.getOutputBuffer(oi)!!
                    if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0
                    if (info.size > 0 && started) {
                        ob.position(info.offset)
                        ob.limit(info.offset + info.size)
                        muxer.writeSampleData(track, ob, info)
                    }
                    enc.releaseOutputBuffer(oi, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outDone = true
                }
            }
        }
        enc.stop()
        enc.release()
        if (started) muxer.stop()
        muxer.release()
    }

    /**
     * Gambar semua bingkai ke penyandi video, lalu gabungkan dengan audio [audioClip] (boleh null) menjadi [out].
     * [onProgress] dipanggil 0..1.
     */
    fun encodeVideo(
        renderer: LyricFrameRenderer,
        audioClip: File?,
        out: File,
        onProgress: (Float) -> Unit,
    ): Boolean =
        runCatching {
            if (out.exists()) out.delete()
            val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, W, H)
            fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            fmt.setInteger(MediaFormat.KEY_BIT_RATE, 5_000_000)
            fmt.setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching { fmt.setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0) }
            }
            val enc = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = enc.createInputSurface()
            enc.start()

            val muxer = MediaMuxer(out.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var vTrack = -1
            var started = false
            val audioExtractor: MediaExtractor? =
                if (audioClip != null && audioClip.exists()) {
                    MediaExtractor()
                        .also { it.setDataSource(audioClip.path) }
                        .takeIf { it.trackCount > 0 }
                        ?.also { it.selectTrack(0) }
                } else {
                    null
                }
            val audioFormat: MediaFormat? = audioExtractor?.getTrackFormat(0)
            var aTrack = -1
            val info = MediaCodec.BufferInfo()
            var outCount = 0L

            fun drain(untilEos: Boolean) {
                while (true) {
                    val oi = enc.dequeueOutputBuffer(info, if (untilEos) TIMEOUT_US else 0)
                    when {
                        oi == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!untilEos) return
                        }
                        oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            vTrack = muxer.addTrack(enc.outputFormat)
                            if (audioFormat != null) aTrack = muxer.addTrack(audioFormat)
                            muxer.start()
                            started = true
                        }
                        oi >= 0 -> {
                            val ob = enc.getOutputBuffer(oi)!!
                            if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) info.size = 0
                            if (info.size > 0 && started) {
                                info.presentationTimeUs = outCount * 1_000_000L / FPS
                                ob.position(info.offset)
                                ob.limit(info.offset + info.size)
                                muxer.writeSampleData(vTrack, ob, info)
                                outCount++
                            }
                            enc.releaseOutputBuffer(oi, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) return
                        }
                    }
                }
            }

            val totalFrames = (renderer.durationMs * FPS / 1000L).toInt()
            for (frame in 0 until totalFrames) {
                val canvas = try { surface.lockHardwareCanvas() } catch (e: Exception) { surface.lockCanvas(null) }
                renderer.draw(canvas, W, H, frame * 1000L / FPS)
                surface.unlockCanvasAndPost(canvas)
                drain(false)
                if (frame % 10 == 0) onProgress(frame.toFloat() / totalFrames * 0.92f)
            }
            enc.signalEndOfInputStream()
            drain(true)
            enc.stop()
            enc.release()
            surface.release()

            // tulis audio setelah video
            val ex = audioExtractor
            if (ex != null && started && aTrack >= 0) {
                val buf = ByteBuffer.allocate(256 * 1024)
                val ai = MediaCodec.BufferInfo()
                while (true) {
                    buf.clear()
                    val size = ex.readSampleData(buf, 0)
                    if (size < 0) break
                    ai.offset = 0
                    ai.size = size
                    ai.presentationTimeUs = ex.sampleTime
                    ai.flags = MediaCodec.BUFFER_FLAG_KEY_FRAME
                    muxer.writeSampleData(aTrack, buf, ai)
                    ex.advance()
                }
            }
            ex?.release()
            if (started) muxer.stop()
            muxer.release()
            onProgress(1f)
            started && outCount > 0
        }.onFailure { android.util.Log.e("LyricVideo", "gagal", it) }.getOrDefault(false)
}
