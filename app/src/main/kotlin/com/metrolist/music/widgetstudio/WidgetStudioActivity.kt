package com.metrolist.music.widgetstudio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AColor
import android.graphics.Paint
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import androidx.compose.foundation.Canvas
import com.metrolist.music.collage.MeloflowCollage
import com.metrolist.music.ui.theme.MetrolistTheme
import com.metrolist.music.utils.rememberMeloFontKey
import com.metrolist.music.widget.MeloCardWidget
import com.metrolist.music.widget.MeloCardWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

class WidgetStudioActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val i = intent
        val ids = i.getStringArrayExtra(MeloWidgetLauncher.EXTRA_IDS).orEmpty()
        val titles = i.getStringArrayExtra(MeloWidgetLauncher.EXTRA_TITLES).orEmpty()
        val artists = i.getStringArrayExtra(MeloWidgetLauncher.EXTRA_ARTISTS).orEmpty()
        val thumbs = i.getStringArrayExtra(MeloWidgetLauncher.EXTRA_THUMBS).orEmpty()
        val songs =
            ids.indices.map {
                WSong(ids[it], titles.getOrElse(it) { "" }, artists.getOrElse(it) { "" }, thumbs.getOrNull(it)?.ifBlank { null })
            }
        val playlistTitle = i.getStringExtra(MeloWidgetLauncher.EXTRA_TITLE).orEmpty()
        setContent {
            MetrolistTheme {
                WidgetStudio(playlistTitle, songs.distinctBy { it.id }) { finish() }
            }
        }
    }
}

