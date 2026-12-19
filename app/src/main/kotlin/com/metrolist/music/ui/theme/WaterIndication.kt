/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Licensed under GPL-3.0
 */

package com.metrolist.music.ui.theme

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Indication
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Efek "air": tombol melentur saat ditekan, dan kalau ditahan lalu digeser,
 * badannya melar mengikuti jari lalu memantul kembali. Ripple bawaan tetap jalan.
 */
object WaterIndication {
    fun wrap(inner: Indication): Indication = if (inner is IndicationNodeFactory) WaterFactory(inner) else inner
}

private class WaterFactory(
    val inner: IndicationNodeFactory,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = WaterNode(interactionSource, inner.create(interactionSource))

    override fun equals(other: Any?) = other is WaterFactory && other.inner == inner

    override fun hashCode() = inner.hashCode() * 31 + 7
}

private class WaterNode(
    private val source: InteractionSource,
    private val inner: DelegatableNode?,
) : DelegatingNode(),
    DrawModifierNode,
    PointerInputModifierNode {
    private val press = Animatable(0f)
    private val ox = Animatable(0f)
    private val oy = Animatable(0f)
    private var pressed = false
    private var downAt = 0L

    override fun onAttach() {
        inner?.let { delegate(it) }
        coroutineScope.launch {
            source.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> {
                        pressed = true
                        downAt = SystemClock.uptimeMillis()
                        launch { press.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 420f)) }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        pressed = false
                        launch { press.animateTo(0f, spring(dampingRatio = 0.28f, stiffness = 230f)) }
                        launch { ox.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 200f)) }
                        launch { oy.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 200f)) }
                    }
                }
            }
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (pass != PointerEventPass.Initial) return
        if (!pressed || bounds.width == 0 || bounds.height == 0) return
        if (SystemClock.uptimeMillis() - downAt < 250L) return // baru berlaku setelah ditekan lama
        val p = pointerEvent.changes.firstOrNull()?.position ?: return
        val nx = ((p.x / bounds.width) * 2f - 1f).coerceIn(-1.6f, 1.6f)
        val ny = ((p.y / bounds.height) * 2f - 1f).coerceIn(-1.6f, 1.6f)
        coroutineScope.launch { ox.animateTo(nx, spring(dampingRatio = 0.5f, stiffness = 260f)) }
        coroutineScope.launch { oy.animateTo(ny, spring(dampingRatio = 0.5f, stiffness = 260f)) }
    }

    override fun onCancelPointerInput() {}

    override fun ContentDrawScope.draw() {
        val p = press.value
        val x = ox.value
        val y = oy.value
        if (p < 0.002f && abs(x) < 0.002f && abs(y) < 0.002f) {
            drawContent()
            return
        }
        // elemen yang lebar sekali dilentur lebih halus
        val k = if (size.width > 700f) 0.4f else 1f
        val sx = 1f - 0.07f * p * k + 0.12f * abs(x) * k
        val sy = 1f - 0.07f * p * k + 0.12f * abs(y) * k
        val c = Offset(size.width / 2f, size.height / 2f)
        withTransform({
            translate(x * size.width * 0.09f * k, y * size.height * 0.09f * k)
            rotate(x * 2.2f * k, c)
            scale(sx, sy, c)
        }) {
            this@draw.drawContent()
        }
    }
}

/** Efek air untuk komponen yang tidak memakai indikasi bawaan (mis. bilah navigasi bawah). */
fun Modifier.waterBend(source: InteractionSource): Modifier = this.then(WaterElement(source))

private data class WaterElement(
    val source: InteractionSource,
) : ModifierNodeElement<WaterNode>() {
    override fun create() = WaterNode(source, null)

    override fun update(node: WaterNode) {}
}
