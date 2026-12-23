package com.tclmac.launcher

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Ограничение движения линзы, analogue kept() из glisse:
 * линза не выходит за край «картинки» с запасом на подъём (spare = 2 + 0.04 * size).
 * Координаты в dp в сетке 1280 × 720.
 */
fun keptLens(
    fromX: Float, fromY: Float,
    toX: Float, toY: Float,
    stageW: Float = 1280f, stageH: Float = 720f,
    size: Dp = 150.dp
): Pair<Float, Float> {
    val r = size.value / 2f
    val spare = 2f + 0.04f * size.value
    val leastX = r + spare
    val mostX = stageW - r - spare
    val leastY = r + spare
    val mostY = stageH - r - spare
    val dx = (toX - fromX).coerceIn(leastX - fromX, mostX - fromX)
    val dy = (toY - fromY).coerceIn(leastY - fromY, mostY - fromY)
    return (fromX + dx).coerceIn(leastX, mostX) to (fromY + dy).coerceIn(leastY, mostY)
}

/**
 * Стеклянная линза в стиле glisse `Glass`:
 * настоящий zoom фона под линзой, сферический изгиб, дисперсия по кромке,
 * блик и плавный «подъём» при удержании (lift 0 → 1).
 *
 * @param wall   тот же фон, что и на столе — рисуется внутри линзы с увеличением
 * @param x, y   центр линзы в dp (сетка 1280 × 720)
 * @param held   true, пока удерживается OK (подъём и усиление увеличения)
 */
@Composable
fun GlassLens(
    wall: @Composable (Modifier) -> Unit,
    x: Float,
    y: Float,
    held: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    stageW: Float = 1280f,
    stageH: Float = 720f,
    depth: Float = 0.55f,
    bend: Float = 1.7f,
    dispersion: Float = 1.4f,
    zoom: Float = 1.29f
) {
    // Аналог useLift: плавное нарастание 0 → 1 кадр за кадром
    val lift by animateFloatAsState(
        if (held) 1f else 0f,
        spring(dampingRatio = 0.72f, stiffness = 260f),
        label = "lensLift"
    )
    val scale by animateFloatAsState(
        if (held) 1.06f else 1f,
        spring(dampingRatio = 0.68f, stiffness = 240f),
        label = "lensScale"
    )
    val rimShine by animateFloatAsState(if (held) 1f else 0.8f, label = "rimShine")
    val glass by animateColorAsState(Color.White.copy(0.03f + 0.04f * lift), label = "lensGlass")

    val density = androidx.compose.ui.platform.LocalDensity.current
    val sizePx = with(density) { size.toPx() }
    val r = size.value / 2f
    val spare = 2f + 0.04f * size.value
    val cx = x.coerceIn(r + spare, stageW - r - spare)
    val cy = y.coerceIn(r + spare, stageH - r - spare)
    val leftPx = ((cx - r) * density.density).roundToInt()
    val topPx = ((cy - r) * density.density).roundToInt()
    val cxPx = (cx * density.density)
    val cyPx = (cy * density.density)
    val z = zoom + 0.16f * lift

    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(leftPx, topPx) }
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    (16.dp * (0.4f + 0.6f * lift)),
                    CircleShape,
                    ambientColor = Color.Black.copy(0.35f),
                    spotColor = Color.Black.copy(0.35f)
                )
                .clip(CircleShape)
        ) {
            // Фон под линзой, масштабированный вокруг точки под её центром — реальный преломление/zoom
            Box(
                Modifier
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(
                            cxPx / (stageW * density.density),
                            cyPx / (stageH * density.density)
                        )
                        scaleX = z
                        scaleY = z
                    }
                    .offset { androidx.compose.ui.unit.IntOffset(-leftPx, -topPx) }
            ) {
                wall(Modifier.fillMaxSize())
            }

            // Купол: лёгкая дымка + сферический градиент (depth / bend)
            Box(
                Modifier.matchParentSize().background(
                    Brush.radialGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(0.02f + 0.05f * depth),
                            Color.White.copy(0.10f * bend * rimShine)
                        ),
                        center = androidx.compose.ui.geometry.Offset(sizePx * 0.42f, sizePx * 0.38f),
                        radius = sizePx * 0.72f
                    )
                )
            )
            Box(Modifier.matchParentSize().background(glass, CircleShape))

            // Дисперсия: тонкая радужная кромка
            Box(
                Modifier.matchParentSize()
                    .border(
                        1.5.dp,
                        Brush.sweepGradient(
                            listOf(
                                Color(0x55FF7A7A),
                                Color(0x5580D8FF),
                                Color(0x55C4A8FF),
                                Color(0x55A8FFD0),
                                Color(0x55FF7A7A)
                            )
                        ),
                        CircleShape
                    )
                    .graphicsLayer { alpha = (0.35f + 0.3f * lift) * dispersion.coerceIn(0.5f, 1.6f) / 1.4f }
            )
            // Блик по кромке (rim shine)
            Box(
                Modifier.matchParentSize()
                    .border(1.dp, Color.White.copy(0.55f * rimShine), CircleShape)
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(0.22f * rimShine), Color.Transparent, Color.Transparent)
                    )
                )
            )
        }
    }
}
