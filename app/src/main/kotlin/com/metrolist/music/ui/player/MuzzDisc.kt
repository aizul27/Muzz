/**
 * Muzz (C) 2026 aizulramdn27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import coil3.compose.AsyncImage
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.utils.rememberPreference

private val MuzzDiscModeKey = booleanPreferencesKey("muzzDiscMode")

private val glowText = TextStyle(
    color = Color.White,
    shadow = Shadow(color = Color.White.copy(alpha = 0.8f), offset = Offset.Zero, blurRadius = 18f),
)

@Composable
fun MuzzArtwork(
    artworkUri: String?,
    title: String,
    artist: String,
    isCurrent: Boolean,
    cover: @Composable () -> Unit,
) {
    var discMode by rememberPreference(MuzzDiscModeKey, false)

    Box(Modifier.fillMaxSize()) {
        if (discMode) {
            DiscCase(artworkUri, title, artist, isCurrent)
        } else {
            cover()
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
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
    }
}

@Composable
private fun DiscCase(artworkUri: String?, title: String, artist: String, isCurrent: Boolean) {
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
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF2A2C33), Color(0xFF050506))))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(title, style = glowText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)

        Box(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .border(2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(10.dp),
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
                            Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent,
                            Color(0x558FE9FF), Color.Transparent, Color(0x55FFB8D9), Color.Transparent,
                        ),
                    ),
                    radius = r,
                )
                drawCircle(Color.White.copy(alpha = 0.7f), radius = r, style = Stroke(2.dp.toPx()))
                drawCircle(Color.White.copy(alpha = 0.35f), radius = r * 0.24f)
                drawCircle(Color(0xFF0B0B0D), radius = r * 0.14f)
                drawCircle(Color.White.copy(alpha = 0.7f), radius = r * 0.14f, style = Stroke(1.dp.toPx()))
            }
        }

        Text(artist, style = glowText, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
