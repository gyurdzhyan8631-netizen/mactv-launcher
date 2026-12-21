package com.tclmac.launcher

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
    val online = remember(now.time / 15000) { isOnline(ctx) }
    val vpn = remember(now.time / 15000) { isVpnActive(ctx) }
    val cell = remember(now.time / 15000) { isCellular(ctx) }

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

        // Верхняя капсула: только VPN, Wi-Fi и 5G. Остальные кнопки перенесены в док.
        Row(
            Modifier.glass(RoundedCornerShape(26.dp), prefs.glass).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (prefs.showVpn) {
                val pulse by rememberInfiniteTransition(label = "vpn").animateFloat(
                    initialValue = 0.35f, targetValue = 0.95f,
                    animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "p"
                )
                val level = if (vpn) pulse else 0f
                val signal = if (vpn) Color(0xFF34D399) else Color.White.copy(0.45f)
                Row(
                    Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        .drawBehind {
                            drawRoundRect(
                                color = signal.copy(alpha = 0.18f + level * 0.18f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2, size.height / 2)
                            )
                        }
                        .background(
                            if (vpn) Color(0xFF1DB954).copy(0.22f) else Color.White.copy(0.08f),
                            RoundedCornerShape(50)
                        )
                        .border(
                            1.dp,
                            if (vpn) Color(0xFF34D399).copy(0.45f + level * 0.4f) else Color.White.copy(0.22f),
                            RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).background(signal.copy(alpha = 0.6f + level * 0.35f), CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Image(
                        imageVector = Icons.Rounded.VpnKey, contentDescription = null,
                        modifier = Modifier.size(16.dp), colorFilter = ColorFilter.tint(signal)
                    )
                    Spacer(Modifier.width(5.dp))
                    T("VPN", 13, signal, FontWeight.SemiBold)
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

            if (prefs.showCell) {
                T(
                    "5G",
                    14,
                    if (cell) Color.White else Color.White.copy(0.4f),
                    FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

/** Крупные часы на главном экране. Под часами больше нет карточек. */
@Composable
fun ClockWidget(prefs: Prefs, modifier: Modifier = Modifier) {
    val now by rememberNow()
    val t = remember(prefs.clock24) { SimpleDateFormat(if (prefs.clock24) "HH:mm" else "h:mm", Locale("ru")) }
    val d = remember { SimpleDateFormat("EEEE, d MMMM", Locale("ru")) }
    Column(modifier.glass(RoundedCornerShape(28.dp), prefs.glass).padding(horizontal = 32.dp, vertical = 22.dp)) {
        T(t.format(now), 104, Color.White, FontWeight.Light)
        T(d.format(now).replaceFirstChar { it.uppercase() }, 20, Color.White.copy(0.85f))
    }
}
