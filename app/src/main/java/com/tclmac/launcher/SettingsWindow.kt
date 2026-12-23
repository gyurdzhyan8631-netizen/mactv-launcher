package com.tclmac.launcher

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.Crossfade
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun SettingsWindow(prefs: Prefs, onClose: () -> Unit, onOpenLaunchpad: () -> Unit = {}, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    var section by remember { mutableIntStateOf(0) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(250); runCatching { first.requestFocus() } }
    val wifiOn = isWifi(ctx)
    val vpnOn = isVpnActive(ctx)
    val items = listOf(
        SettingsMenuItem("personalization", "Персонализация", Ic.sun),
        SettingsMenuItem("wall", "Обои", Ic.image),
        SettingsMenuItem("weather_test", "Проверка погоды", Ic.cloud,
            badge = if (SkyTest.selectedKey.isNotEmpty()) "ТЕСТ" else null),
        SettingsMenuItem("status", "Строка состояния", Ic.layers),
        SettingsMenuItem("home", "Главный экран", Ic.home,
            children = listOf("Очистить недавние", "Лаунчер по умолчанию")),
        SettingsMenuItem("update", "Обновление", Ic.update),
        SettingsMenuItem("wifi", "Wi-Fi", Ic.wifi, group = "СИСТЕМА", badge = if (wifiOn) "ON" else null),
        SettingsMenuItem("vpn", "VPN", Ic.vpn, group = "СИСТЕМА", dot = vpnOn),
        SettingsMenuItem("bluetooth", "Bluetooth", Ic.bluetooth, group = "СИСТЕМА"),
        SettingsMenuItem("icons", "Иконки", Ic.grid, group = "СИСТЕМА",
            children = listOf("Переключить увеличение", "Сбросить Док", "Открыть Launchpad")),
        SettingsMenuItem("about", "О лаунчере", Ic.info, group = "СИСТЕМА")
    )

    fun subAction(name: String) {
        when (name) {
            "Очистить недавние" -> prefs.clearRecents()
            "Лаунчер по умолчанию" -> requestDefaultLauncher(ctx)
            "Переключить увеличение" -> prefs.saveMagnify(!prefs.magnify)
            "Сбросить Док" -> prefs.saveDock(null)
            "Открыть Launchpad" -> { onClose(); onOpenLaunchpad() }
        }
    }

    Row(modifier.size(920.dp, 520.dp).glass(RoundedCornerShape(24.dp), prefs.glass + 0.04f)) {
        SettingsMenu(
            items = items,
            selected = section,
            onSelect = { section = it },
            onClose = onClose,
            onSubAction = ::subAction,
            prefs = prefs,
            firstFocus = first
        )
        Column(Modifier.weight(1f).fillMaxHeight().padding(28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T(items[section].title, 26, Color.White, FontWeight.Bold)
            Crossfade(targetState = section, label = "settingsContent") { s ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (items[s].id) {
                        "personalization" -> { // Персонализация
                            SRow("Акцентный цвет") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Accents.forEachIndexed { i, a ->
                                        FocusBox(onClick = { prefs.saveAccent(i) }, shape = CircleShape, highlight = false) { f ->
                                            Box(
                                                Modifier.padding(2.dp).size(28.dp).background(a.color, CircleShape)
                                                    .then(if (f || prefs.accent == i) Modifier.border(2.dp, Color.White, CircleShape) else Modifier)
                                            )
                                        }
                                    }
                                }
                            }
                            SRow("Прозрачность стекла") {
                                GlassSlider((prefs.glass - 0.06f) / 0.28f, { prefs.saveGlass(0.06f + it * 0.28f) }, Modifier.width(220.dp))
                            }
                            SRow("Увеличение иконок в доке") { GlassSwitch(prefs.magnify) { prefs.saveMagnify(it) } }
                            T("Обои выбираются в отдельном разделе «Обои».", 13, Color.White.copy(0.65f), maxLines = 2)
                        }
                        "wall" -> { // Обои
                            SRow("Живое небо (GPS + погода)") { GlassSwitch(prefs.liveSky) { prefs.saveLiveSky(it) } }
                            SRow("Учитывать погоду") { GlassSwitch(prefs.weatherEnabled) { prefs.saveWeatherEnabled(it) } }
                            if (prefs.liveSky) {
                                T("Фон меняется по времени суток, положению солнца и погоде (Open-Meteo). При отказе в GPS используется локальное время.", 13, Color.White.copy(0.65f), maxLines = 3)
                            } else {
                                SRow("Обои") {
                                    T(Walls.getOrNull(prefs.wallpaper)?.name ?: "-", 15, accentFor(prefs), FontWeight.SemiBold)
                                }
                                Crossfade(targetState = prefs.wallpaper, label = "wallpaperPreview") { i ->
                                    Wallpaper(i, Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(18.dp)))
                                }
                                SRow("Выбор") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Walls.indices.forEach { i ->
                                            FocusBox(onClick = { prefs.saveWallpaper(i) }, shape = RoundedCornerShape(10.dp), highlight = false) { f ->
                                                val sel = prefs.wallpaper == i
                                                Box(
                                                    Modifier.padding(3.dp).size(86.dp, 54.dp).clip(RoundedCornerShape(8.dp))
                                                        .then(
                                                            if (f) Modifier.border(2.dp, Color.White, RoundedCornerShape(8.dp))
                                                            else if (sel) Modifier.border(2.dp, accentFor(prefs), RoundedCornerShape(8.dp))
                                                            else Modifier
                                                        )
                                                ) { Wallpaper(i, Modifier.fillMaxSize()) }
                                            }
                                        }
                                    }
                                }
                                T("Нажмите OK на превью - фон применится сразу. Включите \"Живое небо\" для автоматического фона.", 13, Color.White.copy(0.65f), maxLines = 2)
                            }
                        }
                        "weather_test" -> { // Проверка всех погодных режимов
                            val active = SkyTest.active()
                            T(
                                if (active == null) "Авто: реальная погода" else "Активно: «${active.label}»",
                                17, accentFor(prefs), FontWeight.SemiBold
                            )
                            T(
                                if (active == null)
                                    "Выберите погоду ниже, чтобы проверить все эффекты. Закройте окно (Назад), чтобы увидеть фон целиком."
                                else
                                    "Закройте настройки (Назад), чтобы посмотреть «${active.label}» на полном экране. Нажмите «Авто» для возврата к реальной погоде.",
                                13, Color.White.copy(0.68f), maxLines = 2
                            )
                            ActionRow(Icons.Rounded.Refresh, "Авто — реальная погода") { SkyTest.select("") }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SkyTest.presets.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { p ->
                                            val on = active?.key == p.key
                                            FocusBox(
                                                onClick = { SkyTest.select(p.key) },
                                                modifier = Modifier.weight(1f).height(38.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                base = if (on) accentFor(prefs).copy(0.45f) else Color.White.copy(0.09f)
                                            ) { f ->
                                                Box(
                                                    Modifier.fillMaxSize().padding(horizontal = 14.dp),
                                                    contentAlignment = Alignment.CenterStart
                                                ) {
                                                    T(
                                                        p.label, 14,
                                                        if (on || f) Color.White else Color.White.copy(0.82f),
                                                        if (on) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            T("Если в каком-то режиме заметите ошибку — напишите название и что не так, исправлю.", 12, Color.White.copy(0.58f), maxLines = 2)
                        }
                        "status" -> { // Строка состояния
                            SRow("Показывать Wi-Fi") { GlassSwitch(prefs.showWifi) { prefs.saveShowWifi(it) } }
                            SRow("Показывать VPN") { GlassSwitch(prefs.showVpn) { prefs.saveShowVpn(it) } }
                            SRow("Показывать 5G") { GlassSwitch(prefs.showCell) { prefs.saveShowCell(it) } }
                            SRow("Формат 24 часа") { GlassSwitch(prefs.clock24) { prefs.saveClock24(it) } }
                            T("В верхней капсуле только VPN, Wi-Fi и 5G. Launchpad и настройки — в доке, пункт управления — по MENU/SETTINGS.", 13, Color.White.copy(0.65f), maxLines = 3)
                        }
                        "home" -> { // Главный экран
                            val isDef = isDefaultLauncher(ctx)
                            SRow("Статус лаунчера") { T(if (isDef) "Выбран по умолчанию" else "Не выбран", 15, if (isDef) Color(0xFFB9F6CA) else Color(0xFFFFD08A), FontWeight.Medium) }
                            SRow("Виджет часов на столе") { GlassSwitch(prefs.widget) { prefs.saveWidget(it) } }
                            SRow("Размер иконок в доке") {
                                GlassSlider((prefs.dockSize - 48) / 40f, { prefs.saveDockSize(48 + (it * 40).toInt()) }, Modifier.width(220.dp))
                            }
                            ActionRow(Icons.Rounded.Dock, "Сбросить Док по умолчанию") { prefs.saveDock(null) }
                            ActionRow(Icons.Rounded.DeleteOutline, "Очистить недавние приложения") { prefs.clearRecents() }
                            ActionRow(Icons.Rounded.Home, "Выбрать лаунчер по умолчанию") { requestDefaultLauncher(ctx) }
                        }
                        "update" -> { // Обновление
                            val ver = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0" }
                            SRow("Текущая версия") { T(ver, 16, Color.White.copy(0.85f)) }
                            ActionRow(Icons.Rounded.SystemUpdate, "Открыть Google Play / обновления") { openSettings(ctx, "android.settings.SYSTEM_UPDATE_SETTINGS") }
                            ActionRow(Icons.Rounded.Info, "Об устройстве") { openSettings(ctx, Settings.ACTION_DEVICE_INFO_SETTINGS) }
                            T("Новые версии лаунчера выходят в Releases на GitHub. Обновление ставится поверх после удаления старой версии (подпись debug).", 13, Color.White.copy(0.65f), maxLines = 3)
                        }
                        "wifi" -> { // Wi-Fi
                            SRow("Статус") { T(if (isWifi(ctx)) "Подключено по Wi-Fi" else if (isOnline(ctx)) "Сеть есть" else "Нет сети", 15, Color.White.copy(0.85f)) }
                            ActionRow(Icons.Rounded.Wifi, "Настройки Wi-Fi") { openSettings(ctx, Settings.ACTION_WIFI_SETTINGS) }
                            ActionRow(Icons.Rounded.Public, "Настройки сети") { openSettings(ctx, Settings.ACTION_WIRELESS_SETTINGS) }
                        }
                        "vpn" -> { // VPN
                            val vpn = isVpnActive(ctx)
                            SRow("Статус VPN") { T(if (vpn) "Подключён (защита активна)" else "Не подключён", 15, if (vpn) Color(0xFFB9F6CA) else Color.White.copy(0.85f), FontWeight.Medium) }
                            ActionRow(Icons.Rounded.VpnKey, "Настройки VPN") { openSettings(ctx, "android.settings.VPN_SETTINGS") }
                            ActionRow(Icons.Rounded.Public, "Сеть и интернет") { openSettings(ctx, Settings.ACTION_WIRELESS_SETTINGS) }
                            T("Когда VPN активен, в верхней капсуле горит зелёная метка VPN и индикатор сети становится зелёным.", 13, Color.White.copy(0.65f), maxLines = 3)
                        }
                        "bluetooth" -> { // Bluetooth
                            ActionRow(Icons.Rounded.Bluetooth, "Настройки Bluetooth") { openSettings(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
                            ActionRow(Icons.Rounded.SettingsRemote, "Пульты и аксессуары") { openSettings(ctx, Settings.ACTION_BLUETOOTH_SETTINGS) }
                            T("Здесь можно подключить пульт, наушники, колонку или геймпад.", 13, Color.White.copy(0.65f), maxLines = 3)
                        }
                        "icons" -> { // Иконки
                            SRow("Размер иконок в доке") {
                                GlassSlider((prefs.dockSize - 48) / 40f, { prefs.saveDockSize(48 + (it * 40).toInt()) }, Modifier.width(220.dp))
                            }
                            SRow("Увеличение при наведении") { GlassSwitch(prefs.magnify) { prefs.saveMagnify(it) } }
                            ActionRow(Icons.Rounded.Apps, "Открыть Launchpad (все приложения)") { onClose(); onOpenLaunchpad() }
                            T("Удерживайте OK на иконке в Доке — убрать. Удерживайте OK в Launchpad — добавить в Док.", 13, Color.White.copy(0.65f), maxLines = 3)
                        }
                        else -> { // О лаунчере (id == "about")
                            val ver = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "1.0" }
                            SRow("Версия") { T(ver, 16, Color.White.copy(0.8f)) }
                            SRow("Устройство") { T(Build.MODEL ?: "TV", 16, Color.White.copy(0.8f)) }
                            SRow("Android") { T(Build.VERSION.RELEASE ?: "", 16, Color.White.copy(0.8f)) }
                            T("MENU или SETTINGS на пульте — Пункт управления. Удержание OK на иконке в Доке — убрать её.", 14, Color.White.copy(0.65f), maxLines = 3)
                        }
                    }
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
