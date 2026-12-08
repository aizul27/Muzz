/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.screens.settings

import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SongEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.util.concurrent.TimeUnit

sealed interface UrlImportResult {
    /** Daftar judul dan artis dari Spotify atau Apple Music, siap dicocokkan di YouTube Music. */
    data class Matched(
        val title: String,
        val songs: List<Song>,
    ) : UrlImportResult

    /** Playlist YouTube Music, diimpor langsung lewat dialog impor yang sudah ada. */
    data class YouTubeList(
        val playlistId: String,
    ) : UrlImportResult

    data class Failure(
        val message: String,
    ) : UrlImportResult
}

/** Membaca link playlist (YouTube Music, Spotify, Apple Music) menjadi daftar lagu. */
object MeloflowUrlImporter {
    private const val TAG = "MeloflowUrlImport"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    private val client =
        OkHttpClient
            .Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()

    suspend fun resolve(rawUrl: String): UrlImportResult =
        withContext(Dispatchers.IO) {
            val url = rawUrl.trim()
            runCatching {
                when {
                    url.isEmpty() -> UrlImportResult.Failure("Tempel link playlist dulu.")
                    "spotify.com" in url -> spotify(url)
                    "music.apple.com" in url -> apple(url)
                    "youtube.com" in url || "youtu.be" in url -> youtube(url)
                    else -> UrlImportResult.Failure("Link tidak dikenali. Pakai link YouTube Music, Spotify, atau Apple Music.")
                }
            }.getOrElse {
                Timber.tag(TAG).e(it, "Impor dari link gagal")
                UrlImportResult.Failure("Gagal membaca link. Periksa internet dan pastikan playlist-nya publik.")
            }
        }

    private fun youtube(url: String): UrlImportResult {
        val id = Regex("[?&]list=([A-Za-z0-9_-]+)").find(url)?.groupValues?.get(1)
            ?: return UrlImportResult.Failure("Link YouTube ini tidak berisi playlist (tidak ada bagian list=).")
        return UrlImportResult.YouTubeList(id)
    }

    private fun fetch(url: String): String {
        val request =
            Request
                .Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body?.string().orEmpty()
        }
    }

    private fun spotify(url: String): UrlImportResult {
        val id = Regex("playlist/([A-Za-z0-9]+)").find(url)?.groupValues?.get(1)
            ?: return UrlImportResult.Failure("Link Spotify ini bukan link playlist.")
        val html = fetch("https://open.spotify.com/embed/playlist/$id")
        val marker = "id=\"__NEXT_DATA__\""
        val start = html.indexOf(marker)
        if (start < 0) return UrlImportResult.Failure("Halaman Spotify tidak bisa dibaca. Pastikan playlist-nya publik.")
        val jsonStart = html.indexOf('>', start) + 1
        val jsonEnd = html.indexOf("</script>", jsonStart)
        val root = JSONObject(html.substring(jsonStart, jsonEnd))

        val tracks = mutableListOf<Pair<String, String>>()
        var name: String? = null
        walk(root) { obj ->
            if (name == null && obj.has("trackList")) {
                name = obj.optString("name").ifBlank { obj.optString("title") }.ifBlank { null }
            }
            val title = obj.optString("title")
            val subtitle = obj.optString("subtitle")
            val uri = obj.optString("uri")
            if (title.isNotBlank() && subtitle.isNotBlank() && uri.startsWith("spotify:track:")) {
                tracks.add(title to subtitle.replace(' ', ' '))
            }
        }
        return buildResult(name ?: "Playlist Spotify", tracks.distinct())
    }

    private fun apple(url: String): UrlImportResult {
        val html = fetch(url.substringBefore('?'))
        val tracks = mutableListOf<Pair<String, String>>()
        var name: String? = null
        val regex = Regex("<script[^>]*type=\"application/ld\\+json\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)
        regex.findAll(html).forEach { match ->
            val root = runCatching { JSONObject(match.groupValues[1]) }.getOrNull() ?: return@forEach
            walk(root) { obj ->
                val type = obj.optString("@type")
                if (name == null && type.contains("MusicPlaylist")) {
                    name = obj.optString("name").ifBlank { null }
                }
                if (type == "MusicRecording") {
                    val title = obj.optString("name")
                    val artist =
                        when (val by = obj.opt("byArtist")) {
                            is JSONObject -> by.optString("name")
                            is JSONArray -> (0 until by.length()).joinToString(", ") { by.optJSONObject(it)?.optString("name").orEmpty() }
                            is String -> by
                            else -> ""
                        }
                    if (title.isNotBlank()) tracks.add(title to artist)
                }
            }
        }
        if (name == null) {
            name = Regex("<meta property=\"og:title\" content=\"([^\"]+)\"").find(html)?.groupValues?.get(1)
        }
        return buildResult(name ?: "Playlist Apple Music", tracks.distinct())
    }

    private fun buildResult(
        title: String,
        tracks: List<Pair<String, String>>,
    ): UrlImportResult {
        if (tracks.isEmpty()) {
            return UrlImportResult.Failure("Tidak ada lagu yang terbaca. Pastikan playlist-nya publik, lalu coba lagi.")
        }
        val songs =
            tracks.map { (t, a) ->
                Song(
                    song = SongEntity(id = "", title = t),
                    artists =
                        a
                            .split(",", ";")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .map { ArtistEntity(id = "", name = it) },
                )
            }
        return UrlImportResult.Matched(title, songs)
    }

    private fun walk(
        node: Any?,
        visit: (JSONObject) -> Unit,
    ) {
        when (node) {
            is JSONObject -> {
                visit(node)
                val keys = node.keys()
                while (keys.hasNext()) walk(node.opt(keys.next()), visit)
            }
            is JSONArray -> for (i in 0 until node.length()) walk(node.opt(i), visit)
        }
    }
}
