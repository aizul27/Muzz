/**
 * Meloflow (C) 2026 | Licensed under GPL-3.0
 * Dynamic Island versi Android: pil musik melayang di atas aplikasi lain.
 */
package com.metrolist.music.island

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.os.SystemClock
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import kotlin.math.abs
import com.metrolist.music.utils.safeDataStoreEdit
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.media3.common.Player
import androidx.palette.graphics.Palette
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.music.MainActivity
import com.metrolist.music.R
import com.metrolist.music.playback.MusicService
import com.metrolist.music.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.lyrics.LyricsEntry
import com.metrolist.music.lyrics.LyricsUtils
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// Pengaturan
// ---------------------------------------------------------------------------

val IslandEnabledKey = booleanPreferencesKey("meloflowIslandEnabled")
val IslandStyleKey = stringPreferencesKey("meloflowIslandStyle")
val IslandAccentKey = intPreferencesKey("meloflowIslandAccent")
/** Posisi pil sebagai pecahan layar: X = titik tengah (0..1), Y = tepi atas (0..1). Terpisah untuk potret dan landscape. */
val IslandPortXKey = floatPreferencesKey("meloflowIslandPortX")
val IslandPortYKey = floatPreferencesKey("meloflowIslandPortY")
val IslandExpWKey = floatPreferencesKey("meloflowIslandExpW")
val IslandExpHKey = floatPreferencesKey("meloflowIslandExpH")
val IslandRadiusKey = floatPreferencesKey("meloflowIslandRadius")
val IslandWidthKey = floatPreferencesKey("meloflowIslandWidth")
val IslandAlwaysKey = booleanPreferencesKey("meloflowIslandAlways")

/** 0 = ambil warna dari sampul lagu. */
const val ISLAND_ACCENT_COVER = 0
val ISLAND_ACCENTS =
    listOf(
        ISLAND_ACCENT_COVER,
        0xFFFFA726.toInt(),
        0xFF4ADE80.toInt(),
        0xFF60A5FA.toInt(),
        0xFFF472B6.toInt(),
        0xFFA78BFA.toInt(),
        0xFFEF4444.toInt(),
        0xFFFFFFFF.toInt(),
    )

enum class IslandStyle(val label: String) {
    BLACK("Hitam"),
    WHITE("Putih"),
    GLASS_BLUR("Kaca buram"),
    GLASS_CLEAR("Kaca bening"),
    COVER("Sampul"),
    GRADIENT("Gradasi"),
    ;

    companion object {
        fun from(s: String?) = entries.firstOrNull { it.name == s } ?: BLACK
    }
}

data class IslandConfig(
    val enabled: Boolean = false,
    val style: IslandStyle = IslandStyle.BLACK,
    val accent: Int = 0xFFFFA726.toInt(),
    val portX: Float = 0.5f,
    val portY: Float = 0.006f,
    val expW: Float = 280f,
    val expH: Float = 150f,
    val radius: Float = 22f,
    val width: Float = 170f,
    val always: Boolean = false,
    val font: String = "",
)

