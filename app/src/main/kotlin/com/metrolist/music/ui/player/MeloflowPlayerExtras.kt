/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.text.font.FontWeight
import android.media.AudioDeviceInfo
import android.os.Build
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.BottomSheetState
import com.metrolist.music.ui.component.LocalBottomSheetPageState
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.muzzGlassSurface
import com.metrolist.music.ui.menu.PlayerMenu
import com.metrolist.music.ui.utils.ShowMediaInfo
import com.metrolist.music.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// Pengaturan tampilan pemutar Meloflow (bisa diubah di Pengaturan > Template tema)
internal val MeloflowRefStyleKey = booleanPreferencesKey("meloflowRefStyle")
internal val MeloflowBarLyricsKey = booleanPreferencesKey("meloflowBarLyrics")
internal val MeloflowBarQueueKey = booleanPreferencesKey("meloflowBarQueue")
internal val MeloflowBarShareKey = booleanPreferencesKey("meloflowBarShare")
internal val MeloflowBarTimerKey = booleanPreferencesKey("meloflowBarTimer")
internal val MeloflowBarShuffleKey = booleanPreferencesKey("meloflowBarShuffle")
internal val MeloflowBarRepeatKey = booleanPreferencesKey("meloflowBarRepeat")
internal val MeloflowShowVolumeKey = booleanPreferencesKey("meloflowShowVolume")
internal val MeloflowShowOutputKey = booleanPreferencesKey("meloflowShowOutput")

/** Tombol kaca bulat: hati dan titik tiga di sebelah judul lagu. */
@Composable
internal fun MeloflowTitleActions(
    mediaMetadata: MediaMetadata,
    state: BottomSheetState,
    isFavorite: Boolean,
    textButtonColor: Color,
    onToggleLike: () -> Unit,
) {
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(44.dp)
                    .muzzGlassSurface(CircleShape, textButtonColor, tintAlpha = 0.22f, elevation = 0.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleLike),
        ) {
            Icon(
                painter = painterResource(if (isFavorite) R.drawable.favorite else R.drawable.favorite_border),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = textButtonColor,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(44.dp)
                    .muzzGlassSurface(CircleShape, textButtonColor, tintAlpha = 0.22f, elevation = 0.dp)
                    .clip(CircleShape)
                    .clickable {
                        menuState.show {
                            PlayerMenu(
                                mediaMetadata = mediaMetadata,
                                playerBottomSheetState = state,
                                onShowDetailsDialog = {
                                    mediaMetadata.id.let {
                                        bottomSheetPageState.show {
                                            ShowMediaInfo(it)
                                        }
                                    }
                                },
                                onDismiss = menuState::dismiss,
                            )
                        }
                    },
        ) {
            Icon(
                painter = painterResource(R.drawable.more_vert),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = textButtonColor,
            )
        }
    }
}

/** Baris volume + tombol pilih perangkat keluaran (bluetooth). Mengikuti volume media sistem. */
@Composable
internal fun MeloflowVolumeRow(
    tint: Color,
    showOutput: Boolean,
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var level by remember {
        mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume)
    }
    var dragging by remember { mutableStateOf(false) }

    LaunchedEffect(dragging) {
        while (true) {
            if (!dragging) {
                level = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume
            }
            delay(500)
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.volume_down),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint.copy(alpha = 0.8f),
        )
        Slider(
            value = level,
            onValueChange = {
                dragging = true
                level = it
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVolume).roundToInt(), 0)
            },
            onValueChangeFinished = { dragging = false },
            colors =
                SliderDefaults.colors(
                    thumbColor = tint,
                    activeTrackColor = tint,
                    inactiveTrackColor = tint.copy(alpha = 0.25f),
                ),
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
        )
        Icon(
            painter = painterResource(R.drawable.volume_up),
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint.copy(alpha = 0.8f),
        )
        if (showOutput) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .padding(start = 12.dp)
                        .size(40.dp)
                        .muzzGlassSurface(CircleShape, tint, tintAlpha = 0.18f, elevation = 0.dp)
                        .clip(CircleShape)
                        .clickable {
                            menuState.show { MeloflowBluetoothSheet() }
                        },
            ) {
                Icon(
                    painter = painterResource(R.drawable.bluetooth),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = tint,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BarIcon(
    icon: Int,
    active: Boolean,
    activeTint: Color,
    idleTint: Color,
    label: String? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(48.dp)
                .then(
                    if (active) {
                        Modifier.muzzGlassSurface(CircleShape, activeTint, tintAlpha = 0.26f, elevation = 0.dp)
                    } else {
                        Modifier
                    },
                ).clip(CircleShape)
                .combinedClickable(enabled = enabled, onClick = onClick, onLongClick = onLongClick),
    ) {
        if (label != null) {
            Text(text = label, color = activeTint, fontSize = 10.sp, maxLines = 1)
        } else {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(26.dp),
                tint = (if (active) activeTint else idleTint).copy(alpha = if (enabled) 1f else 0.4f),
            )
        }
    }
}

