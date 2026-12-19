package com.tclmac.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
    val online = remember(now.time / 15000) { isOnline(ctx) }
    val vpn = remember(now.time / 15000) { isVpnActive(ctx) }
    val dateFmt = remember { SimpleDateFormat("EEE d MMM", Locale("ru")) }
    val timeFmt = remember(prefs.clock24) {
        SimpleDateFormat(if (prefs.clock24) "HH:mm" else "h:mm a", Locale("ru"))
    }

    Row(
        modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(R.drawable.tcl_logo),
            contentDescription = "TCL",
            modifier = Modifier.height(30.dp),
            contentScale = ContentScale.Fit
        )
        Spacer(Modifier.weight(1f))

        Row(
            Modifier.glass(RoundedCornerShape(26.dp), prefs.glass).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BarItem("Launchpad", Icons.Rounded.Apps, onLaunchpad)
            BarItem("Настройки", Icons.Rounded.Settings, onSettings)
            BarItem("Пульт", Icons.Rounded.Tune, onControl)

            if (prefs.showVpn && vpn) {
                val pulse by rememberInfiniteTransition(label = "vpn").animateFloat(
                    initialValue = 0.35f, targetValue = 0.95f,
                    animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "p"
                )
                Row(
                    Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        .drawBehind {
                            drawRoundRect(
                                color = Color(0xFF34D399).copy(alpha = pulse * 0.25f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2, size.height / 2)
                            )
                        }
                        .background(Color(0xFF1DB954).copy(0.22f), RoundedCornerShape(50))
                        .border(1.dp, Color(0xFF34D399).copy(0.45f + pulse * 0.4f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).background(Color(0xFF5CFFB0).copy(alpha = 0.7f + pulse * 0.3f), CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Image(
                        imageVector = Icons.Rounded.VpnKey, contentDescription = null,
                        modifier = Modifier.size(16.dp), colorFilter = ColorFilter.tint(Color(0xFF7CFFB2))
                    )
                    Spacer(Modifier.width(5.dp))
                    T("VPN", 13, Color(0xFFB9F6CA), FontWeight.SemiBold)
                }
            }

            if (prefs.showWifi) {
                val wifiColor = when {
                    vpn -> Color(0xFF7CFFB2)
                    online -> Color.White
                    else -> Color.White.copy(0.4f)
                }
                Image(
                    imageVector = Icons.Rounded.Wifi, contentDescription = null,
                    modifier = Modifier.padding(horizontal = 6.dp).size(20.dp),
                    colorFilter = ColorFilter.tint(wifiColor)
                )
            }
            if (prefs.showDate) {
                T(dateFmt.format(now), 14, Color.White.copy(0.85f), FontWeight.Medium, modifier = Modifier.padding(start = 6.dp))
            }
            if (prefs.showClock) {
                T(timeFmt.format(now), 15, Color.White, FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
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
    val ctx = LocalContext.current
    val t = remember(prefs.clock24) { SimpleDateFormat(if (prefs.clock24) "HH:mm" else "h:mm", Locale("ru")) }
    val d = remember { SimpleDateFormat("EEEE, d MMMM", Locale("ru")) }
    val net = remember(now.time / 15000) { networkLabel(ctx) }
    val vpn = remember(now.time / 15000) { isVpnActive(ctx) }
    val online = remember(now.time / 15000) { isOnline(ctx) }
    Column(modifier.glass(RoundedCornerShape(28.dp), prefs.glass).padding(horizontal = 28.dp, vertical = 18.dp)) {
        T(t.format(now), 64, Color.White, FontWeight.Light)
        T(d.format(now).replaceFirstChar { it.uppercase() }, 17, Color.White.copy(0.85f))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(8.dp).background(
                    when {
                        vpn -> Color(0xFF34D399)
                        online -> Color(0xFF7DD3FC)
                        else -> Color(0xFFFF6B6B)
                    }, CircleShape
                )
            )
            Spacer(Modifier.width(8.dp))
            T(net, 13, if (vpn) Color(0xFFB9F6CA) else Color.White.copy(0.75f), FontWeight.Medium)
        }
    }
}






