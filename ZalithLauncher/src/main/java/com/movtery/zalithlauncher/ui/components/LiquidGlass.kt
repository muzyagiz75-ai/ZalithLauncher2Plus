package com.movtery.zalithlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** "Liquid glass" görünümü: parlak kenar çizgisi + hafif beyaz dolgu. */
val GlassRim: Brush = Brush.linearGradient(
    listOf(
        Color.White.copy(alpha = 0.70f),
        Color.White.copy(alpha = 0.08f),
        Color.White.copy(alpha = 0.38f)
    )
)

val GlassFill: Brush = Brush.verticalGradient(
    listOf(
        Color.White.copy(alpha = 0.22f),
        Color.White.copy(alpha = 0.06f)
    )
)

val GlassPill: Shape = CircleShape

fun Modifier.liquidGlass(shape: Shape): Modifier =
    this
        .clip(shape)
        .background(GlassFill, shape)
        .border(1.2.dp, GlassRim, shape)

/**
 * Arka plan görseli seçilmemişse cam efektinin altında görünecek renkli ışık dokusu.
 */
fun Modifier.auroraBackground(): Modifier = this.drawBehind {
    drawRect(Color(0xFF0B0D12))
    val w = size.width
    val h = size.height
    drawRect(
        Brush.radialGradient(
            listOf(Color(0x99E53935), Color.Transparent),
            center = Offset(w * 0.15f, h * 0.2f),
            radius = w * 0.55f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(Color(0x887E3FF2), Color.Transparent),
            center = Offset(w * 0.85f, h * 0.35f),
            radius = w * 0.6f
        )
    )
    drawRect(
        Brush.radialGradient(
            listOf(Color(0x7733A3FF), Color.Transparent),
            center = Offset(w * 0.5f, h * 1.0f),
            radius = w * 0.65f
        )
    )
}
