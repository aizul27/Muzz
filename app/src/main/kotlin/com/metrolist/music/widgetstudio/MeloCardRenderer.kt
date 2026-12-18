package com.metrolist.music.widgetstudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.palette.graphics.Palette
import com.metrolist.music.R
import com.metrolist.music.utils.MeloflowFonts
import kotlin.math.max

/**
 * Menggambar kartu widget satu lagu: latar gradasi dari sampul dengan blur dan efek kaca,
 * judul, penyanyi, bilah progres dan tombol. Elemen hiasan boleh keluar dari tepi kartu.
 */
object MeloCardRenderer {
    const val W = 1000
    const val H = 440
    const val MAX_SONGS = 10

    // kartu menyisakan ruang transparan di sekelilingnya supaya foto bisa keluar dari tepi
    val CARD = RectF(24f, 70f, 976f, 416f)

    class SongArt(
        val title: String,
        val artist: String,
        val cover: Bitmap?,
    )

    private fun dominant(b: Bitmap?): Int {
        if (b == null) return Color.rgb(70, 70, 90)
        val p = Palette.from(b).maximumColorCount(12).generate()
        return p.getVibrantColor(p.getDominantColor(Color.rgb(70, 70, 90)))
    }

    private fun darker(c: Int, f: Float): Int =
        Color.rgb((Color.red(c) * f).toInt(), (Color.green(c) * f).toInt(), (Color.blue(c) * f).toInt())

