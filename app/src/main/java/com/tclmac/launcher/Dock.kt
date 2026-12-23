package com.tclmac.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

class DockEntry(
    val id: String,
    val label: String,
    val icon: @Composable (Modifier) -> Unit,
    val onClick: () -> Unit,
    val onLong: (() -> Unit)? = null
)

@Composable
fun SpecialIcon(icon: ImageVector, colors: List<Color>, modifier: Modifier) {
    val shape = RoundedCornerShape(percent = 22)
    Box(
        modifier.clip(shape).background(Brush.verticalGradient(colors))
            .border(0.5.dp, Color.White.copy(0.4f), shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            imageVector = icon, contentDescription = null, modifier = Modifier.fillMaxSize(0.55f),
            colorFilter = ColorFilter.tint(Color.White)
        )
    }
}

@Composable
fun Dock(
    left: List<DockEntry>,
    right: List<DockEntry>,
    prefs: Prefs,
    firstFocus: FocusRequester,
    modifier: Modifier = Modifier
) {
    val all = left + right
    var focusedIdx by remember { mutableIntStateOf(-1) }
    var forward by remember { mutableStateOf(true) }
    val base = prefs.dockSize
    val shape = RoundedCornerShape(26.dp)
    val accent = accentFor(prefs)

    Box(modifier.height((base + 26).dp)) {
        Box(Modifier.matchParentSize().glass(shape, prefs.glass))
        Row(
            Modifier.wrapContentHeight(Alignment.Bottom, unbounded = true)
                .padding(start = 14.dp, end = 14.dp, bottom = 13.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            all.forEachIndexed { i, e ->
                if (i == left.size && right.isNotEmpty()) {
                    Box(
                        Modifier.padding(horizontal = 4.dp, vertical = 2.dp).width(1.dp)
                            .height((base * 0.75f).dp).background(Color.White.copy(0.35f))
                    )
                }
                val d = if (!prefs.magnify || focusedIdx < 0) 99 else abs(i - focusedIdx)
                val scale = when (d) { 0 -> 1.55f; 1 -> 1.28f; 2 -> 1.1f; else -> 1f }
                val size by animateDpAsState(
                    (base * scale).dp,
                    spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium),
                    label = "dock"
                )
                DockIcon(
                    e, size, accent, forward,
                    onFocus = { f ->
                        if (f) {
                            forward = focusedIdx < i
                            focusedIdx = i
                        } else if (focusedIdx == i) focusedIdx = -1
                    },
                    modifier = if (i == 0) Modifier.focusRequester(firstFocus) else Modifier
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIcon(
    e: DockEntry,
    size: Dp,
    accent: Color,
    forward: Boolean,
    onFocus: (Boolean) -> Unit,
    modifier: Modifier
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier.size(size)
            .onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }
            .combinedClickable(onClick = e.onClick, onLongClick = e.onLong)
    ) {
        // «Жидкая линза» внутри фокусной иконки — без расчёта координат, всегда точно по месту
        AnimatedVisibility(
            focused,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.9f, animationSpec = tween(120))
        ) {
            LiquidLens(
                x = 0.dp,
                width = size,
                height = size,
                forward = forward,
                accent = accent
            )
        }
        Box(Modifier.fillMaxSize(0.88f).clip(RoundedCornerShape(percent = 22))) {
            e.icon(Modifier.fillMaxSize())
        }
        AnimatedVisibility(
            focused,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.88f, animationSpec = tween(180)),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.9f, animationSpec = tween(120))
        ) {
            Box(
                Modifier.wrapContentSize(Alignment.TopCenter, unbounded = true).offset(y = (-38).dp)
                    .clip(RoundedCornerShape(9.dp)).background(Color.Black.copy(0.6f))
                    .border(0.5.dp, Color.White.copy(0.3f), RoundedCornerShape(9.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                T(e.label, 14, Color.White, FontWeight.Medium)
            }
        }
    }
}
