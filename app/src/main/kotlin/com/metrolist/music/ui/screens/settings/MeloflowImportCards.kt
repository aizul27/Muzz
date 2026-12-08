/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.music.ui.component.muzzGlassSurface

/** Impor playlist lewat link: tempel link YouTube Music, Spotify, atau Apple Music. */
@Composable
internal fun MeloflowImportCards(
    loading: Boolean,
    error: String?,
    onImport: (String) -> Unit,
) {
    var link by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard {
            Text("Tempel link playlist", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = link,
                onValueChange = { link = it },
                label = { Text("Link YouTube Music, Spotify, atau Apple Music") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onImport(link) },
                enabled = !loading && link.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (loading) "Membaca playlist..." else "Impor playlist")
            }
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }
        InfoCard(
            "YouTube Music",
            "Tempel link playlist-nya. Playlist langsung masuk ke Pustaka lengkap dengan semua lagunya.",
        )
        InfoCard(
            "Spotify",
            "Tempel link playlist publik. Daftar lagunya dibaca lalu dicocokkan satu per satu di YouTube Music. Yang terbaca sekitar 100 lagu pertama.",
        )
        InfoCard(
            "Apple Music",
            "Tempel link playlist publik. Lagunya dicocokkan di YouTube Music seperti Spotify. Playlist pribadi tidak bisa dibaca.",
        )
    }
}

@Composable
private fun GlassCard(content: @Composable () -> Unit) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .muzzGlassSurface(
                    RoundedCornerShape(24.dp),
                    MaterialTheme.colorScheme.primaryContainer,
                    tintAlpha = 0.5f,
                    elevation = 6.dp,
                ).padding(18.dp),
    ) {
        content()
    }
}

@Composable
private fun InfoCard(
    title: String,
    text: String,
) {
    GlassCard {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 2.dp))
    }
}
