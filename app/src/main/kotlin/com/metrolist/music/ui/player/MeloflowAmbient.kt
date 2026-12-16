/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import android.content.res.Configuration
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.lyrics.LyricsUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Mode Ambient: layar penuh dengan jam, tanggal, sampul, lirik berjalan, kontrol, dan latar warna sampul yang bergerak. */
@Composable
internal fun MeloflowAmbientDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        MeloflowAmbientContent(onDismiss)
    }
}

@Composable
private fun MeloflowAmbientContent(onDismiss: () -> Unit) {
    val pc = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val view = LocalView.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val metadata by pc.mediaMetadata.collectAsState()
    val isPlaying by pc.isPlaying.collectAsState()
    val song by pc.currentSong.collectAsState(initial = null)
    val entity by pc.currentLyrics.collectAsState(initial = null)

    // layar tetap menyala selama mode Ambient tampil
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // jam dan tanggal
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val locale = remember { Locale("id", "ID") }
    val clock = remember(now / 60000) { SimpleDateFormat("HH:mm", locale).format(Date(now)) }
    val dateText = remember(now / 60000) { SimpleDateFormat("EEEE, d MMMM", locale).format(Date(now)) }

    // posisi lagu
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            position = pc.player.currentPosition
            duration = pc.player.duration.coerceAtLeast(0L)
            delay(300)
        }
    }

    // warna dari sampul
    var colorA by remember { mutableStateOf(Color(0xFF3A3F47)) }
    var colorB by remember { mutableStateOf(Color(0xFF14161A)) }
    LaunchedEffect(metadata?.id) {
        val url = metadata?.thumbnailUrl ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            val request =
                ImageRequest
                    .Builder(context)
                    .data(url)
                    .size(100, 100)
                    .allowHardware(false)
                    .build()
            val result = runCatching { context.imageLoader.execute(request) }.getOrNull()
            val bitmap = result?.image?.toBitmap()
            if (bitmap != null) {
                val palette = Palette.from(bitmap).maximumColorCount(8).generate()
                val a = palette.getVibrantColor(palette.getDominantColor(0xFF3A3F47.toInt()))
                val b = palette.getDarkMutedColor(palette.getDarkVibrantColor(0xFF14161A.toInt()))
                withContext(Dispatchers.Main) {
                    colorA = Color(a)
                    colorB = Color(b)
                }
            }
        }
    }

    // lirik berjalan
    val raw = entity?.takeIf { it.id == metadata?.id }?.lyrics
    val lines =
        remember(raw) {
            if (raw == null || raw == LyricsEntity.LYRICS_NOT_FOUND) emptyList() else LyricsUtils.parseLyrics(raw)
        }
    val offset = song?.song?.lyricsOffset ?: 0
    val lineIndex = if (lines.isEmpty()) -1 else LyricsUtils.findCurrentLineIndex(lines, position + offset)
    val currentLine = lines.getOrNull(lineIndex)?.text?.ifBlank { "♪" } ?: ""
    val nextLine = lines.getOrNull(lineIndex + 1)?.text.orEmpty()

    // latar kolase dari Studio Kolase (kalau dipakai)
    val (collagePath, _) = com.metrolist.music.utils.rememberPreference(
        com.metrolist.music.collage.AmbCollagePathKey,
        defaultValue = "",
    )
    val collageFile = remember(collagePath) { collagePath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() } }

    // animasi latar: pusat cahaya bergeser pelan, sampul "bernapas"
    val transition = rememberInfiniteTransition(label = "ambient")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "drift",
    )
    val breathe by transition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "breathe",
    )

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .drawBehind {
                    if (collageFile == null) drawRect(
                        Brush.radialGradient(
                            colors = listOf(colorA.copy(alpha = 0.95f), colorB, Color.Black),
                            center = Offset(size.width * (0.2f + 0.6f * drift), size.height * (0.25f + 0.3f * (1f - drift))),
                            radius = size.maxDimension * 1.05f,
                        ),
                    )
                    drawRect(Color.Black.copy(alpha = 0.18f))
                },
    ) {
        if (collageFile != null) {
            AsyncImage(
                model = collageFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
        }
        if (landscape) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Column(modifier = Modifier.weight(0.38f), verticalArrangement = Arrangement.Center) {
                    Text(dateText, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(clock, color = Color.White, fontSize = 72.sp, fontWeight = FontWeight.Bold)
                }
                AmbientCard(
                    modifier = Modifier.weight(0.62f),
                    landscape = true,
                    breathe = breathe,
                    title = metadata?.title.orEmpty(),
                    artist = metadata?.artists?.joinToString { it.name }.orEmpty(),
                    art = metadata?.thumbnailUrl,
                    currentLine = currentLine,
                    nextLine = nextLine,
                    position = position,
                    duration = duration,
                    isPlaying = isPlaying,
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(dateText, color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text(clock, color = Color.White, fontSize = 84.sp, fontWeight = FontWeight.Bold)
                }
                AmbientCard(
                    modifier = Modifier.fillMaxWidth(),
                    landscape = false,
                    breathe = breathe,
                    title = metadata?.title.orEmpty(),
                    artist = metadata?.artists?.joinToString { it.name }.orEmpty(),
                    art = metadata?.thumbnailUrl,
                    currentLine = currentLine,
                    nextLine = nextLine,
                    position = position,
                    duration = duration,
                    isPlaying = isPlaying,
                )
            }
        }

        // tombol tutup
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
                    .clickable { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.close), contentDescription = "Tutup", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun AmbientCard(
    modifier: Modifier,
    landscape: Boolean,
    breathe: Float,
    title: String,
    artist: String,
    art: String?,
    currentLine: String,
    nextLine: String,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
) {
    val pc = LocalPlayerConnection.current ?: return
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(Color.White.copy(alpha = 0.14f))
                .padding(16.dp),
    ) {
        if (landscape) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                AmbientArt(art, breathe, Modifier.size(150.dp))
                AmbientInfo(
                    Modifier.weight(1f),
                    title,
                    artist,
                    currentLine,
                    nextLine,
                    position,
                    duration,
                    isPlaying,
                    pc,
                    TextAlign.Start,
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AmbientArt(art, breathe, Modifier.size(240.dp))
                Spacer(Modifier.height(16.dp))
                AmbientInfo(
                    Modifier.fillMaxWidth(),
                    title,
                    artist,
                    currentLine,
                    nextLine,
                    position,
                    duration,
                    isPlaying,
                    pc,
                    TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AmbientArt(
    art: String?,
    breathe: Float,
    modifier: Modifier,
) {
    AsyncImage(
        model = art,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = breathe
                    scaleY = breathe
                }.clip(RoundedCornerShape(22.dp)),
    )
}

@Composable
private fun AmbientInfo(
    modifier: Modifier,
    title: String,
    artist: String,
    currentLine: String,
    nextLine: String,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    pc: com.metrolist.music.playback.PlayerConnection,
    align: TextAlign,
) {
    val fraction = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f
    Column(modifier = modifier, horizontalAlignment = if (align == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = align)
        Text(artist, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = align)
        Spacer(Modifier.height(10.dp))
        Crossfade(targetState = currentLine, animationSpec = tween(350), label = "lyric") { line ->
            Text(
                line.ifBlank { " " },
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = align,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            )
        }
        Text(
            nextLine,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = align,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        // bilah progres
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(Color.White))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(position), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            Text(formatMs(duration), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AmbientButton(R.drawable.skip_previous, 40.dp) { pc.seekToPrevious() }
            Spacer(Modifier.width(18.dp))
            AmbientButton(if (isPlaying) R.drawable.pause else R.drawable.play, 54.dp) { pc.togglePlayPause() }
            Spacer(Modifier.width(18.dp))
            AmbientButton(R.drawable.skip_next, 40.dp) { pc.seekToNext() }
        }
    }
}

@Composable
private fun AmbientButton(
    icon: Int,
    size: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.62f))
    }
}

private fun formatMs(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
