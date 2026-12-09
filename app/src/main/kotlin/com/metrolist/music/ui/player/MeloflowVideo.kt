/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import android.annotation.SuppressLint
import android.view.TextureView
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.metrolist.innertube.YouTube
import com.metrolist.music.utils.YTPlayerUtils
import com.metrolist.innertube.models.YouTubeClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import com.metrolist.music.ui.component.muzzGlassSurface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.metrolist.music.LocalPlayerConnection
import kotlinx.coroutines.delay

internal val MeloflowVideoOnKey = booleanPreferencesKey("meloflowVideoOn")

private fun videoHtml(videoId: String): String =
    """
    <html><head><meta name="viewport" content="width=device-width,initial-scale=1">
    <meta name="referrer" content="strict-origin-when-cross-origin">
    <style>
      html,body{margin:0;height:100%;background:#000;overflow:hidden}
      #p{position:absolute;top:50%;left:50%;width:max(100vw,177.78vh);height:max(56.25vw,100vh);
         transform:translate(-50%,-50%);pointer-events:none;border:0}
    </style></head><body><div id="p"></div>
    <script src="https://www.youtube.com/iframe_api"></script>
    <script>
      var pl=null, ok=false;
      function onYouTubeIframeAPIReady(){
        pl=new YT.Player('p',{videoId:'$videoId',
          playerVars:{origin:'https://www.youtube.com',controls:0,disablekb:1,fs:0,modestbranding:1,playsinline:1,rel:0,iv_load_policy:3,autoplay:1,mute:1},
          events:{
            onReady:function(e){e.target.mute();e.target.setVolume(0);ok=true;A.ready();},
            onError:function(e){A.fail(''+e.data);}
          }});
      }
      function sync(t,play){
        if(!ok)return;
        var c=pl.getCurrentTime();
        if(Math.abs(c-t)>1.5){pl.seekTo(t,true);}
        var s=pl.getPlayerState();
        if(play&&s!==1&&s!==3){pl.playVideo();}
        if(!play&&s===1){pl.pauseVideo();}
      }
    </script></body></html>
    """.trimIndent()

