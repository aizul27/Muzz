/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.eq.data

/**
 * Template suara bawaan Meloflow. Semuanya memakai mesin equalizer parametrik yang sudah ada,
 * jadi bisa dipilih, dihapus, dan dilihat grafiknya seperti profil lain.
 */
object MeloflowEqPresets {
    /** Frekuensi 10 pita untuk editor buatan sendiri. */
    val graphicFrequencies = listOf(32.0, 64.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)

    private fun pk(f: Double, g: Double, q: Double = 1.0) = ParametricEQBand(f, g, q, FilterType.PK)
    private fun low(f: Double, g: Double) = ParametricEQBand(f, g, 0.7, FilterType.LSC)
    private fun high(f: Double, g: Double) = ParametricEQBand(f, g, 0.7, FilterType.HSC)
    private fun cut(f: Double) = ParametricEQBand(f, 0.0, 0.7, FilterType.HPQ)

    private fun template(index: Int, key: String, name: String, preamp: Double, bands: List<ParametricEQBand>) =
        SavedEQProfile(
            id = "meloflow_template_$key",
            name = name,
            deviceModel = name,
            bands = bands,
            preamp = preamp,
            source = "Meloflow",
            isCustom = true,
            // urutan tetap: yang pertama tampil paling atas
            addedTimestamp = 1_700_000_000_000L - index,
        )

    val all: List<SavedEQProfile> =
        listOf(
            template(
                0, "jernih", "Jernih (Clarifier)", -3.5,
                listOf(cut(28.0), pk(220.0, -2.5), pk(450.0, -1.5), pk(3000.0, 2.5, 1.1), pk(5000.0, 1.5, 1.2), high(9500.0, 3.0)),
            ),
            template(
                1, "vokal", "Vokal Jelas", -4.0,
                listOf(pk(250.0, -2.0), pk(1000.0, 1.5), pk(3000.0, 3.5, 1.1), pk(6000.0, 1.0)),
            ),
            template(2, "bass", "Bass Kuat", -6.5, listOf(low(90.0, 6.0), pk(200.0, 2.0))),
            template(3, "treble", "Treble Terang", -5.5, listOf(high(6000.0, 5.0), pk(12000.0, 2.0))),
            template(
                4, "pop", "Pop", -4.5,
                listOf(low(100.0, 3.0), pk(1000.0, -1.0), pk(3500.0, 2.5), high(10000.0, 2.5)),
            ),
            template(
                5, "rock", "Rock", -5.5,
                listOf(low(110.0, 4.0), pk(500.0, -2.0), pk(2500.0, 2.0), high(8000.0, 4.0)),
            ),
            template(
                6, "elektronik", "Elektronik", -6.5,
                listOf(low(80.0, 6.0), pk(300.0, -2.0), pk(3000.0, 1.0), high(8000.0, 4.0)),
            ),
            template(
                7, "akustik", "Akustik", -3.5,
                listOf(low(120.0, 2.0), pk(2000.0, 1.5), high(7000.0, 2.5)),
            ),
            template(
                8, "loudness", "Loudness (volume kecil)", -6.0,
                listOf(low(100.0, 5.0), pk(1500.0, -1.5), high(8000.0, 4.0)),
            ),
            template(
                9, "santai", "Santai (malam)", -3.0,
                listOf(low(100.0, 2.5), high(8000.0, -3.0), pk(3500.0, -1.0)),
            ),
        )

    /** Bangun profil 10 pita dari nilai slider (dB). Preamp otomatis menahan clipping. */
    fun fromGains(name: String, gains: List<Double>, id: String): SavedEQProfile {
        val bands =
            graphicFrequencies.mapIndexed { i, f ->
                ParametricEQBand(f, gains.getOrElse(i) { 0.0 }, 1.0, FilterType.PK)
            }
        val preamp = -(gains.maxOrNull() ?: 0.0).coerceAtLeast(0.0)
        return SavedEQProfile(
            id = id,
            name = name,
            deviceModel = name,
            bands = bands,
            preamp = preamp,
            source = "Meloflow",
            isCustom = true,
        )
    }
}
