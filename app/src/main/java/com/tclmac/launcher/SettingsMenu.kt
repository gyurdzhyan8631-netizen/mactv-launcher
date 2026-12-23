package com.tclmac.launcher

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val OliveGreen = Color(0xFF5E7F4F)
private val RoseDot = Color(0xFFF27BA5)

data class SettingsMenuItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val group: String = "ОСНОВНЫЕ",
    val badge: String? = null,
    val dot: Boolean = false,
    val children: List<String> = emptyList()
)

/**
 * Стеклянное меню настроек со скользящей подсветкой, поиском, бейджами
 * и раскрывающимися подпунктами. Адаптировано под пульт: фокус переключает раздел.
 */
@Composable
fun SettingsMenu(
    items: List<SettingsMenuItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onClose: () -> Unit,
    onSubAction: (String) -> Unit = {},
    prefs: Prefs,
    firstFocus: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var containerY by remember { mutableFloatStateOf(0f) }
    val rows = remember { mutableStateMapOf<Int, Float>() }
    val density = LocalDensity.current

    val ink = Color.White
    val soft = Color.White.copy(0.58f)
    val accent = accentFor(prefs)
    val glass by animateColorAsState(
        Color.Black.copy((0.16f + prefs.glass * 0.35f).coerceIn(0.16f, 0.34f)),
        label = "menuGlass"
    )
    val pill by animateColorAsState(accent.copy(0.32f), label = "menuPill")
    val mark by animateColorAsState(if (accent == LensAccent) OliveGreen else accent, label = "menuMark")

    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier
            .width(270.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(glass)
            .background(Brush.verticalGradient(listOf(Color(0x26FFFFFF), Color.Transparent)))
            .border(1.dp, Color(0x55FFFFFF), shape)
            .padding(12.dp)
    ) {
        // Окна macOS: красная кнопка закрывает настройки
        Row(
            Modifier.padding(bottom = 14.dp, start = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FocusBox(onClick = onClose, shape = CircleShape, highlight = false) { f ->
                Box(
                    Modifier.size(14.dp).background(Color(0xFFFF5F57), CircleShape)
                        .then(if (f) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                )
            }
            Box(Modifier.size(14.dp).background(Color(0xFFFEBC2E), CircleShape))
            Box(Modifier.size(14.dp).background(Color(0xFF28C840), CircleShape))
        }

        Box(Modifier.onGloballyPositioned { containerY = it.positionInRoot().y }) {
            // Скользящая подсветка выбранного пункта
            val target = rows[selected]
            if (target != null) {
                val y by animateDpAsState(
                    with(density) { target.toDp() },
                    spring(dampingRatio = 0.75f, stiffness = 380f), label = "pillY"
                )
                Box(
                    Modifier.offset(y = y).fillMaxWidth().height(44.dp)
                        .clip(RoundedCornerShape(14.dp)).background(pill)
                        .border(1.dp, accent.copy(0.45f), RoundedCornerShape(14.dp))
                )
            }

            Column {
                // Строка поиска (для пульта не входит в навигацию, работает с клавиатурой)
                Row(
                    Modifier.fillMaxWidth().height(42.dp)
                        .clip(RoundedCornerShape(14.dp)).background(Color.White.copy(0.09f))
                        .focusProperties { canFocus = false }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(Ic.search, null, Modifier.size(17.dp), colorFilter = ColorFilter.tint(soft))
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) BasicText("Поиск настроек", style = TextStyle(soft, 13.sp))
                        BasicTextField(query, { query = it }, singleLine = true, textStyle = TextStyle(ink, 13.sp))
                    }
                }

                var lastGroup: String? = null
                items.forEachIndexed { i, e ->
                    if (e.group != lastGroup) {
                        lastGroup = e.group
                        BasicText(
                            e.group.uppercase(),
                            Modifier.padding(start = 10.dp, top = 14.dp, bottom = 6.dp),
                            style = TextStyle(soft, 11.sp, FontWeight.Bold)
                        )
                    }
                    SettingsMenuRow(
                        item = e,
                        on = i == selected,
                        accent = mark,
                        ink = ink,
                        soft = soft,
                        pill = pill,
                        expanded = expanded,
                        onFocus = { onSelect(i) },
                        onClick = { onSelect(i); expanded = !expanded },
                        onMeasure = { rows[i] = it },
                        containerY = { containerY },
                        onSubAction = onSubAction,
                        rowModifier = if (i == 0 && firstFocus != null) Modifier.focusRequester(firstFocus) else Modifier
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMenuRow(
    item: SettingsMenuItem,
    on: Boolean,
    accent: Color,
    ink: Color,
    soft: Color,
    pill: Color,
    expanded: Boolean,
    onFocus: () -> Unit,
    onClick: () -> Unit,
    onMeasure: (Float) -> Unit,
    containerY: () -> Float,
    onSubAction: (String) -> Unit,
    rowModifier: Modifier = Modifier
) {
    Column {
        Row(
            rowModifier.fillMaxWidth().height(44.dp)
                .onGloballyPositioned { onMeasure(it.positionInRoot().y - containerY()) }
                .clip(RoundedCornerShape(14.dp))
                .focusable()
                .onFocusChanged { if (it.isFocused) onFocus() }
                .clickable { onClick() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                item.icon, null, Modifier.size(18.dp),
                colorFilter = ColorFilter.tint(if (on) accent else ink.copy(0.85f))
            )
            Spacer(Modifier.width(12.dp))
            BasicText(
                item.title, Modifier.weight(1f),
                style = TextStyle(ink, 15.sp, if (on) FontWeight.Bold else FontWeight.Medium)
            )
            item.badge?.let { badge ->
                val green = item.id == "user"
                Box(
                    Modifier.clip(CircleShape)
                        .background(if (green) accent else ink.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    BasicText(
                        badge,
                        style = TextStyle(if (green) Color.White else ink, 12.sp, FontWeight.Bold)
                    )
                }
            }
            if (item.dot) Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
            if (item.children.isNotEmpty()) {
                val angle by animateFloatAsState(if (expanded && on) 0f else -90f, label = "arrow")
                Image(Ic.down, null, Modifier.size(18.dp).rotate(angle), colorFilter = ColorFilter.tint(soft))
            }
        }
        AnimatedVisibility(expanded && on && item.children.isNotEmpty()) {
            Column(Modifier.padding(start = 24.dp, bottom = 4.dp)) {
                item.children.forEach { name ->
                    var subFocused by remember { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().height(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (subFocused) pill.copy(0.5f) else Color.Transparent)
                            .focusable()
                            .onFocusChanged { subFocused = it.isFocused }
                            .clickable { onSubAction(name) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(RoseDot))
                        Spacer(Modifier.width(10.dp))
                        BasicText(name, style = TextStyle(soft, 13.sp))
                    }
                }
            }
        }
    }
}
