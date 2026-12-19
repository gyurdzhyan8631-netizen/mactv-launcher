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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
fun Launchpad(
    apps: List<AppEntry>,
    dockPkgs: List<String>,
    onClose: () -> Unit,
    onToggleDock: (String) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(apps.size) { delay(250); runCatching { first.requestFocus() } }

    Box(modifier.background(Color.Black.copy(0.35f))) {
        Column(Modifier.fillMaxSize()) {
            T(
                "Все приложения",
                24,
                Color.White,
                androidx.compose.ui.text.font.FontWeight.SemiBold,
                modifier = Modifier.padding(start = 70.dp, top = 34.dp, bottom = 8.dp)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 70.dp, end = 70.dp, top = 10.dp, bottom = 70.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(apps, key = { it.pkg }) { app ->
                    val isFirst = app.pkg == apps.firstOrNull()?.pkg
                    FocusBox(
                        onClick = { onClose(); onLaunch(app) },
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
                                Box(Modifier.size(5.dp).background(Color.White.copy(0.85f), RoundedCornerShape(50)))
                            }
                        }
                    }
                }
            }
        }
        T(
            "OK — открыть.  Удержание OK — добавить/убрать из Дока.  Назад — закрыть",
            13, Color.White.copy(0.72f), modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp)
        )
    }
}




