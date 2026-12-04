package com.vava.widgetpremium

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SunColor = Color(0xFFF5A623)
private val SunOnDark = Color(0xFFFFD166)
private val MoonColor = Color(0xFFE3B341)
private val CloudColor = Color(0xFF9FB0C8)
private val CloudOnDark = Color(0xFFEAF1FB)
private val RainColor = Color(0xFF3B7DE0)
private val SnowColor = Color(0xFF7FB4F0)
private val BoltColor = Color(0xFFF5B301)

/**
 * Biểu tượng thời tiết tự vẽ, cùng kích thước, cùng nét và bảng màu để mọi hàng đều thẳng nhau
 * (thay cho emoji của từng hãng máy vốn khác kích thước và phong cách).
 */
@Composable
fun WeatherIcon(condition: Condition, isDay: Boolean, size: Dp = 32.dp, onDark: Boolean = false) {
    Canvas(Modifier.size(size)) {
        val sun = if (onDark) SunOnDark else SunColor
        val cloud = if (onDark) CloudOnDark else CloudColor
        val s = this.size.minDimension
        when (condition) {
            Condition.CLEAR -> if (isDay) sun(Offset(s * 0.5f, s * 0.5f), s * 0.21f, sun, s)
            else moon(Offset(s * 0.5f, s * 0.5f), s * 0.30f, if (onDark) SunOnDark else MoonColor)
            Condition.PARTLY -> {
                if (isDay) sun(Offset(s * 0.36f, s * 0.36f), s * 0.15f, sun, s)
                else moon(Offset(s * 0.36f, s * 0.36f), s * 0.22f, if (onDark) SunOnDark else MoonColor)
                cloud(s * 0.08f, s * 0.14f, s, cloud)
            }
            Condition.CLOUDY -> cloud(0f, s * 0.04f, s, cloud)
            Condition.FOG -> {
                cloud(0f, -s * 0.10f, s * 0.9f, cloud)
                listOf(0.74f to 0.62f, 0.88f to 0.44f).forEach { (y, w) ->
                    drawLine(cloud, Offset(s * (0.5f - w / 2), s * y), Offset(s * (0.5f + w / 2), s * y), s * 0.07f, StrokeCap.Round)
                }
            }
            Condition.DRIZZLE -> {
                cloud(0f, -s * 0.10f, s * 0.9f, cloud)
                drops(s, RainColor, listOf(0.36f, 0.64f), short = true)
            }
            Condition.RAIN -> {
                cloud(0f, -s * 0.10f, s * 0.9f, cloud)
                drops(s, RainColor, listOf(0.28f, 0.5f, 0.72f), short = false)
            }
            Condition.SNOW -> {
                cloud(0f, -s * 0.10f, s * 0.9f, cloud)
                listOf(0.3f, 0.5f, 0.7f).forEachIndexed { i, x ->
                    drawCircle(SnowColor, s * 0.05f, Offset(s * x, s * (if (i == 1) 0.88f else 0.78f)))
                }
            }
            Condition.THUNDER -> {
                cloud(0f, -s * 0.10f, s * 0.9f, cloud)
                val bolt = Path().apply {
                    moveTo(s * 0.54f, s * 0.58f); lineTo(s * 0.38f, s * 0.80f); lineTo(s * 0.50f, s * 0.80f)
                    lineTo(s * 0.44f, s * 0.98f); lineTo(s * 0.66f, s * 0.72f); lineTo(s * 0.54f, s * 0.72f); close()
                }
                drawPath(bolt, BoltColor)
            }
            Condition.UNKNOWN -> cloud(0f, s * 0.04f, s, cloud)
        }
    }
}

private fun DrawScope.cloud(ox: Float, oy: Float, s: Float, color: Color) {
    drawCircle(color, s * 0.20f, Offset(ox + s * 0.30f, oy + s * 0.58f))
    drawCircle(color, s * 0.27f, Offset(ox + s * 0.52f, oy + s * 0.45f))
    drawCircle(color, s * 0.19f, Offset(ox + s * 0.76f, oy + s * 0.58f))
    drawRoundRect(color, Offset(ox + s * 0.30f, oy + s * 0.55f), Size(s * 0.46f, s * 0.23f))
}

private fun DrawScope.sun(c: Offset, r: Float, color: Color, s: Float) {
    drawCircle(color, r, c)
    for (i in 0 until 8) {
        val a = i * PI / 4
        val from = r * 1.45f
        val to = r * 1.95f
        drawLine(
            color, Offset(c.x + (cos(a) * from).toFloat(), c.y + (sin(a) * from).toFloat()),
            Offset(c.x + (cos(a) * to).toFloat(), c.y + (sin(a) * to).toFloat()), s * 0.06f, StrokeCap.Round
        )
    }
}

private fun DrawScope.moon(c: Offset, r: Float, color: Color) {
    val full = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r)) }
    val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + r * 0.55f, c.y - r * 0.35f), r * 0.85f)) }
    drawPath(Path.combine(PathOperation.Difference, full, bite), color)
}

private fun DrawScope.drops(s: Float, color: Color, xs: List<Float>, short: Boolean) {
    val len = if (short) 0.10f else 0.17f
    xs.forEach { x ->
        drawLine(color, Offset(s * x, s * 0.76f), Offset(s * (x - 0.05f), s * (0.76f + len)), s * 0.07f, StrokeCap.Round)
    }
}