fun canDrawOverlay(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

fun overlayPermissionIntent(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

// ---------------------------------------------------------------------------
// Tampilan (tanpa state sendiri supaya bisa dipakai juga untuk pratinjau)
// ---------------------------------------------------------------------------

private fun contentColorFor(style: IslandStyle): Color = if (style == IslandStyle.WHITE) Color(0xFF111114) else Color.White

@Composable
fun IslandView(
    cfg: IslandConfig,
    title: String,
    artist: String,
    artUrl: String?,
    playing: Boolean,
    coverColor: Color,
    expanded: Boolean,
    onTap: () -> Unit,
    onOpenApp: () -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    lyricLine: String = "",
    nextLine: String = "",
    interactive: Boolean = true,
) {
    val style = cfg.style
    val content = contentColorFor(style)
    val accent = if (cfg.accent == ISLAND_ACCENT_COVER) coverColor else Color(cfg.accent)
    val w by animateDpAsState(if (expanded) cfg.expW.dp else cfg.width.dp, label = "islandW")
    val h by animateDpAsState(if (expanded) cfg.expH.dp else 38.dp, label = "islandH")
    val radius by animateDpAsState(
        if (expanded) cfg.radius.coerceAtMost(cfg.expH / 2f).dp else cfg.radius.coerceAtMost(19f).dp,
        label = "islandR",
    )
    val shape = RoundedCornerShape(radius)

    val fill: Brush =
        when (style) {
            IslandStyle.BLACK -> Brush.verticalGradient(listOf(Color.Black, Color.Black))
            IslandStyle.WHITE -> Brush.verticalGradient(listOf(Color(0xFFF7F7FA), Color(0xFFE9E9EE)))
            IslandStyle.GLASS_BLUR ->
                Brush.verticalGradient(listOf(Color(0xCC2A2A30), Color(0xCC0C0C0F)))
            IslandStyle.GLASS_CLEAR ->
                Brush.verticalGradient(listOf(Color(0x66FFFFFF), Color(0x1AFFFFFF)))
            IslandStyle.COVER ->
                Brush.verticalGradient(listOf(coverColor.copy(alpha = 0.85f), Color(0xFF050505)))
            IslandStyle.GRADIENT ->
                Brush.horizontalGradient(listOf(accent.copy(alpha = 0.9f), Color(0xFF050505)))
        }
    val border =
        when (style) {
            IslandStyle.BLACK -> BorderStroke(1.dp, Color(0x22FFFFFF))
            IslandStyle.WHITE -> BorderStroke(1.dp, Color(0x22000000))
            IslandStyle.GLASS_BLUR, IslandStyle.GLASS_CLEAR ->
                BorderStroke(1.2.dp, Brush.verticalGradient(listOf(Color(0x99FFFFFF), Color(0x22FFFFFF))))
            else -> BorderStroke(1.dp, Color(0x33FFFFFF))
        }

    Box(
        modifier =
            modifier
                .width(w)
                .height(h)
                .clip(shape)
                .background(fill)
                .then(if (interactive && !expanded) Modifier.clickable { onTap() } else Modifier),
    ) {
        // garis tepi
        Canvas(Modifier.fillMaxSize()) {
            val sw = 1.2.dp.toPx()
            val r = radius.toPx()
            val brush = border.brush
            drawRoundRect(
                brush = brush,
                topLeft = Offset(sw / 2, sw / 2),
                size = Size(size.width - sw, size.height - sw),
                cornerRadius = CornerRadius(r, r),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = sw),
            )
        }
        if (!expanded) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IslandArt(artUrl, 28.dp, onOpenApp = null)
                Spacer(Modifier.weight(1f))
                IslandBars(playing, accent, Modifier.padding(end = 8.dp), animate = interactive)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IslandArt(artUrl, 40.dp, onOpenApp = onOpenApp)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(
                            title,
                            color = content,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            artist,
                            color = content.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IslandBars(playing, accent, Modifier, animate = interactive)
                }
                Spacer(Modifier.weight(1f))
                if (lyricLine.isNotBlank()) {
                    Text(
                        lyricLine,
                        color = content,
                        fontSize = 15.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (cfg.expH >= 170f && nextLine.isNotBlank()) {
                        Text(
                            nextLine,
                            color = content.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IslandBtn(R.drawable.skip_previous, content, 26.dp, onPrev)
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent)
                            .clickable { onPlayPause() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painterResource(if (playing) R.drawable.pause else R.drawable.play),
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IslandBtn(R.drawable.skip_next, content, 26.dp, onNext)
                }
            }
        }
    }
}

@Composable
private fun IslandBtn(icon: Int, tint: Color, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).clip(CircleShape).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(size))
    }
}