private fun hitLayer(layers: List<Layer>, x: Float, y: Float): Int? {
    for (i in layers.indices.reversed()) {
        val l = layers[i]
        val b = l.bmp
        val sc = l.size / max(b.width, b.height)
        val r = Math.toRadians(l.rot.toDouble())
        val dx = x - l.cx
        val dy = y - l.cy
        val lx = (dx * cos(r) + dy * sin(r)).toFloat() / sc
        val ly = (-dx * sin(r) + dy * cos(r)).toFloat() / sc
        if (abs(lx) <= b.width / 2f && abs(ly) <= b.height / 2f) return i
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetStudio(
    playlistTitle: String,
    songs: List<WSong>,
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val fontKey = rememberMeloFontKey()

    val selected = remember { mutableStateListOf<String>().also { l -> songs.firstOrNull()?.let { l.add(it.id) } } }
    val covers = remember { mutableStateMapOf<String, Bitmap?>() }
    var coverTick by remember { mutableIntStateOf(0) }
    var blur by remember { mutableStateOf(40f) }
    var base by remember { mutableStateOf<Bitmap?>(null) }
    val layersMap =
        remember {
            mutableStateMapOf<String, androidx.compose.runtime.snapshots.SnapshotStateList<Layer>>().also { m ->
                selected.forEach { m[it] = mutableStateListOf() }
            }
        }
    var current by remember { mutableStateOf(selected.firstOrNull()) }
    val emptyLayers = remember { mutableStateListOf<Layer>() }
    val layers = current?.let { layersMap[it] } ?: emptyLayers
    var selectedLayer by remember { mutableIntStateOf(-1) }
    var nextId by remember { mutableIntStateOf(1) }
    var busy by remember { mutableStateOf(false) }

    // muat sampul lagu yang dipilih
    LaunchedEffect(selected.toList()) {
        selected.forEach { id ->
            if (!covers.containsKey(id)) {
                val url = songs.firstOrNull { it.id == id }?.thumb
                val bmp =
                    if (url == null) {
                        null
                    } else {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val req = ImageRequest.Builder(ctx).data(url).size(400, 400).allowHardware(false).build()
                                ctx.imageLoader.execute(req).image?.toBitmap()
                            }.getOrNull()
                        }
                    }
                covers[id] = bmp
                coverTick++
            }
        }
    }

    // gambar ulang kartu dasar
    LaunchedEffect(current, coverTick, blur, fontKey) {
        val id = current
        val song = songs.firstOrNull { it.id == id }
        base =
            if (song == null) {
                null
            } else {
                withContext(Dispatchers.Default) {
                    MeloCardRenderer.renderBase(ctx, MeloCardRenderer.SongArt(song.title, song.artist, covers[song.id]), blur.toInt())
                }
            }
    }

    // gambar akhir satu kartu (kartu + elemen hiasannya)
    suspend fun buildCard(id: String): Bitmap? {
        val song = songs.firstOrNull { it.id == id } ?: return null
        return withContext(Dispatchers.Default) {
            val b = MeloCardRenderer.renderBase(ctx, MeloCardRenderer.SongArt(song.title, song.artist, covers[id]), blur.toInt())
            MeloCardRenderer.compose(b, layersMap[id]?.toList().orEmpty())
        }
    }

    fun addLayer(bmp: Bitmap, size: Float, cx: Float = 800f, cy: Float = 220f) {
        layers.add(Layer(nextId++, bmp, cx, cy, size))
        selectedLayer = layers.last().id
    }

    val photoPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                scope.launch {
                    busy = true
                    val src = withContext(Dispatchers.IO) { MeloflowCollage.decode(ctx, uri, 1100) }
                    if (src == null) {
                        Toast.makeText(ctx, "Foto tidak bisa dibaca", Toast.LENGTH_SHORT).show()
                    } else {
                        val cut = MeloBgRemover.cutout(src)
                        if (cut == null) {
                            Toast.makeText(ctx, "Pemotong latar gagal, foto dipakai apa adanya", Toast.LENGTH_LONG).show()
                            addLayer(src, 420f)
                        } else {
                            addLayer(cut, 420f)
                        }
                    }
                    busy = false
                }
            }
        }
    val stickerPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                scope.launch {
                    val b = withContext(Dispatchers.IO) { MeloflowCollage.decode(ctx, uri, 700) }
                    if (b != null) addLayer(b, 200f) else Toast.makeText(ctx, "Gambar tidak bisa dibaca", Toast.LENGTH_SHORT).show()
                }
            }
        }

    fun addWidget() {
        val id = current ?: return
        scope.launch {
            busy = true
            val bmp = buildCard(id)
            if (bmp != null) {
                withContext(Dispatchers.IO) { MeloCardStore.save(ctx, id, bmp) }
                val mgr = AppWidgetManager.getInstance(ctx)
                val cn = ComponentName(ctx, MeloCardWidgetReceiver::class.java)
                if (MeloCardWidget.hasWidgetFor(ctx, id)) {
                    MeloCardWidget.refreshKey(ctx, id)
                    Toast.makeText(ctx, "Widget lagu ini di layar utama sudah diperbarui", Toast.LENGTH_LONG).show()
                } else if (mgr.isRequestPinAppWidgetSupported) {
                    MeloCardStore.setPending(ctx, id)
                    mgr.requestPinAppWidget(cn, null, null)
                } else {
                    Toast.makeText(
                        ctx,
                        "Tekan lama layar utama, pilih Widget, lalu cari Meloflow Kartu",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
            busy = false
        }
    }

    fun download(ids: List<String>) {
        scope.launch {
            busy = true
            var ok = 0
            ids.forEach { id ->
                val bmp = buildCard(id)
                val name = songs.firstOrNull { it.id == id }?.title ?: id
                if (bmp != null && withContext(Dispatchers.IO) { MeloCardStore.saveToGallery(ctx, bmp, name) }) ok++
            }
            Toast.makeText(
                ctx,
                if (ok > 0) "$ok gambar tersimpan di Galeri (Pictures/Meloflow)" else "Gagal menyimpan (perlu Android 10 ke atas)",
                Toast.LENGTH_LONG,
            ).show()
            busy = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Buat widget") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { addWidget() },
                    enabled = !busy && current != null && base != null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (busy) "Memproses..." else "Tambahkan ke Widget") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { current?.let { download(listOf(it)) } },
                        enabled = !busy && current != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Unduh kartu ini") }
                    OutlinedButton(
                        onClick = { download(selected.toList()) },
                        enabled = !busy && selected.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) { Text("Unduh semua (${selected.size})") }
                }
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    if (playlistTitle.isBlank()) "Pilih lagu untuk dijadikan widget" else "Playlist: $playlistTitle",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (selected.isNotEmpty()) {
                item {
                    Text("Kartu yang sedang disunting", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selected.toList()) { id ->
                            val t = songs.firstOrNull { it.id == id }?.title.orEmpty()
                            androidx.compose.material3.FilterChip(
                                selected = id == current,
                                onClick = {
                                    current = id
                                    selectedLayer = -1
                                },
                                label = { Text(t.take(22), maxLines = 1) },
                            )
                        }
                    }
                }
            }
            // pratinjau + penyuntingan elemen
            item {
                val outlineP = remember {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 4f
                        color = AColor.WHITE
                        pathEffect = android.graphics.DashPathEffect(floatArrayOf(14f, 10f), 0f)
                    }
                }
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(MeloCardRenderer.W / MeloCardRenderer.H.toFloat())
                        .background(androidx.compose.ui.graphics.Color(0xFF222222), RoundedCornerShape(24.dp))
                        .pointerInput(current) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val k = size.width / MeloCardRenderer.W.toFloat()
                                val hit = hitLayer(layers, down.position.x / k, down.position.y / k)
                                if (hit == null) {
                                    selectedLayer = -1
                                    return@awaitEachGesture
                                }
                                selectedLayer = layers[hit].id
                                down.consume()
                                do {
                                    val ev = awaitPointerEvent()
                                    val zoom = ev.calculateZoom()
                                    val pan = ev.calculatePan()
                                    val rot = ev.calculateRotation()
                                    val idx = layers.indexOfFirst { it.id == selectedLayer }
                                    if (idx >= 0) {
                                        val l = layers[idx]
                                        layers[idx] =
                                            l.copy(
                                                cx = l.cx + pan.x / k,
                                                cy = l.cy + pan.y / k,
                                                size = (l.size * zoom).coerceIn(40f, 900f),
                                                rot = l.rot + rot,
                                            )
                                    }
                                    ev.changes.forEach { it.consume() }
                                } while (ev.changes.any { it.pressed })
                            }
                        },
                ) {
                    val k = size.width / MeloCardRenderer.W.toFloat()
                    drawIntoCanvas { cv ->
                        val n: AndroidCanvas = cv.nativeCanvas
                        n.save()
                        n.scale(k, k)
                        base?.let { n.drawBitmap(it, 0f, 0f, null) }
                        layers.forEach { MeloCardRenderer.drawLayer(n, it) }
                        layers.firstOrNull { it.id == selectedLayer }?.let { l ->
                            val bw = l.bmp.width
                            val bh = l.bmp.height
                            val sc = l.size / max(bw, bh)
                            n.save()
                            n.translate(l.cx, l.cy)
                            n.rotate(l.rot)
                            n.drawRect(-bw * sc / 2f, -bh * sc / 2f, bw * sc / 2f, bh * sc / 2f, outlineP)
                            n.restore()
                        }
                        n.restore()
                    }
                }
            }
            item {
                Text(
                    "Geser, cubit untuk memperbesar, dan putar dengan dua jari. Ketuk elemen untuk memilihnya.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            // elemen terpilih
            item {
                val cur = layers.firstOrNull { it.id == selectedLayer }
                Column {
                    if (cur != null) {
                        Text("Ukuran", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = cur.size,
                            onValueChange = { v ->
                                val i = layers.indexOfFirst { it.id == selectedLayer }
                                if (i >= 0) layers[i] = layers[i].copy(size = v)
                            },
                            valueRange = 40f..900f,
                        )
                        Text("Putar", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = cur.rot.coerceIn(-180f, 180f),
                            onValueChange = { v ->
                                val i = layers.indexOfFirst { it.id == selectedLayer }
                                if (i >= 0) layers[i] = layers[i].copy(rot = v)
                            },
                            valueRange = -180f..180f,
                        )
                        OutlinedButton(onClick = {
                            layers.removeAll { it.id == selectedLayer }
                            selectedLayer = -1
                        }) { Text("Hapus elemen ini") }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { photoPicker.launch("image/*") }, enabled = !busy) { Text("Foto (latar dihapus)") }
                    OutlinedButton(onClick = { stickerPicker.launch("image/*") }) { Text("Stiker sendiri") }
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        val src = layers.toList()
                        selected.forEach { id ->
                            if (id != current) layersMap[id] = mutableStateListOf<Layer>().also { l -> l.addAll(src) }
                        }
                        Toast.makeText(ctx, "Elemen disalin ke semua kartu", Toast.LENGTH_SHORT).show()
                    },
                    enabled = layers.isNotEmpty() && selected.size > 1,
                ) { Text("Pakai elemen ini di semua kartu") }
            }
            item {
                Text("Stiker", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(MeloStickers.names) { name ->
                        val b = remember(name) { MeloStickers.get(name) }
                        Image(
                            bitmap = b.asImageBitmap(),
                            contentDescription = name,
                            contentScale = ContentScale.Fit,
                            modifier =
                                Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(androidx.compose.ui.graphics.Color(0x22888888))
                                    .clickable { addLayer(b, 150f, 540f, 220f) }
                                    .padding(6.dp),
                        )
                    }
                }
            }
            item {
                Text("Blur latar", style = MaterialTheme.typography.labelMedium)
                Slider(value = blur, onValueChange = { blur = it }, valueRange = 0f..100f)
            }
            item {
                Text(
                    "Pilih lagu (${selected.size}/${MeloCardRenderer.MAX_SONGS}). Tiap lagu menjadi satu kartu widget.",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            items(songs, key = { it.id }) { s ->
                val on = s.id in selected
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (on) {
                                selected.remove(s.id)
                                if (current == s.id) current = selected.firstOrNull()
                            } else if (selected.size < MeloCardRenderer.MAX_SONGS) {
                                selected.add(s.id)
                                if (layersMap[s.id] == null) layersMap[s.id] = mutableStateListOf()
                                if (current == null) current = s.id
                            } else {
                                Toast.makeText(ctx, "Maksimal ${MeloCardRenderer.MAX_SONGS} lagu", Toast.LENGTH_SHORT).show()
                            }
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = on, onCheckedChange = null)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(s.title, maxLines = 1)
                        Text(s.artist, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { Box(Modifier.height(8.dp)) }
        }
    }
}
