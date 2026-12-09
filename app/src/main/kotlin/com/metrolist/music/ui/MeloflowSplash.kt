/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.R

private fun seg(
    p: Float,
    a: Float,
    b: Float,
): Float = ((p - a) / (b - a)).coerceIn(0f, 1f)

private fun ease(t: Float): Float = FastOutSlowInEasing.transform(t)

/** Menampilkan animasi pembuka Meloflow di atas aplikasi, hanya sekali saat aplikasi dibuka. */
@Composable
fun MeloflowSplashHost(content: @Composable () -> Unit) {
    var show by rememberSaveable { mutableStateOf(true) }
    Box(Modifier.fillMaxSize()) {
        content()
        if (show) MeloflowSplash(onFinished = { show = false })
    }
}

@Composable
private fun MeloflowSplash(onFinished: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val logo: ImageBitmap = ImageBitmap.imageResource(R.drawable.meloflow_logo)

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(durationMillis = 3000, easing = LinearEasing))
        onFinished()
    }

    val p = progress.value
    val logoIn = ease(seg(p, 0.00f, 0.26f))
    val ring = ease(seg(p, 0.04f, 0.60f))
    val sweep = ease(seg(p, 0.30f, 0.64f))
    val settle = ease(seg(p, 0.62f, 0.76f))
    val line = ease(seg(p, 0.70f, 0.90f))
    val exit = ease(seg(p, 0.90f, 1.00f))

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .alpha(1f - exit)
                .background(Color.Black)
                // jangan biarkan sentuhan tembus ke aplikasi selama animasi
                .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        // cahaya lembut di belakang logo
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f - 30.dp.toPx())
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.13f * logoIn), Color.Transparent),
                        center = c,
                        radius = size.minDimension * 0.62f,
                    ),
                radius = size.minDimension * 0.62f,
                center = c,
            )
            // cincin yang melebar lalu memudar
            if (ring in 0.001f..0.999f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f * (1f - ring)),
                    radius = size.minDimension * (0.12f + 0.52f * ring),
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // logo: muncul membesar, redup lalu disapu kilau miring
            Canvas(
                Modifier
                    .size(width = 250.dp, height = 144.dp)
                    .graphicsLayer {
                        val s = 0.78f + 0.22f * logoIn
                        scaleX = s
                        scaleY = s
                        alpha = logoIn
                    },
            ) {
                val dstSize = IntSize(size.width.toInt(), size.height.toInt())
                val base = 0.5f + 0.5f * settle
                drawImage(logo, dstOffset = IntOffset.Zero, dstSize = dstSize, alpha = base)
                if (sweep in 0.001f..0.999f) {
                    val bandW = size.width * 0.34f
                    val slant = size.height * 0.5f
                    val cx = -bandW + (size.width + bandW * 2f) * sweep
                    val path =
                        Path().apply {
                            moveTo(cx - bandW / 2f + slant, 0f)
                            lineTo(cx + bandW / 2f + slant, 0f)
                            lineTo(cx + bandW / 2f - slant, size.height)
                            lineTo(cx - bandW / 2f - slant, size.height)
                            close()
                        }
                    clipPath(path) {
                        drawImage(logo, dstOffset = IntOffset.Zero, dstSize = dstSize, alpha = 1f)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            // tulisan MELOFLOW muncul huruf demi huruf
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                "MELOFLOW".forEachIndexed { i, ch ->
                    val t = ease(seg(p, 0.52f + i * 0.032f, 0.52f + i * 0.032f + 0.16f))
                    Text(
                        text = ch.toString(),
                        color = Color.White,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Light,
                        modifier =
                            Modifier.graphicsLayer {
                                alpha = t
                                translationY = (1f - t) * 18.dp.toPx()
                            },
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // garis tipis yang melebar dari tengah
            Box(
                Modifier
                    .width((130 * line).dp)
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.45f)),
            )
        }
    }
}
