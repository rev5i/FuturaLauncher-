package com.futura.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

data class LTheme(val name: String, val c1: Color, val c2: Color, val accent: Color)

val Themes = listOf(
    LTheme("Aurora", Color(0xFF070B1E), Color(0xFF1C2B73), Color(0xFF6EE7F9)),
    LTheme("Nebula", Color(0xFF12061F), Color(0xFF4A1D7A), Color(0xFFE879F9)),
    LTheme("Solar", Color(0xFF1A0B05), Color(0xFF7A2E10), Color(0xFFFBBF24)),
    LTheme("Matrix", Color(0xFF020B06), Color(0xFF0B3D22), Color(0xFF4ADE80)),
    LTheme("Mono", Color(0xFF0A0A0A), Color(0xFF2A2A2E), Color(0xFFFFFFFF)),
)

/** Frosted-glass look: translucent gradient + light border (cheap, no RenderEffect). */
fun Modifier.glass(shape: Shape = RoundedCornerShape(24.dp)): Modifier = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(Color.White.copy(0.20f), Color.White.copy(0.07f))))
    .border(1.dp, Color.White.copy(0.25f), shape)
