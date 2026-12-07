/**
 * Muzz (C) 2026 aizulramdn27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.DarkModeKey
import com.metrolist.music.constants.DynamicThemeKey
import com.metrolist.music.constants.PlayerBackgroundStyle
import com.metrolist.music.constants.PlayerBackgroundStyleKey
import com.metrolist.music.constants.SelectedThemeColorKey
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.player.MeloflowBarLyricsKey
import com.metrolist.music.ui.player.MeloflowBarQueueKey
import com.metrolist.music.ui.player.MeloflowBarRepeatKey
import com.metrolist.music.ui.player.MeloflowBarShareKey
import com.metrolist.music.ui.player.MeloflowBarShuffleKey
import com.metrolist.music.ui.player.MeloflowBarTimerKey
import com.metrolist.music.ui.player.MeloflowRefStyleKey
import com.metrolist.music.ui.player.MeloflowShowOutputKey
import com.metrolist.music.ui.player.MeloflowShowVolumeKey
import com.metrolist.music.ui.theme.DefaultThemeColor
import com.metrolist.music.ui.theme.MeloflowGlassStrengthKey
import com.metrolist.music.ui.theme.MeloflowGlassTemplate
import com.metrolist.music.ui.theme.MeloflowGlassTemplateKey
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference

private val recommended = listOf(
    "Perak" to DefaultThemeColor,
    "Senja" to Color(0xFFE8734A),
    "Laut" to Color(0xFF2F7FB5),
    "Lavender" to Color(0xFF8E7CC3),
    "Sage" to Color(0xFF7C9A7E),
    "Mawar" to Color(0xFFC4607F),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(
    navController: NavController,
) {
    val (darkMode, setDarkMode) = rememberEnumPreference(DarkModeKey, DarkMode.AUTO)
    val (dynamic, setDynamic) = rememberPreference(DynamicThemeKey, defaultValue = true)
    val (colorInt, setColorInt) = rememberPreference(SelectedThemeColorKey, DefaultThemeColor.toArgb())
    val (style, setStyle) = rememberEnumPreference(PlayerBackgroundStyleKey, PlayerBackgroundStyle.DEFAULT)
    val (refStyle, setRefStyle) = rememberPreference(MeloflowRefStyleKey, true)
    val (barLyrics, setBarLyrics) = rememberPreference(MeloflowBarLyricsKey, true)
    val (barQueue, setBarQueue) = rememberPreference(MeloflowBarQueueKey, true)
    val (barShare, setBarShare) = rememberPreference(MeloflowBarShareKey, true)
    val (barTimer, setBarTimer) = rememberPreference(MeloflowBarTimerKey, true)
    val (barShuffle, setBarShuffle) = rememberPreference(MeloflowBarShuffleKey, false)
    val (barRepeat, setBarRepeat) = rememberPreference(MeloflowBarRepeatKey, false)
    val (showVolume, setShowVolume) = rememberPreference(MeloflowShowVolumeKey, true)
    val (showOutput, setShowOutput) = rememberPreference(MeloflowShowOutputKey, true)
    val (glassTemplate, setGlassTemplate) = rememberEnumPreference(MeloflowGlassTemplateKey, MeloflowGlassTemplate.STANDAR)
    val (glassStrength, setGlassStrength) = rememberPreference(MeloflowGlassStrengthKey, 1)
    val insets = LocalPlayerAwareWindowInsets.current

    fun pick(color: Color) {
        setDynamic(false)
        setColorInt(color.toArgb())
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(Modifier.windowInsetsPadding(insets.only(WindowInsetsSides.Top)))
        Spacer(Modifier.height(8.dp))

        Section("Template tampilan") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Standar", glassTemplate == MeloflowGlassTemplate.STANDAR, Modifier.weight(1f)) {
                    setGlassTemplate(MeloflowGlassTemplate.STANDAR)
                }
                Choice("Liquid Glass", glassTemplate == MeloflowGlassTemplate.LIQUID, Modifier.weight(1f)) {
                    setGlassTemplate(MeloflowGlassTemplate.LIQUID)
                    setDarkMode(DarkMode.ON)
                }
                Choice("Kaca", glassTemplate == MeloflowGlassTemplate.KACA, Modifier.weight(1f)) {
                    setGlassTemplate(MeloflowGlassTemplate.KACA)
                    setDarkMode(DarkMode.OFF)
                }
            }
            Text("Liquid Glass: hitam sinematik dengan kaca bercahaya. Kaca: putih dan abu berembun. Warna lagu tidak dipakai di dua template ini.")
        }

        Section("Ketebalan kaca") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tipis", "Sedang", "Tebal").forEachIndexed { i, name ->
                    Choice(name, glassStrength == i, Modifier.weight(1f)) { setGlassStrength(i) }
                }
            }
        }

        Section("Gaya latar pemutar") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "Polos" to PlayerBackgroundStyle.DEFAULT,
                    "Gradien" to PlayerBackgroundStyle.GRADIENT,
                    "Buram" to PlayerBackgroundStyle.BLUR,
                ).forEach { (name, value) ->
                    Choice(name, style == value, Modifier.weight(1f)) { setStyle(value) }
                }
            }
        }

        Section("Tampilan tombol pemutar") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Referensi", refStyle, Modifier.weight(1f)) { setRefStyle(true) }
                Choice("Klasik kaca", !refStyle, Modifier.weight(1f)) { setRefStyle(false) }
            }
            Text("Gaya Referensi: tombol hati dan titik tiga bulat, baris volume, dan ikon polos di bawah.")
        }

        Section("Isi baris ikon bawah (gaya Referensi)") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Lirik", barLyrics, Modifier.weight(1f)) { setBarLyrics(!barLyrics) }
                Choice("Antrean", barQueue, Modifier.weight(1f)) { setBarQueue(!barQueue) }
                Choice("Bagikan", barShare, Modifier.weight(1f)) { setBarShare(!barShare) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Timer", barTimer, Modifier.weight(1f)) { setBarTimer(!barTimer) }
                Choice("Acak", barShuffle, Modifier.weight(1f)) { setBarShuffle(!barShuffle) }
                Choice("Ulang", barRepeat, Modifier.weight(1f)) { setBarRepeat(!barRepeat) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Volume", showVolume, Modifier.weight(1f)) { setShowVolume(!showVolume) }
                Choice("Tombol bluetooth", showOutput, Modifier.weight(1f)) { setShowOutput(!showOutput) }
            }
        }

        Section("Warna") {
            Choice("Ikuti warna sampul lagu", dynamic, Modifier.fillMaxWidth()) {
                setColorInt(DefaultThemeColor.toArgb())
                setDynamic(true)
            }
            recommended.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (name, color) ->
                        val swatch = if (color == DefaultThemeColor) Color(0xFFC3C7D0) else color
                        Choice(
                            name,
                            !dynamic && colorInt == color.toArgb(),
                            Modifier.weight(1f),
                            swatch,
                        ) { pick(color) }
                    }
                }
            }
        }

        Section("Warna buatan sendiri") {
            var hue by remember { mutableFloatStateOf(210f) }
            var saturation by remember { mutableFloatStateOf(0.5f) }
            var value by remember { mutableFloatStateOf(0.75f) }
            val custom = Color.hsv(hue, saturation, value)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(custom, custom.copy(alpha = 0.35f))))
                    .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
            )
            Text("Jenis warna")
            Slider(value = hue, onValueChange = { hue = it }, valueRange = 0f..359f)
            Text("Kepekatan")
            Slider(value = saturation, onValueChange = { saturation = it }, valueRange = 0.1f..1f)
            Text("Kecerahan")
            Slider(value = value, onValueChange = { value = it }, valueRange = 0.3f..1f)
            Button(onClick = { pick(custom) }, modifier = Modifier.fillMaxWidth()) {
                Text("Pakai warna ini")
            }
        }

        Section("Mode") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Terang" to DarkMode.OFF, "Gelap" to DarkMode.ON, "Otomatis" to DarkMode.AUTO)
                    .forEach { (name, mode) ->
                        Choice(name, darkMode == mode, Modifier.weight(1f)) { setDarkMode(mode) }
                    }
            }
        }

        Spacer(Modifier.height(48.dp))
    }

    TopAppBar(
        title = { Text("Template tema") },
        navigationIcon = {
            IconButton(onClick = navController::navigateUp, onLongClick = navController::backToMain) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = stringResource(R.string.cd_back))
            }
        },
    )
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        content()
    }
}

@Composable
private fun Choice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    swatch: Color? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) scheme.primary else scheme.surfaceContainerLow)
            .border(1.dp, scheme.outline.copy(alpha = 0.4f), shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (swatch != null) {
            Box(
                Modifier
                    .fillMaxWidth(0.6f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(swatch),
            )
        }
        Text(label, color = if (selected) scheme.onPrimary else scheme.onSurface, textAlign = TextAlign.Center)
    }
}
