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
import androidx.compose.foundation.verticalScroll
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

private class BgPreset(val name: String, val top: Int, val bottom: Int)

private val BG_PRESETS =
    listOf(
        BgPreset("Denim", 0xFFC3D5E6.toInt(), 0xFF9DB4CC.toInt()),
        BgPreset("Cokelat", 0xFFC9A087.toInt(), 0xFF8B6249.toInt()),
        BgPreset("Krem", 0xFFF3E6D3.toInt(), 0xFFD9BFA0.toInt()),
        BgPreset("Merah muda", 0xFFF6C9D8.toInt(), 0xFFE79DB8.toInt()),
        BgPreset("Hijau", 0xFFCFE3C8.toInt(), 0xFF9CBF93.toInt()),
        BgPreset("Malam", 0xFF1B1B2F.toInt(), 0xFF0B0B14.toInt()),
    )

@Composable
private fun PosterPreview(
    bg: MeloCardRenderer.PosterBg,
    bases: List<Bitmap?>,
    layers: androidx.compose.runtime.snapshots.SnapshotStateList<Layer>,
    selectedLayer: Int,
    currentSlot: Int,
    onSlot: (Int) -> Unit,
    onSelectLayer: (Int) -> Unit,
) {
    val n = max(1, bases.size)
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
            .aspectRatio(MeloCardRenderer.W / (n * MeloCardRenderer.H).toFloat())
            .clip(RoundedCornerShape(20.dp))
            .pointerInput(layers, n) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val k = size.width / MeloCardRenderer.W.toFloat()
                    val px = down.position.x / k
                    val py = down.position.y / k
                    onSlot((py / MeloCardRenderer.H).toInt().coerceIn(0, n - 1))
                    val hit = hitLayer(layers, px, py)
                    if (hit == null) {
                        onSelectLayer(-1)
                        return@awaitEachGesture
                    }
                    val layerId = layers[hit].id
                    onSelectLayer(layerId)
                    down.consume()
                    do {
                        val ev = awaitPointerEvent()
                        val zoom = ev.calculateZoom()
                        val pan = ev.calculatePan()
                        val rot = ev.calculateRotation()
                        val idx = layers.indexOfFirst { it.id == layerId }
                        if (idx >= 0) {
                            val l = layers[idx]
                            layers[idx] =
                                l.copy(
                                    cx = l.cx + pan.x / k,
                                    cy = l.cy + pan.y / k,
                                    size = (l.size * zoom).coerceIn(40f, 1400f),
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
            val c: AndroidCanvas = cv.nativeCanvas
            c.save()
            c.scale(k, k)
            MeloCardRenderer.drawPoster(c, bg, bases, layers)
            // kartu yang sedang dipilih untuk widget
            val r = MeloCardRenderer.CARD
            val dy = currentSlot * MeloCardRenderer.H.toFloat()
            c.drawRoundRect(r.left, r.top + dy, r.right, r.bottom + dy, 56f, 56f, outlineP)
            layers.firstOrNull { it.id == selectedLayer }?.let { l ->
                val bw = l.bmp.width
                val bh = l.bmp.height
                val sc = l.size / max(bw, bh)
                c.save()
                c.translate(l.cx, l.cy)
                c.rotate(l.rot)
                c.drawRect(-bw * sc / 2f, -bh * sc / 2f, bw * sc / 2f, bh * sc / 2f, outlineP)
                c.restore()
            }
            c.restore()
        }
    }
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
    val bases = remember { mutableStateMapOf<String, Bitmap>() }
    val layers = remember { mutableStateListOf<Layer>() }
    var currentSlot by remember { mutableIntStateOf(0) }
    var selectedLayer by remember { mutableIntStateOf(-1) }
    var nextId by remember { mutableIntStateOf(1) }
    var busy by remember { mutableStateOf(false) }
    var bgIndex by remember { mutableIntStateOf(0) }
    var bgPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val slotId = selected.getOrNull(currentSlot.coerceIn(0, max(0, selected.size - 1)))
    val bg = remember(bgIndex, bgPhoto) { MeloCardRenderer.PosterBg(BG_PRESETS[bgIndex].top, BG_PRESETS[bgIndex].bottom, bgPhoto) }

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

    // gambar ulang kartu dasar untuk semua lagu terpilih
    LaunchedEffect(selected.toList(), coverTick, blur, fontKey) {
        selected.toList().forEach { id ->
            val song = songs.firstOrNull { it.id == id } ?: return@forEach
            bases[id] =
                withContext(Dispatchers.Default) {
                    MeloCardRenderer.renderBase(ctx, MeloCardRenderer.SongArt(song.title, song.artist, covers[id]), blur.toInt())
                }
        }
    }

    fun baseList(): List<Bitmap?> = selected.toList().map { bases[it] }

    fun addLayer(bmp: Bitmap, size: Float, cx: Float = 800f, dy: Float = 220f) {
        layers.add(Layer(nextId++, bmp, cx, currentSlot * MeloCardRenderer.H + dy, size))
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
                        val res = MeloBgRemover.cutout(src)
                        if (res.bmp == null) {
                            errorText = res.error
                            addLayer(src, 420f)
                        } else {
                            addLayer(res.bmp, 420f)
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
    val bgPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                scope.launch {
                    val b = withContext(Dispatchers.IO) { MeloflowCollage.decode(ctx, uri, 1400) }
                    if (b != null) bgPhoto = b else Toast.makeText(ctx, "Foto tidak bisa dibaca", Toast.LENGTH_SHORT).show()
                }
            }
        }

    fun addWidget() {
        val id = slotId ?: return
        val base = bases[id] ?: return
        val slot = selected.indexOf(id)
        scope.launch {
            busy = true
            val bmp = withContext(Dispatchers.Default) { MeloCardRenderer.composeSlot(base, layers.toList(), slot) }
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
                Toast.makeText(ctx, "Tekan lama layar utama, pilih Widget, lalu cari Meloflow Kartu", Toast.LENGTH_LONG).show()
            }
            busy = false
        }
    }

    fun downloadPoster() {
        scope.launch {
            busy = true
            val list = baseList()
            val ok =
                withContext(Dispatchers.Default) {
                    val bmp = MeloCardRenderer.composePoster(bg, list, layers.toList(), 2f)
                    MeloCardStore.saveToGallery(ctx, bmp, "Poster")
                }
            Toast.makeText(
                ctx,
                if (ok) "Poster tersimpan di Galeri (Pictures/Meloflow)" else "Gagal menyimpan (perlu Android 10 ke atas)",
                Toast.LENGTH_LONG,
            ).show()
            busy = false
        }
    }

    fun downloadCards() {
        scope.launch {
            busy = true
            var ok = 0
            selected.toList().forEachIndexed { i, id ->
                val base = bases[id] ?: return@forEachIndexed
                val bmp = withContext(Dispatchers.Default) { MeloCardRenderer.composeSlot(base, layers.toList(), i) }
                val name = songs.firstOrNull { it.id == id }?.title ?: id
                if (withContext(Dispatchers.IO) { MeloCardStore.saveToGallery(ctx, bmp, name) }) ok++
            }
            Toast.makeText(
                ctx,
                if (ok > 0) "$ok kartu tersimpan di Galeri (Pictures/Meloflow)" else "Gagal menyimpan (perlu Android 10 ke atas)",
                Toast.LENGTH_LONG,
            ).show()
            busy = false
        }
    }

    if (errorText != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { errorText = null },
            confirmButton = { TextButton(onClick = { errorText = null }) { Text("Tutup") } },
            title = { Text("Hapus latar gagal") },
            text = {
                Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    Text("Foto dipakai apa adanya. Detail untuk dikirim ke pembuat:", style = MaterialTheme.typography.bodySmall)
                    Text(errorText.orEmpty(), style = MaterialTheme.typography.bodySmall)
                }
            },
        )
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
                    enabled = !busy && slotId != null && bases[slotId] != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val t = songs.firstOrNull { it.id == slotId }?.title.orEmpty()
                    Text(if (busy) "Memproses..." else "Tambahkan ke Widget: ${t.take(24)}")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { downloadPoster() },
                        enabled = !busy && selected.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) { Text("Unduh poster") }
                    OutlinedButton(
                        onClick = { downloadCards() },
                        enabled = !busy && selected.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) { Text("Unduh tiap kartu") }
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
                    if (playlistTitle.isBlank()) "Poster widget" else "Playlist: $playlistTitle",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "Semua lagu tersusun dalam satu poster. Ketuk sebuah kartu untuk memilihnya (garis putus-putus), lalu tekan Tambahkan ke Widget. Geser, cubit, dan putar elemen dengan jari.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            item {
                PosterPreview(
                    bg = bg,
                    bases = baseList(),
                    layers = layers,
                    selectedLayer = selectedLayer,
                    currentSlot = currentSlot.coerceIn(0, max(0, selected.size - 1)),
                    onSlot = { currentSlot = it },
                    onSelectLayer = { selectedLayer = it },
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { photoPicker.launch("image/*") }, enabled = !busy) { Text("Foto (latar dihapus)") }
                    OutlinedButton(onClick = { stickerPicker.launch("image/*") }) { Text("Stiker sendiri") }
                }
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
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(androidx.compose.ui.graphics.Color(0x22888888))
                                    .clickable { addLayer(b, 150f, 540f, 220f) }
                                    .padding(6.dp),
                        )
                    }
                }
            }
            item {
                val cur = layers.firstOrNull { it.id == selectedLayer }
                if (cur != null) {
                    Column {
                        Text("Ukuran elemen terpilih", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = cur.size.coerceIn(40f, 1400f),
                            onValueChange = { v ->
                                val i = layers.indexOfFirst { it.id == selectedLayer }
                                if (i >= 0) layers[i] = layers[i].copy(size = v)
                            },
                            valueRange = 40f..1400f,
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
                Text("Latar poster", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BG_PRESETS.indices.toList()) { i ->
                        androidx.compose.material3.FilterChip(
                            selected = bgIndex == i,
                            onClick = { bgIndex = i },
                            label = { Text(BG_PRESETS[i].name) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = { bgPicker.launch("image/*") }) { Text("Foto latar") }
                    if (bgPhoto != null) OutlinedButton(onClick = { bgPhoto = null }) { Text("Hapus foto latar") }
                }
            }
            item {
                Text("Blur latar kartu", style = MaterialTheme.typography.labelMedium)
                Slider(value = blur, onValueChange = { blur = it }, valueRange = 0f..100f)
            }
            item {
                Text(
                    "Pilih lagu (${selected.size}/${MeloCardRenderer.MAX_SONGS}). Tiap lagu menjadi satu kartu di poster.",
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
                                if (selected.size > 1) selected.remove(s.id)
                            } else if (selected.size < MeloCardRenderer.MAX_SONGS) {
                                selected.add(s.id)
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
