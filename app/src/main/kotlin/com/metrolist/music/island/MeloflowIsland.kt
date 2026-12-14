/**
 * Meloflow (C) 2026 | Licensed under GPL-3.0
 * Dynamic Island versi Android: pil musik melayang di atas aplikasi lain.
 */
package com.metrolist.music.island

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.core.RepeatMode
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------------------------------------------------------------------
// Pengaturan
// ---------------------------------------------------------------------------

val IslandEnabledKey = booleanPreferencesKey("meloflowIslandEnabled")
val IslandStyleKey = stringPreferencesKey("meloflowIslandStyle")
val IslandAccentKey = intPreferencesKey("meloflowIslandAccent")
val IslandOffsetXKey = floatPreferencesKey("meloflowIslandOffsetX")
val IslandOffsetYKey = floatPreferencesKey("meloflowIslandOffsetY")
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
    val offsetX: Float = 0f,
    val offsetY: Float = 6f,
    val width: Float = 170f,
    val always: Boolean = false,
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
) {
    val style = cfg.style
    val content = contentColorFor(style)
    val accent = if (cfg.accent == ISLAND_ACCENT_COVER) coverColor else Color(cfg.accent)
    val w by animateDpAsState(if (expanded) (cfg.width + 90f).dp else cfg.width.dp, label = "islandW")
    val h by animateDpAsState(if (expanded) 96.dp else 38.dp, label = "islandH")
    val radius by animateDpAsState(if (expanded) 34.dp else 22.dp, label = "islandR")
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
                .clickable(enabled = !expanded) { onTap() },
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
                IslandBars(playing, accent, Modifier.padding(end = 8.dp))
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
                    IslandBars(playing, accent, Modifier)
                }
                Spacer(Modifier.weight(1f))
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
private fun IslandBars(playing: Boolean, color: Color, modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "islandBars")
    val durs = listOf(520, 380, 610, 450)
    val hs =
        durs.map {
            t.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(it), RepeatMode.Reverse),
                label = "bar$it",
            )
        }
    Canvas(modifier.size(width = 22.dp, height = 18.dp)) {
        val bw = 3.dp.toPx()
        val gap = (size.width - bw * 4) / 3
        hs.forEachIndexed { i, st ->
            val f = if (playing) st.value else 0.3f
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
    private var coverColor by mutableStateOf(Color(0xFFFFA726))
    private var foreground = false
    private var hasTrack = false

    private var view: ComposeView? = null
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
                        offsetX = p[IslandOffsetXKey] ?: 0f,
                        offsetY = p[IslandOffsetYKey] ?: 6f,
                        width = p[IslandWidthKey] ?: 170f,
                        always = p[IslandAlwaysKey] ?: false,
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
        // status putar (pemutar bisa diganti oleh service)
        playerJob =
            scope.launch {
                service.playerFlow.collectLatest { p ->
                    listened?.let { old -> listener?.let { old.removeListener(it) } }
                    listened = p
                    if (p != null) {
                        playing = p.isPlaying
                        val l =
                            object : Player.Listener {
                                override fun onIsPlayingChanged(isPlaying: Boolean) {
                                    playing = isPlaying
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
    }

    fun stop() {
        removeView()
        listened?.let { old -> listener?.let { old.removeListener(it) } }
        scope.cancel()
    }

    private fun refresh() {
        val should = cfg.enabled && hasTrack && canDrawOverlay(ctx) && (cfg.always || !foreground)
        if (should) {
            if (view == null) addView() else updateLayout()
        } else {
            removeView()
        }
    }

    private fun px(dp: Float) = (dp * density).toInt()

    private fun newParams() =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = px(cfg.offsetX)
            y = px(cfg.offsetY)
        }

    private fun updateLayout() {
        val v = view ?: return
        val p = params ?: return
        p.x = px(cfg.offsetX)
        p.y = px(cfg.offsetY)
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
            val p = newParams()
            wm.addView(cv, p)
            owner = o
            view = cv
            params = p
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
        var expanded by remember { mutableStateOf(false) }
        LaunchedEffect(expanded) {
            if (expanded) {
                delay(4500)
                expanded = false
            }
        }
        IslandView(
            cfg = cfg,
            title = title,
            artist = artist,
            artUrl = artUrl,
            playing = playing,
            coverColor = coverColor,
            expanded = expanded,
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
