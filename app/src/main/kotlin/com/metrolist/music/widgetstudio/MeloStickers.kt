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
    private val colorNames = listOf("Bintang", "Hati", "Piringan", "Not", "Awan", "Kilau", "Bunga", "Bulan")

    /** Paket hitam-putih bergaya tempelan gunting. */
    val bwNames =
        listOf(
            "Vinyl", "Bola disko", "Kaset", "Klaket", "Buku", "Globe", "Eiffel",
            "Menara miring", "Kamera", "Pesawat", "Toga", "Paspor", "Barcode",
        )
    val names = colorNames + bwNames
    private val cache = HashMap<String, Bitmap>()

    @Synchronized
    fun get(name: String): Bitmap =
        cache.getOrPut(name) {
            if (name in bwNames) trim(makeBw(name)) else make(name)
        }

    /** Memotong bagian transparan supaya ukuran dan area sentuh pas dengan gambarnya. */
    private fun trim(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val px = IntArray(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)
        var x0 = w
        var y0 = h
        var x1 = -1
        var y1 = -1
        for (y in 0 until h) for (x in 0 until w) {
            if (Color.alpha(px[y * w + x]) > 20) {
                if (x < x0) x0 = x
                if (x > x1) x1 = x
                if (y < y0) y0 = y
                if (y > y1) y1 = y
            }
        }
        if (x1 < x0) return src
        return Bitmap.createBitmap(src, x0, y0, x1 - x0 + 1, y1 - y0 + 1)
    }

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


    // ---------- paket hitam-putih ----------
    private val BK = 0xFF111111.toInt()
    private val WH = 0xFFFFFFFF.toInt()

    private fun dots(c: Canvas, clip: Path, step: Float, r: Float, color: Int) {
        val pt = fillPaint(color)
        c.save()
        c.clipPath(clip)
        var y = 0f
        var row = 0
        while (y < S) {
            var x = if (row % 2 == 0) 0f else step / 2f
            while (x < S) {
                c.drawCircle(x, y, r, pt)
                x += step
            }
            y += step * 0.86f
            row++
        }
        c.restore()
    }

    private fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float) =
        Path().apply { addRoundRect(RectF(l, t, r, b), rad, rad, Path.Direction.CW) }

    private fun makeBw(name: String): Bitmap {
        val bmp = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        when (name) {
            "Vinyl" -> {
                val sil = Path().apply { addCircle(C, C, 140f, Path.Direction.CW) }
                c.drawPath(sil, edge)
                c.drawPath(sil, fillPaint(BK))
                c.save(); c.clipPath(sil)
                val sheen = Path().apply { moveTo(C, C); lineTo(C + 150f, C - 70f); lineTo(C + 150f, C - 20f); close() }
                val sheen2 = Path().apply { moveTo(C, C); lineTo(C - 150f, C + 70f); lineTo(C - 150f, C + 20f); close() }
                c.drawPath(sheen, fillPaint(Color.argb(80, 255, 255, 255)))
                c.drawPath(sheen2, fillPaint(Color.argb(80, 255, 255, 255)))
                c.restore()
                val g = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(70, 255, 255, 255); style = Paint.Style.STROKE; strokeWidth = 2f }
                for (r in listOf(126f, 112f, 98f, 84f, 70f)) c.drawCircle(C, C, r, g)
                c.drawCircle(C, C, 48f, fillPaint(WH))
                c.drawCircle(C, C, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BK; style = Paint.Style.STROKE; strokeWidth = 3f })
                c.drawCircle(C, C, 7f, fillPaint(BK))
            }
            "Bola disko" -> {
                val cy = C + 18f
                val sil = Path().apply { addCircle(C, cy, 124f, Path.Direction.CW); addRect(C - 12f, 6f, C + 12f, 40f, Path.Direction.CW) }
                c.drawPath(sil, edge)
                c.drawRect(C - 6f, 8f, C + 6f, 44f, fillPaint(0xFF555555.toInt()))
                val ball = Path().apply { addCircle(C, cy, 124f, Path.Direction.CW) }
                c.save(); c.clipPath(ball)
                c.drawPaint(fillPaint(0xFF2A2A2A.toInt()))
                val cell = 22f
                var gy = cy - 130f
                var iy = 0
                while (gy < cy + 130f) {
                    var gx = C - 130f
                    var ix = 0
                    while (gx < C + 130f) {
                        val hsh = ((ix * 73856093) xor (iy * 19349663)) and 0xFF
                        val dx = (gx + cell / 2 - (C - 40f))
                        val dy = (gy + cell / 2 - (cy - 50f))
                        val light = (1f - kotlin.math.sqrt(dx * dx + dy * dy) / 230f).coerceIn(0.05f, 1f)
                        val v = (40 + (hsh % 70) + light * 140f).toInt().coerceIn(30, 250)
                        c.drawRect(gx + 1.5f, gy + 1.5f, gx + cell - 1.5f, gy + cell - 1.5f, fillPaint(Color.rgb(v, v, v)))
                        gx += cell
                        ix++
                    }
                    gy += cell
                    iy++
                }
                c.restore()
            }
            "Kaset" -> {
                val sil = rr(26f, 76f, 294f, 246f, 16f)
                c.drawPath(sil, edge)
                c.drawPath(sil, fillPaint(0xFF1B1B1B.toInt()))
                c.drawPath(rr(46f, 92f, 274f, 176f, 8f), fillPaint(0xFFEAE6D4.toInt()))
                text.color = BK; text.textSize = 34f
                c.drawText("PLAYLIST", C, 138f, text)
                text.textSize = 15f
                c.drawText("MELOFLOW", C, 166f, text)
                for (cx in listOf(104f, 216f)) {
                    c.drawCircle(cx, 206f, 27f, fillPaint(WH))
                    c.drawCircle(cx, 206f, 11f, fillPaint(BK))
                    val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BK; strokeWidth = 3f }
                    for (i in 0 until 6) {
                        val a = Math.toRadians(i * 60.0)
                        c.drawLine(cx + 11f * cos(a).toFloat(), 206f + 11f * sin(a).toFloat(), cx + 19f * cos(a).toFloat(), 206f + 19f * sin(a).toFloat(), sp)
                    }
                }
                c.drawPath(Path().apply { moveTo(82f, 226f); lineTo(238f, 226f); lineTo(226f, 244f); lineTo(94f, 244f); close() }, fillPaint(0xFF555555.toInt()))
            }
            "Klaket" -> {
                val body = rr(36f, 132f, 284f, 280f, 6f)
                c.drawPath(body, edge)
                c.save(); c.rotate(-13f, 36f, 132f)
                val arm = rr(36f, 84f, 284f, 128f, 5f)
                c.drawPath(arm, edge)
                c.drawPath(arm, fillPaint(BK))
                c.save(); c.clipPath(arm)
                var x = 36f
                while (x < 290f) {
                    c.drawPath(Path().apply { moveTo(x, 128f); lineTo(x + 22f, 84f); lineTo(x + 44f, 84f); lineTo(x + 22f, 128f); close() }, fillPaint(WH))
                    x += 88f
                }
                c.restore(); c.restore()
                c.drawPath(body, fillPaint(BK))
                val ln = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WH; strokeWidth = 3f }
                c.drawLine(36f, 176f, 284f, 176f, ln)
                c.drawLine(36f, 222f, 284f, 222f, ln)
                c.drawLine(120f, 176f, 120f, 222f, ln)
                c.drawLine(200f, 176f, 200f, 222f, ln)
                text.color = WH; text.textSize = 15f; text.textAlign = Paint.Align.LEFT
                c.drawText("PROD.", 48f, 160f, text)
                c.drawText("ROLL   SCENE   TAKE", 48f, 196f, text)
                c.drawText("DIRECTOR:", 48f, 246f, text)
                c.drawText("CAMERA:", 48f, 268f, text)
            }
            "Buku" -> {
                val specs = listOf(Triple(40f, 216f, BK), Triple(30f, 232f, 0xFF8A8A8A.toInt()), Triple(50f, 220f, 0xFF262626.toInt()), Triple(36f, 208f, 0xFFD6D6D6.toInt()))
                var y = 262f
                specs.forEachIndexed { i, (inset, wd, col) ->
                    val l = 30f + inset
                    val book = rr(l, y - 52f, l + wd, y, 5f)
                    c.drawPath(book, edge)
                    c.drawPath(book, fillPaint(col))
                    c.drawRect(l + wd - 22f, y - 46f, l + wd - 4f, y - 6f, fillPaint(0xFFEFEFEF.toInt()))
                    val pl = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF999999.toInt(); strokeWidth = 2f }
                    for (k in 0 until 5) c.drawLine(l + wd - 22f, y - 40f + k * 8f, l + wd - 4f, y - 40f + k * 8f, pl)
                    val tc = if (col == 0xFFD6D6D6.toInt()) BK else WH
                    c.drawRect(l + 18f, y - 34f, l + 18f + (60 + i * 14), y - 28f, fillPaint(tc))
                    c.drawRect(l + 18f, y - 22f, l + 18f + 40f, y - 17f, fillPaint(tc))
                    y -= 52f
                }
            }
            "Globe" -> {
                val gc = 138f
                val sil = Path().apply { addCircle(C, gc, 104f, Path.Direction.CW); addRect(C - 14f, 230f, C + 14f, 268f, Path.Direction.CW); addOval(RectF(C - 70f, 262f, C + 70f, 296f), Path.Direction.CW) }
                c.drawPath(sil, edge)
                val stand = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BK; style = Paint.Style.STROKE; strokeWidth = 11f; strokeCap = Paint.Cap.ROUND }
                c.drawArc(RectF(C - 118f, gc - 118f, C + 118f, gc + 118f), -80f, 150f, false, stand)
                val ball = Path().apply { addCircle(C, gc, 100f, Path.Direction.CW) }
                c.drawPath(ball, fillPaint(0xFFE6E6E6.toInt()))
                c.save(); c.clipPath(ball)
                val land = fillPaint(0xFF1C1C1C.toInt())
                c.drawCircle(C - 30f, gc - 20f, 34f, land); c.drawCircle(C - 6f, gc + 10f, 26f, land)
                c.drawCircle(C + 38f, gc - 30f, 26f, land); c.drawCircle(C + 30f, gc + 36f, 22f, land)
                c.drawCircle(C - 52f, gc + 40f, 16f, land)
                val ln = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF8C8C8C.toInt(); style = Paint.Style.STROKE; strokeWidth = 1.5f }
                c.drawOval(RectF(C - 50f, gc - 100f, C + 50f, gc + 100f), ln)
                c.drawLine(C - 100f, gc, C + 100f, gc, ln)
                c.restore()
                dots(c, Path().apply { addCircle(C + 70f, gc + 20f, 70f, Path.Direction.CW); op(ball, Path.Op.INTERSECT) }, 9f, 2.4f, BK)
                c.drawPath(Path().apply { addCircle(C, gc, 100f, Path.Direction.CW) }, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BK; style = Paint.Style.STROKE; strokeWidth = 4f })
                c.drawRect(C - 12f, 232f, C + 12f, 266f, fillPaint(BK))
                c.drawOval(RectF(C - 66f, 264f, C + 66f, 292f), fillPaint(BK))
            }
            "Eiffel" -> {
                val r = listOf(162f to 14f, 172f to 96f, 182f to 138f, 196f to 138f, 198f to 150f, 214f to 226f, 220f to 236f, 246f to 306f, 214f to 306f, 196f to 272f, 184f to 242f)
                val sil = Path()
                sil.moveTo(r[0].first, r[0].second)
                for (i in 1 until r.size) sil.lineTo(r[i].first, r[i].second)
                sil.quadTo(160f, 214f, 320f - 184f, 242f)
                for (i in r.indices.reversed().drop(1)) sil.lineTo(320f - r[i].first, r[i].second)
                sil.close()
                c.drawPath(sil, edge)
                c.drawPath(sil, fillPaint(BK))
                c.save(); c.clipPath(sil)
                val ln = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WH; strokeWidth = 3f }
                for (y in listOf(60f, 100f, 138f, 190f, 226f)) c.drawLine(80f, y, 240f, y, ln)
                c.drawLine(140f, 150f, 180f, 226f, ln); c.drawLine(180f, 150f, 140f, 226f, ln)
                c.drawLine(120f, 236f, 170f, 306f, ln); c.drawLine(200f, 236f, 150f, 306f, ln)
                c.drawLine(150f, 100f, 170f, 138f, ln); c.drawLine(170f, 100f, 150f, 138f, ln)
                c.restore()
            }
            "Menara miring" -> {
                c.save(); c.rotate(8f, C, 296f)
                val tiers = 6
                val sil = Path()
                for (i in 0 until tiers) sil.addRect(C - 48f, 296f - (i + 1) * 40f, C + 48f, 296f - i * 40f, Path.Direction.CW)
                sil.addRect(C - 34f, 296f - tiers * 40f - 26f, C + 34f, 296f - tiers * 40f, Path.Direction.CW)
                c.drawPath(sil, edge)
                for (i in 0 until tiers) {
                    val top = 296f - (i + 1) * 40f
                    c.drawRect(C - 48f, top, C + 48f, top + 40f, fillPaint(0xFFEDEDED.toInt()))
                    val dk = fillPaint(0xFF2E2E2E.toInt())
                    for (k in 0 until 6) c.drawRoundRect(RectF(C - 42f + k * 15f, top + 10f, C - 33f + k * 15f, top + 34f), 4f, 4f, dk)
                    c.drawRect(C - 48f, top, C + 48f, top + 5f, fillPaint(0xFF9A9A9A.toInt()))
                }
                c.drawRect(C - 34f, 296f - tiers * 40f - 26f, C + 34f, 296f - tiers * 40f, fillPaint(BK))
                c.restore()
            }
            "Kamera" -> {
                val sil = Path().apply { addRoundRect(RectF(26f, 98f, 294f, 244f), 18f, 18f, Path.Direction.CW); addRect(62f, 74f, 128f, 104f, Path.Direction.CW); addRect(218f, 80f, 266f, 104f, Path.Direction.CW) }
                c.drawPath(sil, edge)
                val body = rr(26f, 98f, 294f, 244f, 18f)
                c.drawPath(body, fillPaint(0xFFC9C9C9.toInt()))
                c.save(); c.clipPath(body)
                c.drawRect(26f, 98f, 294f, 150f, fillPaint(BK))
                c.restore()
                c.drawRect(62f, 76f, 128f, 102f, fillPaint(BK))
                c.drawRect(220f, 82f, 264f, 102f, fillPaint(0xFFE0E0E0.toInt()))
                c.drawCircle(C, 176f, 62f, fillPaint(BK))
                c.drawCircle(C, 176f, 52f, fillPaint(0xFF3A3A3A.toInt()))
                c.drawCircle(C, 176f, 40f, fillPaint(0xFF0E0E0E.toInt()))
                c.drawCircle(C, 176f, 22f, fillPaint(0xFF2B2B2B.toInt()))
                c.drawCircle(C - 14f, 162f, 8f, fillPaint(Color.argb(200, 255, 255, 255)))
                c.drawRect(44f, 112f, 70f, 126f, fillPaint(0xFFEFEFEF.toInt()))
            }
            "Pesawat" -> {
                val body = Path().apply { addRoundRect(RectF(24f, 146f, 296f, 192f), 24f, 24f, Path.Direction.CW) }
                val tail = Path().apply { moveTo(46f, 150f); lineTo(24f, 86f); lineTo(70f, 86f); lineTo(100f, 150f); close() }
                val wing = Path().apply { moveTo(130f, 172f); lineTo(104f, 246f); lineTo(160f, 246f); lineTo(206f, 172f); close() }
                val tw = Path().apply { moveTo(56f, 176f); lineTo(34f, 210f); lineTo(70f, 210f); lineTo(96f, 176f); close() }
                val eng = Path().apply { addOval(RectF(126f, 214f, 176f, 238f), Path.Direction.CW) }
                for (pth in listOf(tail, wing, tw, eng, body)) c.drawPath(pth, edge)
                for (pth in listOf(tail, wing, tw, eng, body)) c.drawPath(pth, fillPaint(BK))
                val wn = fillPaint(WH)
                var x = 92f
                while (x < 270f) { c.drawCircle(x, 166f, 4f, wn); x += 19f }
                c.drawPath(Path().apply { moveTo(262f, 150f); quadTo(290f, 156f, 292f, 170f); lineTo(262f, 170f); close() }, fillPaint(0xFF444444.toInt()))
            }
            "Toga" -> {
                val base = Path().apply { moveTo(76f, 146f); lineTo(76f, 204f); quadTo(C, 250f, 244f, 204f); lineTo(244f, 146f); close() }
                val top = Path().apply { moveTo(C, 62f); lineTo(304f, 118f); lineTo(C, 174f); lineTo(16f, 118f); close() }
                c.drawPath(base, edge); c.drawPath(top, edge)
                c.drawPath(base, fillPaint(0xFF262626.toInt()))
                c.drawPath(top, fillPaint(BK))
                dots(c, Path().apply { moveTo(C, 62f); lineTo(304f, 118f); lineTo(C, 174f); close() }, 9f, 2.2f, 0xFF8A8A8A.toInt())
                val cord = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BK; strokeWidth = 6f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
                c.drawLine(C, 118f, 268f, 126f, cord)
                c.drawLine(268f, 126f, 268f, 196f, cord)
                c.drawRect(260f, 190f, 276f, 232f, fillPaint(BK))
                c.drawCircle(C, 118f, 8f, fillPaint(0xFF555555.toInt()))
            }
            "Paspor" -> {
                val sil = rr(68f, 26f, 252f, 294f, 14f)
                c.drawPath(sil, edge)
                c.drawPath(sil, fillPaint(0xFF151515.toInt()))
                c.drawRect(68f, 26f, 82f, 294f, fillPaint(0xFF333333.toInt()))
                text.color = WH; text.textSize = 24f
                c.drawText("PASSPORT", C + 6f, 92f, text)
                val ln = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = WH; style = Paint.Style.STROKE; strokeWidth = 4f }
                c.drawCircle(C + 6f, 168f, 46f, ln)
                c.drawOval(RectF(C + 6f - 22f, 122f, C + 6f + 22f, 214f), ln)
                c.drawLine(C + 6f - 46f, 168f, C + 6f + 46f, 168f, ln)
                c.drawRoundRect(RectF(C - 14f, 246f, C + 26f, 262f), 4f, 4f, ln)
            }
            else -> { // Barcode
                val sil = rr(16f, 56f, 304f, 264f, 8f)
                c.drawPath(sil, edge)
                c.drawPath(sil, fillPaint(WH))
                c.drawPath(sil, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF9A9A9A.toInt(); style = Paint.Style.STROKE; strokeWidth = 3f })
                val bar = fillPaint(BK)
                var x = 34f
                var i = 0
                while (x < 286f) {
                    val wd = 3f + ((i * 7 + 3) % 5) * 2.2f
                    c.drawRect(x, 74f, x + wd, 188f, bar)
                    x += wd + 3f + ((i * 5) % 4) * 1.6f
                    i++
                }
                c.drawRoundRect(RectF(16f, 204f, 304f, 264f), 8f, 8f, bar)
                text.color = WH; text.textSize = 28f
                c.drawText("LIMITED EDITION", C, 244f, text)
            }
        }
        return bmp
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
