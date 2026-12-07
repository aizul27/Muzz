/**
 * Muzz (C) 2026 aizulramdn27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import com.metrolist.music.ui.theme.LocalMeloflowGlass

/**
 * Permukaan "liquid glass" Muzz: lapisan kaca bening bertumpuk,
 * kilau cahaya di atas, pantulan tipis di bawah, tepi kaca tipis,
 * dan bayangan lembut. Warna [tint] ikut tema / warna lagu.
 *
 * Ringan: hanya gradient + satu bayangan, tanpa blur per-frame.
 */
fun Modifier.muzzGlassSurface(
    shape: Shape,
    tint: Color,
    tintAlpha: Float = 0.78f,
    elevation: Dp = 10.dp,
    borderWidth: Dp = 1.dp,
): Modifier = composed {
    val k = LocalMeloflowGlass.current
    val base = (tintAlpha * k).coerceIn(0.05f, 0.97f)
    val shine = k.coerceIn(0.6f, 1.35f)
    this
    .then(
        if (elevation > 0.dp) {
            Modifier.shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.18f),
                spotColor = Color.Black.copy(alpha = 0.22f),
            )
        } else {
            Modifier
        },
    )
    .clip(shape)
    // lapisan 1: badan kaca (warna tema, bening di tengah)
    .background(
        Brush.verticalGradient(
            listOf(
                tint.copy(alpha = (base + 0.12f).coerceAtMost(0.96f)),
                tint.copy(alpha = (base - 0.10f).coerceAtLeast(0.04f)),
            ),
        ),
    )
    // lapisan 2: kilau cahaya lembut dan pantulan bawah
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.20f * shine),
                0.45f to Color.White.copy(alpha = 0.02f),
                1f to Color.White.copy(alpha = 0.07f * shine),
            ),
        )
        drawRect(
            Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.16f * shine),
                0.35f to Color.Transparent,
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
    }
    // lapisan 3: tepi kaca, terang di sudut kiri atas dan kanan bawah
    .border(
        borderWidth,
        Brush.linearGradient(
            0f to Color.White.copy(alpha = (0.75f * shine).coerceAtMost(1f)),
            0.5f to Color.White.copy(alpha = 0.06f),
            1f to Color.White.copy(alpha = (0.40f * shine).coerceAtMost(1f)),
        ),
        shape,
    )
}

/** Animasi halus saat disentuh: mengecil sedikit lalu kembali. Tidak mengambil alih sentuhan. */
fun Modifier.muzzPressScale(pressedScale: Float = 0.97f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "muzzPress",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.fastAny { it.pressed })
                pressed = false
            }
        }
}
