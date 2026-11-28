package com.liumicam.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liumicam.core.ui.theme.LumicamGlass
import com.liumicam.core.ui.theme.LumicamGlassStrong

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    strong: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val top = if (strong) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.14f)
    val bottom = if (strong) Color.White.copy(alpha = 0.08f) else LumicamGlass
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        LumicamGlassStrong.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.10f),
                        LumicamGlassStrong.copy(alpha = 0.25f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.2f, size.height * 0.15f),
                        radius = size.minDimension * 0.9f
                    ),
                    radius = size.minDimension,
                    center = Offset(size.width * 0.2f, size.height * 0.15f)
                )
            },
        content = content
    )
}
