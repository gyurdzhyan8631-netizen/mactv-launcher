package com.tclmac.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
    var lensX by mutableStateOf(640f)
    var lensY by mutableStateOf(360f)
    var lensHeld by mutableStateOf(false)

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
        ui.closeAll() // Вернулись на Главный экран
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (prefs.lens && !ui.anyOpen) {
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> {
                    val step = if (event?.isShiftPressed == true) 80f else 40f
                    val dx = when (keyCode) { KeyEvent.KEYCODE_DPAD_LEFT -> -step; KeyEvent.KEYCODE_DPAD_RIGHT -> step; else -> 0f }
                    val dy = when (keyCode) { KeyEvent.KEYCODE_DPAD_UP -> -step; KeyEvent.KEYCODE_DPAD_DOWN -> step; else -> 0f }
                    val (nx, ny) = keptLens(lensX, lensY, lensX + dx, lensY + dy)
                    lensX = nx; lensY = ny
                    return true
                }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    lensHeld = event?.action != KeyEvent.ACTION_UP
                    return true
                }
                KeyEvent.KEYCODE_BACK -> {
                    prefs.saveLens(false)
                    return true
                }
            }
        }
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

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* no-op: LiveSky falls back gracefully */ }

    LaunchedEffect(prefs.liveSky) {
        if (prefs.liveSky) {
            val fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!fine && !coarse) {
                runCatching {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            }
        }
    }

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
    LaunchedEffect(anyOpen, apps.size, prefs.lens) {
        if (!anyOpen) {
            delay(250)
            if (prefs.lens) act.lensHeld = false
            else runCatching { dockFocus.requestFocus() }
        }
    }

    val wall: @Composable (Modifier) -> Unit = { m ->
        if (prefs.liveSky) LiveSkyWallpaper(prefs, m) else Wallpaper(prefs.wallpaper, m)
    }

    BackHandler { if (ui.anyOpen) ui.closeAll() }

    val blurTarget = when {
        ui.launchpad || ui.settings -> 28.dp
        ui.control -> 12.dp
        else -> 0.dp
    }
    val blurDp by animateDpAsState(blurTarget, tween(300), label = "blur")

    val left = buildList {
        add(DockEntry("launchpad", "Launchpad",
            { m -> SpecialIcon(Ic.grid, listOf(Color(0xFFFF9F0A), Color(0xFFFF375F)), m) },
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
            { m -> SpecialIcon(Ic.settings, listOf(Color(0xFF5AC8FA), Color(0xFF007AFF)), m) },
            { ui.settings = true }),
        DockEntry("tune", "Пункт управления",
            { m -> SpecialIcon(Ic.tune, listOf(Color(0xFF8E8E93), Color(0xFF48484A)), m) },
            { ui.control = true })
    )

    val recents = prefs.recents.mapNotNull { appMap[it] }.take(6)

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().blur(blurDp).focusProperties { canFocus = !anyOpen }) {
            wall(Modifier.fillMaxSize())
            MenuBar(prefs, modifier = Modifier.align(Alignment.TopCenter))

            // Виджет часов можно отключить в настройках
            if (prefs.widget) {
                ClockWidget(prefs, Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = 86.dp))
            }

            if (recents.isNotEmpty()) {
                RecentsRow(
                    apps = recents,
                    prefs = prefs,
                    onOpen = { launch(it.pkg) },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 152.dp)
                )
            }

            Dock(left, right, prefs, dockFocus, Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp))
        }

        // Стеклянная линза в стиле glisse: поверх обоев, но не перехватывает фокус у панелей
        if (prefs.lens && !anyOpen) {
            GlassLens(
                wall = wall,
                x = act.lensX,
                y = act.lensY,
                held = act.lensHeld,
                modifier = Modifier.fillMaxSize()
            )
        }

        AnimatedVisibility(
            ui.control,
            enter = fadeIn(tween(260)) + slideInVertically(tween(320)) { -it / 4 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(240)) { -it / 4 }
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

        AnimatedVisibility(
            ui.launchpad,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(300)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(220))
        ) {
            Launchpad(apps, dockPkgs, onClose = { ui.launchpad = false }, onToggleDock = { toggleDock(it) }, onLaunch = { launch(it.pkg) }, modifier = Modifier.fillMaxSize())
        }

        AnimatedVisibility(
            ui.settings,
            enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.92f, animationSpec = tween(300)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(220))
        ) {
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
                        T(app.label, 11, Color.White, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
