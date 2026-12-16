/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.screens.settings

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.collage.AmbCollagePathKey
import com.metrolist.music.collage.MeloflowCollage
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CollageStudio(navController: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var photos by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var seed by remember { mutableLongStateOf(7L) }
    var blur by remember { mutableFloatStateOf(0f) }
    var dark by remember { mutableFloatStateOf(0f) }
    var name by remember { mutableStateOf("") }
    var showClock by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var wallDialog by remember { mutableStateOf(false) }
    val (ambPath, setAmbPath) = rememberPreference(AmbCollagePathKey, defaultValue = "")

    val dm = ctx.resources.displayMetrics
    val sw = dm.widthPixels
    val sh = dm.heightPixels
    val pw = 420
    val ph = (pw.toFloat() * sh / sw).toInt()

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
            if (uris.isNotEmpty()) {
                scope.launch {
                    busy = true
                    photos = withContext(Dispatchers.IO) { uris.mapNotNull { MeloflowCollage.decode(ctx, it) } }
                    busy = false
                    if (photos.isEmpty()) Toast.makeText(ctx, "Foto tidak bisa dibaca", Toast.LENGTH_SHORT).show()
                }
            }
        }

    LaunchedEffect(photos, seed, blur, dark, name, showClock) {
        delay(150)
        preview =
            withContext(Dispatchers.Default) {
                MeloflowCollage.render(photos, pw, ph, seed, blur.toInt(), dark.toInt(), name, showClock)
            }
    }

    suspend fun finalBitmap(): Bitmap =
        withContext(Dispatchers.Default) {
            MeloflowCollage.render(photos, sw, sh, seed, blur.toInt(), dark.toInt(), name, showClock)
        }

    Column(
        Modifier
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        Spacer(Modifier.height(72.dp))

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxWidth(0.62f)
                    .aspectRatio(sw.toFloat() / sh)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0E0E10)),
            ) {
                preview?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(sw.toFloat() / sh),
                    )
                }
                if (photos.isEmpty()) {
                    Text(
                        "Pilih foto dulu",
                        color = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                enabled = !busy,
                modifier = Modifier.weight(1f),
            ) { Text(if (photos.isEmpty()) "Pilih foto" else "Ganti foto (${photos.size})") }
            OutlinedButton(
                onClick = { seed = seed * 31L + 17L },
                enabled = photos.isNotEmpty() && !busy,
                modifier = Modifier.weight(1f),
            ) { Text("Acak susunan") }
        }

        Spacer(Modifier.height(16.dp))
        Text("Blur: ${blur.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Slider(value = blur, onValueChange = { blur = it }, valueRange = 0f..100f)
        Text("Gelap: ${dark.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Slider(value = dark, onValueChange = { dark = it }, valueRange = 0f..100f)

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Teks nama (opsional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Jam dan tanggal di gambar", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Matikan kalau dipasang sebagai wallpaper, karena layar kunci sudah punya jam sendiri.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = showClock, onCheckedChange = { showClock = it })
        }

        Spacer(Modifier.height(8.dp))
        val ready = photos.isNotEmpty() && !busy
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    val b = finalBitmap()
                    val ok = withContext(Dispatchers.IO) { MeloflowCollage.saveToGallery(ctx, b) }
                    busy = false
                    Toast
                        .makeText(
                            ctx,
                            if (ok) "Tersimpan di galeri (Pictures/Meloflow)" else "Gagal menyimpan (Android 10 ke atas)",
                            Toast.LENGTH_LONG,
                        ).show()
                }
            },
            enabled = ready,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Simpan ke galeri") }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { wallDialog = true }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
            Text("Jadikan wallpaper")
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    val b = finalBitmap()
                    val path = withContext(Dispatchers.IO) { MeloflowCollage.saveForAmb(ctx, b) }
                    busy = false
                    if (path != null) {
                        setAmbPath(path)
                        Toast.makeText(ctx, "Dipakai sebagai latar mode AMB", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(ctx, "Gagal menyimpan latar AMB", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            enabled = ready,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Pakai di mode AMB") }
        if (ambPath.isNotBlank()) {
            TextButton(
                onClick = {
                    MeloflowCollage.clearAmb(ctx)
                    setAmbPath("")
                    Toast.makeText(ctx, "Latar AMB kembali ke warna sampul", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Matikan latar kolase di mode AMB") }
        }
        if (busy) {
            Text(
                "Memproses...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Spacer(Modifier.height(32.dp))
    }

    if (wallDialog) {
        val pick: (Int) -> Unit = { which ->
            wallDialog = false
            scope.launch {
                busy = true
                val b = finalBitmap()
                val ok = withContext(Dispatchers.IO) { MeloflowCollage.setWallpaper(ctx, b, which) }
                busy = false
                Toast.makeText(ctx, if (ok) "Wallpaper terpasang" else "Gagal memasang wallpaper", Toast.LENGTH_LONG).show()
            }
        }
        AlertDialog(
            onDismissRequest = { wallDialog = false },
            confirmButton = { TextButton(onClick = { wallDialog = false }) { Text("Batal") } },
            title = { Text("Pasang di mana?") },
            text = {
                Column {
                    TextButton(onClick = { pick(2) }, modifier = Modifier.fillMaxWidth()) { Text("Layar kunci") }
                    TextButton(onClick = { pick(1) }, modifier = Modifier.fillMaxWidth()) { Text("Layar utama") }
                    TextButton(onClick = { pick(3) }, modifier = Modifier.fillMaxWidth()) { Text("Keduanya") }
                }
            },
        )
    }

    TopAppBar(
        title = { Text("Studio Kolase") },
        navigationIcon = {
            IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
            }
        },
    )
}
