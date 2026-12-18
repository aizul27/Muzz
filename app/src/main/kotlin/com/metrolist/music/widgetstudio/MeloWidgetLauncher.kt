package com.metrolist.music.widgetstudio

import android.content.Context
import android.content.Intent
import com.metrolist.innertube.YouTube
import com.metrolist.music.db.MusicDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Membuka Studio Widget dari menu titik tiga playlist. */
object MeloWidgetLauncher {
    const val EXTRA_TITLE = "title"
    const val EXTRA_IDS = "ids"
    const val EXTRA_TITLES = "titles"
    const val EXTRA_ARTISTS = "artists"
    const val EXTRA_THUMBS = "thumbs"
    private const val LIMIT = 300

    fun open(
        ctx: Context,
        playlistTitle: String,
        songs: List<WSong>,
    ) {
        val s = songs.take(LIMIT)
        ctx.startActivity(
            Intent(ctx, WidgetStudioActivity::class.java)
                .putExtra(EXTRA_TITLE, playlistTitle)
                .putExtra(EXTRA_IDS, s.map { it.id }.toTypedArray())
                .putExtra(EXTRA_TITLES, s.map { it.title }.toTypedArray())
                .putExtra(EXTRA_ARTISTS, s.map { it.artist }.toTypedArray())
                .putExtra(EXTRA_THUMBS, s.map { it.thumb.orEmpty() }.toTypedArray()),
        )
    }

    /** Playlist yang tersimpan di HP (lagu dibaca dari database). */
    suspend fun openLocal(
        ctx: Context,
        database: MusicDatabase,
        playlistId: String,
        playlistTitle: String,
    ) {
        val songs =
            withContext(Dispatchers.IO) {
                database.playlistSongsBlocking(playlistId).map {
                    WSong(
                        id = it.song.song.id,
                        title = it.song.song.title,
                        artist = it.song.artists.joinToString { a -> a.name },
                        thumb = it.song.song.thumbnailUrl,
                    )
                }
            }
        open(ctx, playlistTitle, songs)
    }

    /** Playlist dari YouTube Music (lagu diambil dari internet). */
    suspend fun openOnline(
        ctx: Context,
        browseId: String,
        playlistTitle: String,
    ) {
        val songs =
            withContext(Dispatchers.IO) {
                YouTube.playlist(browseId).getOrNull()?.songs.orEmpty().map {
                    WSong(it.id, it.title, it.artists.joinToString { a -> a.name }, it.thumbnail)
                }
            }
        open(ctx, playlistTitle, songs)
    }
}