/**
 * Video klip lagu (tanpa suara) yang disinkronkan dengan lagu yang sedang diputar.
 * Suara tetap dari pemutar Meloflow; video hanya tampilan.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbedVideoView(
    videoId: String,
    modifier: Modifier = Modifier,
    onFailed: () -> Unit = {},
    nativeReason: String = "",
) {
    val pc = LocalPlayerConnection.current ?: return
    var ready by remember(videoId) { mutableStateOf(false) }
    var failed by remember(videoId) { mutableStateOf(false) }
    var errorCode by remember(videoId) { mutableStateOf("") }
    var web by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(failed) {
        if (failed) {
            delay(5000)
            onFailed()
        }
    }

    LaunchedEffect(videoId, ready) {
        while (ready) {
            val t = pc.player.currentPosition / 1000.0
            val playing = pc.player.isPlaying
            web?.evaluateJavascript("sync($t,$playing)", null)
            delay(1000)
        }
    }

    DisposableEffect(videoId) {
        onDispose {
            web?.let {
                it.stopLoading()
                it.destroy()
            }
            web = null
        }
    }

    Box(modifier.background(Color.Black)) {
        if (!failed) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    // WebView bisa gagal dibuat di sebagian HP (misal dipakai dua proses sekaligus). Jangan sampai membuat aplikasi crash.
                    val created = runCatching { WebView(ctx) }.getOrNull()
                    if (created == null) {
                        failed = true
                        android.view.View(ctx)
                    } else created.apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        isVerticalScrollBarEnabled = false
                        isHorizontalScrollBarEnabled = false
                        addJavascriptInterface(
                            object {
                                @JavascriptInterface
                                fun ready() {
                                    post { ready = true }
                                }

                                @JavascriptInterface
                                fun fail(code: String) {
                                    post {
                                        errorCode = code
                                        failed = true
                                    }
                                }
                            },
                            "A",
                        )
                        runCatching {
                            loadDataWithBaseURL("https://www.youtube.com", videoHtml(videoId), "text/html", "utf-8", null)
                        }.onFailure { failed = true }
                        web = this
                    }
                },
            )
        }
        if (failed || !ready) {
            Text(
                text = if (failed) "Video tidak bisa diputar.\nLangsung: $nativeReason\nEmbed: kode ${errorCode.ifBlank { "-" }}" else "Memuat video...",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
        }
    }
}

/** Tombol pil "Audio | Video" di atas judul lagu. Hanya ditampilkan untuk lagu yang benar-benar punya video. */
@Composable
internal fun MeloflowAudioVideoToggle(
    video: Boolean,
    onChange: (Boolean) -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .muzzGlassSurface(RoundedCornerShape(50), tint, tintAlpha = 0.16f, elevation = 0.dp)
                .padding(3.dp),
    ) {
        listOf("Audio" to false, "Video" to true).forEach { (label, isVideo) ->
            val selected = video == isVideo
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .then(
                            if (selected) {
                                Modifier.muzzGlassSurface(RoundedCornerShape(50), tint, tintAlpha = 0.30f, elevation = 0.dp)
                            } else {
                                Modifier
                            },
                        ).clickable { onChange(isVideo) }
                        .padding(horizontal = 26.dp, vertical = 9.dp),
            ) {
                Text(
                    text = label,
                    color = tint.copy(alpha = if (selected) 1f else 0.7f),
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

private data class VideoSrc(
    val url: String,
    val userAgent: String,
    val client: String,
    val contentLength: Long?,
    val headers: Map<String, String> = emptyMap(),
)

/** Cari alamat aliran video langsung dari YouTube (tanpa embed), satu kandidat per klien. */
private suspend fun resolveVideoSources(videoId: String): Pair<List<VideoSrc>, String> =
    withContext(Dispatchers.IO) {
        val log = StringBuilder()
        val out = ArrayList<VideoSrc>()
        // Jalur utama: sama dengan yang dipakai untuk audio (WEB_REMIX + PoToken), paling mungkin diterima YouTube
        val main = YTPlayerUtils.meloflowVideoStream(videoId)
        main.getOrNull()?.let {
            out.add(VideoSrc(it.url, it.headers["User-Agent"].orEmpty(), "WEB", it.contentLength, it.headers))
        }
        main.exceptionOrNull()?.let { log.append("WEB:${it.message?.take(60)} ") }
        val clients =
            listOf(
                "IOS" to YouTubeClient.IOS,
                "VR" to YouTubeClient.ANDROID_VR_1_65_10,
                "VR2" to YouTubeClient.ANDROID_VR_NO_AUTH,
                "TV" to YouTubeClient.TVHTML5,
            )
        for ((label, client) in clients) {
            val resp = runCatching { YouTube.player(videoId, client = client).getOrNull() }.getOrNull()
            if (resp == null) {
                log.append("$label:tanpa-respon ")
                continue
            }
            val data = resp.streamingData
            val all = ((data?.formats ?: emptyList()) + (data?.adaptiveFormats ?: emptyList())).filter { it.width != null }
            val withUrl = all.filter { it.url != null && it.mimeType.startsWith("video/mp4") }
            log.append("$label:${resp.playabilityStatus.status} v=${all.size} u=${withUrl.size} ")
            val pick =
                withUrl.filter { (it.height ?: 0) in 240..720 }.maxByOrNull { it.height ?: 0 }
                    ?: withUrl.minByOrNull { it.height ?: Int.MAX_VALUE }
            val url = pick?.url ?: continue
            out.add(VideoSrc(url, client.userAgent, label, pick.contentLength))
        }
        out to log.toString().trim()
    }

/** Video asli lagu, diputar langsung (tanpa suara) dan disinkronkan dengan pemutar utama. */
@Composable
private fun NativeVideoView(
    videoId: String,
    modifier: Modifier = Modifier,
    onFailed: (String) -> Unit,
) {
    val pc = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    var player by remember(videoId) { mutableStateOf<ExoPlayer?>(null) }
    var rendered by remember(videoId) { mutableStateOf(false) }

    LaunchedEffect(videoId) {
        val (sources, diag) = resolveVideoSources(videoId)
        if (sources.isEmpty()) {
            onFailed("tanpa alamat [$diag]")
            return@LaunchedEffect
        }
        val errors = StringBuilder()
        for (src in sources) {
            val http =
                DefaultHttpDataSource
                    .Factory()
                    .setUserAgent(src.userAgent)
                    .setDefaultRequestProperties(src.headers)
                    .setAllowCrossProtocolRedirects(true)
                    .setConnectTimeoutMs(15000)
                    .setReadTimeoutMs(20000)
            // YouTube menahan permintaan tanpa parameter range, jadi minta seluruh rentang secara eksplisit
            val factory =
                ResolvingDataSource.Factory(http) { spec ->
                    val total = src.contentLength
                    if (total != null && total > 0 && spec.position < total) {
                        spec.withUri(
                            spec.uri
                                .buildUpon()
                                .appendQueryParameter("range", "${spec.position}-${total - 1}")
                                .build(),
                        )
                    } else {
                        spec
                    }
                }
            val p =
                ExoPlayer
                    .Builder(context)
                    .setMediaSourceFactory(DefaultMediaSourceFactory(factory))
                    .build()
            var err: String? = null
            try {
                p.volume = 0f
                p.addListener(
                    object : androidx.media3.common.Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            err = "${src.client} ${error.errorCode}"
                        }

                        override fun onRenderedFirstFrame() {
                            rendered = true
                        }
                    },
                )
                p.setMediaItem(MediaItem.fromUri(src.url))
                p.prepare()
                p.seekTo(pc.player.currentPosition)
                p.playWhenReady = true
                player = p
                var waited = 0
                while (err == null && !rendered && waited < 15000) {
                    delay(250)
                    waited += 250
                }
                if (err != null || !rendered) {
                    errors.append(err ?: "${src.client} waktu habis").append(' ')
                    player = null
                    p.release()
                    continue
                }
                while (true) {
                    val target = pc.player.currentPosition
                    if (abs(p.currentPosition - target) > 1200) p.seekTo(target)
                    p.playWhenReady = pc.player.isPlaying
                    delay(1000)
                }
            } finally {
                player = null
                p.release()
            }
        }
        onFailed(errors.toString().trim())
    }

    Box(modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx -> TextureView(ctx) },
            update = { tv -> player?.setVideoTextureView(tv) },
        )
        if (!rendered) {
            Text(
                text = "Memuat video...",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

/** Coba putar langsung dulu; kalau gagal, coba pemutar embed YouTube; kalau gagal juga, kembali ke audio. */
@Composable
internal fun MeloflowVideoView(
    videoId: String,
    modifier: Modifier = Modifier,
    onFailed: () -> Unit = {},
) {
    var useEmbed by remember(videoId) { mutableStateOf(false) }
    var nativeReason by remember(videoId) { mutableStateOf("") }
    if (!useEmbed) {
        NativeVideoView(videoId, modifier, onFailed = {
            nativeReason = it
            useEmbed = true
        })
    } else {
        EmbedVideoView(videoId, modifier, onFailed, nativeReason)
    }
}
