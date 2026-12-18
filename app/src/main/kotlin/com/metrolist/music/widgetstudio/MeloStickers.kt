package com.metrolist.music.widgetstudio

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

/** Stiker buatan sendiri (digambar lewat kode), jadi bebas hak cipta. */
object MeloStickers {
    val names = listOf("Bintang", "Hati", "Piringan", "Not", "Awan", "Kilau", "Bunga", "Bulan")
    private val cache = HashMap<String, Bitmap>()

    @Synchronized
    fun get(name: String): Bitmap = cache.getOrPut(name) { make(name) }

    private const val S = 320
    private const val C = S / 2f

    private fun fillPaint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private val edge =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 16f
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

    private fun sticker(c: Canvas, path: Path, color: Int) {
        c.drawPath(path, edge)
        c.drawPath(path, fillPaint(color))
    }

    private fun make(name: String): Bitmap {
        val bmp = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        when (name) {
            "Bintang" -> {
                val p = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 130f else 56f
                    val a = Math.toRadians(-90.0 + i * 36.0)
                    val x = C + r * cos(a).toFloat()
                    val y = C + r * sin(a).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                sticker(c, p, Color.rgb(255, 205, 40))
            }
            "Hati" -> {
                val p = Path()
                p.moveTo(C, 270f)
                p.cubicTo(30f, 180f, 30f, 60f, 130f, 60f)
                p.cubicTo(C - 10f, 60f, C, 100f, C, 120f)
                p.cubicTo(C, 100f, C + 10f, 60f, 190f, 60f)
                p.cubicTo(290f, 60f, 290f, 180f, C, 270f)
                p.close()
                sticker(c, p, Color.rgb(255, 92, 140))
            }
            "Piringan" -> {
                c.drawCircle(C, C, 140f, edge)
                c.drawCircle(C, C, 140f, fillPaint(Color.rgb(25, 25, 30)))
                val g = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(90, 255, 255, 255)
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                for (r in listOf(122f, 106f, 90f, 74f)) c.drawCircle(C, C, r, g)
                c.drawCircle(C, C, 48f, fillPaint(Color.rgb(240, 90, 120)))
                c.drawCircle(C, C, 8f, fillPaint(Color.rgb(25, 25, 30)))
            }
            "Not" -> {
                val p = Path()
                p.addOval(RectF(60f, 190f, 160f, 250f), Path.Direction.CW)
                val stem = Path()
                stem.addRect(142f, 50f, 166f, 220f, Path.Direction.CW)
                val flag = Path()
                flag.moveTo(166f, 50f)
                flag.cubicTo(250f, 70f, 260f, 130f, 230f, 170f)
                flag.cubicTo(225f, 120f, 200f, 100f, 166f, 100f)
                flag.close()
                for (part in listOf(p, stem, flag)) c.drawPath(part, edge)
                val col = fillPaint(Color.rgb(140, 100, 255))
                c.drawPath(p, col); c.drawPath(stem, col); c.drawPath(flag, col)
            }
            "Awan" -> {
                val p = Path()
                p.addCircle(110f, 170f, 62f, Path.Direction.CW)
                p.addCircle(170f, 130f, 74f, Path.Direction.CW)
                p.addCircle(225f, 175f, 56f, Path.Direction.CW)
                p.addRoundRect(RectF(60f, 170f, 260f, 232f), 31f, 31f, Path.Direction.CW)
                c.drawPath(p, edge)
                c.drawPath(p, fillPaint(Color.rgb(235, 245, 255)))
            }
            "Kilau" -> {
                val p = Path()
                p.moveTo(C, 20f)
                p.quadTo(C + 14f, C - 14f, 300f, C)
                p.quadTo(C + 14f, C + 14f, C, 300f)
                p.quadTo(C - 14f, C + 14f, 20f, C)
                p.quadTo(C - 14f, C - 14f, C, 20f)
                p.close()
                sticker(c, p, Color.rgb(255, 244, 200))
            }
            "Bunga" -> {
                for (i in 0 until 6) {
                    val a = Math.toRadians(i * 60.0)
                    val x = C + 68f * cos(a).toFloat()
                    val y = C + 68f * sin(a).toFloat()
                    c.drawCircle(x, y, 56f, edge)
                }
                for (i in 0 until 6) {
                    val a = Math.toRadians(i * 60.0)
                    val x = C + 68f * cos(a).toFloat()
                    val y = C + 68f * sin(a).toFloat()
                    c.drawCircle(x, y, 56f, fillPaint(Color.rgb(255, 150, 190)))
                }
                c.drawCircle(C, C, 40f, edge)
                c.drawCircle(C, C, 40f, fillPaint(Color.rgb(255, 205, 60)))
            }
            else -> { // Bulan
                val outer = Path().apply { addCircle(C, C, 120f, Path.Direction.CW) }
                val cut = Path().apply { addCircle(C + 62f, C - 30f, 104f, Path.Direction.CW) }
                val p = Path()
                p.op(outer, cut, Path.Op.DIFFERENCE)
                sticker(c, p, Color.rgb(255, 224, 120))
            }
        }
        return bmp
    }
}
