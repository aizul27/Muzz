/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils

/**
 * Catatan waktu tiap tahap saat lagu disiapkan untuk diputar (tanda tahap + lama sejak mulai).
 * Dipakai untuk membuktikan tahap mana yang lambat, bukan menebak.
 */
object MeloflowPlayTrace {
    private val marks = ArrayList<Pair<String, Long>>()
    private var startAt = 0L
    private var videoId = ""

    @Synchronized
    fun start(id: String) {
        marks.clear()
        videoId = id
        startAt = System.currentTimeMillis()
    }

    @Synchronized
    fun mark(label: String) {
        marks.add(label to (System.currentTimeMillis() - startAt))
    }

    /** Ringkasan satu baris per tahap; null kalau belum ada catatan. */
    @Synchronized
    fun report(): Pair<Long, String>? {
        if (marks.isEmpty()) return null
        val total = marks.last().second
        val sb = StringBuilder()
        var prev = 0L
        for ((label, at) in marks) {
            sb.append(label).append(": ").append(at - prev).append(" ms\n")
            prev = at
        }
        sb.append("TOTAL: ").append(total).append(" ms")
        return total to sb.toString()
    }
}
