package com.tclmac.launcher

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class UiState {
    var launchpad by mutableStateOf(false)
    var control by mutableStateOf(false)
    var settings by mutableStateOf(false)
    val anyOpen get() = launchpad || control || settings
    fun closeAll() { launchpad = false; control = false; settings = false }
}

class MainActivity : ComponentActivity() {
    lateinit var prefs: Prefs
    val ui = UiState()
    var tick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        setContent { LauncherRoot(this) }
    }

    override fun onResume() {
        super.onResume()
        tick++
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        ui.closeAll() // кнопка Home
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SETTINGS || keyCode == KeyEvent.KEYCODE_INFO) {
            val open = !ui.control
            ui.closeAll()
            ui.control = open
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
fun LauncherRoot(act: MainActivity) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val dens = Density(constraints.maxWidth / 1280f, 1f)
        CompositionLocalProvider(LocalDensity provides dens) {
            LauncherScreen(act)
        }
    }
}

@Composable
fun LauncherScreen(act: MainActivity) {
    val ctx = LocalContext.current
    val prefs = act.prefs
    val ui = act.ui

    var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
    LaunchedEffect(act.tick) { apps = withContext(Dispatchers.Default) { loadApps(ctx) } }

    val defaults = remember(apps) { defaultDock(apps) }
    val dockPkgs = prefs.dock ?: defaults
    val appMap = remember(apps) { apps.associateBy { it.pkg } }

    fun launch(pkg: String) { prefs.pushRecent(pkg); launchApp(ctx, pkg) }
    fun toggleDock(pkg: String) {
        prefs.saveDock(if (pkg in dockPkgs) dockPkgs - pkg else dockPkgs + pkg)
    }

    val dockFocus = remember { FocusRequester() }
    val anyOpen = ui.anyOpen
    LaunchedEffect(anyOpen, apps.size) {
        if (!anyOpen) {
            delay(250)
            runCatching { dockFocus.requestFocus() }
        }
    }

    BackHandler { if (ui.anyOpen) ui.closeAll() }

    val blurTarget = when {
        ui.launchpad || ui.settings -> 28.dp
        ui.control -> 12.dp
        else -> 0.dp
    }
    val blurDp by animateDpAsState(blurTarget, label = "blur")

    val left = buildList {
        add(DockEntry("launchpad", "Launchpad",
            { m -> SpecialIcon(Icons.Rounded.Apps, listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)), m) },
            { ui.launchpad = true }))
        dockPkgs.mapNotNull { appMap[it] }.forEach { a ->
            add(DockEntry(a.pkg, a.label,
                { m -> Image(bitmap = a.icon, contentDescription = null, modifier = m.clip(RoundedCornerShape(percent = 22))) },
                { launch(a.pkg) },
                { toggleDock(a.pkg) }))
        }
    }
    val right = listOf(
        DockEntry("settings", "Настройки",
            { m -> SpecialIcon(Icons.Rounded.Settings, listOf(Color(0xFF5AC8FA), Color(0xFF007AFF)), m) },
            { ui.settings = true }),
        DockEntry("tune", "Пункт управления",
            { m -> SpecialIcon(Icons.Rounded.Tune, listOf(Color(0xFF8E8E93), Color(0xFF48484A)), m) },
            { ui.control = true })
    )

    val recents = prefs.recents.mapNotNull { appMap[it] }.take(6)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().blur(blurDp).focusProperties { canFocus = !anyOpen }) {
            Wallpaper(prefs.wallpaper)
            MenuBar(
                prefs,
                onLaunchpad = { ui.launchpad = true },
                onSettings = { ui.settings = true },
                onControl = { ui.control = true },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            Column(Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = 86.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (prefs.widget) {
                    ClockWidget(prefs)
                }
                if (prefs.showQuickCard) {
                    QuickActionsCard(prefs, onSettings = { ui.settings = true }, onControl = { ui.control = true })
                }
                if (prefs.showNetCard) {
                    NetworkCard(prefs)
                }
            }

            if (recents.isNotEmpty()) {
                RecentsRow(
                    apps = recents,
                    prefs = prefs,
                    onOpen = { launch(it.pkg) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 136.dp)
                )
            }

            Dock(left, right, prefs, dockFocus, Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp))
        }

        AnimatedVisibility(
            ui.control,
            enter = fadeIn() + slideInVertically { -it / 3 },
            exit = fadeOut() + slideOutVertically { -it / 3 }
        ) {
            Box(Modifier.fillMaxSize()) {
                ControlCenter(
                    prefs,
                    onClose = { ui.control = false },
                    onLauncherSettings = { ui.settings = true },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 92.dp, end = 24.dp)
                )
            }
        }

        AnimatedVisibility(ui.launchpad, enter = fadeIn() + scaleIn(initialScale = 1.08f), exit = fadeOut() + scaleOut(targetScale = 1.08f)) {
            Launchpad(apps, dockPkgs, onClose = { ui.launchpad = false }, onToggleDock = { toggleDock(it) }, onLaunch = { launch(it.pkg) }, modifier = Modifier.fillMaxSize())
        }

        AnimatedVisibility(ui.settings, enter = fadeIn() + scaleIn(initialScale = 0.92f), exit = fadeOut() + scaleOut(targetScale = 0.92f)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SettingsWindow(
                    prefs,
                    onClose = { ui.settings = false },
                    onOpenLaunchpad = { ui.settings = false; ui.launchpad = true }
                )
            }
        }
    }
}