    private fun soften(src: Bitmap, factor: Int): Bitmap {
        val w = max(1, src.width / factor)
        val h = max(1, src.height / factor)
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    private fun fit(s: String, p: Paint, maxW: Float): String {
        var t = s
        while (t.length > 1 && p.measureText(t) > maxW) t = t.dropLast(1)
        return if (t.length < s.length) "$t..." else t
    }

    private fun tf(style: Int) = MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, style))

    /** Kartu tanpa elemen hiasan. */
    fun renderBase(
        ctx: Context,
        song: SongArt,
        blur: Int,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val card = Path().apply { addRoundRect(CARD, 56f, 56f, Path.Direction.CW) }
        c.save()
        c.clipPath(card)

        val base = dominant(song.cover)
        c.drawRect(
            CARD,
            Paint().apply {
                shader = LinearGradient(CARD.left, CARD.top, CARD.right, CARD.bottom, base, darker(base, 0.5f), Shader.TileMode.CLAMP)
            },
        )
        // sampul sendiri jadi latar, dibuat buram dikit
        song.cover?.let { cv ->
            if (blur > 0) {
                val soft = soften(cv, 1 + blur / 10)
                val side = max(CARD.width(), CARD.height())
                val l = CARD.centerX() - side / 2f
                val t = CARD.centerY() - side / 2f
                val pa = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (blur * 2.3f).toInt().coerceIn(0, 235) }
                c.drawBitmap(soft, null, RectF(l, t, l + side, t + side), pa)
            }
        }
        // peredam gelap supaya tulisan terbaca
        c.drawRect(
            CARD,
            Paint().apply {
                shader = LinearGradient(0f, CARD.top, 0f, CARD.bottom, Color.argb(50, 0, 0, 0), Color.argb(135, 0, 0, 0), Shader.TileMode.CLAMP)
            },
        )
        // kilau kaca
        c.drawRect(
            CARD,
            Paint().apply {
                shader = LinearGradient(CARD.left, CARD.top, CARD.centerX(), CARD.bottom, Color.argb(85, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP)
            },
        )

        // watermark Meloflow + logo
        val logo = ContextCompat.getDrawable(ctx, R.drawable.app_logo)?.mutate()
        if (logo != null) {
            DrawableCompat.setTint(logo, Color.WHITE)
            logo.setBounds(64, 98, 100, 134)
            logo.draw(c)
        }
        val wm =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                typeface = tf(Typeface.BOLD)
            }
        c.drawText("Meloflow", 110f, 126f, wm)

        // judul dan penyanyi
        val titleP =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f
                typeface = tf(Typeface.BOLD)
                setShadowLayer(6f, 0f, 2f, Color.argb(140, 0, 0, 0))
            }
        val artistP =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(215, 255, 255, 255)
                textSize = 30f
                typeface = tf(Typeface.NORMAL)
            }
        c.drawText(fit(song.title, titleP, 560f), 64f, 196f, titleP)
        c.drawText(fit(song.artist, artistP, 560f), 64f, 238f, artistP)

        // bilah progres (hiasan)
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 255, 255, 255) }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(240, 255, 255, 255) }
        c.drawRoundRect(RectF(64f, 266f, 620f, 274f), 4f, 4f, track)
        c.drawRoundRect(RectF(64f, 266f, 190f, 274f), 4f, 4f, fill)

        // tombol: putar lagu ini, jeda/lanjut, berikutnya
        val circle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 255, 255) }
        val ico = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val cy = 335f
        for (cx in listOf(110f, 210f, 310f)) c.drawCircle(cx, cy, 36f, circle)
        // putar
        c.drawPath(
            Path().apply {
                moveTo(101f, cy - 15f)
                lineTo(101f, cy + 15f)
                lineTo(127f, cy)
                close()
            },
            ico,
        )
        // jeda
        c.drawRoundRect(RectF(199f, cy - 15f, 207f, cy + 15f), 3f, 3f, ico)
        c.drawRoundRect(RectF(213f, cy - 15f, 221f, cy + 15f), 3f, 3f, ico)
        // berikutnya
        c.drawPath(
            Path().apply {
                moveTo(298f, cy - 14f)
                lineTo(298f, cy + 14f)
                lineTo(317f, cy)
                close()
            },
            ico,
        )
        c.drawRoundRect(RectF(320f, cy - 14f, 326f, cy + 14f), 2f, 2f, ico)

        c.restore()
        // tepi kaca
        c.drawPath(
            card,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f
                color = Color.argb(120, 255, 255, 255)
            },
        )
        return bmp
    }

    private val layerPaint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    fun drawLayer(c: Canvas, l: Layer) {
        val b = l.bmp
        val sc = l.size / max(b.width, b.height)
        c.save()
        c.translate(l.cx, l.cy)
        c.rotate(l.rot)
        c.scale(sc, sc)
        c.drawBitmap(b, -b.width / 2f, -b.height / 2f, layerPaint)
        c.restore()
    }


    /** Latar poster: gradasi dua warna, boleh ditambah foto. */
    class PosterBg(
        val top: Int,
        val bottom: Int,
        val photo: Bitmap?,
    )

    /** Menggambar seluruh poster: latar, semua kartu tersusun ke bawah, lalu elemen hiasan. */
    fun drawPoster(
        c: Canvas,
        bg: PosterBg?,
        bases: List<Bitmap?>,
        layers: List<Layer>,
    ) {
        val total = max(1, bases.size) * H.toFloat()
        if (bg != null) {
            c.drawRect(
                0f, 0f, W.toFloat(), total,
                Paint().apply { shader = LinearGradient(0f, 0f, 0f, total, bg.top, bg.bottom, Shader.TileMode.CLAMP) },
            )
            bg.photo?.let { ph ->
                val sc = max(W / ph.width.toFloat(), total / ph.height.toFloat())
                val dw = ph.width * sc
                val dh = ph.height * sc
                val l = (W - dw) / 2f
                val t = (total - dh) / 2f
                c.drawBitmap(ph, null, RectF(l, t, l + dw, t + dh), Paint(Paint.FILTER_BITMAP_FLAG))
            }
        }
        bases.forEachIndexed { i, b -> if (b != null) c.drawBitmap(b, 0f, i * H.toFloat(), null) }
        layers.forEach { drawLayer(c, it) }
    }

    /** Poster utuh untuk diunduh (digambar dengan skala [scale] supaya tajam). */
    fun composePoster(
        bg: PosterBg?,
        bases: List<Bitmap?>,
        layers: List<Layer>,
        scale: Float = 2f,
    ): Bitmap {
        val total = max(1, bases.size) * H
        val out = Bitmap.createBitmap((W * scale).toInt(), (total * scale).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        c.scale(scale, scale)
        drawPoster(c, bg, bases, layers)
        return out
    }

    /** Satu kartu untuk widget: potongan poster di barisnya, tanpa latar poster (transparan di luar kartu). */
    fun composeSlot(
        base: Bitmap,
        layers: List<Layer>,
        slot: Int,
    ): Bitmap {
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        c.translate(0f, -slot * H.toFloat())
        layers.forEach { drawLayer(c, it) }
        return out
    }

    /** Hasil akhir: kartu + elemen hiasan (boleh keluar dari tepi kartu), dipakai widget dan unduhan. */
    fun compose(base: Bitmap, layers: List<Layer>): Bitmap {
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        layers.forEach { drawLayer(c, it) }
        return out
    }
}
