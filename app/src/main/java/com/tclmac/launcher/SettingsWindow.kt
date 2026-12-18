package com.tclmac.launcher

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun SettingsWindow(prefs: Prefs, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var section by remember { mutableIntStateOf(0) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(250); runCatching { first.requestFocus() } }
    val items = listOf(
        "Оформление" to Icons.Rounded.Palette,
        "Док" to Icons.Rounded.Dock,
        "Система" to Icons.Rounded.Tv,
        "О лаунчере" to Icons.Rounded.Info
    )

    Row(modifier.size(920.dp, 520.dp).glass(RoundedCornerShape(24.dp), prefs.glass + 0.04f)) {
        Column(Modifier.width(250.dp).fillMaxHeight().background(Color.Black.copy(0.18f)).padding(16.dp)) {
            Row(Modifier.padding(bottom = 18.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusBox(onClick = onClose, shape = CircleShape, highlight = false) { f ->
                    Box(
                        Modifier.size(15.dp).background(Color(0xFFFF5F57), CircleShape)
                            .then(if (f) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                    )
                }
                Box(Modifier.size(15.dp).background(Color(0xFFFEBC2E), CircleShape))
                Box(Modifier.size(15.dp).background(Color(0xFF28C840), CircleShape))
            }
            items.forEachIndexed { i, (name, icon) ->
                FocusBox(
                    onClick = { section = i },
                    onFocus = { if (it) section = i },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                        .then(if (i == 0) Modifier.focusRequester(first) else Modifier),
                    shape = RoundedCornerShape(10.dp),
                    highlight = false,
                    base = if (section == i) Accent else Color.Transparent
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp),
                            colorFilter = ColorFilter.tint(Color.White)
                        )
                        Spacer(Modifier.width(10.dp))
                        T(name, 16, Color.White, FontWeight.Medium)
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().padding(28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T(items[section].first, 26, Color.White, FontWeight.Bold)
            when (section) {
                0 -> {
                    SRow("Обои") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Walls.forEachIndexed { i, _ ->
                                FocusBox(onClick = { prefs.saveWallpaper(i) }, shape = RoundedCornerShape(10.dp), highlight = false) { f ->
                                    val sel = prefs.wallpaper == i
                                    Box(
                                        Modifier.padding(3.dp).size(70.dp, 44.dp).clip(RoundedCornerShape(8.dp))
                                            .then(
                                                if (f) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp))
                                                else if (sel) Modifier.border(2.dp, Accent, RoundedCornerShape(8.dp))
                                                else Modifier
                                            )
                                    ) { Wallpaper(i, Modifier.fillMaxSize()) }
                                }
                            }
                        }
                    }
                    SRow("Прозрачность стекла") {
                        GlassSlider((prefs.glass - 0.06f) / 0.28f, { prefs.saveGlass(0.06f + it * 0.28f) }, Modifier.width(220.dp))
                    }
                    SRow("Часы 24 часа") { GlassSwitch(prefs.clock24) { prefs.saveClock24(it) } }
                    SRow("Виджет часов") { GlassSwitch(prefs.widget) { prefs.saveWidget(it) } }
                }
                1 -> {
                    SRow("Размер иконок") {
                        GlassSlider((prefs.dockSize - 48) / 40f, { prefs.saveDockSize(48 + (it * 40).toInt()) }, Modifier.width(220.dp))
                    }
                    SRow("Увеличение при наведении") { GlassSwitch(prefs.magnify) { prefs.saveMagnify(it) } }
                    ActionRow(Icons.Rounded.Dock, "Сбросить Док по умолчанию") { prefs.saveDock(null) }
                }
                2 -> {
                    ActionRow(Icons.Rounded.Wifi, "Wi-Fi") { openSettings(ctx, Settings.ACTION_WIFI_SETTINGS) }
                    ActionRow(Icons.Rounded.Bluetooth, "Bluetooth") { openSettings(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
                    ActionRow(Icons.Rounded.Tv, "Экран и изображение") { openSettings(ctx, Settings.ACTION_DISPLAY_SETTINGS) }
                    ActionRow(Icons.Rounded.VolumeUp, "Звук") { openSettings(ctx, Settings.ACTION_SOUND_SETTINGS) }
                    ActionRow(Icons.Rounded.Home, "Лаунчер по умолчанию") { openSettings(ctx, Settings.ACTION_HOME_SETTINGS) }
                    ActionRow(Icons.Rounded.Settings, "Все настройки Android") { openSettings(ctx, Settings.ACTION_SETTINGS) }
                }
                else -> {
                    val ver = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0" }
                    SRow("Версия") { T(ver, 16, Color.White.copy(0.8f)) }
                    SRow("Устройство") { T(Build.MODEL ?: "TV", 16, Color.White.copy(0.8f)) }
                    SRow("Android") { T(Build.VERSION.RELEASE ?: "", 16, Color.White.copy(0.8f)) }
                    T("MENU или SETTINGS на пульте — Пункт управления. Удержание OK на иконке в Доке — убрать её.", 14,
                        Color.White.copy(0.65f), maxLines = 3)
                }
            }
        }
    }
}

@Composable
private fun SRow(title: String, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(0.09f))
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        T(title, 16)
        content()
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, onClick: () -> Unit) {
    FocusBox(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), base = Color.White.copy(0.09f)) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp), colorFilter = ColorFilter.tint(Color.White))
            Spacer(Modifier.width(12.dp))
            T(title, 16)
        }
    }
}
