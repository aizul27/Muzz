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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.collage.LOOK_PRESETS
import com.metrolist.music.collage.LyricTemplate
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.viewmodels.LyricVideoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricVideoStudio(
    navController: NavController,
    vm: LyricVideoViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<Bitmap?>(null) }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { uris ->
            if (uris.isNotEmpty()) vm.addPhotos(uris)
        }

    LaunchedEffect(vm.photos.size, vm.song, vm.startLine, vm.durationSec, vm.template, vm.look, vm.cover) {
        if (vm.photos.isEmpty()) {
            preview = null
            return@LaunchedEffect
        }
        delay(220)
        preview =
            withContext(Dispatchers.Default) {
                val r = vm.renderer()
                r.preview(360, 640, (r.durationMs * 0.45f).toLong())
            }
    }

    LaunchedEffect(vm.message) {
        vm.message?.let { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show() }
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

        // ---- 1. foto ----
        Heading("1. Foto")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            vm.photos.forEachIndexed { i, b ->
                Box(Modifier.size(76.dp).clip(RoundedCornerShape(12.dp))) {
                    Image(b.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(76.dp))
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .size(24.dp)
                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .clickable { vm.removePhoto(i) },
                        contentAlignment = Alignment.Center,
                    ) { Text("x", color = Color.White, style = MaterialTheme.typography.labelMedium) }
                }
            }
            if (vm.photos.size < 6) {
                Box(
                    Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) { Text("+", style = MaterialTheme.typography.headlineMedium) }
            }
        }
        Text(
            "Sampai 6 foto. Kalau lebih dari satu, fotonya berganti halus selama video.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )

        // ---- pratinjau ----
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .fillMaxWidth(0.6f)
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF111114)),
                contentAlignment = Alignment.Center,
            ) {
                val p = preview
                if (p != null) {
                    Image(p.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(9f / 16f))
                } else {
                    Text("Pilih foto untuk melihat pratinjau", color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(16.dp))
                }
            }
        }

        // ---- 2. lagu ----
        Heading("2. Lagu")
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Cari lagu") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search(query) }),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = { vm.search(query) }, enabled = query.isNotBlank() && !vm.searching, modifier = Modifier.fillMaxWidth()) {
            Text(if (vm.searching) "Mencari..." else "Cari")
        }
        vm.results.forEach { c ->
            val selected = vm.song === c
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable { vm.pick(c) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = c.item.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text(c.item.title, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        c.item.artists.joinToString { it.name },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (vm.searching) {
            Text(
                "Memilih lagu yang liriknya tersedia...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        // ---- 3. bagian lagu ----
        val song = vm.song
        if (song != null) {
            Heading("3. Bagian lagu")
            Text("Mulai dari baris:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                song.lines.getOrNull(vm.startLine)?.text.orEmpty(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Slider(
                value = vm.startLine.toFloat(),
                onValueChange = { vm.startLine = it.toInt() },
                valueRange = 0f..(song.lines.size - 3).coerceAtLeast(1).toFloat(),
            )
            Text("Durasi: ${vm.durationSec} detik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Slider(
                value = vm.durationSec.toFloat(),
                onValueChange = { vm.durationSec = it.toInt() },
                valueRange = 15f..40f,
            )
        }

        // ---- 4. template ----
        Heading(if (song != null) "4. Template" else "3. Template")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LyricTemplate.entries.forEach { t ->
                FilterChip(selected = vm.template == t, onClick = { vm.template = t }, label = { Text(t.label) })
            }
        }

        // ---- 5. efek ----
        Heading(if (song != null) "5. Efek foto" else "4. Efek foto")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LOOK_PRESETS.forEach { (name, p) ->
                FilterChip(
                    selected = vm.lookName == name,
                    onClick = {
                        vm.look = p
                        vm.lookName = name
                    },
                    label = { Text(name) },
                )
            }
        }
        val l = vm.look
        fun set(block: () -> Unit) {
            block()
            vm.lookName = "Kustom"
        }
        LookSlider("Kecerahan", l.brightness, -0.3f..0.3f) { set { vm.look = vm.look.copy(brightness = it) } }
        LookSlider("Kontras", l.contrast, 0.6f..1.5f) { set { vm.look = vm.look.copy(contrast = it) } }
        LookSlider("Warna (saturasi)", l.saturation, 0f..2f) { set { vm.look = vm.look.copy(saturation = it) } }
        LookSlider("Hangat / dingin", l.warmth, -1f..1f) { set { vm.look = vm.look.copy(warmth = it) } }
        LookSlider("Vinyet (tepi gelap)", l.vignette, 0f..1f) { set { vm.look = vm.look.copy(vignette = it) } }
        LookSlider("Butir film", l.grain, 0f..1f) { set { vm.look = vm.look.copy(grain = it) } }
        LookSlider("Gelap", l.dim, 0f..0.8f) { set { vm.look = vm.look.copy(dim = it) } }
        LookSlider("Blur foto", l.blur, 0f..1f) { set { vm.look = vm.look.copy(blur = it) } }

        // ---- buat ----
        Spacer(Modifier.height(16.dp))
        val ready = vm.photos.isNotEmpty() && vm.song != null && !vm.working
        Button(onClick = { vm.make() }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
            Text(if (vm.working) "Memproses..." else "Buat video")
        }
        if (vm.photos.isEmpty() || vm.song == null) {
            Text(
                "Pilih minimal satu foto dan satu lagu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        if (vm.working) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { vm.progress }, modifier = Modifier.fillMaxWidth())
            Text(vm.status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }
        if (vm.resultFile != null && !vm.working) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val ok = vm.saveToGallery()
                    Toast
                        .makeText(
                            ctx,
                            if (ok) "Tersimpan di galeri (Movies/Meloflow)" else "Gagal menyimpan (Android 10 ke atas)",
                            Toast.LENGTH_LONG,
                        ).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Simpan video ke galeri") }
        }
        Spacer(Modifier.height(32.dp))
    }

    TopAppBar(
        title = { Text("Poster Lirik") },
        navigationIcon = {
            IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
            }
        },
    )
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun LookSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Slider(value = value, onValueChange = onChange, valueRange = range)
}
