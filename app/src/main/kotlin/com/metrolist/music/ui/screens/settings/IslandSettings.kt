/**
 * Meloflow (C) 2026 | Licensed under GPL-3.0
 */
@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.island.ISLAND_ACCENTS
import com.metrolist.music.island.ISLAND_ACCENT_COVER
import com.metrolist.music.island.IslandAccentKey
import com.metrolist.music.island.IslandAlwaysKey
import com.metrolist.music.island.IslandConfig
import com.metrolist.music.island.IslandEnabledKey
import com.metrolist.music.island.IslandOffsetXKey
import com.metrolist.music.island.IslandOffsetYKey
import com.metrolist.music.island.IslandStyle
import com.metrolist.music.island.IslandStyleKey
import com.metrolist.music.island.IslandView
import com.metrolist.music.island.IslandWidthKey
import com.metrolist.music.island.canDrawOverlay
import com.metrolist.music.island.overlayPermissionIntent
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberPreference

@Composable
fun IslandSettings(navController: NavController) {
    val context = LocalContext.current
    val (enabled, onEnabled) = rememberPreference(IslandEnabledKey, defaultValue = false)
    val (styleName, onStyle) = rememberPreference(IslandStyleKey, defaultValue = IslandStyle.BLACK.name)
    val (accent, onAccent) = rememberPreference(IslandAccentKey, defaultValue = 0xFFFFA726.toInt())
    val (offX, onOffX) = rememberPreference(IslandOffsetXKey, defaultValue = 0f)
    val (offY, onOffY) = rememberPreference(IslandOffsetYKey, defaultValue = 6f)
    val (width, onWidth) = rememberPreference(IslandWidthKey, defaultValue = 170f)
    val (always, onAlways) = rememberPreference(IslandAlwaysKey, defaultValue = false)
    val style = IslandStyle.from(styleName)

    var granted by remember { mutableStateOf(canDrawOverlay(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs =
            LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_RESUME) granted = canDrawOverlay(context)
            }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    var liveX by remember(offX) { mutableFloatStateOf(offX) }
    var liveY by remember(offY) { mutableFloatStateOf(offY) }
    var liveW by remember(width) { mutableFloatStateOf(width) }

    val previewCfg =
        IslandConfig(
            enabled = enabled,
            style = style,
            accent = accent,
            offsetX = liveX,
            offsetY = liveY,
            width = liveW,
            always = always,
        )

    Column(
        Modifier
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            ).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)))
        Spacer(Modifier.height(16.dp))

        // Pratinjau: layar bagian atas HP
        Box(
            Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1F2A44), Color(0xFF0B0F1A)))),
        ) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color.Black),
            )
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = (liveY / 2f).dp + 8.dp, start = 0.dp)
                    .padding(start = (liveX / 2f).coerceAtLeast(0f).dp, end = (-liveX / 2f).coerceAtLeast(0f).dp),
            ) {
                IslandView(
                    cfg = previewCfg.copy(width = liveW * 0.8f),
                    title = "Meloflow",
                    artist = "Pratinjau",
                    artUrl = null,
                    playing = true,
                    coverColor = Color(0xFF3B82F6),
                    expanded = false,
                    onTap = {},
                    onOpenApp = {},
                    onPrev = {},
                    onPlayPause = {},
                    onNext = {},
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Material3SettingsGroup(
            items =
                listOf(
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.music_note),
                        title = { Text("Dynamic Island") },
                        description = { Text("Lagu tampil di atas aplikasi lain") },
                        trailingContent = { Switch(checked = enabled, onCheckedChange = onEnabled) },
                        onClick = { onEnabled(!enabled) },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.lock_open),
                        title = { Text("Izin Android") },
                        description = {
                            Text(if (granted) "Diberikan" else "Perlu izin \"Tampil di atas aplikasi lain\"")
                        },
                        onClick = {
                            if (!granted) context.startActivity(overlayPermissionIntent(context))
                        },
                    ),
                    Material3SettingsItem(
                        icon = painterResource(R.drawable.play),
                        title = { Text("Tampil juga saat Meloflow terbuka") },
                        description = { Text("Kalau mati, pil hanya muncul di aplikasi lain") },
                        trailingContent = { Switch(checked = always, onCheckedChange = onAlways) },
                        onClick = { onAlways(!always) },
                    ),
                ),
        )

        Spacer(Modifier.height(20.dp))
        Text("Gaya", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        IslandStyle.entries.chunked(3).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { s ->
                    val sel = s == style
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                BorderStroke(
                                    if (sel) 2.dp else 1.dp,
                                    if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                RoundedCornerShape(18.dp),
                            ).background(Color(0xFF14161C))
                            .clickable { onStyle(s.name) }
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        IslandView(
                            cfg = previewCfg.copy(style = s, width = 96f),
                            title = "",
                            artist = "",
                            artUrl = null,
                            playing = true,
                            coverColor = Color(0xFF3B82F6),
                            expanded = false,
                            onTap = {},
                            onOpenApp = {},
                            onPrev = {},
                            onPlayPause = {},
                            onNext = {},
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(s.label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
                repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(10.dp))
        }

        Spacer(Modifier.height(12.dp))
        Text("Warna aksen", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ISLAND_ACCENTS.forEach { c ->
                val sel = c == accent
                val fill =
                    if (c == ISLAND_ACCENT_COVER) {
                        Brush.sweepGradient(
                            listOf(Color(0xFFFF7A45), Color(0xFFC2185B), Color(0xFF5B2A86), Color(0xFF1E3A8A), Color(0xFFFF7A45)),
                        )
                    } else {
                        Brush.linearGradient(listOf(Color(c), Color(c)))
                    }
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(fill)
                        .border(
                            BorderStroke(if (sel) 3.dp else 1.dp, if (sel) Color.White else Color(0x44FFFFFF)),
                            CircleShape,
                        ).clickable { onAccent(c) },
                )
            }
        }
        Text(
            "Lingkaran berwarna-warni: ikuti warna sampul lagu",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )

        Spacer(Modifier.height(20.dp))
        Text("Tata letak", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text("Posisi horizontal: ${liveX.toInt()} dp")
        Slider(
            value = liveX,
            onValueChange = { liveX = it },
            onValueChangeFinished = { onOffX(liveX) },
            valueRange = -150f..150f,
        )
        Text("Posisi vertikal: ${liveY.toInt()} dp")
        Slider(
            value = liveY,
            onValueChange = { liveY = it },
            onValueChangeFinished = { onOffY(liveY) },
            valueRange = 0f..120f,
        )
        Text("Lebar: ${liveW.toInt()} dp")
        Slider(
            value = liveW,
            onValueChange = { liveW = it },
            onValueChangeFinished = { onWidth(liveW) },
            valueRange = 120f..260f,
        )
        Spacer(Modifier.height(24.dp))
    }

    TopAppBar(
        title = { Text("Dynamic Island") },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
            }
        },
    )
}
