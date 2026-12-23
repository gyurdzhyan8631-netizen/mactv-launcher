package com.tclmac.launcher

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LensAccent = Color(0xFFE3F56B)

/**
 * «Жидкая линза»: передний край движется быстрее заднего, поэтому подсветка
 * вытягивается каплей при переходе к соседней иконке.
 *
 * @param x        смещение левого края линзы относительно контейнера
 * @param width    ширина линзы (подстраивается под размер иконки)
 * @param height   высота линзы
 * @param forward  направление последнего перемещения фокуса
 * @param accent   акцентный цвет подсветки
 */
@Composable
fun LiquidLens(
    x: Dp,
    width: Dp,
    height: Dp,
    forward: Boolean,
    accent: Color,
    glassAlpha: Float = 0.18f,
    modifier: Modifier = Modifier
) {
    val left by animateDpAsState(
        x,
        spring(dampingRatio = 0.72f, stiffness = if (forward) 220f else 520f),
        label = "lensLeft"
    )
    val right by animateDpAsState(
        x + width,
        spring(dampingRatio = 0.72f, stiffness = if (forward) 520f else 220f),
        label = "lensRight"
    )
    val lens = RoundedCornerShape(22.dp)
    val glow = (0.10f + glassAlpha * 0.55f).coerceIn(0.08f, 0.30f)
    Box(
        modifier
            .offset(x = left)
            .size((right - left).coerceAtLeast(40.dp), height)
            .clip(lens)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0x38FFFFFF),
                        Color(0x0AFFFFFF),
                        Color(0x1FFFFFFF)
                    )
                )
            )
            .background(accent.copy(glow * 0.35f))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        accent.copy(0.85f),
                        Color(0x24FFFFFF),
                        Color(0x66FFFFFF)
                    )
                ),
                lens
            )
    )
}

/** Стеклянный док-бар с перетекающей линзой (для быстрых панелей навигации). */
@Composable
fun GlassDock(
    icons: List<ImageVector> = listOf(Ic.home, Ic.search, Ic.bookmark, Ic.user),
    modifier: Modifier = Modifier,
    accent: Color = LensAccent,
    glassAlpha: Float = 0.18f,
    onSelect: (Int) -> Unit = {}
) {
    var selected by remember { mutableIntStateOf(0) }
    var previous by remember { mutableIntStateOf(0) }
    val item = 96.dp
    val pad = 10.dp
    val forward = selected >= previous

    fun move(i: Int) {
        if (i != selected) {
            previous = selected
            selected = i
        }
    }

    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .clip(shape)
            .background(Color(0xB3222226))
            .background(Brush.linearGradient(listOf(Color(0x26FFFFFF), Color(0x05FFFFFF), Color(0x14FFFFFF))))
            .border(1.dp, Brush.linearGradient(listOf(Color(0xAAFFFFFF), Color(0x22FFFFFF), Color(0x66FFFFFF))), shape)
            .padding(pad)
    ) {
        LiquidLens(
            x = pad + item * selected,
            width = item,
            height = 72.dp,
            forward = forward,
            accent = accent,
            glassAlpha = glassAlpha
        )
        Row {
            icons.forEachIndexed { i, icon ->
                val source = remember { MutableInteractionSource() }
                val focused by source.collectIsFocusedAsState()
                LaunchedEffect(focused) { if (focused) move(i) }
                val tint by animateColorAsState(
                    if (i == selected) accent else Color(0xFF8E8E93),
                    label = "tint"
                )
                Box(
                    Modifier
                        .size(item, 72.dp)
                        .focusable(interactionSource = source)
                        .clickable(source, indication = null) { move(i); onSelect(i) },
                    contentAlignment = Alignment.Center
                ) {
                    Image(icon, null, Modifier.size(28.dp), colorFilter = ColorFilter.tint(tint))
                }
            }
        }
    }
}
