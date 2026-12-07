/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Template tampilan: Standar (warna biasa), Liquid Glass (gelap sinematik), Kaca (terang berembun). */
enum class MeloflowGlassTemplate { STANDAR, LIQUID, KACA }

val MeloflowGlassTemplateKey = stringPreferencesKey("meloflowGlassTemplate")

/** Ketebalan kaca: 0 = tipis, 1 = sedang, 2 = tebal. */
val MeloflowGlassStrengthKey = intPreferencesKey("meloflowGlassStrength")

/** Pengali kekuatan kaca yang dibaca semua permukaan kaca di aplikasi. */
val LocalMeloflowGlass = compositionLocalOf { 1f }

internal val glassStrengthLevels = floatArrayOf(0.7f, 1.0f, 1.35f)
