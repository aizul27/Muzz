/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.lyrics

import android.content.Context
import android.util.LruCache
import com.metrolist.music.constants.LyricsProviderOrderKey
import com.metrolist.music.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.utils.NetworkConnectivityObserver
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.reportException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import javax.inject.Inject

private const val MAX_LYRICS_FETCH_MS = 15000L
private const val PER_PROVIDER_TIMEOUT_MS = 7000L
private const val PROVIDER_NONE = ""

class LyricsHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val networkConnectivity: NetworkConnectivityObserver,
) {
    val preferred =
        context.dataStore.data
            .map { preferences ->
                resolveLyricsProviders(preferences)
            }.distinctUntilChanged()

    private val cache = LruCache<String, List<LyricsResult>>(MAX_CACHE_SIZE)
    private var currentLyricsJob: Job? = null

    suspend fun getLyrics(mediaMetadata: MediaMetadata): LyricsWithProvider {
        currentLyricsJob?.cancel()

        val cached = cache.get(mediaMetadata.id)?.firstOrNull()
        if (cached != null) {
            return LyricsWithProvider(cached.lyrics, cached.providerName)
        }

        val orderedProviders = context.dataStore.data
            .map { preferences -> resolveLyricsProviders(preferences) }
            .first()

        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            true
        }

        if (!isNetworkAvailable) {
            MeloflowLyricsDiag.last.value =
                MeloflowLyricsDiag.Report(mediaMetadata.id, mediaMetadata.title, false, emptyList(), 0)
            return LyricsWithProvider(LYRICS_NOT_FOUND, PROVIDER_NONE)
        }

        val startAt = System.currentTimeMillis()
        val diag = java.util.concurrent.ConcurrentHashMap<String, MeloflowLyricsDiagLine>()
        val result = withTimeoutOrNull(MAX_LYRICS_FETCH_MS) {
            val cleanedTitle = LyricsUtils.cleanTitleForSearch(mediaMetadata.title)
            val enabledProviders = orderedProviders.filter { it.isEnabled(context) }

            Timber.tag("LyricsHelper").d("Starting sequential fetch for: $cleanedTitle by ${mediaMetadata.artists.joinToString { it.name }}")
            Timber.tag("LyricsHelper").d("Enabled providers in order: ${enabledProviders.joinToString { it.name }}")

            // semua sumber dicari bersamaan; hasil dipilih sesuai urutan prioritas
            val artistsText = mediaMetadata.artists.joinToString { it.name }
            val latinSong = !hasCjk("$cleanedTitle $artistsText")
            val found: LyricsWithProvider? = run {
                // scope terpisah supaya sumber yang macet tidak menahan hasil
                val fetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                val jobs = enabledProviders.map { provider ->
                    provider to fetchScope.async {
                        val t0 = System.currentTimeMillis()
                        (try {
                            withTimeoutOrNull(PER_PROVIDER_TIMEOUT_MS) {
                                provider.getLyrics(
                                    context,
                                    mediaMetadata.id,
                                    cleanedTitle,
                                    mediaMetadata.artists.joinToString { it.name },
                                    mediaMetadata.duration,
                                    mediaMetadata.album?.title,
                                )
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Timber.tag("LyricsHelper").w("${provider.name} threw: ${e.message}")
                            diag[provider.name] = MeloflowLyricsDiagLine(provider.name, "error: ${e.javaClass.simpleName} ${e.message ?: ""}".take(90), System.currentTimeMillis() - t0)
                            null
                        }).also { r ->
                            if (!diag.containsKey(provider.name)) {
                                val ms = System.currentTimeMillis() - t0
                                diag[provider.name] =
                                    when {
                                        r == null -> MeloflowLyricsDiagLine(provider.name, "timeout (lebih dari ${PER_PROVIDER_TIMEOUT_MS / 1000} dtk)", ms)
                                        r.isSuccess -> MeloflowLyricsDiagLine(provider.name, "dapat lirik", ms)
                                        else -> MeloflowLyricsDiagLine(provider.name, "gagal: ${r.exceptionOrNull()?.message ?: "tidak ditemukan"}".take(90), ms)
                                    }
                            }
                        }
                    }
                }
                var winner: LyricsWithProvider? = null
                for ((provider, job) in jobs) {
                    val r = job.await()
                    val text = r?.takeIf { it.isSuccess }?.getOrNull()
                    if (text != null && !(latinSong && mostlyCjk(text))) {
                        Timber.tag("LyricsHelper").i("Got lyrics from ${provider.name}")
                        winner = LyricsWithProvider(LyricsUtils.filterLyricsCreditLines(text), provider.name)
                        break
                    } else if (text != null) {
                        Timber.tag("LyricsHelper").w("${provider.name} ditolak: bahasa tidak cocok")
                        diag[provider.name]?.let { diag[provider.name] = it.copy(outcome = "ditolak: bahasa tidak cocok") }
                    } else {
                        Timber.tag("LyricsHelper").w("${provider.name} failed: ${r?.exceptionOrNull()?.message ?: "timeout or exception"}")
                    }
                }
                fetchScope.cancel()
                winner
            }
            if (found != null) return@withTimeoutOrNull found

            Timber.tag("LyricsHelper").w("No lyrics found after checking all providers")
            LyricsWithProvider(LYRICS_NOT_FOUND, PROVIDER_NONE)
        }

        MeloflowLyricsDiag.last.value =
            MeloflowLyricsDiag.Report(
                mediaMetadata.id,
                mediaMetadata.title,
                true,
                enabledForDiag(orderedProviders).map { n -> diag[n] ?: MeloflowLyricsDiagLine(n, "belum selesai / dibatalkan", 0) },
                System.currentTimeMillis() - startAt,
            )
        return result ?: LyricsWithProvider(LYRICS_NOT_FOUND, PROVIDER_NONE)
    }

    private fun enabledForDiag(list: List<LyricsProvider>): List<String> =
        list.filter { it.isEnabled(context) }.map { it.name }

    suspend fun getAllLyrics(
        mediaId: String,
        songTitle: String,
        songArtists: String,
        duration: Int,
        album: String? = null,
        callback: (LyricsResult) -> Unit,
    ) {
        currentLyricsJob?.cancel()

        val cacheKey = "$songArtists-$songTitle".replace(" ", "")
        cache.get(cacheKey)?.let { results ->
            results.forEach { callback(it) }
            return
        }

        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            true
        }

        if (!isNetworkAvailable) return

        val allResult = mutableListOf<LyricsResult>()
        currentLyricsJob = CoroutineScope(SupervisorJob()).launch {
            val cleanedTitle = LyricsUtils.cleanTitleForSearch(songTitle)
            val allProviders = context.dataStore.data
                .map { preferences -> resolveLyricsProviders(preferences) }
                .first()
            val enabledProviders = allProviders.filter { it.isEnabled(context) }

            val otherProviders = enabledProviders.filter { it.name != "LyricsPlus" }
            val lyricsPlusProvider = enabledProviders.find { it.name == "LyricsPlus" }

            val callbackMutex = Any()

            val otherJobs = otherProviders.map { provider ->
                launch {
                    try {
                        provider.getAllLyrics(context, mediaId, cleanedTitle, songArtists, duration, album) { lyrics ->
                            val filteredLyrics = LyricsUtils.filterLyricsCreditLines(lyrics)
                            val result = LyricsResult(provider.name, filteredLyrics)
                            synchronized(callbackMutex) {
                                allResult += result
                                callback(result)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        reportException(e)
                    }
                }
            }
            otherJobs.forEach { it.join() }

            val otherLyricsCount = allResult.count { it.providerName != "LyricsPlus" }
            if (lyricsPlusProvider != null && otherLyricsCount <= 2) {
                launch {
                    try {
                        lyricsPlusProvider.getAllLyrics(context, mediaId, cleanedTitle, songArtists, duration, album) { lyrics ->
                            val filteredLyrics = LyricsUtils.filterLyricsCreditLines(lyrics)
                            val result = LyricsResult(lyricsPlusProvider.name, filteredLyrics)
                            synchronized(callbackMutex) {
                                allResult += result
                                callback(result)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        reportException(e)
                    }
                }.join()
            }

            cache.put(cacheKey, allResult)
        }

        currentLyricsJob?.join()
    }

    private fun resolveLyricsProviders(preferences: androidx.datastore.preferences.core.Preferences): List<LyricsProvider> {
        val providerOrder = preferences[LyricsProviderOrderKey].orEmpty()
        if (providerOrder.isNotBlank()) {
            return LyricsProviderRegistry.getOrderedProviders(providerOrder)
        }

        return LyricsProviderRegistry.getDefaultProviderOrder()
            .mapNotNull { LyricsProviderRegistry.getProviderByName(it) }
    }

    private fun isCjk(c: Char): Boolean =
        c in '\u4E00'..'\u9FFF' || c in '\u3040'..'\u30FF' || c in '\uAC00'..'\uD7AF'

    private fun hasCjk(text: String): Boolean = text.any { isCjk(it) }

    private fun mostlyCjk(lyrics: String): Boolean {
        val letters = lyrics.filter { it.isLetter() }
        if (letters.length < 20) return false
        return letters.count { isCjk(it) } * 100 / letters.length > 30
    }

    companion object {
        private const val MAX_CACHE_SIZE = 3
    }
}

data class LyricsResult(
    val providerName: String,
    val lyrics: String,
)

data class LyricsWithProvider(
    val lyrics: String,
    val provider: String,
)

/** Laporan pencarian lirik terakhir: per sumber, hasil dan lama (ms). Ditampilkan di panel "Sumber lirik". */
data class MeloflowLyricsDiagLine(
    val provider: String,
    val outcome: String,
    val millis: Long,
)

object MeloflowLyricsDiag {
    data class Report(
        val mediaId: String,
        val title: String,
        val network: Boolean,
        val lines: List<MeloflowLyricsDiagLine>,
        val total: Long,
    )

    val last = MutableStateFlow<Report?>(null)
}
