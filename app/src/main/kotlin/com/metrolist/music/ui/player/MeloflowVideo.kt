/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.player

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.ui.component.muzzGlassSurface
import kotlinx.coroutines.delay

/** Dimatikan: video klip belum didukung versi ini. Ubah ke true kalau suatu saat sudah bisa. */
internal const val MELOFLOW_VIDEO_ENABLED = false

internal val MeloflowVideoOnKey = booleanPreferencesKey("meloflowVideoOn")

/**
 * Skrip yang dipasang di halaman tonton YouTube: bisukan video, sembunyikan semua elemen selain video,
 * penuhi kotak, dan lewati iklan kalau muncul.
 */
private const val PAGE_SCRIPT = """
(function(){
  if (window.__melo) return; window.__melo = true;
  var st = document.createElement('style');
  st.textContent =
    'html,body{background:#000!important;overflow:hidden!important}' +
    'body *{visibility:hidden!important}' +
    'video{visibility:visible!important;position:fixed!important;top:0!important;left:0!important;' +
    'width:100vw!important;height:100vh!important;object-fit:cover!important;z-index:2147483647!important;background:#000!important}';
  document.documentElement.appendChild(st);
  setInterval(function(){
    var v = document.querySelector('video');
    if (!v) return;
    v.muted = true; v.volume = 0;
    v.removeAttribute('controls');
    if (v.paused && !window.__meloHold) {
      var pb = document.querySelector('.ytp-large-play-button, .player-controls-content button, .ytm-autonav-bar');
      if (pb) { try { pb.click(); } catch(e){} }
      try { v.play(); } catch(e){}
    }
    var ad = document.querySelector('.ad-showing');
    if (ad) {
      var b = document.querySelector('.ytp-ad-skip-button, .ytp-skip-ad-button, .ytp-ad-skip-button-modern');
      if (b) b.click();
      else if (isFinite(v.duration) && v.duration > 0) v.currentTime = v.duration;
    }
  }, 400);
  window.meloSync = function(t, play) {
    var v = document.querySelector('video');
    if (!v || document.querySelector('.ad-showing')) return;
    if (Math.abs(v.currentTime - t) > 1.5) v.currentTime = t;
    window.__meloHold = !play;
    if (play && v.paused) v.play();
    if (!play && !v.paused) v.pause();
  };
  window.meloDebug = function() {
    var v = document.querySelector('video');
    var t = (document.title||'').substring(0,40);
    if (!v) return location.host + ' | tanpa elemen video | ' + t;
    return location.host + ' | rs=' + v.readyState + ' paused=' + v.paused + ' t=' + Math.round(v.currentTime) + ' ns=' + v.networkState + ' buf=' + v.buffered.length + ' err=' + (v.error?v.error.code:0) + (document.querySelector('.ad-showing')?' IKLAN':'');
  };
  window.meloReady = function() {
    var v = document.querySelector('video');
    return !!(v && v.readyState >= 2 && !document.querySelector('.ad-showing'));
  };
})();
"""

/**
 * Video klip lagu (tanpa suara), diputar lewat halaman tonton YouTube di dalam aplikasi dan disinkronkan
 * dengan lagu yang sedang diputar. Suara tetap dari pemutar Meloflow.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun MeloflowVideoView(
    videoId: String,
    modifier: Modifier = Modifier,
    onFailed: () -> Unit = {},
) {
    val pc = LocalPlayerConnection.current ?: return
    var ready by remember(videoId) { mutableStateOf(false) }
    var failed by remember(videoId) { mutableStateOf(false) }
    var web by remember { mutableStateOf<WebView?>(null) }
    var debug by remember(videoId) { mutableStateOf("") }

    // tunggu video siap (maksimal 15 detik), lalu sinkronkan tiap detik
    LaunchedEffect(videoId) {
        var waited = 0
        while (!ready && !failed) {
            if (waited % 2000 == 0) {
                val t0 = pc.player.currentPosition / 1000.0
                web?.evaluateJavascript("window.meloSync&&window.meloSync($t0,true)", null)
            }
            web?.evaluateJavascript("window.meloDebug?window.meloDebug():'halaman belum dimuat'") { r ->
                if (r != null) debug = r.trim('"')
            }
            web?.evaluateJavascript("(window.meloReady&&window.meloReady())?'1':'0'") { r ->
                if (r != null && r.contains("1")) ready = true
            }
            delay(500)
            waited += 500
            if (waited >= 15000 && !ready) failed = true
        }
        while (ready && !failed) {
            val t = pc.player.currentPosition / 1000.0
            val playing = pc.player.isPlaying
            web?.evaluateJavascript("window.meloSync&&window.meloSync($t,$playing)", null)
            delay(1000)
        }
    }

    LaunchedEffect(failed) {
        if (failed) {
            delay(3500)
            onFailed()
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
                modifier = Modifier.fillMaxSize().alpha(if (ready) 1f else 0.01f),
                factory = { ctx ->
                    val created = runCatching { WebView(ctx) }.getOrNull()
                    if (created == null) {
                        failed = true
                        android.view.View(ctx)
                    } else {
                        created.apply {
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            isVerticalScrollBarEnabled = false
                            isHorizontalScrollBarEnabled = false
                            webViewClient =
                                object : WebViewClient() {
                                    override fun onPageFinished(view: WebView, url: String?) {
                                        view.evaluateJavascript(PAGE_SCRIPT, null)
                                    }
                                }
                            runCatching { loadUrl("https://m.youtube.com/watch?v=$videoId") }
                                .onFailure { failed = true }
                            web = this
                        }
                    }
                },
            )
        }
        if (failed || !ready) {
            Text(
                text = if (failed) "Video lagu ini belum bisa diputar, kembali ke audio\n$debug" else "Memuat video...\n$debug",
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
