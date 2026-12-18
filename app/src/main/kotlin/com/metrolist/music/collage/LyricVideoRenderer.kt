/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.collage

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.metrolist.music.lyrics.LyricsEntry
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class LyricTemplate(
    val label: String,
) {
    APPLE("Musik"),
    CINEMA("Sinematik"),
    AESTHETIC("Estetik"),
}

/** Crop satu foto: zoom >= 1, titik tengah (cx, cy) dalam pecahan 0..1 dari foto. */
data class PhotoCrop(
    val zoom: Float = 1f,
    val cx: Float = 0.5f,
    val cy: Float = 0.5f,
)

/** Pengaturan tampilan foto. Semua nilai ada di rentang yang jelas supaya mudah dibuat slider. */
data class LookParams(
    val brightness: Float = 0f, // -0.3..0.3
    val contrast: Float = 1f, // 0.6..1.5
    val saturation: Float = 1f, // 0..2
    val warmth: Float = 0f, // -1..1
    val vignette: Float = 0.4f, // 0..1
    val grain: Float = 0.15f, // 0..1
    val dim: Float = 0.25f, // 0..0.8
    val blur: Float = 0f, // 0..1 (blur foto latar)
)

/** Kumpulan pilihan awal. */
val LOOK_PRESETS: List<Pair<String, LookParams>> =
    listOf(
        "Alami" to LookParams(),
        "Sinematik" to
            LookParams(
                brightness = -0.02f,
                contrast = 1.2f,
                saturation = 0.85f,
                warmth = 0.18f,
                vignette = 0.6f,
                grain = 0.3f,
                dim = 0.3f,
            ),
        "Estetik" to
            LookParams(
                brightness = 0.05f,
                contrast = 0.88f,
                saturation = 0.8f,
                warmth = 0.22f,
                vignette = 0.3f,
                grain = 0.22f,
                dim = 0.2f,
            ),
        "Malam" to
            LookParams(
                brightness = -0.06f,
                contrast = 1.15f,
                saturation = 0.9f,
                warmth = -0.2f,
                vignette = 0.65f,
                grain = 0.2f,
                dim = 0.4f,
            ),
    )

/**
 * Menggambar satu bingkai poster lirik. Semua ukuran memakai ruang 720x1280,
 * lalu diskalakan ke ukuran kanvas, jadi pratinjau kecil sama dengan hasil akhir.
 */
