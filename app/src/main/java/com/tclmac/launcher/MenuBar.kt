package com.tclmac.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun MenuBar(
    prefs: Prefs,
    onLaunchpad: () -> Unit,
    onSettings: () -> Unit,
    onControl: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val online = remember(now.time / 60000) { isOnline(ctx) }
    val dateFmt = remember(prefs.clock24) {
        SimpleDateFormat(if (prefs.clock24) "EEE d MMM" else "EEE d MMM", Locale("ru"))
    }
    val timeFmt = remember(prefs.clock24) {
        SimpleDateFormat(if (prefs.clock24) "HH:mm" else "h:mm a", Locale("ru"))
    }

    Row(
        modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Слева: только логотип TCL, крупнее, без тёмной полосы
        Image(
            painter = painterResource(R.drawable.tcl_logo),
            contentDescription = "TCL",
            modifier = Modifier.height(26.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.weight(1f))

        // Справа: стеклянная капсула как док
        Row(
            Modifier.glass(RoundedCornerShape(24.dp), prefs.glass).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BarItem("Launchpad", Icons.Rounded.Apps, onLaunchpad)
            BarItem("Настройки", Icons.Rounded.Settings, onSettings)
            BarItem("Пульт", Icons.Rounded.Tune, onControl)

            if (prefs.showWifi) {
                Image(
                    imageVector = Icons.Rounded.Wifi, contentDescription = null,
                    modifier = Modifier.padding(horizontal = 6.dp).size(20.dp),
                    colorFilter = ColorFilter.tint(Color.White.copy(if (online) 1f else 0.4f))
                )
            }
            if (prefs.showDate) {
                T(dateFmt.format(now), 14, Color.White.copy(0.85f), FontWeight.Medium,
                    modifier = Modifier.padding(start = 6.dp))
            }
            if (prefs.showClock) {
                T(timeFmt.format(now), 15, Color.White, FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp))
            }
        }
    }
}

@Composable
private fun BarItem(label: String, icon: ImageVector, onClick: () -> Unit) {
    FocusBox(onClick = onClick, shape = RoundedCornerShape(10.dp)) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(
                imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp),
                colorFilter = ColorFilter.tint(Color.White)
            )
            Spacer(Modifier.width(6.dp))
            T(label, 14)
        }
    }
}

@Composable
fun ClockWidget(prefs: Prefs, modifier: Modifier = Modifier) {
    val now by rememberNow()
    val t = remember(prefs.clock24) { SimpleDateFormat(if (prefs.clock24) "HH:mm" else "h:mm", Locale("ru")) }
    val d = remember { SimpleDateFormat("EEEE, d MMMM", Locale("ru")) }
    Column(modifier.glass(RoundedCornerShape(28.dp), prefs.glass).padding(horizontal = 28.dp, vertical = 18.dp)) {
        T(t.format(now), 64, Color.White, FontWeight.Light)
        T(d.format(now).replaceFirstChar { it.uppercase() }, 17, Color.White.copy(0.85f))
    }
}
