package com.trackyourshit.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hand-drawn picture-book icons: thick ink outline, flat crayon fill printed slightly off-register.
 * Drawn on a 24 x 24 grid.
 */
enum class Doodle { Book, Apple, Dumbbell, Chart, Palette, Sun, Bowl, Moon, Cookie, Trophy, Pencil, Heart, Star, Brush }

@Composable
fun DoodleIcon(
    d: Doodle,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    /** false = black-and-white line art, waiting to be coloured in. */
    colored: Boolean = true,
    /** Override the main fill (e.g. a star sticker in a particular crayon). */
    fillColor: Color? = null,
) {
    val base = LocalFun.current
    val ink = base.ink
    val paperFill = if (LocalIsDark.current && ink != InkOnCrayon) Color(0xFF43302E) else Color(0xFFFFFDF7)
    val fc = if (colored) base else base.copy(
        red = paperFill, orange = paperFill, yellow = paperFill, green = paperFill,
        blue = paperFill, purple = paperFill, pink = paperFill,
    )
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        scale(s, s, pivot = Offset.Zero) {
            when (d) {
                Doodle.Book -> {
                    val cover = Path().apply { addRoundRect(RoundRect(4.5f, 3f, 19.5f, 21f, CornerRadius(2f))) }
                    blob(cover, fc.blue, ink)
                    line(ink, 8f, 3.4f, 8f, 20.6f)
                    blob(poly(14f, 3f, 14f, 9.5f, 15.6f, 8.2f, 17.2f, 9.5f, 17.2f, 3f), fc.red, ink)
                }
                Doodle.Apple -> {
                    val body = Path().apply {
                        moveTo(12f, 8.2f)
                        cubicTo(9f, 5.8f, 3.6f, 7f, 4.4f, 13f)
                        cubicTo(5.1f, 18f, 8.5f, 21.6f, 12f, 20.1f)
                        cubicTo(15.5f, 21.6f, 18.9f, 18f, 19.6f, 13f)
                        cubicTo(20.4f, 7f, 15f, 5.8f, 12f, 8.2f)
                        close()
                    }
                    blob(body, fc.red, ink)
                    line(ink, 12f, 8.2f, 12.8f, 4f)
                    val leaf = Path().apply { moveTo(13f, 5.6f); quadraticTo(16f, 2.4f, 19f, 4f); quadraticTo(16.4f, 7.2f, 13f, 5.6f); close() }
                    blob(leaf, fc.green, ink)
                }
                Doodle.Dumbbell -> {
                    blob(Path().apply { addRect(Rect(7f, 10.8f, 17f, 13.2f)) }, paperFill, ink)
                    blob(Path().apply { addRoundRect(RoundRect(3f, 6.5f, 7.5f, 17.5f, CornerRadius(1.4f))) }, fc.purple, ink)
                    blob(Path().apply { addRoundRect(RoundRect(16.5f, 6.5f, 21f, 17.5f, CornerRadius(1.4f))) }, fc.purple, ink)
                }
                Doodle.Chart -> {
                    blob(Path().apply { addRoundRect(RoundRect(4.5f, 13f, 8.5f, 20.5f, CornerRadius(1f))) }, fc.yellow, ink)
                    blob(Path().apply { addRoundRect(RoundRect(10f, 9f, 14f, 20.5f, CornerRadius(1f))) }, fc.green, ink)
                    blob(Path().apply { addRoundRect(RoundRect(15.5f, 4.5f, 19.5f, 20.5f, CornerRadius(1f))) }, fc.orange, ink)
                    line(ink, 2.5f, 20.8f, 21.5f, 20.8f)
                }
                Doodle.Palette -> {
                    val p = Path().apply {
                        moveTo(12f, 3.5f)
                        cubicTo(6.5f, 3.5f, 3f, 7.5f, 3f, 12f)
                        cubicTo(3f, 17f, 7f, 20.5f, 11f, 20.5f)
                        cubicTo(13f, 20.5f, 13.2f, 18.6f, 12.6f, 17.6f)
                        cubicTo(12f, 16.3f, 13f, 15f, 14.6f, 15f)
                        lineTo(17f, 15f)
                        cubicTo(19.5f, 15f, 21f, 13.2f, 21f, 11f)
                        cubicTo(21f, 6.8f, 17f, 3.5f, 12f, 3.5f)
                        close()
                    }
                    blob(p, paperFill, ink)
                    dot(8f, 9.2f, 1.7f, fc.red, ink); dot(12.2f, 7f, 1.7f, fc.blue, ink)
                    dot(16.4f, 9f, 1.7f, fc.green, ink); dot(7.6f, 13.8f, 1.7f, fc.yellow, ink)
                }
                Doodle.Sun -> {
                    for (k in 0 until 8) {
                        val a = (k * 45.0) * Math.PI / 180
                        line(ink, 12f + 7f * cos(a).toFloat(), 12f + 7f * sin(a).toFloat(),
                            12f + 9.6f * cos(a).toFloat(), 12f + 9.6f * sin(a).toFloat())
                    }
                    blob(Path().apply { addOval(Rect(7.2f, 7.2f, 16.8f, 16.8f)) }, fc.yellow, ink)
                }
                Doodle.Bowl -> {
                    val food = Path().apply { moveTo(5.5f, 11f); quadraticTo(12f, 3.5f, 18.5f, 11f); close() }
                    blob(food, paperFill, ink)
                    val bowl = Path().apply {
                        moveTo(2.8f, 11f); lineTo(21.2f, 11f)
                        cubicTo(21.2f, 16.6f, 17f, 20.4f, 12f, 20.4f)
                        cubicTo(7f, 20.4f, 2.8f, 16.6f, 2.8f, 11f); close()
                    }
                    blob(bowl, fc.orange, ink)
                }
                Doodle.Moon -> {
                    val outer = Path().apply { addOval(Rect(4f, 4f, 20f, 20f)) }
                    val bite = Path().apply { addOval(Rect(9.5f, 1.5f, 23.5f, 15.5f)) }
                    blob(Path().apply { op(outer, bite, PathOperation.Difference) }, fc.purple, ink)
                    dot(18.5f, 17.5f, 1.1f, fc.yellow, ink)
                    dot(20.5f, 6f, 0.9f, fc.yellow, ink)
                }
                Doodle.Cookie -> {
                    blob(Path().apply { addOval(Rect(4f, 4f, 20f, 20f)) }, if (colored) Color(0xFFE0A96D) else paperFill, ink)
                    listOf(9f to 9f, 14.2f to 8.6f, 15.6f to 13.6f, 10f to 14.6f, 12.6f to 16.8f).forEach { (x, y) ->
                        drawCircle(ink, 1.05f, Offset(x, y))
                    }
                }
                Doodle.Trophy -> {
                    val handles = Path().apply {
                        moveTo(7.2f, 6f); cubicTo(3.4f, 6f, 3.6f, 11.4f, 7.8f, 11.2f)
                        moveTo(16.8f, 6f); cubicTo(20.6f, 6f, 20.4f, 11.4f, 16.2f, 11.2f)
                    }
                    drawPath(handles, ink, style = Stroke(1.6f, cap = StrokeCap.Round))
                    val cup = Path().apply {
                        moveTo(7f, 4f); lineTo(17f, 4f); lineTo(17f, 9f)
                        cubicTo(17f, 12.6f, 14.8f, 14.6f, 12f, 14.6f)
                        cubicTo(9.2f, 14.6f, 7f, 12.6f, 7f, 9f); close()
                    }
                    blob(cup, fc.yellow, ink)
                    blob(Path().apply { addRect(Rect(10.8f, 14.6f, 13.2f, 17.6f)) }, fc.yellow, ink)
                    blob(Path().apply { addRoundRect(RoundRect(7.5f, 17.6f, 16.5f, 20.8f, CornerRadius(1f))) }, fc.orange, ink)
                }
                Doodle.Pencil -> {
                    blob(poly(7.4f, 14.6f, 16f, 6f, 18.2f, 8.2f, 9.6f, 16.8f), fc.yellow, ink)
                    blob(poly(7.4f, 14.6f, 9.6f, 16.8f, 4.6f, 19.6f), paperFill, ink)
                    blob(poly(16f, 6f, 17.6f, 4.4f, 19.8f, 6.6f, 18.2f, 8.2f), fc.pink, ink)
                }
                Doodle.Heart -> {
                    val h = Path().apply {
                        moveTo(12f, 20.2f)
                        cubicTo(4f, 14.5f, 2.8f, 10.2f, 4.4f, 7.4f)
                        cubicTo(6.4f, 4.2f, 10.4f, 4.6f, 12f, 7.8f)
                        cubicTo(13.6f, 4.6f, 17.6f, 4.2f, 19.6f, 7.4f)
                        cubicTo(21.2f, 10.2f, 20f, 14.5f, 12f, 20.2f)
                        close()
                    }
                    blob(h, fc.red, ink)
                }
                Doodle.Star -> {
                    val pts = FloatArray(20)
                    for (k in 0 until 10) {
                        val r = if (k % 2 == 0) 9.6f else 4.3f
                        val a = Math.toRadians(-90.0 + k * 36.0)
                        pts[k * 2] = 12f + r * cos(a).toFloat(); pts[k * 2 + 1] = 12.6f + r * sin(a).toFloat()
                    }
                    blob(poly(*pts), if (colored) fillColor ?: fc.yellow else paperFill, ink)
                }
                Doodle.Brush -> {
                    // handle, ferrule, bristles with a blob of paint
                    blob(poly(13.2f, 3.6f, 15.6f, 2.8f, 19.6f, 12.4f, 17.2f, 13.4f), fc.orange, ink)
                    blob(poly(16.9f, 12.6f, 19.9f, 11.4f, 20.8f, 14.2f, 17.8f, 15.4f), paperFill, ink)
                    val tip = Path().apply {
                        moveTo(17.8f, 15.4f); lineTo(20.8f, 14.2f)
                        cubicTo(22.2f, 18.2f, 20.6f, 21.4f, 16.6f, 21.6f)
                        cubicTo(17.8f, 19.6f, 17.4f, 17.4f, 17.8f, 15.4f); close()
                    }
                    blob(tip, if (colored) fillColor ?: fc.red else paperFill, ink)
                    val stroke = Path().apply { moveTo(3f, 19.4f); cubicTo(6f, 15f, 9f, 21.5f, 13.6f, 17.6f) }
                    drawPath(stroke, if (colored) fillColor ?: fc.red else ink, style = Stroke(2.2f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

private fun poly(vararg xy: Float) = Path().apply {
    moveTo(xy[0], xy[1])
    var i = 2
    while (i < xy.size) { lineTo(xy[i], xy[i + 1]); i += 2 }
    close()
}

/** Crayon fill printed a little off-register, then the ink outline on top. */
private fun DrawScope.blob(p: Path, fill: Color, ink: Color) {
    translate(0.7f, 0.7f) { drawPath(p, fill) }
    drawPath(p, ink, style = Stroke(1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun DrawScope.dot(x: Float, y: Float, r: Float, fill: Color, ink: Color) =
    blob(Path().apply { addOval(Rect(x - r, y - r, x + r, y + r)) }, fill, ink)

private fun DrawScope.line(ink: Color, x1: Float, y1: Float, x2: Float, y2: Float) =
    drawLine(ink, Offset(x1, y1), Offset(x2, y2), strokeWidth = 1.6f, cap = StrokeCap.Round)

val MEAL_DOODLES = listOf(Doodle.Sun, Doodle.Bowl, Doodle.Moon, Doodle.Cookie)
