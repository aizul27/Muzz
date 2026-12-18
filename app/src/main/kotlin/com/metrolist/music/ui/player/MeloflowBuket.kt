/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.player

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.graphics.Color as AColor
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.R
import org.json.JSONObject

/** Layar Buket dari Pengaturan. Tombol kembali atau tombol back menutupnya; musik tetap berputar. */
@Composable
fun MeloflowBuketScreen(navController: androidx.navigation.NavController) {
    BuketContent(onDismiss = { navController.navigateUp() })
}

/**
 * Halaman Buket: buket.html (aset lokal) tampil layar penuh di WebView. Musik tetap berputar.
 * Foto dipilih dari perangkat dan tidak diunggah ke mana pun.
 */

// JSONObject.quote menghasilkan teks JavaScript yang aman, jadi judul lagu tidak bisa menyisipkan kode.
private fun js(s: String) = JSONObject.quote(s)

private const val PATCH_JS =
    "(function(){" +
        "var r=document.getElementById('rekam');if(r)r.style.display='none';" +
        "var p=document.getElementById('png');" +
        "if(p)p.onclick=function(){try{MeloAndroid.savePng(document.getElementById('layar').toDataURL('image/png'));}" +
        "catch(e){document.getElementById('status').textContent='Gagal menyimpan gambar.';}};" +
        "})();"

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun BuketContent(onDismiss: () -> Unit) {
    val pc = LocalPlayerConnection.current ?: return
    val ctx = LocalContext.current
    val view = LocalView.current
    val md by pc.mediaMetadata.collectAsState()
    val isPlaying by pc.isPlaying.collectAsState()
    var web by remember { mutableStateOf<WebView?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var diag by remember { mutableStateOf("") }
    var info by remember { mutableStateOf("") }
    var chooser by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            chooser?.onReceiveValue(uris.toTypedArray())
            chooser = null
        }

    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            chooser?.onReceiveValue(null)
            web?.destroy()
        }
    }

    // judul dan penyanyi mengikuti lagu yang sedang diputar
    LaunchedEffect(loaded, md?.id) {
        val m = md
        if (loaded && m != null) {
            web?.evaluateJavascript(
                "setBuket({embed:true,judul:${js(m.title)},teks:${js(m.artists.joinToString { it.name })}})",
                null,
            )
        }
    }
    // font pilihan
    val fontKey = com.metrolist.music.utils.rememberMeloFontKey()
    LaunchedEffect(loaded, fontKey) {
        if (loaded) web?.evaluateJavascript("setBuket({huruf:${js(fontKey)}})", null)
    }
    // dijeda / diputar
    LaunchedEffect(loaded, isPlaying) {
        if (loaded) web?.evaluateJavascript("setBuket({jalan:$isPlaying})", null)
    }

    // diagnosa: ukur isi kanvas (piksel terang) dan tampilkan ringkasannya di layar
    LaunchedEffect(loaded) {
        if (loaded) {
            kotlinx.coroutines.delay(6000)
            web?.evaluateJavascript(
                "(function(){try{var c=document.getElementById('layar');var t=document.createElement('canvas');" +
                    "t.width=27;t.height=48;var g=t.getContext('2d');g.drawImage(c,0,0,27,48);" +
                    "var d=g.getImageData(0,0,27,48).data;var n=0;" +
                    "for(var i=0;i<d.length;i+=4){if(d[i]+d[i+1]+d[i+2]>60)n++}" +
                    "return 'waktu='+waktu.toFixed(1)+' titik='+P.length+' jeda='+jeda+' terang='+n+'/1296 bg='+" +
                    "document.getElementById('c_bg').value+' kanvas='+c.clientWidth+'x'+c.clientHeight" +
                    "}catch(e){return 'cek gagal: '+e.message}})()",
            ) { r -> info = r.trim('"') }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { c ->
                WebView(c).apply {
                    setBackgroundColor(AColor.BLACK)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = true
                    addJavascriptInterface(BuketBridge(c.applicationContext), "MeloAndroid")
                    // seret dan cubit dipakai halaman, bukan navigasi aplikasi
                    setOnTouchListener { v, _ ->
                        v.parent?.requestDisallowInterceptTouchEvent(true)
                        false
                    }
                    webViewClient =
                        object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                v: WebView,
                                r: WebResourceRequest,
                            ) = true // tidak ada tautan keluar

                            override fun onPageFinished(
                                v: WebView,
                                url: String?,
                            ) {
                                v.evaluateJavascript(PATCH_JS, null)
                                loaded = true
                            }
                        }
                    webChromeClient =
                        object : WebChromeClient() {
                            override fun onConsoleMessage(m: android.webkit.ConsoleMessage): Boolean {
                                if (m.messageLevel() == android.webkit.ConsoleMessage.MessageLevel.ERROR && diag.isEmpty()) {
                                    diag = "${m.message()} (baris ${m.lineNumber()})"
                                }
                                return true
                            }

                            override fun onShowFileChooser(
                                w: WebView,
                                cb: ValueCallback<Array<Uri>>,
                                p: FileChooserParams,
                            ): Boolean {
                                chooser?.onReceiveValue(null)
                                chooser = cb
                                picker.launch("image/*")
                                return true
                            }
                        }
                    loadUrl("file:///android_asset/buket.html#embed")
                    web = this
                }
            },
        )
        if (info.isNotEmpty()) {
            androidx.compose.material3.Text(
                text = "Info Buket: $info",
                color = Color.Yellow,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .background(Color(0xCC000000))
                        .padding(8.dp),
            )
        }
        if (diag.isNotEmpty()) {
            androidx.compose.material3.Text(
                text = "Masalah di halaman Buket: $diag",
                color = Color.White,
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                        .background(Color(0xCC000000))
                        .padding(12.dp),
            )
        }
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(onClickLabel = "Kembali") { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.arrow_back), contentDescription = "Kembali", tint = Color.White)
        }
    }
}

/** Penyimpanan gambar dari halaman. Dipanggil dari JavaScript halaman lokal saja. */
private class BuketBridge(
    private val ctx: Context,
) {
    @JavascriptInterface
    fun savePng(dataUrl: String) {
        val ok =
            runCatching {
                val b64 = dataUrl.substringAfter("base64,", "")
                require(b64.isNotEmpty())
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                require(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                val values =
                    ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "Meloflow_Buket_${System.currentTimeMillis()}.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Meloflow")
                    }
                val uri =
                    ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        ?: error("tidak bisa membuat berkas")
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            }.isSuccess
        Handler(Looper.getMainLooper()).post {
            Toast
                .makeText(
                    ctx,
                    if (ok) "Tersimpan di galeri (Pictures/Meloflow)" else "Gagal menyimpan (Android 10 ke atas)",
                    Toast.LENGTH_LONG,
                ).show()
        }
    }
}
