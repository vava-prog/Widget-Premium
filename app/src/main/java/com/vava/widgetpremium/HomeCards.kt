package com.vava.widgetpremium

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Thẻ trắng bo góc mềm, đổ bóng nhẹ. */
@Composable
fun SoftCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = AppColors.Card,
        shadowElevation = 3.dp,
        tonalElevation = 0.dp,
        content = content
    )
}

/** Màu nền thẻ thời tiết chính theo tình trạng và ban ngày/đêm. */
fun heroColors(condition: Condition, isDay: Boolean): List<Color> = when {
    !isDay -> listOf(Color(0xFF1F3A6B), Color(0xFF3F63A0))
    condition == Condition.CLEAR -> listOf(Color(0xFF4F95E0), Color(0xFF8CC3F2))
    condition == Condition.PARTLY -> listOf(Color(0xFF5A9BDF), Color(0xFF93BEE8))
    condition == Condition.THUNDER -> listOf(Color(0xFF4B5C78), Color(0xFF7487A3))
    condition == Condition.RAIN || condition == Condition.DRIZZLE -> listOf(Color(0xFF5E7FA6), Color(0xFF8FA9C6))
    condition == Condition.SNOW -> listOf(Color(0xFF7C97B6), Color(0xFFABC0D6))
    else -> listOf(Color(0xFF6A8DB4), Color(0xFF9DB6D0))
}

private fun DrawScope.cloud(cx: Float, cy: Float, s: Float, alpha: Float = 1f) {
    val fill = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = alpha), Color(0xFFD9E5F3).copy(alpha = alpha)),
        startY = cy - 0.9f * s, endY = cy + 0.3f * s
    )
    drawRoundRect(fill, Offset(cx - 1.1f * s, cy - 0.28f * s), Size(2.2f * s, 0.56f * s), CornerRadius(0.28f * s))
    drawCircle(fill, 0.42f * s, Offset(cx - 0.45f * s, cy - 0.28f * s))
    drawCircle(fill, 0.56f * s, Offset(cx + 0.18f * s, cy - 0.42f * s))
    drawCircle(fill, 0.32f * s, Offset(cx + 0.72f * s, cy - 0.12f * s))
}

