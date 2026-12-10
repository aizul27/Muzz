/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.settings

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.metrolist.music.BuildConfig
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.UpdateNotificationsEnabledKey
import com.metrolist.music.ui.component.IconButton
import com.metrolist.music.ui.component.muzzGlassSurface
import com.metrolist.music.ui.component.muzzPressScale
import com.metrolist.music.ui.utils.backToMain
import com.metrolist.music.utils.rememberPreference

private const val TIKTOK_URL = "https://tiktok.com/@iron_mind231"
private const val INSTAGRAM_URL = "https://www.instagram.com/aizull_27"
private const val LICENSE_URL = "https://github.com/aizul27/Muzz/blob/Muzz/LICENSE"
private const val SOURCE_URL = "https://github.com/aizul27/Muzz/tree/Muzz"
private const val METROLIST_URL = "https://github.com/MetrolistGroup/Metrolist"

private val White70 = Color.White.copy(alpha = 0.7f)
private val White50 = Color.White.copy(alpha = 0.5f)

/** Kartu kaca gelap: transparan, tepi tipis bercahaya, pantulan lembut. */
private fun Modifier.aboutGlass(radius: Dp = 24.dp): Modifier =
    this.muzzGlassSurface(
        shape = RoundedCornerShape(radius),
        tint = Color.White,
        tintAlpha = 0.09f,
        elevation = 0.dp,
        borderWidth = 1.dp,
    )

@Composable
fun AboutScreen(navController: NavController) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val windowInsets = LocalPlayerAwareWindowInsets.current
    val (updateNotifications, setUpdateNotifications) = rememberPreference(UpdateNotificationsEnabledKey, true)
    var showQris by remember { mutableStateOf(false) }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF10161B), Color(0xFF07090B), Color(0xFF020203)),
                    ),
                ),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top)))
            Spacer(Modifier.height(64.dp))

            // 1. Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().aboutGlass(28.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.meloflow_fg),
                    contentDescription = null,
                    modifier = Modifier.size(84.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Meloflow", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                    Text(
                        stringResource(R.string.about_tagline),
                        color = White70,
                        fontSize = 12.sp,
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME), color = White50, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(16.dp))

            // 2. Informasi
            Column(Modifier.fillMaxWidth().aboutGlass(24.dp)) {
                AboutRow(
                    icon = R.drawable.update,
                    title = stringResource(R.string.about_check_update),
                    onClick = { navController.navigate("settings/updater") },
                    trailing = {
                        Icon(painterResource(R.drawable.navigate_next), null, tint = White70)
                    },
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    icon = R.drawable.notification,
                    title = stringResource(R.string.about_notify_update),
                    onClick = { setUpdateNotifications(!updateNotifications) },
                    trailing = {
                        Switch(
                            checked = updateNotifications,
                            onCheckedChange = setUpdateNotifications,
                            colors =
                                SwitchDefaults.colors(
                                    checkedTrackColor = Color.White,
                                    checkedThumbColor = Color.Black,
                                    uncheckedTrackColor = Color.White.copy(alpha = 0.15f),
                                    uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                                    uncheckedBorderColor = Color.White.copy(alpha = 0.25f),
                                ),
                        )
                    },
                )
            }

            Spacer(Modifier.height(20.dp))

            // 3. Hero developer
            DeveloperHero()

            Spacer(Modifier.height(20.dp))

            // 4. Media sosial
            Text(
                stringResource(R.string.about_social),
                color = White70,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            )
            Column(Modifier.fillMaxWidth().aboutGlass(24.dp)) {
                AboutRow(
                    icon = R.drawable.tiktok,
                    title = "TikTok",
                    onClick = { uriHandler.openUri(TIKTOK_URL) },
                    trailing = { Text("@iron_mind231", color = White70, fontSize = 14.sp) },
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    icon = R.drawable.instagram,
                    title = "Instagram",
                    onClick = { uriHandler.openUri(INSTAGRAM_URL) },
                    trailing = { Text("@aizull_27", color = White70, fontSize = 14.sp) },
                )
            }

            Spacer(Modifier.height(20.dp))

            // 5. Traktir kopi
            val pill = RoundedCornerShape(50)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .muzzPressScale()
                        .muzzGlassSurface(pill, Color.White, tintAlpha = 0.9f, elevation = 10.dp)
                        .clip(pill)
                        .clickable { showQris = true },
            ) {
                Icon(painterResource(R.drawable.favorite), null, tint = Color.Black, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringResource(R.string.about_coffee), color = Color.Black, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.about_coffee_sub), color = Color(0xFF444444), fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(20.dp))

            // 6. Lisensi dan atribusi
            Column(Modifier.fillMaxWidth().aboutGlass(24.dp)) {
                AboutRow(
                    icon = R.drawable.info,
                    title = stringResource(R.string.about_license),
                    subtitle = stringResource(R.string.about_license_desc),
                    onClick = { uriHandler.openUri(LICENSE_URL) },
                    trailing = { Icon(painterResource(R.drawable.navigate_next), null, tint = White70) },
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    icon = R.drawable.github,
                    title = stringResource(R.string.about_based_on),
                    subtitle = stringResource(R.string.about_based_on_desc),
                    onClick = { uriHandler.openUri(METROLIST_URL) },
                    trailing = { Icon(painterResource(R.drawable.navigate_next), null, tint = White70) },
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f), modifier = Modifier.padding(horizontal = 16.dp))
                AboutRow(
                    icon = R.drawable.github,
                    title = stringResource(R.string.about_source),
                    subtitle = "github.com/aizul27/Muzz",
                    onClick = { uriHandler.openUri(SOURCE_URL) },
                    trailing = { Icon(painterResource(R.drawable.navigate_next), null, tint = White70) },
                )
            }

            Spacer(Modifier.height(140.dp))
        }

        // Bar atas
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xF5070A0C),
                            0.75f to Color(0xE6070A0C),
                            1f to Color.Transparent,
                        ),
                    ).windowInsetsPadding(windowInsets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
        ) {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                )
            }
            Text(stringResource(R.string.about), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    if (showQris) {
        QrisDialog(onDismiss = { showQris = false })
    }
}

