/**
 * Muzz (C) 2026 aizulramdn27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

class MuzzTile(
    val title: String,
    val icon: Int,
    val onClick: () -> Unit,
)

/** Kartu kaca ala Pustaka referensi. Warna mengikuti tema aplikasi. */
@Composable
fun MuzzLibraryTiles(
    tiles: List<MuzzTile>,
    modifier: Modifier = Modifier,
) {
    if (tiles.isEmpty()) return
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // kartu pertama (Disukai) lebar penuh
        MuzzTileCard(tiles.first(), big = true, modifier = Modifier.fillMaxWidth())
        tiles.drop(1).chunked(2).forEach { row ->
            if (row.size == 1) {
                MuzzTileCard(row[0], big = false, modifier = Modifier.fillMaxWidth())
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MuzzTileCard(row[0], big = false, modifier = Modifier.weight(1f))
                    MuzzTileCard(row[1], big = false, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MuzzTileCard(
    tile: MuzzTile,
    big: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .height(if (big) 172.dp else 136.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        scheme.primaryContainer.copy(alpha = 0.55f),
                        scheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    ),
                ),
            )
            .border(
                1.dp,
                Brush.linearGradient(listOf(scheme.primary.copy(alpha = 0.55f), scheme.outline.copy(alpha = 0.15f))),
                shape,
            )
            .clickable(onClick = tile.onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(if (big) 66.dp else 54.dp)
                .clip(RoundedCornerShape(if (big) 18.dp else 16.dp))
                .background(scheme.primary.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(tile.icon),
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(if (big) 34.dp else 28.dp),
            )
        }
        Text(
            tile.title,
            style = if (big) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = scheme.onSurface,
        )
    }
}
