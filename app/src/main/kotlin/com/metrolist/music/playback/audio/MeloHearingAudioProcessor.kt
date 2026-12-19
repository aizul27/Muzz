/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.playback.audio

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.tanh

/** Pengaturan alat dengar. Dibaca langsung oleh prosesor audio, jadi perubahan terdengar seketika. */
object MeloHearing {
    @Volatile var gainDb = 0f // volume utama 0..12 dB

    @Volatile var leftDb = 0f // telinga kiri -12..+12 dB

    @Volatile var rightDb = 0f // telinga kanan -12..+12 dB

    @Volatile var vocal = 0f // 0..1

    @Volatile var mono = false

    private var loaded = false

    private fun sp(ctx: Context) = ctx.applicationContext.getSharedPreferences("meloflow_hearing", Context.MODE_PRIVATE)

    @Synchronized
    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        val p = sp(ctx)
        gainDb = p.getFloat("gain", 0f)
        leftDb = p.getFloat("left", 0f)
        rightDb = p.getFloat("right", 0f)
        vocal = p.getFloat("vocal", 0f)
        mono = p.getBoolean("mono", false)
    }

    fun save(ctx: Context) {
        sp(ctx).edit()
            .putFloat("gain", gainDb)
            .putFloat("left", leftDb)
            .putFloat("right", rightDb)
            .putFloat("vocal", vocal)
            .putBoolean("mono", mono)
            .apply()
    }

    fun reset(ctx: Context) {
        gainDb = 0f
        leftDb = 0f
        rightDb = 0f
        vocal = 0f
        mono = false
        save(ctx)
    }

    val isNeutral: Boolean get() = gainDb == 0f && leftDb == 0f && rightDb == 0f && vocal == 0f && !mono
}

@UnstableApi
class MeloHearingAudioProcessor(
    ctx: Context,
) : BaseAudioProcessor() {
    init {
        MeloHearing.init(ctx)
    }

    private var encoding = C.ENCODING_INVALID

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val ok =
            inputAudioFormat.channelCount == 2 &&
                (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT || inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT)
        if (!ok) return AudioProcessor.AudioFormat.NOT_SET // tidak ikut memproses format lain
        encoding = inputAudioFormat.encoding
        return inputAudioFormat
    }

    private fun lin(db: Float) = 10.0.pow(db / 20.0).toFloat()

    /** Lembut di dekat batas supaya tidak pecah saat volume dinaikkan. */
    private fun limit(x: Float): Float {
        val a = abs(x)
        if (a <= 0.8f) return x
        val y = 0.8f + 0.2f * tanh((a - 0.8f) / 0.2f)
        return if (x < 0) -y else y
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val out = replaceOutputBuffer(size)

        val neutral = MeloHearing.isNeutral
        val master = MeloHearing.gainDb
        val gl = lin(master + MeloHearing.leftDb)
        val gr = lin(master + MeloHearing.rightDb)
        val v = MeloHearing.vocal
        val mono = MeloHearing.mono

        val is16 = encoding == C.ENCODING_PCM_16BIT
        val step = if (is16) 4 else 8
        val frames = size / step
        for (i in 0 until frames) {
            var l: Float
            var r: Float
            if (is16) {
                l = inputBuffer.getShort() / 32768f
                r = inputBuffer.getShort() / 32768f
            } else {
                l = inputBuffer.getFloat()
                r = inputBuffer.getFloat()
            }
            if (!neutral) {
                if (v > 0f) {
                    // suara penyanyi ada di tengah: perkuat bagian tengah, kurangi bagian samping
                    val m = (l + r) * 0.5f * (1f + 0.9f * v)
                    val s = (l - r) * 0.5f * (1f - 0.5f * v)
                    l = m + s
                    r = m - s
                }
                if (mono) {
                    val m = (l + r) * 0.5f
                    l = m
                    r = m
                }
                l = limit(l * gl)
                r = limit(r * gr)
            }
            if (is16) {
                out.putShort((l.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                out.putShort((r.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
            } else {
                out.putFloat(l)
                out.putFloat(r)
            }
        }
        // sisa byte yang tidak membentuk satu frame penuh diteruskan apa adanya
        while (inputBuffer.hasRemaining()) out.put(inputBuffer.get())
        out.flip()
    }
}