@Composable
private fun AboutRow(
    icon: Int,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Icon(painterResource(icon), null, tint = Color.White, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(subtitle, color = White50, fontSize = 12.sp)
            }
        }
        trailing()
    }
}

@Composable
private fun DeveloperHero() {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(500.dp)
                .clip(shape)
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape),
    ) {
        // Foto dipakai sebagai latar awal dan cadangan kalau video gagal diputar
        Image(
            painter = painterResource(R.drawable.about_dev),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize(),
        )
        SmokeVideo(Modifier.fillMaxSize())

        // Cahaya putih dan lingkaran cahaya di atas kepala
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * 0.58f
            val cy = size.height * 0.12f
            val rx = size.width * 0.26f
            val ry = size.height * 0.03f
            drawRect(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = size.width * 0.75f,
                    ),
            )
            listOf(14f to 0.07f, 8f to 0.14f, 4f to 0.3f, 1.8f to 0.95f).forEach { (w, a) ->
                drawOval(
                    color = Color.White.copy(alpha = a),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2, ry * 2),
                    style = Stroke(width = w.dp.toPx()),
                )
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.5f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.92f),
                    ),
                ),
        )

        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 22.dp, bottom = 24.dp, end = 130.dp),
        ) {
            Text("AIZULRAMDN27", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
            Text(stringResource(R.string.about_developer_role), color = White70, fontSize = 13.sp)
        }

        Image(
            painter = painterResource(R.drawable.about_dev_avatar),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .size(92.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
        )
    }
}