@Composable
private fun IslandArt(url: String?, size: androidx.compose.ui.unit.Dp, onOpenApp: (() -> Unit)?) {
    val m = Modifier.size(size).clip(RoundedCornerShape(size / 3)).background(Color(0xFF2B2B30))
    Box(if (onOpenApp != null) m.clickable { onOpenApp() } else m) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun IslandBars(
    playing: Boolean,
    color: Color,
    modifier: Modifier,
    animate: Boolean = true,
) {
    val durs = listOf(520, 380, 610, 450)
    val states =
        if (animate) {
            val t = rememberInfiniteTransition(label = "islandBars")
            durs.map {
                t.animateFloat(
                    initialValue = 0.25f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(it), RepeatMode.Reverse),
                    label = "bar$it",
                )
            }
        } else {
            null
        }
    val still = listOf(0.5f, 0.9f, 0.6f, 0.35f)
    Canvas(modifier.size(width = 22.dp, height = 18.dp)) {
        val bw = 3.dp.toPx()
        val gap = (size.width - bw * 4) / 3
        for (i in 0 until 4) {
            val f = if (states != null) (if (playing) states[i].value else 0.3f) else still[i]
            val bh = size.height * f
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (bw + gap), size.height - bh),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw / 2, bw / 2),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Pengelola overlay
// ---------------------------------------------------------------------------

object MeloflowIsland {
    private var host: IslandHost? = null

    /** Dinyalakan layar pengaturan Dynamic Island supaya pil asli terlihat saat diatur. */
    val previewing = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun attach(service: MusicService) {
        if (host != null) return
        host = IslandHost(service).also { it.start() }
    }

    fun detach() {
        host?.stop()
        host = null
    }
}

private class OverlayOwner :
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val controller = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    init {
        controller.performAttach()
        controller.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
        store.clear()
    }
}

private class IslandHost(private val service: MusicService) {
    private val ctx: Context = service
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val density = ctx.resources.displayMetrics.density

    private var cfg by mutableStateOf(IslandConfig())
    private var title by mutableStateOf("")
    private var artist by mutableStateOf("")
    private var artUrl by mutableStateOf<String?>(null)
    private var playing by mutableStateOf(false)
    private var lyricLines by mutableStateOf<List<LyricsEntry>>(emptyList())
    private var coverColor by mutableStateOf(Color(0xFFFFA726))
    private var foreground = false
    private var previewing = false
    private var hasTrack = false
    private var expanded by mutableStateOf(false)
    private var appear by mutableStateOf(false)
    private var removeJob: Job? = null
    private val outsideTaps = ArrayDeque<Long>()

    private var view: View? = null
    private var owner: OverlayOwner? = null
    private var params: WindowManager.LayoutParams? = null
    private var playerJob: Job? = null
    private var listener: Player.Listener? = null
    private var listened: Player? = null

