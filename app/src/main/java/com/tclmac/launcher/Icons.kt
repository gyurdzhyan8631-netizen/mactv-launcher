package com.tclmac.launcher

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Линейные иконки в едином стиле «жидкого стекла». */
private fun line(d: String): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(d),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ).build()

object Ic {
    // Глифы в стиле glisse TabBar: 24×24, stroke 2, round caps/joins
    val home = line("M4 11 12 4l8 7v8a1 1 0 0 1-1 1h-4v-6H9v6H5a1 1 0 0 1-1-1z")
    val search = line("M11 18a7 7 0 1 1 0-14 7 7 0 0 1 0 14zm5-2 4 4")
    val library = line("m12 3 9 5-9 5-9-5zM3 12l9 5 9-5M3 16l9 5 9-5")
    val lens = line("M12 3a9 9 0 1 0 0.01 0M8.5 8.5a4 4 0 0 1 3-3")
    val bookmark = line("M6 3H18V21L12 17L6 21Z")
    val user = line("M12 3a4 4 0 1 0 0.01 0M4 21C4 13 20 13 20 21")
    val grid = line("M4 4H10V10H4ZM14 4H20V10H14ZM4 14H10V20H4ZM14 14H20V20H14Z")
    val wifi = line("M2 9C8 3 16 3 22 9M5.5 13C9 9.5 15 9.5 18.5 13M9 16.5C11 15 13 15 15 16.5M12 20h0.01")
    val sun = line("M12 8a4 4 0 1 0 0.01 0M12 2V4M12 20V22M2 12H4M20 12H22M5 5L6.5 6.5M17.5 17.5L19 19M5 19L6.5 17.5M17.5 6.5L19 5")
    val sound = line("M4 9H8L13 5V19L8 15H4ZM17 9C19 11 19 13 17 15")
    val layers = line("M12 3L21 8L12 13L3 8ZM3 12L12 17L21 12M3 16L12 21L21 16")
    val down = line("M7 10L12 15L17 10")

    val image = line("M3 5H21V19H3ZM3 16L8 11L12 15L16 10L21 16M8.5 8.5h0.01")
    val vpn = line("M12 3L20 6V12C20 17 16.5 20.5 12 22C7.5 20.5 4 17 4 12V6ZM9 12L11 14L15 10")
    val bluetooth = line("M7 7L17 17L12 21V3L17 7L7 17")
    val settings = line("M12 9a3 3 0 1 0 0.01 0M19.4 15a1.6 1.6 0 0 0 .3 1.8l.1.1-2 2-.1-.1a1.6 1.6 0 0 0-1.8-.3 1.6 1.6 0 0 0-1 1.5V21h-3v-.1a1.6 1.6 0 0 0-1-1.5 1.6 1.6 0 0 0-1.8.3l-.1.1-2-2 .1-.1a1.6 1.6 0 0 0 .3-1.8 1.6 1.6 0 0 0-1.5-1H3v-3h.1a1.6 1.6 0 0 0 1.5-1 1.6 1.6 0 0 0-.3-1.8l-.1-.1 2-2 .1.1a1.6 1.6 0 0 0 1.8.3H9a1.6 1.6 0 0 0 1-1.5V3h3v.1a1.6 1.6 0 0 0 1 1.5 1.6 1.6 0 0 0 1.8-.3l.1-.1 2 2-.1.1a1.6 1.6 0 0 0-.3 1.8V9a1.6 1.6 0 0 0 1.5 1H21v3h-.1a1.6 1.6 0 0 0-1.5 1Z")
    val update = line("M20 11a8 8 0 1 0-2.3 6.3M20 4V11H13")
    val info = line("M12 3a9 9 0 1 0 0.01 0M12 11V17M12 8h0.01")
    val tune = line("M4 7H20M4 17H20M9 4V10M15 14V20")
    val play = line("M8 5L19 12L8 19Z")
}
