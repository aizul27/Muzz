/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metrolist.music.playback.audio.MeloHearing

private fun db(v: Float): String = (if (v > 0f) "+" else "") + "%.1f dB".format(v)

/** Penyesuaian untuk pengguna alat dengar/headset. Perubahan langsung terdengar dan disimpan. */
@Composable
fun MeloHearingDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    remember { MeloHearing.init(ctx) }
    var gain by remember { mutableFloatStateOf(MeloHearing.gainDb) }
    var left by remember { mutableFloatStateOf(MeloHearing.leftDb) }
    var right by remember { mutableFloatStateOf(MeloHearing.rightDb) }
    var vocal by remember { mutableFloatStateOf(MeloHearing.vocal) }
    var mono by remember { mutableStateOf(MeloHearing.mono) }

    fun push() {
        MeloHearing.gainDb = gain
        MeloHearing.leftDb = left
        MeloHearing.rightDb = right
        MeloHearing.vocal = vocal
        MeloHearing.mono = mono
        MeloHearing.save(ctx)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Oke") } },
        dismissButton = {
            TextButton(onClick = {
                gain = 0f
                left = 0f
                right = 0f
                vocal = 0f
                mono = false
                MeloHearing.reset(ctx)
            }) { Text("Atur ulang") }
        },
        title = { Text("Alat dengar") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Untuk headset, earphone, atau alat bantu dengar. Naikkan pelan-pelan supaya telinga tetap aman.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Penguat volume: ${db(gain)}", fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                Slider(value = gain, onValueChange = { gain = it; push() }, valueRange = 0f..12f)
                Text("Telinga kiri: ${db(left)}", fontWeight = FontWeight.SemiBold)
                Slider(value = left, onValueChange = { left = it; push() }, valueRange = -12f..12f)
                Text("Telinga kanan: ${db(right)}", fontWeight = FontWeight.SemiBold)
                Slider(value = right, onValueChange = { right = it; push() }, valueRange = -12f..12f)
                Text("Penguat vokal: ${(vocal * 100).toInt()}%", fontWeight = FontWeight.SemiBold)
                Slider(value = vocal, onValueChange = { vocal = it; push() }, valueRange = 0f..1f)
                Text(
                    "Membuat suara penyanyi lebih jelas dan mengurangi alat musik di samping.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Mono")
                        Text(
                            "Kiri dan kanan disamakan. Cocok kalau pendengaran tiap telinga berbeda.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = mono, onCheckedChange = { mono = it; push() })
                }
            }
        },
    )
}
