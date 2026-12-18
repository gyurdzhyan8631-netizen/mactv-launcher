package com.tclmac.launcher

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun Launchpad(
    apps: List<AppEntry>,
    dockPkgs: List<String>,
    onClose: () -> Unit,
    onToggleDock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val first = remember { FocusRequester() }
    LaunchedEffect(apps.size) { delay(250); runCatching { first.requestFocus() } }

    Box(modifier.background(Color.Black.copy(0.3f))) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 70.dp, end = 70.dp, top = 56.dp, bottom = 70.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(apps, key = { it.pkg }) { app ->
                val isFirst = app.pkg == apps.first().pkg
                FocusBox(
                    onClick = { onClose(); launchApp(ctx, app.pkg) },
                    onLongClick = { onToggleDock(app.pkg) },
                    modifier = Modifier.fillMaxWidth().then(if (isFirst) Modifier.focusRequester(first) else Modifier),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            bitmap = app.icon, contentDescription = null,
                            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(percent = 22))
                        )
                        Spacer(Modifier.height(8.dp))
                        T(app.label, 14, Color.White, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                        if (app.pkg in dockPkgs) {
                            Spacer(Modifier.height(3.dp))
                            Box(Modifier.size(5.dp).background(Color.White.copy(0.8f), RoundedCornerShape(50)))
                        }
                    }
                }
            }
        }
        T(
            "Удерживайте OK на иконке — добавить в Док или убрать из него.  Назад — закрыть",
            13, Color.White.copy(0.7f), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp)
        )
    }
}
