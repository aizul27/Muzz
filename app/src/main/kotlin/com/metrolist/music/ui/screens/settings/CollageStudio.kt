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
import androidx.compose.foundation.layout.fillMaxSize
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
import com.metrolist.music.collage.CollageScene
import com.metrolist.music.widgetstudio.MeloCardRenderer
import com.metrolist.music.widgetstudio.MeloStickers
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged

private class Sel(val photo: Boolean, val id: Int)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollageStudio(navController: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val photos = remember { mutableStateListOf<CollageScene.P>() }
    val tops = remember { mutableStateListOf<CollageScene.T>() }
    var nextId by remember { mutableIntStateOf(1) }
    var sel by remember { mutableStateOf<Sel?>(null) }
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
    var group by remember { mutableStateOf<Bitmap?>(null) }
    var busy by remember { mutableStateOf(false) }
    var wallDialog by remember { mutableStateOf(false) }
    val (ambPath, setAmbPath) = rememberPreference(AmbCollagePathKey, defaultValue = "")

    val dm = ctx.resources.displayMetrics
    val sw = dm.widthPixels
    val sh = dm.heightPixels
    val pw = 420
    val ph = (pw.toFloat() * sh / sw).toInt()
    val vh = CollageScene.unitsH(sw, sh)

    fun newId(): Int = nextId++

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
            val fresh = uris.filter { u -> photos.none { it.key == u.toString() } }.take(20 - photos.size)
            if (fresh.isNotEmpty()) {
                scope.launch {
                    busy = true
                    val decoded = withContext(Dispatchers.IO) { fresh.map { it.toString() to MeloflowCollage.decode(ctx, it) } }
                    val ok = decoded.filter { it.second != null }
                    val rnd = java.util.Random(System.nanoTime())
                    ok.forEach { (k, b) ->
                        photos.add(
                            CollageScene.P(
                                newId(), k, b!!,
                                500f + (rnd.nextFloat() - 0.5f) * 300f,
                                vh / 2f + (rnd.nextFloat() - 0.5f) * vh * 0.5f,
                                430f, (rnd.nextFloat() - 0.5f) * 24f,
                            ),
                        )
                    }
                    busy = false
                    if (ok.size < decoded.size) Toast.makeText(ctx, "Sebagian foto tidak bisa dibaca", Toast.LENGTH_SHORT).show()
                }
            }
        }

    val ownPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val b = withContext(Dispatchers.IO) { MeloflowCollage.decode(ctx, uri, 700) }
                    if (b != null) {
                        val id = newId()
                        tops.add(CollageScene.T(id, b, 500f, vh / 2f, 380f, 0f))
                        sel = Sel(false, id)
                    } else {
                        Toast.makeText(ctx, "Gambar tidak bisa dibaca", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

    LaunchedEffect(fontKey, photos.toList(), blur, dark, name, showClock) {
        delay(60)
        val snapshot = photos.toList()
        group =
            withContext(Dispatchers.Default) {
                CollageScene.renderGroup(snapshot, pw, ph, blur.toInt(), dark.toInt(), name, showClock)
            }
    }

    suspend fun finalBitmap(): Bitmap {
        val p = photos.toList()
        val t = tops.toList()
        return withContext(Dispatchers.Default) {
            CollageScene.render(p, t, sw, sh, blur.toInt(), dark.toInt(), name, showClock)
        }
    }

    fun addTop(b: Bitmap, size: Float) {
        val id = newId()
        tops.add(CollageScene.T(id, b, 500f + (id % 3 - 1) * 60f, vh / 2f + (id % 4 - 1) * 70f, size, ((id % 5) - 2) * 5f))
        sel = Sel(false, id)
    }

    fun hitTest(x: Float, y: Float): Sel? {
        for (i in tops.indices.reversed()) {
            val t = tops[i]
            val (hw, hh) = CollageScene.topHalf(t)
            if (CollageScene.hit(x, y, t.cx, t.cy, hw, hh, t.rot)) return Sel(false, t.id)
        }
        for (i in photos.indices.reversed()) {
            val p = photos[i]
            val (hw, hh) = CollageScene.photoHalf(p)
            if (CollageScene.hit(x, y, p.cx, p.cy, hw, hh, p.rot)) return Sel(true, p.id)
        }
        return null
    }

    fun transform(s: Sel, pan: Offset, zoom: Float, rot: Float) {
        if (s.photo) {
            val i = photos.indexOfFirst { it.id == s.id }
            if (i >= 0) {
                val p = photos[i]
                photos[i] = p.copy(cx = p.cx + pan.x, cy = p.cy + pan.y, w = (p.w * zoom).coerceIn(150f, 2600f), rot = p.rot + rot)
            }
        } else {
            val i = tops.indexOfFirst { it.id == s.id }
            if (i >= 0) {
                val t = tops[i]
                tops[i] = t.copy(cx = t.cx + pan.x, cy = t.cy + pan.y, size = (t.size * zoom).coerceIn(60f, 3200f), rot = t.rot + rot)
            }
        }
    }

    fun toFront(s: Sel) {
        if (s.photo) {
            val i = photos.indexOfFirst { it.id == s.id }
            if (i >= 0 && i != photos.lastIndex) photos.add(photos.removeAt(i))
        } else {
            val i = tops.indexOfFirst { it.id == s.id }
            if (i >= 0 && i != tops.lastIndex) tops.add(tops.removeAt(i))
        }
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
                    .fillMaxWidth(0.8f)
                    .aspectRatio(sw.toFloat() / sh)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF0E0E10)),
            ) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                val k = size.width / CollageScene.U
                                val hit = hitTest(down.position.x / k, down.position.y / k)
                                sel = hit
                                if (hit == null) {
                                    waitForUpOrCancellation()
                                    return@awaitEachGesture
                                }
                                toFront(hit)
                                down.consume()
                                do {
                                    val ev = awaitPointerEvent()
                                    val zoom = ev.calculateZoom()
                                    val rot = ev.calculateRotation()
                                    val pan = ev.calculatePan()
                                    if (zoom != 1f || rot != 0f || pan != Offset.Zero) {
                                        transform(hit, Offset(pan.x / k, pan.y / k), zoom, rot)
                                        ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                } while (ev.changes.any { it.pressed })
                            }
                        },
                ) {
                    val k = size.width / CollageScene.U
                    drawIntoCanvas { cv ->
                        val nc = cv.nativeCanvas
                        group?.let { nc.drawBitmap(it, null, android.graphics.RectF(0f, 0f, size.width, size.height), null) }
                        tops.forEach { CollageScene.drawTop(nc, it, k) }
                        val s = sel
                        if (s != null) {
                            if (s.photo) {
                                photos.firstOrNull { it.id == s.id }?.let {
                                    val (hw, hh) = CollageScene.photoHalf(it)
                                    CollageScene.drawOutline(nc, it.cx, it.cy, hw, hh, it.rot, k)
                                }
                            } else {
                                tops.firstOrNull { it.id == s.id }?.let {
                                    val (hw, hh) = CollageScene.topHalf(it)
                                    CollageScene.drawOutline(nc, it.cx, it.cy, hw, hh, it.rot, k)
                                }
                            }
                        }
                    }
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
        Text(
            "Sentuh foto atau elemen untuk memilih. Geser untuk memindah, dua jari untuk memperbesar dan memutar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
        Spacer(Modifier.height(8.dp))

        val s0 = sel
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    if (s0 != null) {
                        if (s0.photo) photos.removeAll { it.id == s0.id } else tops.removeAll { it.id == s0.id }
                        sel = null
                    }
                },
                enabled = s0 != null,
                modifier = Modifier.weight(1f),
            ) { Text("Hapus terpilih") }
            OutlinedButton(
                onClick = {
                    val lay = CollageScene.autoLayout(photos.size, vh, seed)
                    val order = photos.toList().shuffled(java.util.Random(seed))
                    photos.clear()
                    order.forEachIndexed { i, p -> photos.add(p.copy(cx = lay[i][0], cy = lay[i][1], w = lay[i][2], rot = lay[i][3])) }
                    seed = seed * 31L + 17L
                },
                enabled = photos.size >= 2 && !busy,
                modifier = Modifier.weight(1f),
            ) { Text("Acak susunan") }
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            enabled = !busy && photos.size < 20,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (photos.isEmpty()) "Pilih foto (maks 20)" else "Tambah foto (${photos.size}/20)") }

        if (photos.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                photos.toList().forEach { p ->
                    Box(Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))) {
                        Image(p.bmp.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp).clickable { sel = Sel(true, p.id) })
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                                .clickable {
                                    photos.removeAll { it.id == p.id }
                                    if (sel?.photo == true && sel?.id == p.id) sel = null
                                },
                            contentAlignment = Alignment.Center,
                        ) { Text("x", color = Color.White, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text("Elemen", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MeloStickers.names.forEach { n ->
                val b = remember(n) { MeloStickers.get(n) }
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF3A3A40))
                        .clickable { addTop(b, 340f) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) { Image(b.asImageBitmap(), n, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize()) }
            }
        }
        OutlinedButton(
            onClick = { ownPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Unggah elemen sendiri") }

        Spacer(Modifier.height(16.dp))
        Text("Kartu musik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
        Button(
            onClick = {
                scope.launch {
                    busy = true
                    val card =
                        withContext(Dispatchers.Default) {
                            MeloCardRenderer.renderBase(ctx, MeloCardRenderer.SongArt(mTitle.trim(), mArtist.trim(), mCover), 40)
                        }
                    addTop(card, 760f)
                    busy = false
                }
            },
            enabled = mTitle.isNotBlank() && !busy,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        ) { Text("Tambah kartu musik") }

        Spacer(Modifier.height(16.dp))
        Text("Blur: ${blur.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Slider(value = blur, onValueChange = { blur = it }, valueRange = 0f..100f)
        Text("Gelap: ${dark.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Slider(value = dark, onValueChange = { dark = it }, valueRange = 0f..100f)
        Text(
            "Blur dan gelap hanya mengenai latar dan foto. Elemen dan kartu musik tetap tajam.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Teks nama (opsional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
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
