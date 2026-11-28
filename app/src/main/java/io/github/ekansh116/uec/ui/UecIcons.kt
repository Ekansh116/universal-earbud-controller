package io.github.ekansh116.uec.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom hairline vector icons drawn via [Canvas] so UEC stays lightweight, offline-safe,
 * and visually cohesive with its editorial hardware aesthetic.
 */
object UecIcons {

    @Composable
    fun BrandMark(
        primaryInk: Color,
        cutoutInk: Color,
        modifier: Modifier = Modifier,
        size: Dp = 30.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val sx = this.size.width / 24f
            val sy = this.size.height / 24f
            fun px(x: Float) = x * sx
            fun py(y: Float) = y * sy

            val earbudBody = Path().apply {
                moveTo(px(11.6f), py(3.8f))
                cubicTo(px(14.91f), py(3.8f), px(17.6f), py(6.31f), px(17.6f), py(9.4f))
                lineTo(px(17.2f), py(17.7f))
                cubicTo(px(17.2f), py(19.25f), px(16.05f), py(20.2f), px(14.5f), py(20.2f))
                cubicTo(px(12.95f), py(20.2f), px(11.8f), py(19.25f), px(11.8f), py(17.7f))
                lineTo(px(11.8f), py(13.5f))
                cubicTo(px(11.8f), py(12.6f), px(11.1f), py(12.1f), px(9.8f), py(12.1f))
                cubicTo(px(6.93f), py(12.1f), px(4.6f), py(10.71f), px(4.6f), py(9.0f))
                cubicTo(px(4.6f), py(6.13f), px(7.74f), py(3.8f), px(11.6f), py(3.8f))
                close()
            }

            drawPath(earbudBody, color = primaryInk)
            drawRoundRect(
                color = cutoutInk,
                topLeft = Offset(px(13.6f), py(7.8f)),
                size = Size(px(2.0f), py(9.6f)),
                cornerRadius = CornerRadius(px(1.0f), py(1.0f)),
            )
        }
    }

    @Composable
    fun ControlsNav(
        color: Color,
        modifier: Modifier = Modifier,
        size: Dp = 20.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            val w = this.size.width
            val h = this.size.height
            val ys = listOf(h * 0.25f, h * 0.50f, h * 0.75f)
            val knobX = listOf(w * 0.35f, w * 0.68f, w * 0.45f)
            val r = 2.2.dp.toPx()

            ys.forEachIndexed { idx, y ->
                val x = knobX[idx]
                drawLine(color, Offset(w * 0.14f, y), Offset(x - r, y), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(color, Offset(x + r, y), Offset(w * 0.86f, y), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(color, radius = r, center = Offset(x, y), style = stroke)
            }
        }
    }

    @Composable
    fun DevicesNav(
        color: Color,
        modifier: Modifier = Modifier,
        size: Dp = 20.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val w = this.size.width
            val h = this.size.height
            // Left earbud silhouette
            drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.31f, h * 0.36f), style = stroke)
            drawLine(color, Offset(w * 0.34f, h * 0.49f), Offset(w * 0.34f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
            // Right earbud silhouette
            drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.69f, h * 0.36f), style = stroke)
            drawLine(color, Offset(w * 0.66f, h * 0.49f), Offset(w * 0.66f, h * 0.78f), strokeWidth = stroke.width, cap = StrokeCap.Round)
        }
    }

    @Composable
    fun DiagnosticsNav(
        color: Color,
        modifier: Modifier = Modifier,
        size: Dp = 20.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.12f, h * 0.54f)
                lineTo(w * 0.30f, h * 0.54f)
                lineTo(w * 0.42f, h * 0.24f)
                lineTo(w * 0.56f, h * 0.76f)
                lineTo(w * 0.68f, h * 0.54f)
                lineTo(w * 0.88f, h * 0.54f)
            }
            drawPath(path, color = color, style = stroke)
        }
    }

    @Composable
    fun ChevronRight(
        color: Color,
        modifier: Modifier = Modifier,
        size: Dp = 16.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.36f, h * 0.24f)
                lineTo(w * 0.64f, h * 0.50f)
                lineTo(w * 0.36f, h * 0.76f)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }

    @Composable
    fun CheckMark(
        color: Color,
        modifier: Modifier = Modifier,
        size: Dp = 16.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.20f, h * 0.52f)
                lineTo(w * 0.42f, h * 0.74f)
                lineTo(w * 0.80f, h * 0.28f)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }

    @Composable
    fun ThemeGlyph(
        color: Color,
        isDark: Boolean,
        modifier: Modifier = Modifier,
        size: Dp = 16.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            val w = this.size.width
            val h = this.size.height
            if (isDark) {
                drawArc(
                    color = color,
                    startAngle = 35f,
                    sweepAngle = 250f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.64f),
                    style = stroke,
                )
            } else {
                drawCircle(color, radius = w * 0.20f, style = stroke)
                for (i in 0 until 8) {
                    val angle = i * (Math.PI / 4.0)
                    val sx = center.x + kotlin.math.cos(angle).toFloat() * (w * 0.32f)
                    val sy = center.y + kotlin.math.sin(angle).toFloat() * (h * 0.32f)
                    val ex = center.x + kotlin.math.cos(angle).toFloat() * (w * 0.43f)
                    val ey = center.y + kotlin.math.sin(angle).toFloat() * (h * 0.43f)
                    drawLine(color, Offset(sx, sy), Offset(ex, ey), strokeWidth = stroke.width, cap = StrokeCap.Round)
                }
            }
        }
    }

    @Composable
    fun DirectionGlyph(
        directionLabel: String,
        color: Color,
        modifier: Modifier = Modifier,
        size: Dp = 16.dp,
    ) {
        Canvas(modifier = modifier.size(size)) {
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            val w = this.size.width
            val h = this.size.height
            val path = Path()
            when {
                directionLabel.contains("Down", ignoreCase = true) -> {
                    path.moveTo(w * 0.50f, h * 0.18f)
                    path.lineTo(w * 0.50f, h * 0.80f)
                    path.moveTo(w * 0.26f, h * 0.56f)
                    path.lineTo(w * 0.50f, h * 0.80f)
                    path.lineTo(w * 0.74f, h * 0.56f)
                }
                directionLabel.contains("Up", ignoreCase = true) -> {
                    path.moveTo(w * 0.50f, h * 0.82f)
                    path.lineTo(w * 0.50f, h * 0.20f)
                    path.moveTo(w * 0.26f, h * 0.44f)
                    path.lineTo(w * 0.50f, h * 0.20f)
                    path.lineTo(w * 0.74f, h * 0.44f)
                }
                directionLabel.contains("Left", ignoreCase = true) || directionLabel.contains("Back", ignoreCase = true) -> {
                    path.moveTo(w * 0.80f, h * 0.50f)
                    path.lineTo(w * 0.20f, h * 0.50f)
                    path.moveTo(w * 0.44f, h * 0.26f)
                    path.lineTo(w * 0.20f, h * 0.50f)
                    path.lineTo(w * 0.44f, h * 0.74f)
                }
                directionLabel.contains("Right", ignoreCase = true) -> {
                    path.moveTo(w * 0.20f, h * 0.50f)
                    path.lineTo(w * 0.80f, h * 0.50f)
                    path.moveTo(w * 0.56f, h * 0.26f)
                    path.lineTo(w * 0.80f, h * 0.50f)
                    path.lineTo(w * 0.56f, h * 0.74f)
                }
                else -> {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(w * 0.24f, h * 0.47f),
                        size = Size(w * 0.52f, h * 0.06f),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }
            if (!path.isEmpty) {
                drawPath(path, color = color, style = stroke)
            }
        }
    }
}
