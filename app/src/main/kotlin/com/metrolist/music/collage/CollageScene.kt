/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.collage

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Adegan kolase berbasis lapisan. Semua ukuran memakai "unit poster":
 * lebar poster = 1000 unit, tinggi = 1000 * tinggiLayar / lebarLayar.
 */
object CollageScene {
    const val U = 1000f
    const val RATIO = 1.17f // tinggi bingkai polaroid dibanding lebarnya

    /** Foto berbingkai. [w] = lebar bingkai. */
    data class P(
        val id: Int,
        val key: String,
        val bmp: Bitmap,
        val cx: Float,
        val cy: Float,
        val w: Float,
        val rot: Float,
    )

    /** Elemen di atas (stiker, kartu musik, gambar sendiri). [size] = sisi terpanjang. */
    data class T(
        val id: Int,
        val bmp: Bitmap,
        val cx: Float,
        val cy: Float,
        val size: Float,
        val rot: Float,
    )

    fun unitsH(w: Int, h: Int) = U * h / w

    /** Posisi awal: tiap foto tepat satu kali, menutupi seluruh poster. */
    fun autoLayout(n: Int, vh: Float, seed: Long): List<FloatArray> {
        if (n <= 0) return emptyList()
        val rnd = java.util.Random(seed)
        val cols = if (n <= 2) 1 else if (n <= 6) 2 else 3
        val rows = (n + cols - 1) / cols
        val cellH = vh / rows
        val w = min(min(U / cols * 1.3f, cellH * 1.15f / RATIO), U * 0.9f)
        val out = ArrayList<FloatArray>()
        for (i in 0 until n) {
            val col = i % cols
            val row = i / cols
            val inRow = if (row == rows - 1) n - row * cols else cols
            val slotW = U / inRow
            val cx = slotW * (col + 0.5f) + (rnd.nextFloat() - 0.5f) * slotW * 0.22f
            val cy = vh * ((row + 0.5f) / rows) + (rnd.nextFloat() - 0.5f) * cellH * 0.3f
            var a = (rnd.nextFloat() - 0.5f) * 30f
            if (abs(a) < 4f) a = if (a < 0) -4f else 4f
            out.add(floatArrayOf(cx, cy, w, a))
        }
        return out
    }

    // ---------------- gambar ----------------

    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun drawPhoto(c: Canvas, p: P, s: Float) {
        val cw = p.w * s
        val rim = cw * 0.04f
        val bottom = cw * 0.13f
        val ch = cw + rim + bottom
        val frame =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                setShadowLayer(cw * 0.05f, 0f, cw * 0.02f, 0x88000000.toInt())
            }
        c.save()
        c.translate(p.cx * s, p.cy * s)
        c.rotate(p.rot)
        val card = RectF(-cw / 2, -ch / 2, cw / 2, ch / 2)
        c.drawRoundRect(card, 6f, 6f, frame)
        val inner = RectF(card.left + rim, card.top + rim, card.right - rim, card.bottom - bottom)
        val bmp = p.bmp
        val dstR = inner.width() / inner.height()
        val srcR = bmp.width.toFloat() / bmp.height
        val src =
            if (srcR > dstR) {
                val sw = (bmp.height * dstR).toInt()
                Rect((bmp.width - sw) / 2, 0, (bmp.width + sw) / 2, bmp.height)
            } else {
                val sh = (bmp.width / dstR).toInt()
                Rect(0, (bmp.height - sh) / 2, bmp.width, (bmp.height + sh) / 2)
            }
        c.drawBitmap(bmp, src, inner, bmpPaint)
        c.restore()
    }

    fun drawTop(c: Canvas, t: T, s: Float) {
        val sc = t.size * s / max(t.bmp.width, t.bmp.height)
        c.save()
        c.translate(t.cx * s, t.cy * s)
        c.rotate(t.rot)
        c.scale(sc, sc)
        c.drawBitmap(t.bmp, -t.bmp.width / 2f, -t.bmp.height / 2f, bmpPaint)
        c.restore()
    }

    fun photoHalf(p: P): Pair<Float, Float> = Pair(p.w / 2f, p.w * RATIO / 2f)

    fun topHalf(t: T): Pair<Float, Float> {
        val k = t.size / max(t.bmp.width, t.bmp.height)
        return Pair(t.bmp.width * k / 2f, t.bmp.height * k / 2f)
    }

    /** Apakah titik (x, y) dalam unit poster kena kotak yang diputar. */
    fun hit(x: Float, y: Float, cx: Float, cy: Float, hw: Float, hh: Float, rot: Float): Boolean {
        val dx = x - cx
        val dy = y - cy
        val r = Math.toRadians(-rot.toDouble())
        val lx = dx * cos(r) - dy * sin(r)
        val ly = dx * sin(r) + dy * cos(r)
        return abs(lx) <= max(hw, 30f) && abs(ly) <= max(hh, 30f)
    }

    fun drawOutline(c: Canvas, cx: Float, cy: Float, hw: Float, hh: Float, rot: Float, s: Float) {
        val p =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 3f
                pathEffect = DashPathEffect(floatArrayOf(14f, 10f), 0f)
                setShadowLayer(3f, 0f, 0f, Color.BLACK)
            }
        c.save()
        c.translate(cx * s, cy * s)
        c.rotate(rot)
        c.drawRect(-hw * s, -hh * s, hw * s, hh * s, p)
        c.restore()
    }

    /** Latar + foto + blur + gelap + teks. Elemen di atas digambar terpisah lewat [drawTop]. */
    fun renderGroup(
        photos: List<P>,
        w: Int,
        h: Int,
        blur: Int,
        dark: Int,
        name: String,
        showClock: Boolean,
    ): Bitmap {
        val s = w / U
        val bg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val bc = Canvas(bg)
        bc.drawColor(0xFF0E0E10.toInt())
        val first = photos.firstOrNull()?.bmp
        val soft: Bitmap
        if (first != null) {
            val dstR = w.toFloat() / h
            val srcR = first.width.toFloat() / first.height
            val src =
                if (srcR > dstR) {
                    val sw = (first.height * dstR).toInt()
                    Rect((first.width - sw) / 2, 0, (first.width + sw) / 2, first.height)
                } else {
                    val sh = (first.width / dstR).toInt()
                    Rect(0, (first.height - sh) / 2, first.width, (first.height + sh) / 2)
                }
            bc.drawBitmap(first, src, Rect(0, 0, w, h), bmpPaint)
            soft = MeloflowCollage.blurBitmap(bg, 70)
            Canvas(soft).drawColor(0x66000000)
        } else {
            soft = bg
        }
        val sc = Canvas(soft)
        photos.forEach { drawPhoto(sc, it, s) }
        val out = if (blur > 0) MeloflowCollage.blurBitmap(soft, blur) else soft
        val oc = Canvas(out)
        if (dark > 0) oc.drawColor(Color.argb((dark / 100f * 0.92f * 255f).toInt().coerceIn(0, 255), 0, 0, 0))
        MeloflowCollage.drawTexts(oc, w, h, name, showClock)
        return out
    }

    fun render(
        photos: List<P>,
        tops: List<T>,
        w: Int,
        h: Int,
        blur: Int,
        dark: Int,
        name: String,
        showClock: Boolean,
    ): Bitmap {
        val out = renderGroup(photos, w, h, blur, dark, name, showClock)
        val c = Canvas(out)
        val s = w / U
        tops.forEach { drawTop(c, it, s) }
        return out
    }
}
