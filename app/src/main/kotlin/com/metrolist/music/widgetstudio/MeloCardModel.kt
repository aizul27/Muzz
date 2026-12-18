package com.metrolist.music.widgetstudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Satu lagu yang bisa dipilih untuk widget. */
data class WSong(
    val id: String,
    val title: String,
    val artist: String,
    val thumb: String?,
)

/** Satu elemen hiasan (foto tanpa latar atau stiker) di atas kartu. Koordinat dalam piksel kanvas 1000x440. */
data class Layer(
    val id: Int,
    val bmp: Bitmap,
    val cx: Float,
    val cy: Float,
    val size: Float,
    val rot: Float = 0f,
)

/** Menyimpan hasil desain kartu supaya widget di layar utama bisa membacanya. */
object MeloCardStore {
    private const val PREFS = "melocard"
    private const val FILE = "melocard.png"

    fun save(
        ctx: Context,
        bmp: Bitmap,
        ids: List<String>,
    ) {
        File(ctx.filesDir, FILE).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("ids", ids.joinToString(",")).apply()
    }

    fun load(ctx: Context): Bitmap? =
        runCatching { BitmapFactory.decodeFile(File(ctx.filesDir, FILE).absolutePath) }.getOrNull()

    fun ids(ctx: Context): List<String> =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("ids", "").orEmpty()
            .split(",").filter { it.isNotBlank() }
}