    fun start() {
        // pengaturan
        scope.launch {
            ctx.dataStore.data.collectLatest { p ->
                cfg =
                    IslandConfig(
                        enabled = p[IslandEnabledKey] ?: false,
                        style = IslandStyle.from(p[IslandStyleKey]),
                        accent = p[IslandAccentKey] ?: 0xFFFFA726.toInt(),
                        portX = p[IslandPortXKey] ?: 0.5f,
                        portY = p[IslandPortYKey] ?: 0.006f,
                        expW = p[IslandExpWKey] ?: 280f,
                        expH = p[IslandExpHKey] ?: 150f,
                        radius = p[IslandRadiusKey] ?: 22f,
                        width = p[IslandWidthKey] ?: 170f,
                        always = p[IslandAlwaysKey] ?: false,
                        font = p[com.metrolist.music.utils.MeloFontKey] ?: "",
                    )
                refresh()
            }
        }
        // lagu yang diputar
        scope.launch {
            service.currentMediaMetadata.collectLatest { md ->
                hasTrack = md != null
                title = md?.title ?: ""
                artist = md?.artists?.joinToString(", ") { it.name } ?: ""
                artUrl = md?.thumbnailUrl
                refresh()
                val url = md?.thumbnailUrl
                if (url != null) {
                    val c =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val req =
                                    ImageRequest
                                        .Builder(ctx)
                                        .data(url)
                                        .size(100, 100)
                                        .allowHardware(false)
                                        .build()
                                val bmp = ctx.imageLoader.execute(req).image?.toBitmap()
                                if (bmp != null) {
                                    val pal = Palette.from(bmp).maximumColorCount(8).generate()
                                    pal.getVibrantColor(pal.getDominantColor(0xFFFFA726.toInt()))
                                } else {
                                    null
                                }
                            }.getOrNull()
                        }
                    if (c != null) coverColor = Color(c)
                }
            }
        }
        scope.launch {
            MeloflowIsland.previewing.collectLatest {
                previewing = it
                refresh()
            }
        }
        // lirik lagu yang sedang diputar
        scope.launch {
            service.currentMediaMetadata.collectLatest { md ->
                if (md == null) {
                    lyricLines = emptyList()
                    return@collectLatest
                }
                service.database.lyrics(md.id).collectLatest { ent ->
                    if (ent == null) {
                        lyricLines = emptyList()
                        // Lirik hanya diambil oleh layar pemutar saat aplikasi terbuka.
                        // Di latar belakang, pil mengambilnya sendiri.
                        if (cfg.enabled && !foreground) {
                            delay(500)
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    val r = service.lyricsHelper.getLyrics(md)
                                    service.database.query {
                                        upsert(LyricsEntity(md.id, r.lyrics, r.provider))
                                    }
                                }
                            }
                        }
                    } else {
                        val raw = ent.lyrics
                        lyricLines =
                            if (raw == LyricsEntity.LYRICS_NOT_FOUND) {
                                emptyList()
                            } else {
                                runCatching { LyricsUtils.parseLyrics(raw) }.getOrDefault(emptyList())
                            }
                    }
                }
            }
        }
        // status putar (pemutar bisa diganti oleh service)
        playerJob =
            scope.launch {
                service.playerFlow.collectLatest { p ->
                    listened?.let { old -> listener?.let { old.removeListener(it) } }
                    listened = p
                    if (p != null) {
                        playing = p.isPlaying
                        refresh()
                        val l =
                            object : Player.Listener {
                                override fun onIsPlayingChanged(isPlaying: Boolean) {
                                    playing = isPlaying
                                    if (isPlaying) {
                                        refresh()
                                    } else {
                                        // jeda sebentar supaya pindah lagu (buffering) tidak membuat pil berkedip
                                        scope.launch {
                                            delay(1200)
                                            refresh()
                                        }
                                    }
                                }
                            }
                        listener = l
                        p.addListener(l)
                    }
                }
            }
        // aplikasi di depan atau di belakang
        val plo = ProcessLifecycleOwner.get().lifecycle
        plo.addObserver(
            object : androidx.lifecycle.DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    foreground = true
                    refresh()
                }

                override fun onStop(owner: LifecycleOwner) {
                    foreground = false
                    refresh()
                }
            },
        )
        foreground = plo.currentState.isAtLeast(Lifecycle.State.STARTED)
        ctx.registerComponentCallbacks(configCallback)
    }

    private val configCallback =
        object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                // layar berputar: bangun ulang pil supaya ukuran dan posisinya mengikuti
                scope.launch {
                    removeView()
                    refresh()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {}
        }

    fun stop() {
        runCatching { ctx.unregisterComponentCallbacks(configCallback) }
        removeView()
        listened?.let { old -> listener?.let { old.removeListener(it) } }
        scope.cancel()
    }

    private fun refresh() {
        val should =
            cfg.enabled && hasTrack && canDrawOverlay(ctx) && !isLandscape() &&
                (previewing || (playing && (cfg.always || !foreground)))
        if (should) {
            removeJob?.cancel()
            removeJob = null
            if (view == null) addView() else updateLayout()
            appear = true
        } else if (view != null) {
            // keluar dengan animasi, baru jendelanya dilepas
            appear = false
            expanded = false
            if (removeJob == null) {
                removeJob =
                    scope.launch {
                        delay(550)
                        removeJob = null
                        removeView()
                    }
            }
        }
    }

    private fun isLandscape() = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    @Suppress("DEPRECATION")
    private fun screenSize(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = wm.currentWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val m = android.util.DisplayMetrics()
            wm.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }

    private fun fx() = cfg.portX
    private fun fy() = cfg.portY

    private fun newParams(): WindowManager.LayoutParams {
        val (w, h) = screenSize()
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            x = ((fx() - 0.5f) * w).toInt()
            y = (fy() * h).toInt()
        }
    }

    private fun updateLayout() {
        val v = view ?: return
        val p = params ?: return
        val (w, h) = screenSize()
        p.x = ((fx() - 0.5f) * w).toInt()
        p.y = (fy() * h).toInt()
        runCatching { wm.updateViewLayout(v, p) }
    }

    private fun addView() {
        runCatching {
            val o = OverlayOwner()
            val cv = ComposeView(ctx)
            cv.setViewTreeLifecycleOwner(o)
            cv.setViewTreeSavedStateRegistryOwner(o)
            cv.setViewTreeViewModelStoreOwner(o)
            cv.setContent { IslandContent() }
            val root =
                object : android.widget.FrameLayout(ctx) {
                    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
                        if (ev.actionMasked == android.view.MotionEvent.ACTION_OUTSIDE) onOutsideTouch()
                        return super.dispatchTouchEvent(ev)
                    }
                }
            // Compose mencari pemilik lifecycle di view paling atas jendela, jadi pasang di pembungkus juga
            root.setViewTreeLifecycleOwner(o)
            root.setViewTreeSavedStateRegistryOwner(o)
            root.setViewTreeViewModelStoreOwner(o)
            root.addView(cv)
            val p = newParams()
            wm.addView(root, p)
            owner = o
            view = root
            params = p
        }
    }

    /** Ketuk 3x di luar pil (dalam 1,3 detik) = pil yang terbuka mengecil lagi. */
    private fun onOutsideTouch() {
        if (!expanded) {
            outsideTaps.clear()
            return
        }
        val now = android.os.SystemClock.uptimeMillis()
        outsideTaps.addLast(now)
        while (outsideTaps.size > 3) outsideTaps.removeFirst()
        if (outsideTaps.size == 3 && now - outsideTaps.first() <= 1300) {
            outsideTaps.clear()
            expanded = false
        }
    }

    private fun removeView() {
        view?.let { v -> runCatching { wm.removeView(v) } }
        view = null
        params = null
        owner?.destroy()
        owner = null
    }

    @Composable
    private fun IslandContent() {
        var pos by remember { mutableStateOf(0L) }
        LaunchedEffect(expanded) {
            if (expanded) {
                delay(9000)
                expanded = false
            }
        }
        LaunchedEffect(expanded) {
            while (expanded) {
                pos = service.player.currentPosition
                delay(250)
            }
        }
        val idx = if (lyricLines.isEmpty()) -1 else LyricsUtils.findCurrentLineIndex(lyricLines, pos)
        val line = lyricLines.getOrNull(idx)?.text?.ifBlank { "♪" } ?: ""
        val next = lyricLines.getOrNull(idx + 1)?.text.orEmpty()
        // animasi muncul (kenyal) dan hilang (mengecil ke atas)
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(appear) { entered = appear }
        val k by animateFloatAsState(
            targetValue = if (entered) 1f else 0f,
            animationSpec =
                if (entered) {
                    spring(dampingRatio = 0.5f, stiffness = 260f)
                } else {
                    tween(380, easing = FastOutSlowInEasing)
                },
            label = "islandAppear",
        )
        val alpha = (k * 1.6f).coerceIn(0f, 1f)
        Box(
            Modifier.graphicsLayer {
                scaleX = 0.25f + 0.75f * k
                scaleY = 0.1f + 0.9f * k
                this.alpha = alpha
                translationY = -(1f - k) * 36f * density
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
            },
        ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalTextStyle provides
                androidx.compose.material3.LocalTextStyle.current.copy(
                    fontFamily = com.metrolist.music.utils.MeloflowFonts.family(ctx, cfg.font),
                ),
        ) {
        IslandView(
            cfg = cfg,
            title = title,
            artist = artist,
            artUrl = artUrl,
            playing = playing,
            coverColor = coverColor,
            expanded = expanded,
            lyricLine = if (lyricLines.isEmpty()) "Lirik belum tersedia" else line,
            nextLine = next,
            onTap = { expanded = true },
            onOpenApp = {
                expanded = false
                ctx.startActivity(
                    Intent(ctx, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                )
            },
            onPrev = { service.player.seekToPrevious() },
            onPlayPause = { service.player.let { if (it.isPlaying) it.pause() else it.play() } },
            onNext = { service.player.seekToNext() },
        )
        }
        }
    }
}
