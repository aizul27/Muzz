package com.metrolist.music.widgetstudio

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.provider.MediaStore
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

/**
 * Menyimpan desain kartu per lagu dan memetakan tiap widget di layar utama ke desainnya,
 * jadi beberapa widget bisa tampil berbeda.
 */
object MeloCardStore {
    private const val PREFS = "melocard"

    private fun safe(key: String) = key.filter { it.isLetterOrDigit() || it == '_' || it == '-' }

    private fun file(ctx: Context, key: String) = File(ctx.filesDir, "melocard_${safe(key)}.png")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(
        ctx: Context,
        key: String,
        bmp: Bitmap,
    ) {
        file(ctx, key).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        prefs(ctx).edit().putString("last", key).apply()
    }

    fun load(
        ctx: Context,
        key: String,
    ): Bitmap? = runCatching { BitmapFactory.decodeFile(file(ctx, key).absolutePath) }.getOrNull()

    fun last(ctx: Context): String? = prefs(ctx).getString("last", null)

    // widget di layar utama -> kunci desain
    fun assign(
        ctx: Context,
        widgetId: Int,
        key: String,
    ) = prefs(ctx).edit().putString("w_$widgetId", key).apply()

    fun keyFor(
        ctx: Context,
        widgetId: Int,
    ): String? = prefs(ctx).getString("w_$widgetId", null)

    fun remove(
        ctx: Context,
        widgetId: Int,
    ) = prefs(ctx).edit().remove("w_$widgetId").apply()

    fun widgetsFor(
        ctx: Context,
        key: String,
        allIds: IntArray,
    ): List<Int> = allIds.filter { keyFor(ctx, it) == key }

    fun setPending(
        ctx: Context,
        key: String,
    ) = prefs(ctx).edit().putString("pending", key).apply()

    fun takePending(ctx: Context): String? {
        val p = prefs(ctx)
        val k = p.getString("pending", null)
        if (k != null) p.edit().remove("pending").apply()
        return k
    }

    /** Simpan gambar kartu ke galeri (Pictures/Meloflow). Android 10 ke atas. */
    fun saveToGallery(
        ctx: Context,
        bmp: Bitmap,
        name: String,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "Meloflow_Widget_${safe(name).take(30)}_${System.currentTimeMillis()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Meloflow")
                }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            true
        }.getOrDefault(false)
    }
}
