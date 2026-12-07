/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.muzzGlassSurface

/** Kartu panduan impor playlist: Spotify, YouTube Music, Apple Music. Memakai alur impor yang sudah ada. */
@Composable
internal fun MeloflowImportCards(
    onCsv: () -> Unit,
    onM3u: () -> Unit,
    onLogin: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ImportCard(
            title = "Spotify",
            steps =
                listOf(
                    "Spotify tidak bisa diimpor langsung. Lewat file CSV, ini caranya:",
                    "1. Ekspor playlist Spotify ke file CSV (misalnya lewat Exportify).",
                    "2. Tekan tombol di bawah, lalu pilih file CSV-nya.",
                    "3. Cocokkan kolom judul dan artis, lalu impor.",
                ),
            primaryLabel = "Pilih file CSV",
            onPrimary = onCsv,
        )
        ImportCard(
            title = "YouTube Music",
            steps =
                listOf(
                    "Tidak perlu impor khusus:",
                    "1. Masuk ke akun YouTube Music kamu.",
                    "2. Semua playlist-mu otomatis muncul di Pustaka, bagian Playlist.",
                    "3. Untuk playlist orang lain: buka playlist-nya, tekan titik tiga, lalu pilih Import playlist.",
                ),
            primaryLabel = "Masuk akun",
            onPrimary = onLogin,
        )
        ImportCard(
            title = "Apple Music",
            steps =
                listOf(
                    "Apple Music juga belum bisa diimpor langsung:",
                    "1. Ekspor playlist Apple Music ke file CSV atau M3U lewat layanan pemindah playlist (misalnya TuneMyMusic atau Soundiiz).",
                    "2. Pilih file-nya di bawah.",
                ),
            primaryLabel = "Pilih file CSV",
            onPrimary = onCsv,
            secondaryLabel = "Pilih file M3U",
            onSecondary = onM3u,
        )
    }
}

@Composable
private fun ImportCard(
    title: String,
    steps: List<String>,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .muzzGlassSurface(shape, MaterialTheme.colorScheme.primaryContainer, tintAlpha = 0.5f, elevation = 6.dp)
                .padding(18.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        steps.forEach {
            Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onPrimary) { Text(primaryLabel) }
            if (secondaryLabel != null && onSecondary != null) {
                OutlinedButton(onClick = onSecondary) { Text(secondaryLabel) }
            }
        }
    }
}
