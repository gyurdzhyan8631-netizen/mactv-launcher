package com.tclmac.launcher

import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun ControlCenter(prefs: Prefs, onClose: () -> Unit, onLauncherSettings: () -> Unit, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var vol by remember { mutableFloatStateOf(am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol) }
    val wifi = remember { isWifi(ctx) }
    val online = remember { isOnline(ctx) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(200); runCatching { first.requestFocus() } }

    fun go(action: String) { onClose(); openSettings(ctx, action) }

    Column(
        modifier.width(410.dp).glass(RoundedCornerShape(30.dp), prefs.glass + 0.06f).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Rounded.Wifi, "Wi-Fi", if (wifi) "Подключено" else "Не подключено", wifi,
                { go(Settings.ACTION_WIFI_SETTINGS) }, Modifier.focusRequester(first))
            Tile(Icons.Rounded.Bluetooth, "Bluetooth", "Устройства", false, { go(Settings.ACTION_BLUETOOTH_SETTINGS) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Rounded.Public, "Сеть", if (online) "Онлайн" else "Нет интернета", online,
                { go(Settings.ACTION_WIRELESS_SETTINGS) })
            Tile(Icons.Rounded.Tv, "Экран", "Изображение", false, { go(Settings.ACTION_DISPLAY_SETTINGS) })
        }
        Row(
            Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), 0.1f).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                imageVector = if (vol <= 0.01f) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                contentDescription = null, modifier = Modifier.size(22.dp), colorFilter = ColorFilter.tint(Color.White)
            )
            Spacer(Modifier.width(12.dp))
            GlassSlider(
                value = vol,
                onChange = {
                    vol = it
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).toInt(), 0)
                },
                modifier = Modifier.weight(1f), step = 1f / maxVol
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Tile(Icons.Rounded.Settings, "Все настройки", "Android", false, { go(Settings.ACTION_SETTINGS) })
            Tile(Icons.Rounded.Palette, "Лаунчер", "Оформление, Док", false, { onClose(); onLauncherSettings() })
        }
    }
}

@Composable
private fun RowScope.Tile(
    icon: ImageVector, title: String, sub: String, active: Boolean,
    onClick: () -> Unit, modifier: Modifier = Modifier
) {
    FocusBox(
        onClick = onClick,
        modifier = modifier.weight(1f).height(72.dp),
        shape = RoundedCornerShape(22.dp),
        base = Color.White.copy(0.14f)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(38.dp).background(if (active) Accent else Color.White.copy(0.22f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    imageVector = icon, contentDescription = null, modifier = Modifier.size(21.dp),
                    colorFilter = ColorFilter.tint(Color.White)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                T(title, 15, Color.White, FontWeight.SemiBold)
                T(sub, 12, Color.White.copy(0.7f))
            }
        }
    }
}
