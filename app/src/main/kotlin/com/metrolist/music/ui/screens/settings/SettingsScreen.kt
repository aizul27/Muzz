/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.Material3SettingsGroup
import com.metrolist.music.ui.component.Material3SettingsItem
import com.metrolist.music.ui.component.ReleaseNotesCard
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.Updater
import androidx.compose.runtime.remember
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.metrolist.music.ui.component.muzzGlassSurface
import com.metrolist.music.ui.component.muzzPressScale
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    latestVersionName: String,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val isAndroid12OrLater = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasAndroidAuto = remember {
        try {
            context.packageManager.getPackageInfo(
                "com.google.android.projection.gearhead", 0
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    // Animasi kaca: kilau & miring mengikuti geseran ke samping (-1..1)
    val sheen = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val getSheen: () -> Float = { sheen.value }

    val openDefaultLinks: () -> Unit = {
        try {
            val intent = Intent(
                Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                "package:${context.packageName}".toUri()
            )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, R.string.open_app_settings_error, Toast.LENGTH_LONG).show()
        }
    }

    val sUi = stringResource(R.string.settings_section_ui)
    val sPlayer = stringResource(R.string.settings_section_player_content)
    val sPrivacy = stringResource(R.string.settings_section_privacy)
    val sStorage = stringResource(R.string.settings_section_storage)
    val sSystem = stringResource(R.string.settings_section_system)
    val tAppearance = stringResource(R.string.appearance)
    val tPlayer = stringResource(R.string.player_and_audio)
    val tStream = stringResource(R.string.stream_sources)
    val tContent = stringResource(R.string.content)
    val tAi = stringResource(R.string.ai_lyrics_translation)
    val tAuto = stringResource(R.string.android_auto)
    val tPrivacy = stringResource(R.string.privacy)
    val tStorage = stringResource(R.string.storage)
    val tBackup = stringResource(R.string.backup_restore)
    val tLinks = stringResource(R.string.default_links)
    val tUpdater = stringResource(R.string.updater)
    val tChangelog = stringResource(R.string.changelog)
    val tAbout = stringResource(R.string.about)
    val tNewVersion = stringResource(R.string.new_version_available)
    val showChangelog = com.metrolist.music.LocalChangelogState.current

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var acc = 0f
                    do {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        acc += ev.changes.sumOf { it.positionChange().x.toDouble() }.toFloat()
                        val v = (acc / (size.width * 0.5f)).coerceIn(-1f, 1f)
                        scope.launch { sheen.snapTo(v) }
                    } while (ev.changes.any { it.pressed })
                    scope.launch {
                        sheen.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 90f))
                    }
                }
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )

        GlassSection(
            sUi,
            listOf(
                GlassItem(R.drawable.music_note, "Dynamic Island", "Pil musik melayang di atas aplikasi lain") {
                    navController.navigate("settings/island")
                },
                GlassItem(R.drawable.palette, tAppearance) { navController.navigate("settings/appearance") },
                GlassItem(R.drawable.insert_photo, "Studio Kolase", "Wallpaper dari foto, blur dan gelap") {
                    navController.navigate("settings/collage")
                },
                GlassItem(R.drawable.lyrics, "Poster Lirik", "Video foto + lagu + lirik berjalan") {
                    navController.navigate("settings/lyricvideo")
                },
                GlassItem(R.drawable.favorite, "Buket", "Buket bunga 3D yang ikut lagu") {
                    navController.navigate("settings/buket")
                },
            ),
            getSheen,
        )

        val showFont = remember { androidx.compose.runtime.mutableStateOf(false) }
        val showHearing = remember { androidx.compose.runtime.mutableStateOf(false) }
        val showDiag = remember { androidx.compose.runtime.mutableStateOf(false) }
        val diagTick = remember { androidx.compose.runtime.mutableStateOf(0) }
        GlassSection(
            sPlayer,
            listOf(
                GlassItem(R.drawable.play, tPlayer) { navController.navigate("settings/player") },
                GlassItem(R.drawable.palette, "Font estetik", "Font untuk Kolase, Poster Lirik, Buket, Island") {
                    showFont.value = true
                },
                GlassItem(R.drawable.equalizer, "Alat dengar", "Penguat volume, telinga kiri/kanan, mono, vokal") {
                    showHearing.value = true
                },
                GlassItem(R.drawable.history, "Diagnosa pemutaran", "Waktu tiap tahap saat lagu disiapkan") {
                    showDiag.value = true
                },
                GlassItem(R.drawable.radio, tStream) { navController.navigate("settings/stream_sources") },
                GlassItem(R.drawable.language, tContent) { navController.navigate("settings/content") },
                GlassItem(R.drawable.translate, tAi) { navController.navigate("settings/ai") },
            ),
            getSheen,
        )

        if (hasAndroidAuto) {
            GlassSection(
                "Android Auto",
                listOf(GlassItem(R.drawable.ic_android_auto, tAuto) { navController.navigate("settings/android_auto") }),
                getSheen,
            )
        }

        GlassSection(
            sPrivacy,
            listOf(GlassItem(R.drawable.security, tPrivacy) { navController.navigate("settings/privacy") }),
            getSheen,
        )

        GlassSection(
            sStorage,
            listOf(
                GlassItem(R.drawable.storage, tStorage) { navController.navigate("settings/storage") },
                GlassItem(R.drawable.restore, tBackup) { navController.navigate("settings/backup_restore") },
                GlassItem(R.drawable.playlist_add, "Impor playlist") { navController.navigate("settings/import_playlist") },
            ),
            getSheen,
        )

        val systemItems = buildList {
            if (isAndroid12OrLater) add(GlassItem(R.drawable.link, tLinks, onClick = openDefaultLinks))
            if (BuildConfig.UPDATER_AVAILABLE) {
                add(GlassItem(R.drawable.update, tUpdater) { navController.navigate("settings/updater") })
            }
            add(GlassItem(R.drawable.newspaper, tChangelog) { showChangelog.value = true })
            if (BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.VERSION_NAME) {
                val releaseInfo = Updater.getCachedLatestRelease()
                val downloadUrl = releaseInfo?.let { Updater.getDownloadUrlForCurrentVariant(it) }
                if (downloadUrl != null) {
                    add(GlassItem(R.drawable.update, tNewVersion, latestVersionName) { uriHandler.openUri(downloadUrl) })
                }
            }
        }
        GlassSection(sSystem, systemItems, getSheen)

        if (BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.VERSION_NAME) {
            ReleaseNotesCard()
            Spacer(modifier = Modifier.height(16.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        val showLegal = remember { androidx.compose.runtime.mutableStateOf(false) }
        Text(
            text = "Informasi hukum",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable { showLegal.value = true }
                    .padding(12.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (showHearing.value) com.metrolist.music.ui.menu.MeloHearingDialog(onDismiss = { showHearing.value = false })
        if (showFont.value) com.metrolist.music.utils.MeloFontDialog(onDismiss = { showFont.value = false })
        if (showDiag.value) {
            val rep = diagTick.value.let { com.metrolist.music.utils.MeloflowPlayTrace.report() }
            AlertDialog(
                onDismissRequest = { showDiag.value = false },
                confirmButton = {
                    TextButton(onClick = { showDiag.value = false }) { Text("Tutup") }
                },
                dismissButton = {
                    TextButton(onClick = { diagTick.value = diagTick.value + 1 }) { Text("Muat ulang") }
                },
                title = { Text("Diagnosa pemutaran") },
                text = {
                    Text(rep?.second ?: "Belum ada catatan. Putar satu lagu dulu, lalu buka lagi.")
                },
            )
        }

        if (showLegal.value) {
            AlertDialog(
                onDismissRequest = { showLegal.value = false },
                confirmButton = {
                    TextButton(onClick = { showLegal.value = false }) { Text("Tutup") }
                },
                title = { Text("Informasi hukum") },
                text = {
                    Text(
                        "Meloflow adalah perangkat lunak sumber terbuka berlisensi GPL-3.0. " +
                            "Perangkat lunak ini diberikan tanpa jaminan apa pun, dan Anda boleh " +
                            "membagikannya kembali sesuai ketentuan lisensi tersebut.\n\n" +
                            "Berbasis Metrolist. Hak cipta pada kode Metrolist tetap milik " +
                            "para pembuat dan kontributornya.\n\n" +
                            "Font (Great Vibes, Mrs Saint Delafield, Sacramento, Dancing Script, " +
                            "Pacifico, Playfair Display, Pixelify Sans, Bebas Neue, Patrick Hand, " +
                            "Fredoka) berlisensi SIL Open Font License 1.1 dari para pembuatnya.",
                    )
                },
            )
        }

        // "Tentang Meloflow": di tengah bawah
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val pillShape = RoundedCornerShape(50)
            Row(
                modifier =
                    Modifier
                        .graphicsLayer { rotationY = getSheen() * 6f; cameraDistance = 16f * density }
                        .muzzPressScale()
                        .muzzGlassSurface(pillShape, MaterialTheme.colorScheme.primaryContainer, tintAlpha = 0.5f, elevation = 8.dp)
                        .sheenBand(getSheen)
                        .clickable { navController.navigate("settings/about") }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(painterResource(R.drawable.info), contentDescription = null, modifier = Modifier.size(22.dp))
                Text("Tentang Meloflow", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    TopAppBar(
        title = { Text(stringResource(R.string.settings)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null
                )
            }
        }
    )
}

private class GlassItem(
    val icon: Int,
    val title: String,
    val desc: String? = null,
    val onClick: () -> Unit,
)

/** Pita kilau kaca yang bergeser mengikuti [sheen] (-1..1). */
private fun Modifier.sheenBand(sheen: () -> Float): Modifier =
    drawWithContent {
        drawContent()
        val s = sheen()
        val a = (kotlin.math.abs(s) * 1.6f).coerceIn(0f, 1f) * 0.38f
        if (a > 0.01f) {
            val cx = size.width * (0.5f + s * 0.9f)
            val bw = size.width * 0.28f
            drawRect(
                Brush.linearGradient(
                    colors =
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = a),
                            Color.Transparent,
                        ),
                    start = Offset(cx - bw, 0f),
                    end = Offset(cx + bw, size.height * 0.45f),
                ),
            )
        }
    }

@Composable
private fun GlassSection(
    title: String,
    items: List<GlassItem>,
    sheen: () -> Float,
) {
    if (items.isEmpty()) return
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.chunked(2).forEach { row ->
            if (row.size == 1) {
                GlassTile(row[0], sheen, Modifier.fillMaxWidth())
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassTile(row[0], sheen, Modifier.weight(1f))
                    GlassTile(row[1], sheen, Modifier.weight(1f))
                }
            }
        }
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun GlassTile(
    item: GlassItem,
    sheen: () -> Float,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier =
            modifier
                .height(124.dp)
                .graphicsLayer { rotationY = sheen() * 6f; cameraDistance = 16f * density }
                .muzzPressScale()
                .muzzGlassSurface(shape, scheme.primaryContainer, tintAlpha = 0.5f, elevation = 8.dp)
                .sheenBand(sheen)
                .clickable(onClick = item.onClick)
                .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier =
                Modifier
                    .size(48.dp)
                    .muzzGlassSurface(RoundedCornerShape(16.dp), Color.White, tintAlpha = 0.22f, elevation = 0.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(item.icon),
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp),
            )
        }
        Column {
            Text(
                item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = scheme.onSurface,
            )
            if (item.desc != null) {
                Text(
                    item.desc,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
