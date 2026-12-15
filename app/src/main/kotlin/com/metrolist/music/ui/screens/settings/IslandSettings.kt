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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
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
import kotlinx.coroutines.launch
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
import com.metrolist.music.island.IslandExpHKey
import com.metrolist.music.island.IslandExpWKey
import com.metrolist.music.island.IslandRadiusKey
import com.metrolist.music.island.IslandPortXKey
import com.metrolist.music.island.IslandPortYKey
import com.metrolist.music.island.IslandStyle
import com.metrolist.music.island.IslandStyleKey
import com.metrolist.music.island.IslandView
import com.metrolist.music.island.MeloflowIsland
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
    val (portX, onPortX) = rememberPreference(IslandPortXKey, defaultValue = 0.5f)
    val (portY, onPortY) = rememberPreference(IslandPortYKey, defaultValue = 0.006f)
    val (expW, onExpW) = rememberPreference(IslandExpWKey, defaultValue = 280f)
    val (expH, onExpH) = rememberPreference(IslandExpHKey, defaultValue = 150f)
    val (radius, onRadius) = rememberPreference(IslandRadiusKey, defaultValue = 22f)
    val (width, onWidth) = rememberPreference(IslandWidthKey, defaultValue = 170f)
    val (always, onAlways) = rememberPreference(IslandAlwaysKey, defaultValue = false)
    val style = IslandStyle.from(styleName)

    DisposableEffect(Unit) {
        MeloflowIsland.previewing.value = true
        onDispose { MeloflowIsland.previewing.value = false }
    }
    var posX by remember { mutableFloatStateOf(portX) }
    var posY by remember { mutableFloatStateOf(portY) }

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

    var liveW by remember(width) { mutableFloatStateOf(width) }
    var liveEW by remember(expW) { mutableFloatStateOf(expW) }
    var liveEH by remember(expH) { mutableFloatStateOf(expH) }
    var liveR by remember(radius) { mutableFloatStateOf(radius) }

    val previewCfg =
        IslandConfig(
            enabled = enabled,
            style = style,
            accent = accent,
            portX = posX,
            portY = posY,
            expW = liveEW,
            expH = liveEH,
            radius = liveR,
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

        Text(
            if (enabled && granted) {
                "Pil asli tampil di atas layar ini. Atur posisinya dengan tombol di bawah."
            } else {
                "Nyalakan Dynamic Island dan berikan izin, supaya pil asli terlihat saat posisinya diatur."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                PositionPreview(
                    label = "Posisi",
                    modifier = Modifier.fillMaxWidth(0.8f),
                    aspect = 9f / 16f,
                    cfg = previewCfg,
                    cx = posX,
                    cy = posY,
                )
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val stepX = 0.01f
                val stepY = 0.004f
                fun moveX(d: Float) {
                    posX = (posX + d).coerceIn(0.1f, 0.9f)
                    onPortX(posX)
                }
                fun moveY(d: Float) {
                    posY = (posY + d).coerceIn(0f, 0.5f)
                    onPortY(posY)
                }
                RepeatKey("▲") { moveY(-stepY) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    RepeatKey("◀") { moveX(-stepX) }
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .clickable {
                                posX = 0.5f
                                posY = 0.006f
                                onPortX(posX)
                                onPortY(posY)
                            },
                        contentAlignment = Alignment.Center,
                    ) { Text("●") }
                    RepeatKey("▶") { moveX(stepX) }
                }
                RepeatKey("▼") { moveY(stepY) }
                Text(
                    "Tahan tombol untuk bergerak terus. Titik tengah: kembalikan posisi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Saat diketuk (dengan lirik)", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1F2A44), Color(0xFF0B0F1A))))
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            IslandView(
                cfg = previewCfg,
                title = "Meloflow",
                artist = "Pratinjau",
                artUrl = null,
                playing = true,
                coverColor = Color(0xFF3B82F6),
                expanded = true,
                lyricLine = "Lirik berjalan tampil di sini",
                nextLine = "Baris berikutnya",
                interactive = false,
                onTap = {},
                onOpenApp = {},
                onPrev = {},
                onPlayPause = {},
                onNext = {},
            )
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
                            interactive = false,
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
        Text("Ukuran", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text("Lebar pil: ${liveW.toInt()} dp")
        Slider(
            value = liveW,
            onValueChange = { liveW = it },
            onValueChangeFinished = { onWidth(liveW) },
            valueRange = 120f..260f,
        )
        Text("Lebar saat dibuka: ${liveEW.toInt()} dp")
        Slider(
            value = liveEW,
            onValueChange = { liveEW = it },
            onValueChangeFinished = { onExpW(liveEW) },
            valueRange = 220f..330f,
        )
        Text("Tinggi saat dibuka: ${liveEH.toInt()} dp")
        Slider(
            value = liveEH,
            onValueChange = { liveEH = it },
            onValueChangeFinished = { onExpH(liveEH) },
            valueRange = 110f..220f,
        )
        Text("Lengkungan sudut: ${liveR.toInt()} dp")
        Slider(
            value = liveR,
            onValueChange = { liveR = it },
            onValueChangeFinished = { onRadius(liveR) },
            valueRange = 6f..44f,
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

@Composable
private fun PositionPreview(
    label: String,
    modifier: Modifier,
    aspect: Float,
    cfg: IslandConfig,
    cx: Float,
    cy: Float,
) {
    var size by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val fx = cx
    val fy = cy
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scale = 0.42f
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .fillMaxWidth()
                .androidx_aspect(aspect)
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1F2A44), Color(0xFF0B0F1A))))
                .onSizeChanged { size = it },
        ) {
            val w0 = with(density) { cfg.width.dp.toPx() }
            val h0 = with(density) { 38.dp.toPx() }
            Box(
                Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            (fx * size.width - w0 / 2f).toInt(),
                            (fy * size.height + h0 * scale / 2f - h0 / 2f).toInt(),
                        )
                    }.graphicsLayer(scaleX = scale, scaleY = scale),
            ) {
                IslandView(
                    cfg = cfg,
                    title = "Meloflow",
                    artist = "Pratinjau",
                    artUrl = null,
                    playing = true,
                    coverColor = Color(0xFF3B82F6),
                    expanded = false,
                    interactive = false,
                    onTap = {},
                    onOpenApp = {},
                    onPrev = {},
                    onPlayPause = {},
                    onNext = {},
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private fun Modifier.androidx_aspect(r: Float): Modifier = this.aspectRatio(r)

@Composable
private fun RepeatKey(
    label: String,
    onStep: () -> Unit,
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val step by androidx.compose.runtime.rememberUpdatedState(onStep)
    Box(
        Modifier
            .padding(4.dp)
            .size(52.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        step()
                        val job =
                            scope.launch {
                                kotlinx.coroutines.delay(400)
                                while (true) {
                                    step()
                                    kotlinx.coroutines.delay(70)
                                }
                            }
                        tryAwaitRelease()
                        job.cancel()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