/** Minh họa thời tiết vẽ bằng Canvas (mặt trời/trăng, mây, mưa, tuyết, sương, sét) cho nửa phải thẻ chính. */
@Composable
fun WeatherIllustration(condition: Condition, isDay: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.70f
        val cy = h * 0.40f
        val r = h * 0.21f
        val clear = condition == Condition.CLEAR
        val partly = condition == Condition.PARTLY
        if (isDay && (clear || partly)) {
            drawCircle(Brush.radialGradient(listOf(Color(0x55FFE9A3), Color(0x00FFE9A3)), Offset(cx, cy), r * 2.2f), r * 2.2f, Offset(cx, cy))
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFFFFF0B8), Color(0xFFF7C948)), Offset(cx - r * 0.3f, cy - r * 0.3f), r * 1.5f),
                r, Offset(cx, cy)
            )
        } else if (!isDay && (clear || partly)) {
            val moon = Path.combine(
                PathOperation.Difference,
                Path().apply { addOval(Rect(Offset(cx, cy), r)) },
                Path().apply { addOval(Rect(Offset(cx + r * 0.5f, cy - r * 0.28f), r * 0.86f)) }
            )
            drawPath(moon, Color(0xFFF6F1D3))
            for ((sx, sy) in listOf(0.45f to 0.2f, 0.55f to 0.55f, 0.9f to 0.18f, 0.38f to 0.42f, 0.93f to 0.6f)) {
                drawCircle(Color(0xCCFFFFFF), h * 0.012f, Offset(w * sx, h * sy))
            }
        }
        when (condition) {
            Condition.CLEAR -> Unit
            Condition.PARTLY -> {
                cloud(w * 0.62f, h * 0.72f, h * 0.30f)
                cloud(w * 0.90f, h * 0.60f, h * 0.20f, 0.9f)
            }
            Condition.FOG -> {
                cloud(w * 0.72f, h * 0.42f, h * 0.28f, 0.9f)
                for (i in 0..2) {
                    drawRoundRect(
                        Color.White.copy(alpha = 0.55f - i * 0.12f),
                        Offset(w * (0.42f + i * 0.04f), h * (0.62f + i * 0.1f)),
                        Size(w * 0.5f, h * 0.045f), CornerRadius(h * 0.03f)
                    )
                }
            }
            else -> {
                cloud(w * 0.60f, h * 0.50f, h * 0.30f, 0.95f)
                cloud(w * 0.88f, h * 0.42f, h * 0.22f)
                val drops = when (condition) {
                    Condition.DRIZZLE -> 5
                    Condition.RAIN -> 8
                    Condition.THUNDER -> 6
                    else -> 0
                }
                for (i in 0 until drops) {
                    val x = w * (0.50f + 0.055f * i)
                    val y = h * (0.70f + 0.04f * (i % 2))
                    drawLine(
                        Color(0xCCFFFFFF), Offset(x, y), Offset(x - h * 0.03f, y + h * 0.11f),
                        strokeWidth = (h * 0.014f).coerceAtLeast(2f), cap = StrokeCap.Round
                    )
                }
                if (condition == Condition.SNOW) {
                    for (i in 0 until 9) {
                        drawCircle(Color.White, h * 0.016f, Offset(w * (0.48f + 0.05f * i), h * (0.72f + 0.06f * (i % 3))))
                    }
                }
                if (condition == Condition.THUNDER) {
                    val bolt = Path().apply {
                        moveTo(w * 0.70f, h * 0.62f); lineTo(w * 0.655f, h * 0.80f); lineTo(w * 0.685f, h * 0.80f)
                        lineTo(w * 0.66f, h * 0.95f); lineTo(w * 0.73f, h * 0.74f); lineTo(w * 0.70f, h * 0.74f)
                        close()
                    }
                    drawPath(bolt, Color(0xFFFFD84D))
                }
            }
        }
    }
}

/** Thẻ thời tiết chính: nền xanh trời, địa điểm, nhiệt độ lớn, mô tả, cảm giác như và cao/thấp. */
@Composable
fun WeatherHero(
    city: String,
    tempC: Int,
    condition: Condition,
    isDay: Boolean,
    conditionLabel: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(heroColors(condition, isDay)))
    ) {
        WeatherIllustration(condition, isDay, Modifier.fillMaxSize())
        Column(Modifier.padding(horizontal = 22.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_pin), null, Modifier.size(16.dp), tint = Color.Unspecified)
                Text(
                    city, Modifier.padding(start = 6.dp), color = Color.White.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Text("$tempC°", color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Bold, lineHeight = 84.sp, maxLines = 1)
            Text(
                condition.emoji(isDay) + " " + conditionLabel, color = Color.White,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold
            )
            Text(
                detail, Modifier.padding(top = 10.dp), color = Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.bodySmall, maxLines = 2
            )
        }
    }
}

/** Thẻ chỉ số nhỏ: icon, tên, giá trị (đơn vị nhỏ hơn). */
@Composable
fun MetricTile(iconRes: Int, label: String, value: String, unit: String?, modifier: Modifier = Modifier) {
    SoftCard(modifier) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(painterResource(iconRes), null, Modifier.size(22.dp), tint = AppColors.Blue)
            Text(label, style = MaterialTheme.typography.labelSmall, color = AppColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(valueWithUnit(value, unit), maxLines = 1, overflow = TextOverflow.Clip)
        }
    }
}

private fun valueWithUnit(value: String, unit: String?): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AppColors.Ink)) { append(value) }
    if (unit != null) withStyle(SpanStyle(fontSize = 10.sp, color = AppColors.Muted)) { append(" $unit") }
}

/** Ô nhấn mạnh trong ngày: icon màu, nhãn và giá trị. */
@Composable
fun HighlightTile(iconRes: Int, tint: Color, label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(AppColors.Tile).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(painterResource(iconRes), null, Modifier.size(28.dp), tint = tint)
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = AppColors.Muted)
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AppColors.Ink)
        }
    }
}
