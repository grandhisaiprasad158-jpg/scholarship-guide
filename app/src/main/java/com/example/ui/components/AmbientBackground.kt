package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R

/**
 * Refined emerald, parchment, and warm saffron ambient background layered over
 * the royal architectural artwork so every demo screen looks rich and editorial.
 */
@Composable
fun AmbientScholarBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val bg = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_bg_onboarding_royal_1798554354863)
    } else null

    val bgRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.img_bg_onboarding_royal_1798554354863)
            .allowHardware(false)
            .crossfade(false)
            .build()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle editorial artwork backdrop behind every main tab
        AsyncImage(
            model = bgRequest,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val veilBrush = Brush.verticalGradient(
                        colors = listOf(
                            bg.copy(alpha = 0.78f),
                            bg.copy(alpha = 0.87f),
                            bg.copy(alpha = 0.82f)
                        )
                    )
                    val saffronCenter = Offset(w * 0.92f, h * 0.08f)
                    val saffronRadius = w * 0.65f
                    val saffronHalo = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = 0.12f),
                            secondary.copy(alpha = 0.0f)
                        ),
                        center = saffronCenter,
                        radius = saffronRadius
                    )
                    val emeraldCenter = Offset(w * 0.08f, h * 0.88f)
                    val emeraldRadius = w * 0.7f
                    val emeraldAura = Brush.radialGradient(
                        colors = listOf(
                            tertiary.copy(alpha = 0.10f),
                            tertiary.copy(alpha = 0.0f)
                        ),
                        center = emeraldCenter,
                        radius = emeraldRadius
                    )
                    val archOuterCenter = Offset(w * 1.02f, h * 0.14f)
                    val archBottomCenter = Offset(-w * 0.08f, h * 0.94f)
                    val strokeOuter = Stroke(width = 2f)
                    val strokeInner = Stroke(width = 1.5f)
                    val linePrimaryOuter = primary.copy(alpha = 0.08f)
                    val lineSecondaryInner = secondary.copy(alpha = 0.09f)
                    val linePrimaryBottom = primary.copy(alpha = 0.06f)

                    onDrawBehind {
                        drawRect(veilBrush)
                        drawCircle(brush = saffronHalo, radius = saffronRadius, center = saffronCenter)
                        drawCircle(brush = emeraldAura, radius = emeraldRadius, center = emeraldCenter)
                        drawCircle(
                            color = linePrimaryOuter,
                            radius = w * 0.52f,
                            center = archOuterCenter,
                            style = strokeOuter
                        )
                        drawCircle(
                            color = lineSecondaryInner,
                            radius = w * 0.36f,
                            center = archOuterCenter,
                            style = strokeInner
                        )
                        drawCircle(
                            color = linePrimaryBottom,
                            radius = w * 0.45f,
                            center = archBottomCenter,
                            style = strokeInner
                        )
                    }
                }
        )
        content()
    }
}


