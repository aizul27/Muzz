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

/** Menggambar kartu widget (latar gradasi dari sampul, kaca, daftar lagu, watermark) dan elemen hiasan. */
object MeloCardRenderer {
    const val W = 1000
    const val H = 440
    const val ROW_TOP = 100f
    const val ROW_H = 80f
    const val MAX_SONGS = 4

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

    /** Blur ringan lewat perkecil lalu perbesar. */
    private fun soften(src: Bitmap, factor: Int): Bitmap {
        val w = max(1, src.width / factor)
        val h = max(1, src.height / factor)
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        return Bitmap.createScaledBitmap(small, src.width, src.height, true)
    }

    /** Kartu tanpa elemen hiasan: latar, kaca, daftar lagu, watermark. */
    fun renderBase(
        ctx: Context,
        songs: List<SongArt>,
        blur: Int,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val card = Path().apply { addRoundRect(RectF(0f, 0f, W.toFloat(), H.toFloat()), 64f, 64f, Path.Direction.CW) }
        c.clipPath(card)

        // gradasi dari warna sampul tiap lagu
        val colors = songs.map { dominant(it.cover) }.ifEmpty { listOf(Color.rgb(90, 80, 130)) }
        val grad =
            if (colors.size == 1) {
                intArrayOf(colors[0], darker(colors[0], 0.55f))
            } else {
                colors.toIntArray()
            }
        val bg =
            Paint().apply {
                shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat() * 0.6f, grad, null, Shader.TileMode.CLAMP)
            }
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        // blur dikit dari sampul sendiri
        val covers = songs.mapNotNull { it.cover }
        if (covers.isNotEmpty() && blur > 0) {
            val band = W.toFloat() / covers.size
            val pa = Paint(Paint.FILTER_BITMAP_FLAG).apply { alpha = (blur * 2.2f).toInt().coerceIn(0, 230) }
            covers.forEachIndexed { i, cv ->
                val soft = soften(cv, 1 + blur / 12)
                val side = max(band, H.toFloat())
                val l = i * band + band / 2f - side / 2f
                c.save()
                c.clipRect(i * band, 0f, (i + 1) * band, H.toFloat())
                c.drawBitmap(soft, null, RectF(l, H / 2f - side / 2f, l + side, H / 2f + side / 2f), pa)
                c.restore()
            }
            // lapisan penyatu supaya sambungan antar sampul halus
            val blend =
                Paint().apply {
                    shader = LinearGradient(0f, 0f, W.toFloat(), 0f, grad.let { if (it.size == 1) intArrayOf(it[0], it[0]) else it }, null, Shader.TileMode.CLAMP)
                    alpha = 120
                }
            c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), blend)
        }

        // peredam gelap supaya tulisan terbaca
        c.drawRect(
            0f, 0f, W.toFloat(), H.toFloat(),
            Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, H.toFloat(), Color.argb(40, 0, 0, 0), Color.argb(120, 0, 0, 0), Shader.TileMode.CLAMP)
            },
        )

        // kilau kaca
        c.drawRect(
            0f, 0f, W.toFloat(), H.toFloat(),
            Paint().apply {
                shader = LinearGradient(0f, 0f, W * 0.5f, H.toFloat(), Color.argb(80, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP)
            },
        )

        // daftar lagu
        val titleP =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 30f
                typeface = MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
                setShadowLayer(6f, 0f, 2f, Color.argb(140, 0, 0, 0))
            }
        val artistP =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(205, 255, 255, 255)
                textSize = 23f
                typeface = MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL))
            }
        val maxText = 470f
        songs.take(MAX_SONGS).forEachIndexed { i, s ->
            val y = ROW_TOP + i * ROW_H
            val tx = 128f
            val coverRect = RectF(40f, y + 8f, 104f, y + 72f)
            val rr = Path().apply { addRoundRect(coverRect, 14f, 14f, Path.Direction.CW) }
            c.save()
            c.clipPath(rr)
            if (s.cover != null) {
                c.drawBitmap(s.cover, null, coverRect, Paint(Paint.FILTER_BITMAP_FLAG))
            } else {
                c.drawRect(coverRect, Paint().apply { color = Color.argb(90, 255, 255, 255) })
            }
            c.restore()
            c.drawText(fit(s.title, titleP, maxText), tx, y + 36f, titleP)
            c.drawText(fit(s.artist, artistP, maxText), tx, y + 66f, artistP)
        }

        // watermark Meloflow + logo di atas
        val logo = ContextCompat.getDrawable(ctx, R.drawable.app_logo)?.mutate()
        if (logo != null) {
            DrawableCompat.setTint(logo, Color.WHITE)
            logo.setBounds(36, 22, 80, 66)
            logo.draw(c)
        }
        val wm =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 30f
                typeface = MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
                setShadowLayer(6f, 0f, 2f, Color.argb(140, 0, 0, 0))
            }
        c.drawText("Meloflow", 92f, 56f, wm)

        // tepi kaca
        c.drawPath(
            card,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 5f
                color = Color.argb(110, 255, 255, 255)
            },
        )
        return bmp
    }

    private fun fit(s: String, p: Paint, maxW: Float): String {
        var t = s
        while (t.length > 1 && p.measureText(t) > maxW) t = t.dropLast(1)
        return if (t.length < s.length) "$t..." else t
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

    /** Hasil akhir: kartu + semua elemen hiasan, dipakai widget. */
    fun compose(base: Bitmap, layers: List<Layer>): Bitmap {
        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val c = Canvas(out)
        c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, W.toFloat(), H.toFloat()), 64f, 64f, Path.Direction.CW) })
        layers.forEach { drawLayer(c, it) }
        return out
    }
}