class LyricFrameRenderer(
    private val photos: List<Bitmap>,
    private val cover: Bitmap?,
    private val title: String,
    private val artist: String,
    private val lines: List<LyricsEntry>,
    private val startMs: Long,
    val durationMs: Long,
    private val template: LyricTemplate,
    private val look: LookParams,
    private val crops: List<PhotoCrop> = emptyList(),
) {
    companion object {
        const val DW = 720f
        const val DH = 1280f
    }

    private val photoPaint =
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildMatrix(look))
        }

    private val shownPhotos: List<Bitmap> =
        photos.map { if (look.blur > 0.01f) MeloflowCollage.blurBitmap(it, (look.blur * 100).toInt()) else it }

    private val textPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 54f
            typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
        }
    private val cinemaPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL))
            setShadowLayer(8f, 0f, 3f, 0xCC000000.toInt())
        }
    private val serifPaint =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 62f
            typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SERIF, Typeface.ITALIC))
            setShadowLayer(18f, 0f, 0f, 0x88FFFFFF.toInt())
        }
    private val smallPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }

    private val grainShader: BitmapShader by lazy {
        val n = 192
        val rnd = java.util.Random(5)
        val px = IntArray(n * n) {
            val v = rnd.nextInt(256)
            Color.argb(rnd.nextInt(90), v, v, v)
        }
        BitmapShader(Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }
    private val grainPaint = Paint().apply { shader = grainShader }

    private val vignettePaint =
        Paint().apply {
            shader =
                RadialGradient(
                    DW / 2,
                    DH / 2,
                    DH * 0.62f,
                    intArrayOf(Color.TRANSPARENT, Color.argb((look.vignette * 215).toInt().coerceIn(0, 255), 0, 0, 0)),
                    floatArrayOf(0.45f, 1f),
                    Shader.TileMode.CLAMP,
                )
        }
    private val shadePaint =
        Paint().apply {
            shader =
                LinearGradient(
                    0f,
                    DH * 0.3f,
                    0f,
                    DH,
                    Color.TRANSPARENT,
                    0xCC000000.toInt(),
                    Shader.TileMode.CLAMP,
                )
        }
    private val topShadePaint =
        Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 340f, 0x99000000.toInt(), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }

    private val wrapWidth = (DW - 110f).toInt()
    private val cineWidth = (DW - 140f).toInt()

    // susunan lirik gaya Musik (digulir)
    private val appleLayouts: List<StaticLayout> =
        lines.map { buildLayout(it.text.ifBlank { "♪" }, textPaint, wrapWidth, Layout.Alignment.ALIGN_NORMAL) }
    private val appleGap = 34f
    private val appleCum: FloatArray =
        FloatArray(appleLayouts.size + 1).also { c ->
            for (i in appleLayouts.indices) c[i + 1] = c[i] + appleLayouts[i].height + appleGap
        }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        align: Layout.Alignment,
    ): StaticLayout =
        StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width)
            .setAlignment(align)
            .setLineSpacing(0f, 1.08f)
            .build()

    private fun buildMatrix(p: LookParams): ColorMatrix {
        val m = ColorMatrix()
        m.setSaturation(p.saturation)
        val c = p.contrast
        val t = (0.5f * (1f - c) + p.brightness) * 255f
        m.postConcat(
            ColorMatrix(
                floatArrayOf(
                    c, 0f, 0f, 0f, t,
                    0f, c, 0f, 0f, t,
                    0f, 0f, c, 0f, t,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
        val w = p.warmth * 0.22f
        m.postConcat(
            ColorMatrix(
                floatArrayOf(
                    1f + w, 0f, 0f, 0f, 0f,
                    0f, 1f, 0f, 0f, 0f,
                    0f, 0f, 1f - w, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
        return m
    }

    private fun currentIndex(songMs: Long): Int {
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].time <= songMs) idx = i else break
        }
        return idx
    }

    private fun ease(x: Float): Float {
        val t = x.coerceIn(0f, 1f)
        return 1f - (1f - t) * (1f - t) * (1f - t)
    }

    /** Gambar bingkai pada waktu [tMs] (0 sampai durationMs) ke [canvas] berukuran w x h. */
    fun draw(
        canvas: Canvas,
        w: Int,
        h: Int,
        tMs: Long,
    ) {
        canvas.save()
        canvas.scale(w / DW, h / DH)
        canvas.drawColor(Color.BLACK)
        val progress = (tMs.toFloat() / durationMs.coerceAtLeast(1)).coerceIn(0f, 1f)
        drawPhotos(canvas, progress)

        val songMs = startMs + tMs
        canvas.drawRect(0f, 0f, DW, DH, vignettePaint)
        if (template != LyricTemplate.CINEMA) {
            canvas.drawRect(0f, 0f, DW, DH, shadePaint)
            canvas.drawRect(0f, 0f, DW, 340f, topShadePaint)
        }
        if (look.dim > 0.005f) {
            smallPaint.alpha = (look.dim * 255).toInt()
            smallPaint.color = Color.BLACK
            smallPaint.alpha = (look.dim * 255).toInt()
            canvas.drawRect(0f, 0f, DW, DH, smallPaint)
            smallPaint.color = Color.WHITE
        }
        if (look.grain > 0.01f) {
            val rnd = java.util.Random(tMs / 33)
            grainPaint.alpha = (look.grain * 255).toInt().coerceIn(0, 255)
            canvas.save()
            canvas.translate(rnd.nextInt(192).toFloat(), rnd.nextInt(192).toFloat())
            canvas.drawRect(-192f, -192f, DW + 192f, DH + 192f, grainPaint)
            canvas.restore()
        }

        when (template) {
            LyricTemplate.APPLE -> drawApple(canvas, songMs)
            LyricTemplate.CINEMA -> drawCinema(canvas, songMs, progress)
            LyricTemplate.AESTHETIC -> drawAesthetic(canvas, songMs)
        }
        canvas.restore()
    }

    private fun drawPhotos(
        canvas: Canvas,
        progress: Float,
    ) {
        if (shownPhotos.isEmpty()) return
        val n = shownPhotos.size
        val seg = 1f / n
        val fade = min(0.12f, seg * 0.5f)
        for (i in 0 until n) {
            val s = i * seg
            val e = (i + 1) * seg
            val a =
                when {
                    n == 1 -> 1f
                    progress < s - fade || progress > e + fade -> 0f
                    progress < s + fade -> if (i == 0) 1f else ((progress - (s - fade)) / (2 * fade)).coerceIn(0f, 1f)
                    progress > e - fade -> if (i == n - 1) 1f else (1f - (progress - (e - fade)) / (2 * fade)).coerceIn(0f, 1f)
                    else -> 1f
                }
            if (a <= 0f) continue
            val local = ((progress - s) / seg).coerceIn(0f, 1f)
            drawOnePhoto(canvas, shownPhotos[i], local, a, i)
        }
    }

    private fun drawOnePhoto(
        canvas: Canvas,
        bmp: Bitmap,
        local: Float,
        alpha: Float,
        index: Int,
    ) {
        val crop = crops.getOrNull(index) ?: PhotoCrop()
        val s0 = max(DW / bmp.width, DH / bmp.height)
        val s = s0 * crop.zoom * (1.02f + 0.10f * local)
        val pan = sin(index * 1.7f) * 20f * (local - 0.5f)
        val tx = (DW / 2f - crop.cx * bmp.width * s + pan).coerceIn(DW - bmp.width * s, 0f)
        val ty = (DH / 2f - crop.cy * bmp.height * s).coerceIn(DH - bmp.height * s, 0f)
        val m = Matrix()
        m.setScale(s, s)
        m.postTranslate(tx, ty)
        photoPaint.alpha = (alpha * 255).toInt()
        canvas.drawBitmap(bmp, m, photoPaint)
    }

    // ---------------- gaya Musik ----------------

    private fun drawApple(
        canvas: Canvas,
        songMs: Long,
    ) {
        // kartu lagu di kiri atas
        val cx = 48f
        val cy = 70f
        val size = 104f
        if (cover != null) {
            val clip = android.graphics.Path().apply { addRoundRect(RectF(cx, cy, cx + size, cy + size), 16f, 16f, android.graphics.Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clip)
            canvas.drawBitmap(cover, null, RectF(cx, cy, cx + size, cy + size), Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }
        val tx = if (cover != null) cx + size + 22f else cx
        smallPaint.typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD))
        smallPaint.textSize = 32f
        smallPaint.alpha = 255
        canvas.drawText(ellipsize(title, smallPaint, DW - tx - 48f), tx, cy + 48f, smallPaint)
        smallPaint.typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL))
        smallPaint.textSize = 26f
        smallPaint.alpha = 190
        canvas.drawText(ellipsize(artist, smallPaint, DW - tx - 48f), tx, cy + 88f, smallPaint)
        smallPaint.alpha = 255

        if (lines.isEmpty()) return
        val idx = currentIndex(songMs)
        // posisi pecahan: bergeser halus 450 ms setelah baris baru dimulai
        val f =
            if (idx < 0) {
                -0.0f
            } else {
                val into = (songMs - lines[idx].time).toFloat() / 450f
                if (idx == 0) 0f else (idx - 1) + ease(into)
            }
        val fi = f.toInt().coerceIn(0, lines.size - 1)
        val fr = f - fi
        val cumAtF = appleCum[fi] + fr * (appleLayouts[fi].height + appleGap)
        val anchor = DH * 0.56f
        for (j in lines.indices) {
            val y = anchor + (appleCum[j] - cumAtF)
            val hgt = appleLayouts[j].height
            if (y + hgt < 160f || y > DH) continue
            val dist = kotlin.math.abs(j - f)
            val a = (1f - 0.66f * min(1f, dist)).coerceIn(0.2f, 1f)
            val sc = 1f - 0.1f * min(1f, dist)
            textPaint.alpha = (a * 255).toInt()
            canvas.save()
            canvas.translate(55f, y)
            canvas.scale(sc, sc, 0f, hgt / 2f)
            appleLayouts[j].draw(canvas)
            canvas.restore()
        }
        textPaint.alpha = 255
    }

    // ---------------- gaya Sinematik ----------------

    private fun drawCinema(
        canvas: Canvas,
        songMs: Long,
        progress: Float,
    ) {
        val bar = 118f
        smallPaint.color = Color.BLACK
        smallPaint.alpha = 255
        canvas.drawRect(0f, 0f, DW, bar, smallPaint)
        canvas.drawRect(0f, DH - bar, DW, DH, smallPaint)
        smallPaint.color = Color.WHITE
        // judul kecil di bar atas
        smallPaint.typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL))
        smallPaint.textSize = 24f
        smallPaint.letterSpacing = 0.25f
        smallPaint.textAlign = Paint.Align.CENTER
        smallPaint.alpha = 200
        canvas.drawText(ellipsize("$title  -  $artist".uppercase(), smallPaint, DW - 80f), DW / 2f, bar / 2f + 8f, smallPaint)
        smallPaint.letterSpacing = 0f
        smallPaint.textAlign = Paint.Align.LEFT
        smallPaint.alpha = 255
        // garis progres tipis di bar bawah
        smallPaint.alpha = 90
        canvas.drawRect(60f, DH - bar / 2f, DW - 60f, DH - bar / 2f + 3f, smallPaint)
        smallPaint.alpha = 230
        canvas.drawRect(60f, DH - bar / 2f, 60f + (DW - 120f) * progress, DH - bar / 2f + 3f, smallPaint)
        smallPaint.alpha = 255

        val idx = currentIndex(songMs)
        if (idx < 0) return
        val lt = lines[idx].time
        val nt = lines.getOrNull(idx + 1)?.time ?: (lt + 4000)
        val a = min(((songMs - lt) / 260f), ((nt - songMs) / 260f)).coerceIn(0f, 1f)
        val text = lines[idx].text.ifBlank { "♪" }
        val lay = buildLayout(text, cinemaPaint, cineWidth, Layout.Alignment.ALIGN_CENTER)
        cinemaPaint.alpha = (a * 255).toInt()
        canvas.save()
        canvas.translate(70f, DH - bar - 70f - lay.height)
        lay.draw(canvas)
        canvas.restore()
        cinemaPaint.alpha = 255
    }

    // ---------------- gaya Estetik ----------------

    private fun drawAesthetic(
        canvas: Canvas,
        songMs: Long,
    ) {
        // bingkai tipis
        smallPaint.style = Paint.Style.STROKE
        smallPaint.strokeWidth = 2.5f
        smallPaint.alpha = 190
        canvas.drawRect(30f, 30f, DW - 30f, DH - 30f, smallPaint)
        smallPaint.style = Paint.Style.FILL
        smallPaint.alpha = 255

        val idx = currentIndex(songMs)
        if (idx >= 0) {
            val lt = lines[idx].time
            val nt = lines.getOrNull(idx + 1)?.time ?: (lt + 4000)
            val a = min(((songMs - lt) / 350f), ((nt - songMs) / 350f)).coerceIn(0f, 1f)
            val lay = buildLayout(lines[idx].text.ifBlank { "♪" }, serifPaint, wrapWidth, Layout.Alignment.ALIGN_CENTER)
            serifPaint.alpha = (a * 255).toInt()
            canvas.save()
            canvas.translate(55f, DH * 0.62f - lay.height / 2f + (1f - a) * 14f)
            lay.draw(canvas)
            canvas.restore()
            serifPaint.alpha = 255
        }
        smallPaint.typeface = com.metrolist.music.utils.MeloflowFonts.pick(Typeface.create(Typeface.SERIF, Typeface.NORMAL))
        smallPaint.textSize = 28f
        smallPaint.letterSpacing = 0.18f
        smallPaint.textAlign = Paint.Align.CENTER
        smallPaint.alpha = 230
        canvas.drawText(ellipsize(title.uppercase(), smallPaint, DW - 140f), DW / 2f, DH - 120f, smallPaint)
        smallPaint.textSize = 24f
        smallPaint.alpha = 170
        canvas.drawText(ellipsize(artist, smallPaint, DW - 140f), DW / 2f, DH - 80f, smallPaint)
        smallPaint.letterSpacing = 0f
        smallPaint.textAlign = Paint.Align.LEFT
        smallPaint.alpha = 255
    }

    private fun ellipsize(
        s: String,
        p: Paint,
        maxW: Float,
    ): String {
        if (p.measureText(s) <= maxW) return s
        var t = s
        while (t.length > 1 && p.measureText("$t...") > maxW) t = t.dropLast(1)
        return "$t..."
    }

    /** Pratinjau satu bingkai ke bitmap kecil. */
    fun preview(
        w: Int,
        h: Int,
        tMs: Long,
    ): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        draw(Canvas(b), w, h, tMs)
        return b
    }
}
