/**
 * Muzz (C) 2026 aizulramdn27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.metrolist.music.LocalDatabase
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.db.entities.Song
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.playback.queues.ListQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalTime

private data class MuzzHomeData(val recent: List<Song> = emptyList(), val streak: Int = 0)

private fun streakOf(days: Set<LocalDate>): Int {
    var day = LocalDate.now()
    // streak belum putus kalau hari ini belum memutar tapi kemarin sudah
    if (day !in days) day = day.minusDays(1)
    var count = 0
    while (day in days) {
        count++
        day = day.minusDays(1)
    }
    return count
}

private fun greeting(): String =
    when (LocalTime.now().hour) {
        in 4..10 -> "Selamat pagi"
        in 11..14 -> "Selamat siang"
        in 15..17 -> "Selamat sore"
        else -> "Selamat malam"
    }

@Composable
fun MuzzHomeHeader() {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val flow = remember(database) {
        database.events()
            .map { events ->
                MuzzHomeData(
                    recent = events.asSequence().map { it.song }.distinctBy { it.id }.take(6).toList(),
                    streak = streakOf(events.mapTo(HashSet()) { it.event.timestamp.toLocalDate() }),
                )
            }
            .flowOn(Dispatchers.Default)
    }
    val data by flow.collectAsStateWithLifecycle(initialValue = MuzzHomeData())

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(greeting(), fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)

        data.recent.chunked(2).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { column, song ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .glass(18)
                            .clickable {
                                playerConnection?.playQueue(
                                    ListQueue(
                                        title = "Baru diputar",
                                        items = data.recent.map { it.toMediaItem() },
                                        startIndex = rowIndex * 2 + column,
                                    ),
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = song.thumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(58.dp),
                        )
                        Text(
                            song.title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().glass(22).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("🔥", fontSize = 36.sp)
            Column {
                Text(
                    "${data.streak} hari berturut-turut",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (data.streak == 0) "Putar satu lagu untuk memulai" else "Putar lagu tiap hari agar tidak putus",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Modifier.glass(radius: Int): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    return this
        .clip(shape)
        .background(Brush.verticalGradient(listOf(base.copy(alpha = 0.9f), base.copy(alpha = 0.6f))))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.08f))), shape)
}
