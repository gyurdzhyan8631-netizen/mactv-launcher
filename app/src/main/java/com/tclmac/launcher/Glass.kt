package com.tclmac.launcher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val Accent = Color(0xFF0A84FF)
val TclRed = Color(0xFFE4002B)
val VpnGreen = Color(0xFF34D399)

data class AccentTheme(val name: String, val color: Color)
val Accents = listOf(
    AccentTheme("Синий", Color(0xFF0A84FF)),
    AccentTheme("Фиолетовый", Color(0xFF8B5CF6)),
    AccentTheme("Бирюзовый", Color(0xFF2DD4BF)),
    AccentTheme("Зелёный", Color(0xFF34C759)),
    AccentTheme("Оранжевый", Color(0xFFFF9F0A)),
    AccentTheme("Красный TCL", Color(0xFFE4002B)),
    AccentTheme("Лайм", LensAccent)
)

fun accentFor(prefs: Prefs): Color = Accents.getOrNull(prefs.accent)?.color ?: Accent

/** "Жидкое стекло": тонировка + вертикальный градиент + зеркальная кромка + тень. */
fun Modifier.glass(shape: Shape, alpha: Float = 0.18f): Modifier = this
    .shadow(22.dp, shape, clip = false, ambientColor = Color.Black.copy(0.35f), spotColor = Color.Black.copy(0.35f))
    .clip(shape)
    .background(Color.Black.copy(0.14f))
    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha + 0.14f), Color.White.copy(alpha * 0.5f))))
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(0.85f), Color.White.copy(0.08f), Color.White.copy(0.5f))),
        shape
    )

class Blob(val x: Float, val y: Float, val r: Float, val c: Color)
class Wall(val name: String, val base: List<Color>, val blobs: List<Blob>)

val Walls = listOf(
    Wall("Сонома", listOf(Color(0xFF241B4B), Color(0xFF5B2A86)),
        listOf(Blob(.15f, .2f, .55f, Color(0xFFFF6B9A)), Blob(.85f, .25f, .5f, Color(0xFFFFA24C)), Blob(.55f, .95f, .6f, Color(0xFF3F6BFF)))),
    Wall("Вентура", listOf(Color(0xFF2B0F3F), Color(0xFF7A1F5C)),
        listOf(Blob(.2f, .8f, .55f, Color(0xFFFF7A45)), Blob(.8f, .2f, .5f, Color(0xFFFF3D81)), Blob(.5f, .5f, .45f, Color(0xFF6A2BD9)))),
    Wall("Монтерей", listOf(Color(0xFF1A1F5C), Color(0xFF3E2C9C)),
        listOf(Blob(.25f, .3f, .55f, Color(0xFF8E5BFF)), Blob(.8f, .8f, .5f, Color(0xFFFF5EA8)), Blob(.7f, .1f, .45f, Color(0xFF4C8DFF)))),
    Wall("Биг Сур", listOf(Color(0xFF0B2A5B), Color(0xFF1A6FD0)),
        listOf(Blob(.2f, .2f, .5f, Color(0xFF7AD0FF)), Blob(.8f, .7f, .55f, Color(0xFFFF7FA5)), Blob(.4f, .95f, .5f, Color(0xFF6B4BFF)))),
    Wall("Секвойя", listOf(Color(0xFF07211F), Color(0xFF0F4C46)),
        listOf(Blob(.3f, .3f, .55f, Color(0xFF2FBF9B)), Blob(.85f, .8f, .5f, Color(0xFF1E6F8F)), Blob(.6f, .1f, .45f, Color(0xFF7DE0B0))))
)

@Composable
fun Wallpaper(index: Int, modifier: Modifier = Modifier.fillMaxSize()) {
    val w = Walls[index.coerceIn(Walls.indices)]
    Canvas(modifier) {
        drawRect(Brush.linearGradient(w.base, start = Offset.Zero, end = Offset(size.width, size.height)))
        for (b in w.blobs) {
            val center = Offset(b.x * size.width, b.y * size.height)
            val radius = b.r * size.width
            drawCircle(Brush.radialGradient(listOf(b.c.copy(0.9f), Color.Transparent), center, radius), radius, center)
        }
    }
}
