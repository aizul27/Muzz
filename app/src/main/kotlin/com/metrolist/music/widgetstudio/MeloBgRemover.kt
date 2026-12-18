package com.metrolist.music.widgetstudio

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** Menghapus latar foto orang langsung di HP (model ikut di dalam aplikasi, tanpa internet). */
object MeloBgRemover {
    /** Mengembalikan foto dengan latar transparan dan dipotong pas ke orangnya, atau null kalau gagal. */
    suspend fun cutout(src: Bitmap): Bitmap? =
        suspendCancellableCoroutine { cont ->
            try {
                val opts =
                    SelfieSegmenterOptions.Builder()
                        .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                        .build()
                val segmenter = Segmentation.getClient(opts)
                segmenter.process(InputImage.fromBitmap(src, 0))
                    .addOnSuccessListener { mask ->
                        val out =
                            try {
                                applyMask(src, mask.buffer, mask.width, mask.height)
                            } catch (_: Throwable) {
                                null
                            }
                        segmenter.close()
                        if (cont.isActive) cont.resume(out)
                    }.addOnFailureListener {
                        segmenter.close()
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    private fun applyMask(
        src: Bitmap,
        buffer: java.nio.ByteBuffer,
        mw: Int,
        mh: Int,
    ): Bitmap? {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val conf = FloatArray(mw * mh)
        buffer.rewind()
        for (i in conf.indices) conf[i] = buffer.float
        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1
        for (y in 0 until h) {
            val my = (y * mh / h).coerceAtMost(mh - 1)
            for (x in 0 until w) {
                val mx = (x * mw / w).coerceAtMost(mw - 1)
                val c = conf[my * mw + mx]
                // tepi dibuat halus: di bawah 0.35 hilang, di atas 0.75 utuh
                val a = ((c - 0.35f) / 0.4f).coerceIn(0f, 1f)
                val p = pixels[y * w + x]
                val alpha = (Color.alpha(p) * a).toInt()
                pixels[y * w + x] = Color.argb(alpha, Color.red(p), Color.green(p), Color.blue(p))
                if (alpha > 40) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < minX || maxY < minY) return null
        val full = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
        val cw = maxX - minX + 1
        val ch = maxY - minY + 1
        return Bitmap.createBitmap(full, minX, minY, cw, ch)
    }
}
