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
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
        if (keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SETTINGS) {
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
    // Рисуем в сетке 1280x720 dp независимо от плотности экрана ТВ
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
                { launchApp(ctx, a.pkg) },
                { toggleDock(a.pkg) }))
        }
    }
    val right = listOf(
        DockEntry("tune", "Пункт управления",
            { m -> SpecialIcon(Icons.Rounded.Tune, listOf(Color(0xFF8E8E93), Color(0xFF48484A)), m) },
            { ui.control = true })
    )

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
            if (prefs.widget) {
                ClockWidget(prefs, Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = 86.dp))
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
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 24.dp)
                )
            }
        }

        AnimatedVisibility(ui.launchpad, enter = fadeIn() + scaleIn(initialScale = 1.08f), exit = fadeOut() + scaleOut(targetScale = 1.08f)) {
            Launchpad(apps, dockPkgs, onClose = { ui.launchpad = false }, onToggleDock = { toggleDock(it) }, modifier = Modifier.fillMaxSize())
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


