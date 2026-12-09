/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.lyrics.LyricsProviderRegistry
import com.metrolist.music.viewmodels.LyricsMenuViewModel
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

private val wordSyncRegex = Regex("<\\d{1,2}:\\d{2}\\.\\d{2,3}>")
private val lineSyncRegex = Regex("\\[\\d{1,2}:\\d{2}")

private fun providerLabel(name: String): String =
    when (name) {
        "Paxsenix" -> "Paxsenix"
        "YouTubeSubtitle" -> "Subtitel YouTube"
        "YouTube" -> "YouTube Music"
        else -> name
    }

private fun syncLabel(lyrics: String): String =
    when {
        wordSyncRegex.containsMatchIn(lyrics) -> "Sinkron per kata"
        lineSyncRegex.containsMatchIn(lyrics) -> "Sinkron per baris"
        else -> "Tidak sinkron"
    }

/** Panel khusus lirik: pilih sumber lirik dan geser waktu lirik (tidak ada hubungannya dengan Bluetooth). */
@Composable
internal fun MeloflowLyricsSourceSheet(viewModel: LyricsMenuViewModel = hiltViewModel()) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val metadata by playerConnection.mediaMetadata.collectAsState()
    val song by playerConnection.currentSong.collectAsState(initial = null)
    val entity by playerConnection.currentLyrics.collectAsState(initial = null)
    val results by viewModel.results.collectAsState()
    val loading by viewModel.isLoading.collectAsState()
    val md = metadata ?: return

    LaunchedEffect(md.id) {
        viewModel.search(md.id, md.title, md.artists.joinToString { it.name }, md.duration, md.album?.title)
    }

    val current = entity?.takeIf { it.id == md.id }
    val byProvider = results.groupBy { it.providerName }
    var btDelay by rememberPreference(MeloflowBtDelayKey, 0)
    var local by remember { mutableFloatStateOf(btDelay.toFloat()) }
    val shift = song?.song?.lyricsOffset ?: 0

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Text("Sumber lirik", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "${md.title}, ${md.artists.joinToString { it.name }}",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(12.dp))

        // --- geser waktu lirik ---
        Text("Geser waktu lirik: $shift ms", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            "Lirik mulai duluan saat intro? Pilih minus supaya lirik muncul lebih lambat. Tersimpan untuk lagu ini.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(-1000, -500, -100, 100, 500).forEach { d ->
                TextButton(onClick = {
                    val s = song?.song ?: return@TextButton
                    playerConnection.database.query { upsert(s.copy(lyricsOffset = s.lyricsOffset + d)) }
                }) { Text(if (d > 0) "+$d" else "$d") }
            }
        }
        TextButton(onClick = {
            val s = song?.song ?: return@TextButton
            playerConnection.database.query { upsert(s.copy(lyricsOffset = 0)) }
        }) { Text("Reset geseran") }

        Text("Jeda lirik saat Bluetooth: ${local.roundToInt()} ms", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
            "Suara Bluetooth biasanya telat. Jeda ini hanya dipakai saat Bluetooth tersambung, untuk semua lagu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = local,
            onValueChange = { local = it },
            onValueChangeFinished = { btDelay = (local / 10f).roundToInt() * 10 },
            valueRange = 0f..1500f,
        )
        Spacer(Modifier.height(8.dp))

        // --- daftar sumber ---
        SourceRow(
            title = "Otomatis",
            subtitle = "Sekarang: ${current?.provider?.takeIf { it != "Unknown" }?.let(::providerLabel) ?: "-"}",
            enabled = true,
            checked = false,
        ) {
            scope.launch(Dispatchers.IO) {
                playerConnection.database.query {
                    current?.let { delete(it) }
                }
            }
        }
        LyricsProviderRegistry.providerNames.forEach { name ->
            val found = byProvider[name]?.firstOrNull { it.lyrics.isNotBlank() && it.lyrics != LyricsEntity.LYRICS_NOT_FOUND }
            SourceRow(
                title = providerLabel(name),
                subtitle =
                    when {
                        found != null -> syncLabel(found.lyrics)
                        loading -> "Mencari..."
                        else -> "Tidak ditemukan"
                    },
                enabled = found != null,
                checked = current?.provider == name,
            ) {
                found?.let {
                    playerConnection.database.query { upsert(LyricsEntity(md.id, it.lyrics, name)) }
                }
            }
        }
        // --- laporan pencarian terakhir (bukti, bukan tebakan) ---
        val report by com.metrolist.music.lyrics.MeloflowLyricsDiag.last.collectAsState()
        Spacer(Modifier.height(12.dp))
        Text("Laporan pencarian", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        val rp = report?.takeIf { it.mediaId == md.id }
        if (rp == null) {
            Text(
                "Belum ada laporan untuk lagu ini (lirik mungkin sudah tersimpan dari sebelumnya).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                (if (rp.network) "Jaringan: tersambung" else "Jaringan: TIDAK tersambung") + " | total ${rp.total} ms",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            rp.lines.forEach { l ->
                Text(
                    "${l.provider}: ${l.outcome} (${l.millis} ms)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SourceRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    checked: Boolean,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.45f
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alpha),
            )
        }
        if (checked) Text("✓", style = MaterialTheme.typography.titleLarge)
    }
}
