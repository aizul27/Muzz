package com.metrolist.music.utils

import android.content.Context
import android.graphics.Typeface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.stringPreferencesKey

val MeloFontKey = stringPreferencesKey("meloflowFont")
val MeloLyricFontKey = stringPreferencesKey("meloflowLyricFont")

class MeloFont(
    val key: String,
    val label: String,
    val mirip: String,
)

/**
 * Font estetik bawaan aplikasi. Semua berlisensi SIL Open Font License (Google Fonts),
 * jadi boleh dibagikan bersama aplikasi. Berkas ada di assets/fonts/<key>.ttf.
 * Kunci kosong = font bawaan sistem.
 */
object MeloflowFonts {
    val all =
        listOf(
            MeloFont("", "Bawaan", ""),
            MeloFont("great_vibes", "Great Vibes", "mirip: jane austen"),
            MeloFont("mrs_saint_delafield", "Mrs Saint Delafield", "mirip: byron"),
            MeloFont("sacramento", "Sacramento", "mirip: one starry night"),
            MeloFont("dancing_script", "Dancing Script", "mirip: KS makes you stronger"),
            MeloFont("pacifico", "Pacifico", "mirip: hillos"),
            MeloFont("playfair_display", "Playfair Display", "mirip: essays"),
            MeloFont("pixelify_sans", "Pixelify Sans", "mirip: minecraft"),
            MeloFont("bebas_neue", "Bebas Neue", "mirip: coolvetica"),
            MeloFont("patrick_hand", "Patrick Hand", "mirip: CF blackboard"),
            MeloFont("fredoka", "Fredoka", "mirip: buttons & patches"),
        )

    private val cache = HashMap<String, Typeface?>()

    @Volatile
    var active: Typeface? = null
        private set

    @Volatile
    var activeKey: String = ""
        private set

    @Synchronized
    fun typeface(
        ctx: Context,
        key: String,
    ): Typeface? {
        if (key.isEmpty() || all.none { it.key == key }) return null
        return cache.getOrPut(key) {
            try {
                Typeface.createFromAsset(ctx.applicationContext.assets, "fonts/$key.ttf")
            } catch (_: Exception) {
                null
            }
        }
    }

    fun apply(
        ctx: Context,
        key: String,
    ) {
        activeKey = key
        active = typeface(ctx, key)
    }

    /** Font pilihan kalau ada, kalau tidak pakai bawaan [default]. */
    fun pick(default: Typeface): Typeface = active ?: default

    fun family(
        ctx: Context,
        key: String,
    ): FontFamily? = typeface(ctx, key)?.let { FontFamily(it) }
}

/** Membaca pilihan font, menerapkannya, dan mengembalikan kuncinya (untuk memicu gambar ulang). */
@Composable
fun rememberMeloFontKey(): String {
    val ctx = LocalContext.current
    val (key, _) = rememberPreference(MeloFontKey, defaultValue = "")
    SideEffect { MeloflowFonts.apply(ctx, key) }
    return key
}

/** Font khusus lirik; null berarti ikut font aplikasi. */
@Composable
fun rememberLyricFamily(): FontFamily? {
    val ctx = LocalContext.current
    val (key, _) = rememberPreference(MeloLyricFontKey, defaultValue = "")
    return remember(key) { MeloflowFonts.family(ctx, key) }
}

@Composable
fun MeloFontDialog(
    onDismiss: () -> Unit,
    forLyrics: Boolean = false,
) {
    val ctx = LocalContext.current
    val (key, setKey) = rememberPreference(if (forLyrics) MeloLyricFontKey else MeloFontKey, defaultValue = "")
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Selesai") } },
        title = { Text(if (forLyrics) "Font lirik" else "Font estetik") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    if (forLyrics) {
                        "Hanya untuk lirik. Pilih Bawaan untuk mengikuti font aplikasi."
                    } else {
                        "Berlaku di seluruh aplikasi, termasuk Kolase, Poster Lirik, Buket, dan Dynamic Island."
                    },
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                MeloflowFonts.all.forEach { f0 ->
                    val f = if (forLyrics && f0.key.isEmpty()) MeloFont("", "Ikuti font aplikasi", "") else f0
                    Row(
                        Modifier.fillMaxWidth().clickable { setKey(f.key) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = key == f.key, onClick = { setKey(f.key) })
                        Column(Modifier.padding(start = 6.dp)) {
                            Text(
                                "Meloflow ${f.label}",
                                fontSize = 22.sp,
                                fontFamily = MeloflowFonts.family(ctx, f.key),
                            )
                            if (f.mirip.isNotEmpty()) Text(f.mirip, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
    )
}
