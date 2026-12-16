/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.collage

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/** Path berkas kolase untuk latar mode AMB; kosong = tidak dipakai. */
val AmbCollagePathKey = stringPreferencesKey("meloflowAmbCollagePath")

/** Pembuat kolase foto ala polaroid. Murni android.graphics, tanpa pustaka tambahan. */
object MeloflowCollage {
    /** Nama berkas latar AMB disimpan di filesDir; path-nya dicatat di pengaturan. */
    const val AMB_PREFIX = "amb_collage_"

    fun render(
        photos: List<Bitmap>,
        w: Int,
        h: Int,
        seed: Long,
        blur: Int,
        dark: Int,
        name: String,
        showClock: Boolean,
    ): Bitmap {
        val base = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(base)
        c.drawColor(0xFF0E0E10.toInt())
        if (photos.isNotEmpty()) drawCards(c, photos, w, h, seed)

        val out = if (blur > 0) blurBitmap(base, blur) else base
        val oc = Canvas(out)
        if (dark > 0) {
            oc.drawColor(Color.argb((dark / 100f * 0.92f * 255f).toInt().coerceIn(0, 255), 0, 0, 0))
        }
        drawTexts(oc, w, h, name, showClock)
        return out
    }

    private fun drawCards(
        c: Canvas,
        photos: List<Bitmap>,
        w: Int,
        h: Int,
        seed: Long,
    ) {
        val rnd = java.util.Random(seed)
        val n = max(photos.size, 10).coerceAtMost(24)
        val order = (0 until n).map { it % photos.size }.shuffled(rnd)
        val cols = 2
        val rows = (n + cols - 1) / cols
        val cardW = w * 0.62f
        val rim = cardW * 0.04f
        val bottom = cardW * 0.13f
        val cardH = cardW + rim + bottom
        val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            setShadowLayer(cardW * 0.05f, 0f, cardW * 0.02f, 0x88000000.toInt())
        }
        val pic = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        for (i in 0 until n) {
            val col = i % cols
            val row = i / cols
            val cx = w * (0.24f + 0.52f * col) + (rnd.nextFloat() - 0.5f) * w * 0.2f
            val cy = h * ((row + 0.5f) / rows) + (rnd.nextFloat() - 0.5f) * (h / rows) * 0.55f
            var angle = (rnd.nextFloat() - 0.5f) * 34f
            if (abs(angle) < 5f) angle = if (angle < 0) -5f else 5f
            c.save()
            c.translate(cx, cy)
            c.rotate(angle)
            val card = RectF(-cardW / 2, -cardH / 2, cardW / 2, cardH / 2)
            c.drawRoundRect(card, 6f, 6f, frame)
            val inner = RectF(card.left + rim, card.top + rim, card.right - rim, card.bottom - bottom)
            val bmp = photos[order[i]]
            val dstR = inner.width() / inner.height()
            val srcR = bmp.width.toFloat() / bmp.height
            val src =
                if (srcR > dstR) {
                    val sw = (bmp.height * dstR).toInt()
                    android.graphics.Rect((bmp.width - sw) / 2, 0, (bmp.width + sw) / 2, bmp.height)
                } else {
                    val sh = (bmp.width / dstR).toInt()
                    android.graphics.Rect(0, (bmp.height - sh) / 2, bmp.width, (bmp.height + sh) / 2)
                }
            c.drawBitmap(bmp, src, inner, pic)
            c.restore()
        }
    }

    /** Blur 1..100: kecilkan bertahap lalu besarkan lagi dengan penghalusan. Ringan dan jalan di semua versi Android. */
    private fun blurBitmap(
        src: Bitmap,
        amount: Int,
    ): Bitmap {
        val f = 1f + amount * 0.6f
        val tw = max(6, (src.width / f).toInt())
        val th = max(6, (src.height / f).toInt())
        var cur = src
        var cw = src.width
        var ch = src.height
        while (cw / 2 >= tw && ch / 2 >= th) {
            cw /= 2
            ch /= 2
            cur = Bitmap.createScaledBitmap(cur, cw, ch, true)
        }
        cur = Bitmap.createScaledBitmap(cur, tw, th, true)
        cw = tw
        ch = th
        while (cw * 2 < src.width && ch * 2 < src.height) {
            cw *= 2
            ch *= 2
            cur = Bitmap.createScaledBitmap(cur, cw, ch, true)
        }
        cur = Bitmap.createScaledBitmap(cur, src.width, src.height, true)
        return cur.copy(Bitmap.Config.ARGB_8888, true)
    }

    private fun drawTexts(
        c: Canvas,
        w: Int,
        h: Int,
        name: String,
        showClock: Boolean,
    ) {
        val shadow = 0x99000000.toInt()
        fun paint(
            size: Float,
            tf: Typeface,
        ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size
            typeface = tf
            textAlign = Paint.Align.CENTER
            setShadowLayer(size * 0.12f, 0f, size * 0.04f, shadow)
        }
        val now = Date()
        if (showClock) {
            val date = SimpleDateFormat("EEEE, d MMM", Locale("id", "ID")).format(now)
            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            c.drawText(date, w / 2f, h * 0.17f, paint(w * 0.06f, Typeface.create(Typeface.SERIF, Typeface.NORMAL)))
            c.drawText(time, w / 2f, h * 0.27f, paint(w * 0.27f, Typeface.create(Typeface.SERIF, Typeface.BOLD)))
        }
        if (name.isNotBlank()) {
            val y = if (showClock) h * 0.33f else h * 0.28f
            c.drawText(name.trim(), w / 2f, y, paint(w * 0.11f, Typeface.create(Typeface.SERIF, Typeface.ITALIC)))
        }
    }

    /** Baca foto dengan ukuran dibatasi supaya memori aman. Putaran EXIF ikut diterapkan di Android 9 ke atas. */
    fun decode(
        ctx: Context,
        uri: Uri,
        maxEdge: Int = 900,
    ): Bitmap? =
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(ctx.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { dec, info, _ ->
                    val s = max(info.size.width, info.size.height)
                    if (s > maxEdge) {
                        val r = maxEdge.toFloat() / s
                        dec.setTargetSize(
                            (info.size.width * r).toInt().coerceAtLeast(1),
                            (info.size.height * r).toInt().coerceAtLeast(1),
                        )
                    }
                    dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / sample > maxEdge * 2) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            }
        }.getOrNull()

    /** Simpan ke galeri (Pictures/Meloflow). Android 10 ke atas. */
    fun saveToGallery(
        ctx: Context,
        bmp: Bitmap,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "Meloflow_Kolase_${System.currentTimeMillis()}.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Meloflow")
                }
            val uri =
                ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("tidak bisa membuat berkas")
            ctx.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
        }.isSuccess
    }

    /** Pasang sebagai wallpaper. which: 1 = utama, 2 = kunci, 3 = keduanya. */
    fun setWallpaper(
        ctx: Context,
        bmp: Bitmap,
        which: Int,
    ): Boolean =
        runCatching {
            val wm = android.app.WallpaperManager.getInstance(ctx)
            val flags =
                when (which) {
                    1 -> android.app.WallpaperManager.FLAG_SYSTEM
                    2 -> android.app.WallpaperManager.FLAG_LOCK
                    else -> android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK
                }
            wm.setBitmap(bmp, null, true, flags)
        }.isSuccess

    /** Simpan sebagai latar mode AMB dan kembalikan path-nya. Berkas lama dihapus. */
    fun saveForAmb(
        ctx: Context,
        bmp: Bitmap,
    ): String? =
        runCatching {
            ctx.filesDir.listFiles()?.filter { it.name.startsWith(AMB_PREFIX) }?.forEach { it.delete() }
            val f = File(ctx.filesDir, "$AMB_PREFIX${System.currentTimeMillis()}.jpg")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            f.absolutePath
        }.getOrNull()

    fun clearAmb(ctx: Context) {
        ctx.filesDir.listFiles()?.filter { it.name.startsWith(AMB_PREFIX) }?.forEach { it.delete() }
    }
}
