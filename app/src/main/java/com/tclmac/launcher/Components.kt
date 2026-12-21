package com.tclmac.launcher

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Date

@Composable
fun T(
    text: String,
    size: Int = 14,
    color: Color = Color.White,
    weight: FontWeight = FontWeight.Normal,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    align: TextAlign = TextAlign.Unspecified,
    spacing: TextUnit = TextUnit.Unspecified
) {
    BasicText(
        text, modifier,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = weight, textAlign = align, letterSpacing = spacing),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun rememberNow(): State<Date> = produceState(Date()) {
    while (true) {
        value = Date()
        delay(15_000)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    onLongClick: (() -> Unit)? = null,
    highlight: Boolean = true,
    base: Color = Color.Transparent,
    onFocus: (Boolean) -> Unit = {},
    content: @Composable BoxScope.(Boolean) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val target = if (focused && highlight) Color.White.copy(0.3f) else base
    val bg by animateColorAsState(target, tween(160), label = "focusColor")
    Box(
        modifier
            .onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }
            .clip(shape)
            .background(bg)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) { content(focused) }
}

@Composable
fun GlassSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier, step: Float = 0.05f) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .height(32.dp)
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { e ->
                if (e.type == KeyEventType.KeyDown && (e.key == Key.DirectionLeft || e.key == Key.DirectionRight)) {
                    val d = if (e.key == Key.DirectionLeft) -step else step
                    onChange((value + d).coerceIn(0f, 1f))
                    true
                } else false
            }
            .focusable(),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier.fillMaxWidth().height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(0.25f))
                .then(if (focused) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(50)) else Modifier)
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(value.coerceIn(0.03f, 1f)).background(Color.White.copy(0.95f)))
        }
    }
}

@Composable
fun GlassSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    FocusBox(onClick = { onChange(!on) }, shape = RoundedCornerShape(50), modifier = Modifier.padding(2.dp)) {
        val x by animateDpAsState(if (on) 18.dp else 0.dp, tween(220), label = "sw")
        val bg by animateColorAsState(
            if (on) Color(0xFF34C759) else Color.White.copy(0.25f),
            tween(220),
            label = "swBg"
        )
        Box(Modifier.size(46.dp, 28.dp).clip(RoundedCornerShape(50)).background(bg)) {
            Box(Modifier.padding(2.dp).offset(x = x).size(24.dp).background(Color.White, CircleShape))
        }
    }
}
