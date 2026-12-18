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
import android.graphics.Shader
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
import kotlin.math.min

/** Path berkas kolase untuk latar mode AMB; kosong = tidak dipakai. */
val AmbCollagePathKey = stringPreferencesKey("meloflowAmbCollagePath")

enum class MusicStyle(
    val label: String,
) {
    NONE("Tanpa"),
    PLAYER("Pemutar"),
    VINYL("Piringan"),
    WAVE("Gelombang"),
}

class MusicInfo(
    val title: String,
    val artist: String,
    val cover: Bitmap?,
)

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
        music: MusicStyle = MusicStyle.NONE,
        info: MusicInfo? = null,
        notes: Boolean = false,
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
        drawMusic(oc, w, h, music, info, notes, seed)
        drawTexts(oc, w, h, name, showClock)
        return out
    }

    /** Setiap foto dipakai tepat satu kali. Ukuran dan susunan kartu menyesuaikan jumlah foto. */
    private fun drawCards(
        c: Canvas,
        photos: List<Bitmap>,
        w: Int,
        h: Int,
        seed: Long,
    ) {
        val rnd = java.util.Random(seed)
        val n = photos.size
        val order = photos.indices.toList().shuffled(rnd)
        val cols = if (n <= 3) 1 else if (n <= 8) 2 else 3
        val rows = (n + cols - 1) / cols
        val overlap = if (rows > 4) 1.35f else 1.15f
        val cardHNeeded = h / rows.toFloat() * overlap
        val cardW = min(min(cardHNeeded / 1.17f, w / cols * 1.3f), w * 0.86f)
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
            // baris terakhir yang tidak penuh dipusatkan
            val inRow = if (row == rows - 1) n - row * cols else cols
            val slotW = w.toFloat() / inRow
            val cx = slotW * (col + 0.5f) + (rnd.nextFloat() - 0.5f) * slotW * 0.22f
            val cy = h * ((row + 0.5f) / rows) + (rnd.nextFloat() - 0.5f) * (h / rows) * 0.30f
            var angle = (rnd.nextFloat() - 0.5f) * 30f
            if (abs(angle) < 4f) angle = if (angle < 0) -4f else 4f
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

    // ---------------- elemen musik ----------------

    private fun drawMusic(
        c: Canvas,
        w: Int,
        h: Int,
        style: MusicStyle,
        info: MusicInfo?,
        notes: Boolean,
        seed: Long,
    ) {
        val title = info?.title?.takeIf { it.isNotBlank() } ?: "Judul lagu"
        val artist = info?.artist?.takeIf { it.isNotBlank() } ?: "Nama artis"
        val rnd = java.util.Random(seed xor 0x5DEECE66DL)
        if (notes) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textAlign = Paint.Align.CENTER
                setShadowLayer(10f, 0f, 3f, 0x88000000.toInt())
            }
            val glyphs = listOf("♪", "♫", "♬", "♩")
            for (i in 0 until 12) {
                p.textSize = w * (0.05f + rnd.nextFloat() * 0.07f)
                p.alpha = 120 + rnd.nextInt(100)
                val x = w * (0.08f + rnd.nextFloat() * 0.84f)
                val y = h * (0.06f + rnd.nextFloat() * 0.88f)
                c.save()
                c.rotate((rnd.nextFloat() - 0.5f) * 40f, x, y)
                c.drawText(glyphs[i % glyphs.size], x, y, p)
                c.restore()
            }
        }
        when (style) {
            MusicStyle.NONE -> {}
            MusicStyle.PLAYER -> drawPlayer(c, w, h, title, artist, info?.cover)
            MusicStyle.VINYL -> drawVinyl(c, w, h, title, artist, info?.cover)
            MusicStyle.WAVE -> drawWave(c, w, h, title, artist, seed)
        }
    }

    private fun centeredText(
        c: Canvas,
        text: String,
        x: Float,
        y: Float,
        size: Float,
        bold: Boolean,
        alpha: Int,
        maxW: Float,
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.alpha = alpha
            textSize = size
            typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL))
            textAlign = Paint.Align.CENTER
            setShadowLayer(size * 0.2f, 0f, size * 0.06f, 0x99000000.toInt())
        }
        var t = text
        while (t.length > 1 && p.measureText(t) > maxW) t = t.dropLast(1)
        if (t.length < text.length) t = "$t..."
        c.drawText(t, x, y, p)
    }

    private fun triangle(
        c: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        right: Boolean,
        paint: Paint,
    ) {
        val d = if (right) 1f else -1f
        val path = android.graphics.Path().apply {
            moveTo(cx - d * size * 0.5f, cy - size * 0.6f)
            lineTo(cx + d * size * 0.6f, cy)
            lineTo(cx - d * size * 0.5f, cy + size * 0.6f)
            close()
        }
        c.drawPath(path, paint)
    }

    private fun drawPlayer(
        c: Canvas,
        w: Int,
        h: Int,
        title: String,
        artist: String,
        cover: Bitmap?,
    ) {
        val cw = w * 0.86f
        val ch = w * 0.42f
        val left = (w - cw) / 2f
        val top = h * 0.80f - ch / 2f
        val rect = RectF(left, top, left + cw, top + ch)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x40FFFFFF
            setShadowLayer(w * 0.03f, 0f, w * 0.012f, 0x66000000)
        }
        c.drawRoundRect(rect, w * 0.05f, w * 0.05f, fill)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = 0x88FFFFFF.toInt()
        }
        c.drawRoundRect(rect, w * 0.05f, w * 0.05f, border)

        val pad = cw * 0.05f
        val cs = ch * 0.44f
        val cr = RectF(left + pad, top + pad, left + pad + cs, top + pad + cs)
        if (cover != null) {
            val path = android.graphics.Path().apply { addRoundRect(cr, cs * 0.16f, cs * 0.16f, android.graphics.Path.Direction.CW) }
            c.save()
            c.clipPath(path)
            c.drawBitmap(cover, null, cr, Paint(Paint.FILTER_BITMAP_FLAG))
            c.restore()
        } else {
            val g = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.LinearGradient(cr.left, cr.top, cr.right, cr.bottom, 0xFFFF6A88.toInt(), 0xFF6A5CFF.toInt(), Shader.TileMode.CLAMP)
            }
            c.drawRoundRect(cr, cs * 0.16f, cs * 0.16f, g)
        }
        val tx = cr.right + pad
        val tw = left + cw - pad - tx
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = w * 0.05f
            typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
        }
        fun fit(s: String, p: Paint): String {
            var t = s
            while (t.length > 1 && p.measureText(t) > tw) t = t.dropLast(1)
            return if (t.length < s.length) "$t..." else t
        }
        c.drawText(fit(title, tp), tx, cr.top + cs * 0.45f, tp)
        tp.typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL))
        tp.textSize = w * 0.037f
        tp.alpha = 190
        c.drawText(fit(artist, tp), tx, cr.top + cs * 0.88f, tp)

        // progres
        val py = top + ch * 0.66f
        val px0 = left + pad
        val px1 = left + cw - pad
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x55FFFFFF
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(px0, py, px1, py, track)
        val done = Paint(track).apply { color = Color.WHITE }
        val kx = px0 + (px1 - px0) * 0.38f
        c.drawLine(px0, py, kx, py, done)
        c.drawCircle(kx, py, 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        val tm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 170
            textSize = w * 0.03f
        }
        c.drawText("1:24", px0, py + w * 0.045f, tm)
        tm.textAlign = Paint.Align.RIGHT
        c.drawText("3:42", px1, py + w * 0.045f, tm)

        // tombol
        val cy = top + ch * 0.88f
        val cx = left + cw / 2f
        val ip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val sz = w * 0.03f
        triangle(c, cx - cw * 0.22f, cy, sz, false, ip)
        c.drawRect(cx - cw * 0.22f - sz * 0.9f, cy - sz * 0.6f, cx - cw * 0.22f - sz * 0.65f, cy + sz * 0.6f, ip)
        c.drawCircle(cx, cy, sz * 1.45f, ip)
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF222222.toInt() }
        c.drawRect(cx - sz * 0.5f, cy - sz * 0.6f, cx - sz * 0.15f, cy + sz * 0.6f, dark)
        c.drawRect(cx + sz * 0.15f, cy - sz * 0.6f, cx + sz * 0.5f, cy + sz * 0.6f, dark)
        triangle(c, cx + cw * 0.22f, cy, sz, true, ip)
        c.drawRect(cx + cw * 0.22f + sz * 0.65f, cy - sz * 0.6f, cx + cw * 0.22f + sz * 0.9f, cy + sz * 0.6f, ip)
    }

    private fun drawVinyl(
        c: Canvas,
        w: Int,
        h: Int,
        title: String,
        artist: String,
        cover: Bitmap?,
    ) {
        val r = w * 0.30f
        val cx = w * 0.5f
        val cy = h * 0.80f
        val disc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF111111.toInt()
            setShadowLayer(w * 0.04f, 0f, w * 0.015f, 0xAA000000.toInt())
        }
        c.drawCircle(cx, cy, r, disc)
        val groove = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = 0x26FFFFFF
        }
        for (i in 1..9) c.drawCircle(cx, cy, r * (0.40f + 0.062f * i), groove)
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.SweepGradient(
                cx, cy,
                intArrayOf(0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF, 0x38FFFFFF, 0x00FFFFFF),
                floatArrayOf(0f, 0.12f, 0.5f, 0.62f, 1f),
            )
        }
        c.drawCircle(cx, cy, r, sheen)
        val lr = r * 0.36f
        if (cover != null) {
            val path = android.graphics.Path().apply { addCircle(cx, cy, lr, android.graphics.Path.Direction.CW) }
            c.save()
            c.clipPath(path)
            c.drawBitmap(cover, null, RectF(cx - lr, cy - lr, cx + lr, cy + lr), Paint(Paint.FILTER_BITMAP_FLAG))
            c.restore()
        } else {
            c.drawCircle(cx, cy, lr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE0405A.toInt() })
        }
        c.drawCircle(cx, cy, r * 0.045f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt() })
        // lengan jarum
        val px = w * 0.90f
        val py = h * 0.66f
        c.drawCircle(px, py, w * 0.035f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFBBBBBB.toInt() })
        val arm = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFEAEAEA.toInt()
            strokeWidth = w * 0.014f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(px, py, cx + r * 0.62f, cy - r * 0.42f, arm)
        c.drawCircle(cx + r * 0.62f, cy - r * 0.42f, w * 0.014f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        centeredText(c, title, cx, cy - r - w * 0.085f, w * 0.058f, true, 255, w * 0.86f)
        centeredText(c, artist, cx, cy - r - w * 0.03f, w * 0.04f, false, 200, w * 0.86f)
    }

    private fun drawWave(
        c: Canvas,
        w: Int,
        h: Int,
        title: String,
        artist: String,
        seed: Long,
    ) {
        val bars = 26
        val rnd = java.util.Random(seed + 11)
        val baseY = h * 0.84f
        val maxH = w * 0.24f
        val gap = w * 0.84f / bars
        val bw = gap * 0.55f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        for (i in 0 until bars) {
            val hh = maxH * (0.18f + 0.82f * abs(kotlin.math.sin(i * 0.55f + rnd.nextFloat() * 1.6f)))
            val x = w * 0.08f + gap * i + gap / 2f
            p.alpha = 150 + (105 * (hh / maxH)).toInt()
            c.drawRoundRect(RectF(x - bw / 2, baseY - hh / 2, x + bw / 2, baseY + hh / 2), bw / 2, bw / 2, p)
        }
        centeredText(c, title, w / 2f, baseY - maxH / 2f - w * 0.085f, w * 0.058f, true, 255, w * 0.86f)
        centeredText(c, artist, w / 2f, baseY - maxH / 2f - w * 0.03f, w * 0.04f, false, 200, w * 0.86f)
    }

    /** Blur 1..100: kecilkan bertahap lalu besarkan lagi dengan penghalusan. Ringan dan jalan di semua versi Android. */
    fun blurBitmap(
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
            c.drawText(date, w / 2f, h * 0.17f, paint(w * 0.06f, com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SERIF, Typeface.NORMAL))))
            c.drawText(time, w / 2f, h * 0.27f, paint(w * 0.27f, com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SERIF, Typeface.BOLD))))
        }
        if (name.isNotBlank()) {
            val y = if (showClock) h * 0.33f else h * 0.28f
            c.drawText(name.trim(), w / 2f, y, paint(w * 0.11f, com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SERIF, Typeface.ITALIC))))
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
