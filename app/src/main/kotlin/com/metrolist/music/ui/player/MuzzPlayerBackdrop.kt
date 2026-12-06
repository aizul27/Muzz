/**
 * Muzz (C) 2026 aizulramdn27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/**
 * Latar pemutar ala referensi: sampul memenuhi bagian atas layar,
 * lalu memudar halus ke warna gelap yang diambil dari sampul.
 */
@Composable
fun MuzzPlayerBackdrop(
    thumbnailUrl: String?,
    tint: Color?,
    alpha: Float,
    dim: Boolean,
) {
    val base by animateColorAsState(
        targetValue = lerp(tint ?: Color(0xFF1A1B1F), Color.Black, 0.5f),
        animationSpec = tween(600),
        label = "muzzBackdropBase",
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .alpha(alpha)
            .background(base),
    ) {
        val artHeight = maxHeight * 0.66f
        AnimatedContent(
            targetState = thumbnailUrl,
            transitionSpec = { fadeIn(tween(500)).togetherWith(fadeOut(tween(500))) },
            label = "muzzBackdropArt",
        ) { url ->
            if (url != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(artHeight)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(
                                    0f to Color.Black,
                                    0.55f to Color.Black,
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) {
                    AsyncImage(
                        model = url,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // bayangan tipis di atas supaya teks putih tetap terbaca
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent))),
                    )
                }
            }
        }
        if (dim) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)))
        }
    }
}