/** Baris ikon polos di bawah pemutar (lirik, antrean, bagikan, timer, acak, ulang). Isinya bisa dipilih. */
@Composable
internal fun MeloflowBottomBar(
    showInlineLyrics: Boolean,
    onToggleLyrics: () -> Unit,
    onQueue: () -> Unit,
    timerActive: Boolean,
    timerText: String?,
    onTimer: () -> Unit,
    shareId: String?,
    shuffleOn: Boolean,
    onShuffle: () -> Unit,
    repeatIcon: Int,
    repeatActive: Boolean,
    onRepeat: () -> Unit,
    activeTint: Color,
    idleTint: Color,
    controlsEnabled: Boolean,
) {
    val context = LocalContext.current
    val lyricsMenuState = LocalMenuState.current
    val (showLyrics) = rememberPreference(MeloflowBarLyricsKey, true)
    val (showQueue) = rememberPreference(MeloflowBarQueueKey, true)
    val (showShare) = rememberPreference(MeloflowBarShareKey, true)
    val (showTimer) = rememberPreference(MeloflowBarTimerKey, true)
    val (showShuffle) = rememberPreference(MeloflowBarShuffleKey, false)
    val (showRepeat) = rememberPreference(MeloflowBarRepeatKey, false)

    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (showLyrics) {
            BarIcon(
                R.drawable.lyrics,
                showInlineLyrics,
                activeTint,
                idleTint,
                onLongClick = { lyricsMenuState.show { MeloflowLyricsSourceSheet() } },
                onClick = onToggleLyrics,
            )
        }
        if (showQueue) {
            BarIcon(R.drawable.queue_music, false, activeTint, idleTint, onClick = onQueue)
        }
        if (showShuffle) {
            BarIcon(R.drawable.shuffle, shuffleOn, activeTint, idleTint, enabled = controlsEnabled, onClick = onShuffle)
        }
        if (showRepeat) {
            BarIcon(repeatIcon, repeatActive, activeTint, idleTint, enabled = controlsEnabled, onClick = onRepeat)
        }
        if (showShare && shareId != null) {
            BarIcon(R.drawable.share, false, activeTint, idleTint) {
                val intent =
                    Intent().apply {
                        action = Intent.ACTION_SEND
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "https://music.youtube.com/watch?v=$shareId")
                    }
                context.startActivity(Intent.createChooser(intent, null))
            }
        }
        if (showTimer) {
            BarIcon(
                icon = R.drawable.bedtime,
                active = timerActive,
                activeTint = activeTint,
                idleTint = idleTint,
                label = timerText,
                enabled = controlsEnabled,
                onClick = onTimer,
            )
        }
    }
}

/** Jeda lirik (ms) yang dipakai saat audio keluar lewat Bluetooth. Bluetooth selalu telat, jadi lirik ditunda. */
internal val MeloflowBtDelayKey = intPreferencesKey("meloflowBtLyricDelay")

private fun isBtType(type: Int): Boolean =
    type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
        type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
        (Build.VERSION.SDK_INT >= 31 && (type == AudioDeviceInfo.TYPE_BLE_HEADSET))

/** Nama perangkat keluaran audio yang sedang terhubung lewat Bluetooth, atau null kalau tidak ada. */
internal fun meloflowBluetoothOutputName(context: Context): String? =
    runCatching {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { isBtType(it.type) }
            ?.productName
            ?.toString()
            ?.ifBlank { "Bluetooth" }
    }.getOrNull()

/** Nama keluaran aktif (Bluetooth, headset kabel, atau speaker HP). */
private fun meloflowOutputLabel(context: Context): String {
    meloflowBluetoothOutputName(context)?.let { return "Bluetooth: $it" }
    return runCatching {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val wired =
            audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull {
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET
            }
        if (wired != null) "Headset: ${wired.productName}" else "Speaker HP"
    }.getOrDefault("Speaker HP")
}

/** Jeda lirik efektif (ms): hanya berlaku kalau lagi lewat Bluetooth. */
internal fun meloflowEffectiveBtDelay(context: Context, delayMs: Int): Int =
    if (delayMs > 0 && meloflowBluetoothOutputName(context) != null) delayMs else 0

