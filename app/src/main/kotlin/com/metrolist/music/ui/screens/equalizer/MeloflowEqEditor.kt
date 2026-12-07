/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.equalizer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.metrolist.music.R
import com.metrolist.music.eq.data.MeloflowEqPresets
import kotlin.math.roundToInt

/** Layar equalizer buatan sendiri: 10 slider, bisa dicoba dulu lalu disimpan sebagai template. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeloflowEqEditorScreen(
    onNavigateBack: () -> Unit,
    viewModel: EQViewModel = hiltViewModel(),
) {
    val gains = remember { mutableStateListOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f) }
    var name by remember { mutableStateOf("Buatan saya") }

    fun values() = gains.map { it.toDouble() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Equalizer buatan sendiri") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(painter = painterResource(R.drawable.arrow_back), contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "Geser tiap pita untuk menaikkan atau menurunkan suara (dB). Tekan Coba untuk mendengar hasilnya.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            MeloflowEqPresets.graphicFrequencies.forEachIndexed { i, f ->
                val label = if (f >= 1000) "${(f / 1000).roundToInt()} kHz" else "${f.roundToInt()} Hz"
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(label, modifier = Modifier.width(64.dp), style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = gains[i],
                        onValueChange = { gains[i] = (it * 2).roundToInt() / 2f },
                        valueRange = -12f..12f,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        String.format("%+.1f", gains[i]),
                        modifier = Modifier.width(48.dp),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(30) },
                label = { Text("Nama template") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { for (i in gains.indices) gains[i] = 0f }, modifier = Modifier.weight(1f)) {
                    Text("Atur ulang")
                }
                OutlinedButton(onClick = { viewModel.previewGains(values()) }, modifier = Modifier.weight(1f)) {
                    Text("Coba")
                }
            }
            Button(
                onClick = { viewModel.saveCustom(name.ifBlank { "Buatan saya" }, values(), onNavigateBack) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Simpan dan pakai")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
