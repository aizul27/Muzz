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
import coil3.toBitmap
import coil3.request.allowHardware
import coil3.request.ImageRequest
import coil3.imageLoader
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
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
import com.metrolist.music.collage.MusicInfo
import com.metrolist.music.collage.MusicStyle
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollageStudio(navController: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var photos by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var uriKeys by remember { mutableStateOf<List<String>>(emptyList()) }
    var musicStyle by remember { mutableStateOf(MusicStyle.NONE) }
    var notes by remember { mutableStateOf(false) }
    var mTitle by remember { mutableStateOf("") }
    var mArtist by remember { mutableStateOf("") }
    var mCover by remember { mutableStateOf<Bitmap?>(null) }
    val fontKey = com.metrolist.music.utils.rememberMeloFontKey()
    val pc = LocalPlayerConnection.current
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
            // foto yang sama tidak ditambahkan dua kali; maksimal 20
            val fresh = uris.filter { it.toString() !in uriKeys }.take(20 - photos.size)
            if (fresh.isNotEmpty()) {
                scope.launch {
                    busy = true
                    val decoded = withContext(Dispatchers.IO) { fresh.map { it.toString() to MeloflowCollage.decode(ctx, it) } }
                    val ok = decoded.filter { it.second != null }
                    photos = photos + ok.map { it.second!! }
                    uriKeys = uriKeys + ok.map { it.first }
                    busy = false
                    if (ok.size < decoded.size) Toast.makeText(ctx, "Sebagian foto tidak bisa dibaca", Toast.LENGTH_SHORT).show()
                }
            }
        }

    LaunchedEffect(fontKey, photos, seed, blur, dark, name, showClock, musicStyle, notes, mTitle, mArtist, mCover) {
        delay(150)
        preview =
            withContext(Dispatchers.Default) {
                MeloflowCollage.render(photos, pw, ph, seed, blur.toInt(), dark.toInt(), name, showClock, musicStyle, MusicInfo(mTitle, mArtist, mCover), notes)
            }
    }

    suspend fun finalBitmap(): Bitmap =
        withContext(Dispatchers.Default) {
            MeloflowCollage.render(photos, sw, sh, seed, blur.toInt(), dark.toInt(), name, showClock, musicStyle, MusicInfo(mTitle, mArtist, mCover), notes)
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
            ) { Text(if (photos.isEmpty()) "Pilih foto (2-20)" else "Tambah foto (${photos.size}/20)") }
            OutlinedButton(
                onClick = { seed = seed * 31L + 17L },
                enabled = photos.size >= 2 && !busy,
                modifier = Modifier.weight(1f),
            ) { Text("Acak susunan") }
        }

        if (photos.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                photos.forEachIndexed { i, b ->
                    Box(Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))) {
                        Image(b.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp))
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                                .clickable {
                                    photos = photos.filterIndexed { k, _ -> k != i }
                                    uriKeys = uriKeys.filterIndexed { k, _ -> k != i }
                                },
                            contentAlignment = Alignment.Center,
                        ) { Text("x", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }
        Text(
            if (photos.size < 2) "Pilih minimal 2 foto. Tiap foto dipakai satu kali, susunannya menyesuaikan jumlah foto." else "Tiap foto dipakai satu kali. Tekan x untuk membuang foto.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )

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
        Text("Elemen musik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MusicStyle.entries.forEach { m ->
                FilterChip(selected = musicStyle == m, onClick = { musicStyle = m }, label = { Text(m.label) })
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Not musik berhamburan", style = MaterialTheme.typography.bodyLarge)
            Switch(checked = notes, onCheckedChange = { notes = it })
        }
        if (musicStyle != MusicStyle.NONE) {
            OutlinedTextField(
                value = mTitle,
                onValueChange = { mTitle = it },
                label = { Text("Judul lagu") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = mArtist,
                onValueChange = { mArtist = it },
                label = { Text("Artis") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            val md = pc?.mediaMetadata?.collectAsState()?.value
            OutlinedButton(
                onClick = {
                    if (md != null) {
                        mTitle = md.title
                        mArtist = md.artists.joinToString { it.name }
                        scope.launch {
                            mCover =
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                        val req = ImageRequest.Builder(ctx).data(md.thumbnailUrl).size(400, 400).allowHardware(false).build()
                                        ctx.imageLoader.execute(req).image?.toBitmap()
                                    }.getOrNull()
                                }
                        }
                    }
                },
                enabled = md != null,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) { Text(if (md != null) "Pakai lagu yang sedang diputar" else "Tidak ada lagu yang diputar") }
        }

        Spacer(Modifier.height(8.dp))
        val ready = photos.size >= 2 && !busy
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
