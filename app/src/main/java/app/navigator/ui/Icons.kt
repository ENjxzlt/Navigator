package app.navigator.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

/** Ein Pfad eines Linien-Icons im 24er-Raster, wie im Design-SVG. */
data class IconPath(val d: String, val filled: Boolean = false, val dashed: Boolean = false)

typealias LineIcon = List<IconPath>

private fun circle(cx: Float, cy: Float, r: Float) =
    "M${cx - r},$cy a$r,$r 0 1,0 ${2 * r},0 a$r,$r 0 1,0 ${-2 * r},0z"

/** Alle Icons aus dem Design – Pfaddaten unverändert übernommen. */
object Icons {
    val Profile: LineIcon = listOf(IconPath(circle(12f, 8f, 4f)), IconPath("M4 21c1.5-4 4.5-6 8-6s6.5 2 8 6"))
    val Swap: LineIcon = listOf(IconPath("M7 4v16M7 20l-3-3M7 20l3-3M17 20V4M17 4l-3 3M17 4l3 3"))
    val Clock: LineIcon = listOf(IconPath(circle(12f, 12f, 9f)), IconPath("M12 7v5l3 2"))
    val Sliders: LineIcon = listOf(
        IconPath("M4 7h10M18 7h2M4 17h4M12 17h8"),
        IconPath(circle(16f, 7f, 2f)), IconPath(circle(10f, 17f, 2f)),
    )
    val Arrow: LineIcon = listOf(IconPath("M5 12h14M13 6l6 6-6 6"))
    val Plus: LineIcon = listOf(IconPath("M12 5v14M5 12h14"))
    val Search: LineIcon = listOf(IconPath(circle(11f, 11f, 7f)), IconPath("M20 20l-4-4"))
    val Bookmark: LineIcon = listOf(IconPath("M6 3h12v18l-6-4-6 4z"))
    val BookmarkFilled: LineIcon = listOf(IconPath("M6 3h12v18l-6-4-6 4z", filled = true))
    val Live: LineIcon = listOf(IconPath(circle(12f, 12f, 3f)), IconPath(circle(12f, 12f, 8f)))
    val LiveActive: LineIcon = listOf(IconPath(circle(12f, 12f, 3f), filled = true), IconPath(circle(12f, 12f, 8f)))
    val Ticket: LineIcon = listOf(
        IconPath("M3 8a2 2 0 0 0 2-2h14a2 2 0 0 0 2 2v8a2 2 0 0 0-2 2H5a2 2 0 0 0-2-2z"),
        IconPath("M14 6v12", dashed = true),
    )
    val Bell: LineIcon = listOf(IconPath("M6 9a6 6 0 0 1 12 0c0 6 2 7 2 7H4s2-1 2-7"), IconPath("M10 20a2 2 0 0 0 4 0"))
    val Back: LineIcon = listOf(IconPath("M15 6l-6 6 6 6"))
    val Share: LineIcon = listOf(IconPath("M12 3v12M7 8l5-5 5 5M5 14v6h14v-6"))
    val Train: LineIcon = listOf(
        IconPath("M9 3h6a3 3 0 0 1 3 3v8a3 3 0 0 1-3 3H9a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3z"),
        IconPath("M6 11h12M9 21l-2 0M15 21h2M8 17l-1 4M16 17l1 4"),
    )
    val Home: LineIcon = listOf(IconPath("M3 11l9-7 9 7M5 10v10h14V10"))
    val Work: LineIcon = listOf(IconPath("M4 8h16v12H4zM9 8V5h6v3"))
    val Uni: LineIcon = listOf(IconPath("M2 9l10-5 10 5-10 5zM6 11v5c3 2 9 2 12 0v-5"))
    val Plane: LineIcon = listOf(IconPath("M2 16l20-6-2-3-7 2-5-6-2 1 3 6-5 2-2-2-1 1z"))
}

/** Zeichnet ein [LineIcon] mit runden Linienenden, wie `stroke-linecap="round"` im Design. */
@Composable
fun LineIconView(icon: LineIcon, size: Dp, color: Color, strokeWidth: Float = 2f, modifier: Modifier = Modifier) {
    val paths: List<Pair<IconPath, Path>> = remember(icon) {
        icon.map { it to PathParser().parsePathString(it.d).toPath() }
    }
    Canvas(modifier.size(size)) {
        val s = this.size.width / 24f
        scale(s, s, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            for ((spec, path) in paths) {
                if (spec.filled) drawPath(path, color, style = Fill)
                drawPath(
                    path, color,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                        pathEffect = if (spec.dashed) PathEffect.dashPathEffect(floatArrayOf(2f, 2f)) else null,
                    ),
                )
            }
        }
    }
}