@Composable
private fun QuickActionsCard(prefs: Prefs, onSettings: () -> Unit, onControl: () -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier.glass(RoundedCornerShape(22.dp), prefs.glass).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        QuickChip("Настройки", Icons.Rounded.Settings) { onSettings() }
        QuickChip("Пульт", Icons.Rounded.Tune) { onControl() }
        QuickChip("Питание", Icons.Rounded.PowerSettingsNew) { openSettings(ctx, "android.settings.ACTION_POWER_MENU") }
    }
}

@Composable
private fun QuickChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    FocusBox(onClick = onClick, shape = RoundedCornerShape(14.dp), base = Color.White.copy(0.10f)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(icon, null, Modifier.size(16.dp), colorFilter = ColorFilter.tint(Color.White))
            Spacer(Modifier.width(8.dp))
            T(label, 13, Color.White, FontWeight.Medium)
        }
    }
}

@Composable
private fun NetworkCard(prefs: Prefs) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val net = remember(now.time / 15000) { networkLabel(ctx) }
    val vpn = remember(now.time / 15000) { isVpnActive(ctx) }
    val online = remember(now.time / 15000) { isOnline(ctx) }
    Row(
        Modifier.widthIn(min = 280.dp).glass(RoundedCornerShape(22.dp), prefs.glass).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(10.dp).background(
                when {
                    vpn -> Color(0xFF34D399)
                    online -> Color(0xFF7DD3FC)
                    else -> Color(0xFFFF6B6B)
                }, RoundedCornerShape(50)
            )
        )
        Spacer(Modifier.width(10.dp))
        Column {
            T(if (vpn) "Защита активна" else "Сеть", 13, Color.White.copy(0.72f))
            T(net, 16, if (vpn) Color(0xFFB9F6CA) else Color.White, FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RecentsRow(apps: List<AppEntry>, prefs: Prefs, onOpen: (AppEntry) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.glass(RoundedCornerShape(24.dp), prefs.glass).padding(horizontal = 16.dp, vertical = 12.dp)) {
        T("Недавние", 13, Color.White.copy(0.75f), FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            apps.forEach { app ->
                FocusBox(onClick = { onOpen(app) }, shape = RoundedCornerShape(16.dp), base = Color.White.copy(0.08f)) {
                    Column(Modifier.width(96.dp).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(percent = 22)))
                        Spacer(Modifier.height(6.dp))
                        T(app.label, 11, Color.White, align = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}