/** Video asap berulang tanpa suara. Pemutar bawaan Android, berhenti saat layar tidak terlihat. */
@Composable
private fun SmokeVideo(modifier: Modifier = Modifier) {
    val holder = remember { arrayOfNulls<MediaPlayer>(1) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                runCatching {
                    when (event) {
                        Lifecycle.Event.ON_PAUSE -> holder[0]?.pause()
                        Lifecycle.Event.ON_RESUME -> holder[0]?.start()
                        else -> Unit
                    }
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener =
                    object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            runCatching {
                                val afd = ctx.resources.openRawResourceFd(R.raw.about_smoke)
                                holder[0] =
                                    MediaPlayer().apply {
                                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                        afd.close()
                                        setSurface(Surface(st))
                                        isLooping = true
                                        setVolume(0f, 0f)
                                        setOnPreparedListener { it.start() }
                                        prepareAsync()
                                    }
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            runCatching { holder[0]?.release() }
                            holder[0] = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
            }
        },
        // Video 9:16 diisi penuh ke lebar kotak, bagian atas dipertahankan (potong bawah)
        modifier =
            modifier.layout { measurable, constraints ->
                val w = constraints.maxWidth
                val h = (w / 0.5625f).toInt()
                val placeable = measurable.measure(Constraints.fixed(w, h))
                layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(0, 0) }
            },
    )
}

@Composable
private fun QrisDialog(onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(Color(0xEB0C0F12))
                    .muzzGlassSurface(shape, Color.White, tintAlpha = 0.08f, elevation = 0.dp)
                    .padding(22.dp),
        ) {
            Text(stringResource(R.string.about_qris_title), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(14.dp))
            Image(
                painter = painterResource(R.drawable.qris),
                contentDescription = "QRIS",
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.about_qris_hint),
                color = White70,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(12.dp))
            // simpan gambar QRIS ke galeri, lalu bisa diimpor lewat menu "Scan dari galeri" di e-wallet
            val ctx = LocalContext.current
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .clickable { saveQrisToGallery(ctx) },
            ) {
                Text("Simpan QRIS ke galeri", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            // tombol aplikasi pembayaran yang terpasang di HP
            val wallets =
                remember {
                    listOf(
                        "GoPay" to "com.gojek.app",
                        "DANA" to "id.dana",
                        "OVO" to "ovo.id",
                        "ShopeePay" to "com.shopee.id",
                        "LinkAja" to "com.telkom.mwallet",
                        "BCA mobile" to "com.bca",
                        "Livin'" to "id.bmri.livin",
                        "BRImo" to "id.co.bri.brimo",
                    ).filter { (_, pkg) -> ctx.packageManager.getLaunchIntentForPackage(pkg) != null }
                }
            if (wallets.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text("Buka aplikasi pembayaran:", color = White70, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                ) {
                    wallets.forEach { (name, pkg) ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier =
                                Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(50))
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(50))
                                    .clickable {
                                        ctx.packageManager.getLaunchIntentForPackage(pkg)?.let { ctx.startActivity(it) }
                                    }.padding(horizontal = 16.dp),
                        ) {
                            Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Di aplikasi itu pilih Scan, lalu impor dari galeri.",
                    color = White70,
                    fontSize = 11.sp,
                )
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.about_close), color = Color.White)
            }
        }
    }
}

/** Menyimpan gambar QRIS ke galeri (folder Pictures/Meloflow). Android 10 ke atas. */
private fun saveQrisToGallery(context: android.content.Context) {
    if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
        android.widget.Toast.makeText(context, "Di Android 9 ke bawah, simpan lewat tangkapan layar.", android.widget.Toast.LENGTH_LONG).show()
        return
    }
    val ok =
        runCatching {
            val bitmap = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.qris)
            val values =
                android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "QRIS_Meloflow.png")
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Meloflow")
                }
            val uri =
                context.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("tidak bisa membuat berkas")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
            }
        }.isSuccess
    android.widget.Toast
        .makeText(context, if (ok) "QRIS tersimpan di galeri (Pictures/Meloflow)" else "Gagal menyimpan QRIS", android.widget.Toast.LENGTH_LONG)
        .show()
}
