/**
 * Muzz (C) 2026 aizulramdn27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import coil3.compose.AsyncImage
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.di.LyricsHelperEntryPoint
import com.metrolist.music.lyrics.LyricsUtils
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal val MuzzDiscModeKey = booleanPreferencesKey("muzzDiscMode")

@Composable
fun MuzzArtwork(
    artworkUri: String?,
    title: String,
    artist: String,
    isCurrent: Boolean,
    cover: @Composable () -> Unit,
) {
    var discMode by rememberPreference(MuzzDiscModeKey, false)
    var ambientOn by remember { mutableStateOf(false) }
    if (ambientOn && isCurrent) MeloflowAmbientDialog(onDismiss = { ambientOn = false })
    var buketOn by remember { mutableStateOf(false) }
    if (buketOn && isCurrent) MeloflowBuketDialog(onDismiss = { buketOn = false })
    var videoOn by rememberPreference(MeloflowVideoOnKey, false)
    val videoPc = LocalPlayerConnection.current
    val videoMeta = videoPc?.mediaMetadata?.collectAsState()?.value
    val videoActive = MELOFLOW_VIDEO_ENABLED && videoOn && videoMeta?.isVideoSong == true

    Box(Modifier.fillMaxSize()) {
        if (videoActive) {
            if (isCurrent && videoMeta != null) {
                MeloflowVideoView(
                    videoId = videoMeta.id,
                    modifier = Modifier.fillMaxSize(),
                    onFailed = { videoOn = false },
                )
            } else {
                cover()
            }
        } else if (discMode) {
            DiscWithLyrics(artworkUri, isCurrent) { ambientOn = true }
        } else {
            // mode ART layar tegak: sampul sudah digambar penuh sebagai latar pemutar
            val fullBleed = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
            Box(Modifier.fillMaxSize().alpha(if (fullBleed) 0f else 1f)) { cover() }
        }
        if (!videoActive) Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                .clickable(onClickLabel = "Ganti mode CD") { discMode = !discMode },
            contentAlignment = Alignment.Center,
        ) {
            Text(if (discMode) "ART" else "CD", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        if (!videoActive && isCurrent) Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 64.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                .clickable(onClickLabel = "Buka mode Ambient") { ambientOn = true },
            contentAlignment = Alignment.Center,
        ) {
            Text("AMB", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        if (!videoActive && isCurrent) Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 8.dp, top = 120.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                .clickable(onClickLabel = "Buka Buket") { buketOn = true },
            contentAlignment = Alignment.Center,
        ) {
            Text("Buket", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DiscWithLyrics(artworkUri: String?, isCurrent: Boolean, onOpenAmbient: () -> Unit) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val angle = remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, isCurrent) {
        if (!isPlaying || !isCurrent) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            // satu putaran tiap 8 detik
            angle.floatValue = (angle.floatValue + (now - last) / 1_000_000_000f * 45f) % 360f
            last = now
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .aspectRatio(1f, matchHeightConstraintsFirst = true)
                    // tekan lama pada CD membuka mode Ambient
                    .pointerInput(Unit) { detectTapGestures(onLongPress = { onOpenAmbient() }) },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = artworkUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = angle.floatValue }
                    .clip(CircleShape),
            )
            // kilau CD dan lubang tengah
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(
                    Brush.sweepGradient(
                        listOf(
                            Color.Transparent, Color.White.copy(alpha = 0.4f), Color.Transparent,
                            Color(0x558FE9FF), Color.Transparent, Color(0x55FFB8D9), Color.Transparent,
                        ),
                    ),
                    radius = r,
                )
                drawCircle(Color.White.copy(alpha = 0.7f), radius = r, style = Stroke(2.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 0.24f)
                drawCircle(Color(0xFF0B0B0D), radius = r * 0.12f)
                drawCircle(Color.White.copy(alpha = 0.7f), radius = r * 0.12f, style = Stroke(1.dp.toPx()))
            }
        }
        if (isCurrent) {
            RunningLyrics()
        }
    }
}

@Composable
private fun RunningLyrics() {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val metadata by playerConnection.mediaMetadata.collectAsState()
    val entity by playerConnection.currentLyrics.collectAsState(initial = null)
    val background by rememberEnumPreference(PlayerBackgroundStyleKey, PlayerBackgroundStyle.DEFAULT)
    val color = if (background == PlayerBackgroundStyle.DEFAULT) MaterialTheme.colorScheme.onBackground else Color.White

    val raw = entity?.takeIf { it.id == metadata?.id }?.lyrics

    // ambil lirik kalau belum tersimpan
    LaunchedEffect(metadata?.id, raw == null) {
        val song = metadata ?: return@LaunchedEffect
        if (raw != null) return@LaunchedEffect
        delay(100)
        withContext(Dispatchers.IO) {
            try {
                val helper = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    LyricsHelperEntryPoint::class.java,
                ).lyricsHelper()
                val result = helper.getLyrics(song)
                playerConnection.database.query {
                    upsert(LyricsEntity(song.id, result.lyrics, result.provider))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    val lines = remember(raw) {
        if (raw == null || raw == LyricsEntity.LYRICS_NOT_FOUND) emptyList() else LyricsUtils.parseLyrics(raw)
    }
    var index by remember(lines) { mutableIntStateOf(-1) }

    val song by playerConnection.currentSong.collectAsState(initial = null)
    val btDelay by rememberPreference(MeloflowBtDelayKey, 0)
    val songState = androidx.compose.runtime.rememberUpdatedState(song)
    val btState = androidx.compose.runtime.rememberUpdatedState(btDelay)
    LaunchedEffect(lines) {
        while (lines.isNotEmpty()) {
            val shift = (songState.value?.song?.lyricsOffset ?: 0) - meloflowEffectiveBtDelay(context, btState.value)
            index = LyricsUtils.findCurrentLineIndex(lines, playerConnection.player.currentPosition + shift)
            delay(200)
        }
    }

    val menuState = com.metrolist.music.ui.component.LocalMenuState.current
    val providerName = entity?.takeIf { it.id == metadata?.id && it.provider != "Unknown" }?.provider
    val plainScroll = rememberScrollState()
    // lirik tanpa waktu (mis. dari YouTube Music): tampilkan sebagai teks biasa yang bisa digeser
    val plainLines =
        remember(raw) {
            if (lines.isEmpty() && raw != null && raw != LyricsEntity.LYRICS_NOT_FOUND) {
                raw.replace("\\n", "\n").lines().map { it.trim() }.filter { it.isNotEmpty() }
            } else {
                emptyList()
            }
        }
    Column(
        modifier = Modifier.fillMaxWidth().height(84.dp).padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (plainLines.isNotEmpty()) {
            Text("Lirik tanpa waktu \u2022 geser untuk membaca", color = color.copy(alpha = 0.5f), fontSize = 11.sp)
            Column(
                modifier = Modifier.fillMaxWidth().height(50.dp).verticalScroll(plainScroll),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                plainLines.forEach { line ->
                    Text(line, color = color.copy(alpha = 0.85f), fontSize = 14.sp, textAlign = TextAlign.Center)
                }
            }
        } else if (lines.isEmpty()) {
            val message = when (raw) {
                null -> "Mencari lirik..."
                LyricsEntity.LYRICS_NOT_FOUND -> "Lirik tidak ditemukan"
                else -> "Lirik berjalan tidak tersedia"
            }
            Text(message, color = color.copy(alpha = 0.7f), fontSize = 14.sp)
        } else {
            LyricLine(lines.getOrNull(index)?.text?.ifBlank { "♪" } ?: "♪", color, 18, true)
            LyricLine(lines.getOrNull(index + 1)?.text.orEmpty(), color.copy(alpha = 0.55f), 14, false)
        }
    }
}

@Composable
private fun LyricLine(text: String, color: Color, sizeSp: Int, glow: Boolean) {
    Text(
        text = text,
        color = color,
        fontSize = sizeSp.sp,
        fontWeight = if (glow) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        maxLines = if (glow) 2 else 1,
        overflow = TextOverflow.Ellipsis,
        style = if (glow) TextStyle(shadow = Shadow(color.copy(alpha = 0.6f), Offset.Zero, 14f)) else TextStyle.Default,
    )
}
