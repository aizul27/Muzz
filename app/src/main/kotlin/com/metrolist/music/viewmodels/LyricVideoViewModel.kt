/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.viewmodels

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.getSystemService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.collage.LOOK_PRESETS
import com.metrolist.music.collage.LookParams
import com.metrolist.music.collage.LyricFrameRenderer
import com.metrolist.music.collage.LyricTemplate
import com.metrolist.music.collage.LyricVideoEncoder
import com.metrolist.music.collage.MeloflowCollage
import com.metrolist.music.constants.AudioQuality
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.lyrics.LyricsEntry
import com.metrolist.music.lyrics.LyricsHelper
import com.metrolist.music.lyrics.LyricsUtils
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.utils.YTPlayerUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltViewModel
class LyricVideoViewModel
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val lyricsHelper: LyricsHelper,
) : ViewModel() {
    /** Lagu yang liriknya sudah ada dan bertanda waktu. Lagu tanpa lirik tidak pernah masuk daftar. */
    class Candidate(
        val item: SongItem,
        val lines: List<LyricsEntry>,
    )

    val photos = mutableStateListOf<Bitmap>()
    val results = mutableStateListOf<Candidate>()
    var searching by mutableStateOf(false)
    var song by mutableStateOf<Candidate?>(null)
    var cover by mutableStateOf<Bitmap?>(null)
    var startLine by mutableIntStateOf(0)
    var durationSec by mutableIntStateOf(25)
    var template by mutableStateOf(LyricTemplate.APPLE)
    var look by mutableStateOf(LOOK_PRESETS[1].second)
    var lookName by mutableStateOf(LOOK_PRESETS[1].first)

    var working by mutableStateOf(false)
    var status by mutableStateOf("")
    var progress by mutableFloatStateOf(0f)
    var resultFile by mutableStateOf<File?>(null)
    var message by mutableStateOf<String?>(null)

    private var searchJob: Job? = null

    // ---------------- foto ----------------

    fun addPhotos(uris: List<Uri>) {
        viewModelScope.launch {
            val room = 6 - photos.size
            if (room <= 0) return@launch
            val got =
                withContext(Dispatchers.IO) {
                    uris.take(room).mapNotNull { MeloflowCollage.decode(context, it, 1400) }
                }
            photos.addAll(got)
            if (got.isEmpty()) message = "Foto tidak bisa dibaca"
        }
    }

    fun removePhoto(i: Int) {
        if (i in photos.indices) photos.removeAt(i)
    }

    // ---------------- lagu ----------------

    fun search(query: String) {
        if (query.isBlank()) return
        searchJob?.cancel()
        results.clear()
        searchJob =
            viewModelScope.launch {
                searching = true
                val items =
                    withContext(Dispatchers.IO) {
                        YouTube
                            .search(query, YouTube.SearchFilter.FILTER_SONG)
                            .getOrNull()
                            ?.items
                            ?.filterIsInstance<SongItem>()
                            ?.distinctBy { it.id }
                            ?.take(10)
                            .orEmpty()
                    }
                // satu per satu: pencari lirik membatalkan pencarian yang sedang jalan kalau dipanggil bersamaan
                for (item in items) {
                    val c = check(item)
                    if (c != null) results.add(c)
                }
                searching = false
            }
    }

    private suspend fun check(item: SongItem): Candidate? =
        withContext(Dispatchers.IO) {
            runCatching {
                val r = lyricsHelper.getLyrics(item.toMediaMetadata())
                val raw = r.lyrics
                val synced = Regex("\\[\\d{1,2}:\\d{2}").containsMatchIn(raw)
                if (raw == LyricsEntity.LYRICS_NOT_FOUND || !synced) {
                    null
                } else {
                    val lines =
                        LyricsUtils
                            .parseLyrics(raw)
                            .filter { !it.isBackground && it.text.isNotBlank() }
                            .sortedBy { it.time }
                    if (lines.size < 4) null else Candidate(item, lines)
                }
            }.getOrNull()
        }

    fun pick(c: Candidate) {
        song = c
        cover = null
        startLine = c.lines.indexOfFirst { it.time >= 20_000 }.coerceAtLeast(0).coerceAtMost((c.lines.size - 3).coerceAtLeast(0))
        durationSec = 25
        viewModelScope.launch {
            cover =
                withContext(Dispatchers.IO) {
                    runCatching {
                        val req = ImageRequest.Builder(context).data(c.item.thumbnail).size(400, 400).allowHardware(false).build()
                        context.imageLoader.execute(req).image?.toBitmap()
                    }.getOrNull()
                }
        }
    }

    fun songDurationMs(): Long = (song?.item?.duration ?: 0) * 1000L

    fun startMs(): Long {
        val c = song ?: return 0L
        return (c.lines.getOrNull(startLine)?.time ?: 0L).minus(400).coerceAtLeast(0L)
    }

    fun durationMs(): Long {
        val want = durationSec * 1000L
        val total = songDurationMs()
        return if (total > 0) want.coerceAtMost((total - startMs()).coerceAtLeast(5000L)) else want
    }

    fun renderer(): LyricFrameRenderer {
        val c = song
        val lines =
            c?.lines
                ?: listOf(
                    LyricsEntry(0L, "Lirik lagu tampil di sini"),
                    LyricsEntry(6000L, "Mengikuti waktu lagunya"),
                    LyricsEntry(12000L, "Baris demi baris"),
                )
        return LyricFrameRenderer(
            photos = photos.toList(),
            cover = cover,
            title = c?.item?.title ?: "Judul lagu",
            artist = c?.item?.artists?.joinToString { it.name } ?: "Nama artis",
            lines = lines,
            startMs = if (c != null) startMs() else 0L,
            durationMs = if (c != null) durationMs() else 20_000L,
            template = template,
            look = look,
        )
    }

    // ---------------- membuat video ----------------

    fun make() {
        val c = song ?: return
        if (photos.isEmpty() || working) return
        viewModelScope.launch(Dispatchers.Default) {
            working = true
            resultFile = null
            message = null
            progress = 0f
            val clip = File(context.cacheDir, "lv_clip.m4a")
            var audioOk = false
            try {
                status = "Mengunduh lagu..."
                val src = downloadAudio(c.item.id)
                progress = 0.12f
                status = "Memotong audio..."
                audioOk = LyricVideoEncoder.clipAudio(src, startMs() * 1000L, durationMs() * 1000L, clip)
                src.delete()
            } catch (e: Exception) {
                android.util.Log.e("LyricVideo", "audio gagal", e)
            }
            progress = 0.2f
            status = "Membuat video..."
            val out = File(context.cacheDir, "lirik_${System.currentTimeMillis()}.mp4")
            val ok =
                LyricVideoEncoder.encodeVideo(renderer(), if (audioOk) clip else null, out) {
                    progress = 0.2f + 0.8f * it
                }
            clip.delete()
            if (ok) {
                resultFile = out
                message = if (audioOk) "Video jadi" else "Video jadi, tapi tanpa suara (audio lagu gagal diambil)"
            } else {
                message = "Video gagal dibuat di HP ini"
            }
            status = ""
            working = false
        }
    }

    private suspend fun downloadAudio(videoId: String): File =
        withContext(Dispatchers.IO) {
            val cm = context.getSystemService<ConnectivityManager>()!!
            val pd =
                YTPlayerUtils
                    .playerResponseForPlayback(videoId, audioQuality = AudioQuality.AUTO, connectivityManager = cm)
                    .getOrThrow()
            val client =
                OkHttpClient
                    .Builder()
                    .proxy(YouTube.proxy)
                    .proxyAuthenticator { _, response ->
                        YouTube.proxyAuth?.let { auth ->
                            response.request.newBuilder().header("Proxy-Authorization", auth).build()
                        } ?: response.request
                    }.readTimeout(60, TimeUnit.SECONDS)
                    .build()
            var len = pd.format.contentLength
            if (len == null) {
                val head =
                    Request
                        .Builder()
                        .head()
                        .url(pd.streamUrl)
                        .apply { pd.streamHeaders.forEach { (k, v) -> header(k, v) } }
                        .build()
                client.newCall(head).execute().use { r -> len = r.header("Content-Length")?.toLongOrNull() }
            }
            val total = len ?: error("ukuran berkas tidak diketahui")
            val req =
                Request
                    .Builder()
                    .url("${pd.streamUrl}&range=0-$total")
                    .apply { pd.streamHeaders.forEach { (k, v) -> header(k, v) } }
                    .build()
            val f = File(context.cacheDir, "lv_audio.bin")
            client.newCall(req).execute().use { resp ->
                require(resp.isSuccessful) { "unduh gagal ${resp.code}" }
                resp.body!!.byteStream().use { i -> f.outputStream().use { o -> i.copyTo(o) } }
            }
            f
        }

    fun saveToGallery(): Boolean {
        val f = resultFile ?: return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        return runCatching {
            val values =
                ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "Meloflow_Lirik_${System.currentTimeMillis()}.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Meloflow")
                }
            val uri =
                context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("tidak bisa membuat berkas")
            context.contentResolver.openOutputStream(uri)?.use { o -> f.inputStream().use { it.copyTo(o) } }
        }.isSuccess
    }
}
