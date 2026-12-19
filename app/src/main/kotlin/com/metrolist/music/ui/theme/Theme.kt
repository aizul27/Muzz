/**
 * Modified for Muzz by aizulramdn27, December 2026
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.theme

import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.palette.graphics.Palette
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import com.materialkolor.score.Score
import com.metrolist.music.utils.rememberEnumPreference
import com.metrolist.music.utils.rememberPreference

val DefaultThemeColor = Color(0xFFED5564)

private val MuzzGrey = Color(0xFF8D93A1)

private fun ColorScheme.muzzLight() = copy(
    primary = Color(0xFF2B2D33),
    onPrimary = Color.White,
    background = Color(0xFFDFE1E6),
    onBackground = Color(0xFF17181C),
    surface = Color(0xFFDFE1E6),
    onSurface = Color(0xFF17181C),
    onSurfaceVariant = Color(0xFF3D4049),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F5F7),
    surfaceContainer = Color(0xFFECEEF2),
    surfaceContainerHigh = Color(0xFFF7F8FA),
    surfaceContainerHighest = Color(0xFFFFFFFF),
)

// Liquid Glass: hitam sinematik, abu gelap, teks putih
private fun ColorScheme.meloLiquid() = copy(
    primary = Color(0xFFE6E8EC),
    onPrimary = Color(0xFF0B0D10),
    primaryContainer = Color(0xFF2A2F36),
    onPrimaryContainer = Color(0xFFF2F4F7),
    secondary = Color(0xFFB9BEC7),
    onSecondary = Color(0xFF0B0D10),
    secondaryContainer = Color(0xFF23282F),
    onSecondaryContainer = Color(0xFFE6E8EC),
    background = Color(0xFF050607),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF0B0D10),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF1B1F25),
    onSurfaceVariant = Color(0xFFB4B9C2),
    surfaceContainerLowest = Color(0xFF050607),
    surfaceContainerLow = Color(0xFF0F1215),
    surfaceContainer = Color(0xFF14181C),
    surfaceContainerHigh = Color(0xFF1B2025),
    surfaceContainerHighest = Color(0xFF242A31),
    outline = Color(0xFF6B717B),
    outlineVariant = Color(0xFF2C3239),
)

// Kaca: terang berembun, putih dan abu lembut
private fun ColorScheme.meloFrost() = copy(
    primary = Color(0xFF2B2D33),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDADDE4),
    onPrimaryContainer = Color(0xFF17181C),
    secondary = Color(0xFF5B606B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E6EC),
    onSecondaryContainer = Color(0xFF17181C),
    background = Color(0xFFF1F3F7),
    onBackground = Color(0xFF15171B),
    surface = Color(0xFFF1F3F7),
    onSurface = Color(0xFF15171B),
    surfaceVariant = Color(0xFFE3E6EC),
    onSurfaceVariant = Color(0xFF3D4049),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F8FB),
    surfaceContainer = Color(0xFFEEF0F5),
    surfaceContainerHigh = Color(0xFFF9FAFC),
    surfaceContainerHighest = Color.White,
    outline = Color(0xFF8D93A1),
    outlineVariant = Color(0xFFD3D7DF),
)

@Composable
fun MetrolistTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    content: @Composable () -> Unit,
) {
    // Muzz: tema bawaan putih abu. Warna pilihan pengguna tetap berlaku.
    val isMuzzDefault = themeColor == DefaultThemeColor
    val generated = rememberDynamicColorScheme(
        seedColor = if (isMuzzDefault) MuzzGrey else themeColor,
        isDark = darkTheme,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        style = if (isMuzzDefault) PaletteStyle.Monochrome else PaletteStyle.TonalSpot,
    )
    val (template) = rememberEnumPreference(MeloflowGlassTemplateKey, MeloflowGlassTemplate.STANDAR)
    val (strengthLevel) = rememberPreference(MeloflowGlassStrengthKey, 1)
    val glass =
        glassStrengthLevels[strengthLevel.coerceIn(0, 2)] *
            when (template) {
                MeloflowGlassTemplate.LIQUID -> 0.9f
                MeloflowGlassTemplate.KACA -> 1.1f
                else -> 1f
            }
    val baseColorScheme =
        when (template) {
            MeloflowGlassTemplate.LIQUID -> generated.meloLiquid()
            MeloflowGlassTemplate.KACA -> generated.meloFrost()
            else -> if (isMuzzDefault && !darkTheme) generated.muzzLight() else generated
        }

    val colorScheme = remember(baseColorScheme, pureBlack, darkTheme) {
        if (darkTheme && pureBlack) {
            baseColorScheme.pureBlack(true)
        } else {
            baseColorScheme
        }
    }

    val fontCtx = androidx.compose.ui.platform.LocalContext.current
    val (fontKey) = rememberPreference(com.metrolist.music.utils.MeloFontKey, "")
    val appTypography =
        remember(fontKey) {
            com.metrolist.music.utils.MeloflowFonts
                .family(fontCtx, fontKey)
                ?.let { AppTypography.withFont(it) } ?: AppTypography
        }
    CompositionLocalProvider(LocalMeloflowGlass provides glass) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography,
            content = {
                val baseIndication = androidx.compose.foundation.LocalIndication.current
                val water = remember(baseIndication) { WaterIndication.wrap(baseIndication) }
                CompositionLocalProvider(androidx.compose.foundation.LocalIndication provides water) {
                    content()
                }
            }
        )
    }
}

fun Bitmap.extractThemeColor(): Color {
    val colorsToPopulation = Palette.from(this)
        .maximumColorCount(8)
        .generate()
        .swatches
        .associate { it.rgb to it.population }
    val rankedColors = Score.score(colorsToPopulation)
    return Color(rankedColors.first())
}

fun Bitmap.extractGradientColors(): List<Color> {
    val extractedColors = Palette.from(this)
        .maximumColorCount(64)
        .generate()
        .swatches
        .associate { it.rgb to it.population }

    val orderedColors = Score.score(extractedColors, 2, 0xff4285f4.toInt(), true)
        .sortedByDescending { Color(it).luminance() }

    return if (orderedColors.size >= 2)
        listOf(Color(orderedColors[0]), Color(orderedColors[1]))
    else
        listOf(Color(0xFF595959), Color(0xFF0D0D0D))
}

fun ColorScheme.pureBlack(apply: Boolean) =
    if (apply) copy(
        surface = Color.Black,
        background = Color.Black
    ) else this

val ColorSaver = object : Saver<Color, Int> {
    override fun restore(value: Int): Color = Color(value)
    override fun SaverScope.save(value: Color): Int = value.toArgb()
}
