package com.vava.widgetpremium

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.random.Random

/** Bảng màu phong cảnh của một tháng: trời, đồi sau, đồi trước, hoa, mặt trời. */
internal data class ScenePalette(val skyTop: Long, val skyBottom: Long, val hillBack: Long, val hillFront: Long, val flower: Long, val sun: Long)

/** Mười hai bảng màu theo mùa ở Việt Nam: hoa đào/mai (tháng 1, 2), xuân, phượng, sen, thu vàng, đông. Tự thiết kế, không dùng ảnh của bên khác. */
internal val SCENE_PALETTES = listOf(
    ScenePalette(0xFFBFD9F2, 0xFFF9E4EA, 0xFF9CC5A1, 0xFF6FA777, 0xFFF48FB1, 0xFFFFE082),
    ScenePalette(0xFFC5DFF5, 0xFFFFF1D6, 0xFFA5CBA0, 0xFF72AA6F, 0xFFFFD54F, 0xFFFFE082),
    ScenePalette(0xFF8EC9F0, 0xFFE3F4FF, 0xFF8DCB8B, 0xFF5DAF5F, 0xFFFFFFFF, 0xFFFFEB99),
    ScenePalette(0xFF7FC2EE, 0xFFE0F2FF, 0xFF86C98A, 0xFF4FA457, 0xFFFFEE58, 0xFFFFE066),
    ScenePalette(0xFF6DB8EC, 0xFFDDF0FF, 0xFF7CC283, 0xFF3F9C4C, 0xFFFF7043, 0xFFFFDD55),
    ScenePalette(0xFF64B5F6, 0xFFE1F5FE, 0xFF7ABF86, 0xFF3A9A63, 0xFFF06292, 0xFFFFE082),
    ScenePalette(0xFF5FB0F3, 0xFFDDF3FF, 0xFF74BB82, 0xFF35965F, 0xFFEC407A, 0xFFFFE082),
    ScenePalette(0xFF6AB7F0, 0xFFE6F6FF, 0xFF7BC090, 0xFF3C9E6B, 0xFFF8BBD0, 0xFFFFE9A0),
    ScenePalette(0xFFFFCC80, 0xFFFFF3E0, 0xFFD6C27A, 0xFFB5A257, 0xFFFFB300, 0xFFFFF1B0),
    ScenePalette(0xFFFFB74D, 0xFFFFE9CC, 0xFFD2B56E, 0xFFAE8F4E, 0xFFFF7043, 0xFFFFE9A0),
    ScenePalette(0xFFB0BEC5, 0xFFECEFF1, 0xFFA7B48F, 0xFF8A9A6F, 0xFFFFFFFF, 0xFFFFF3C0),
    ScenePalette(0xFF90CAF9, 0xFFE3F2FD, 0xFF81C784, 0xFF4CAF50, 0xFFEF5350, 0xFFFFF59D)
)

/**
 * Ảnh nền của tháng: nếu có tệp `res/drawable-nodpi/sheet_photo_MM.jpg` (MM là 01 đến 12) thì dùng ảnh thật,
 * ngược lại dùng phong cảnh tự vẽ bên dưới. Nguồn và giấy phép từng ảnh ghi trong docs/PHOTO_CREDITS.md.
 */
@Composable
internal fun SheetBackground(month: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    @Suppress("DiscouragedApi")
    val id = remember(month) { context.resources.getIdentifier("sheet_photo_%02d".format(month), "drawable", context.packageName) }
    if (id != 0) Image(painterResource(id), null, modifier, contentScale = ContentScale.Crop)
    else SheetScene(month, modifier)
}

/** Phong cảnh vẽ bằng Canvas: trời chuyển màu, mặt trời, mây, hai lớp đồi và hoa rải đều theo tháng. */
@Composable
internal fun SheetScene(month: Int, modifier: Modifier = Modifier) {
    val p = SCENE_PALETTES[(month - 1).coerceIn(0, 11)]
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(p.skyTop), Color(p.skyBottom))))
        val sunCenter = Offset(w * 0.8f, h * 0.28f)
        drawCircle(Color(p.sun).copy(alpha = 0.35f), h * 0.2f, sunCenter)
        drawCircle(Color(p.sun), h * 0.12f, sunCenter)
        listOf(Offset(w * 0.18f, h * 0.2f) to 1f, Offset(w * 0.48f, h * 0.32f) to 0.8f, Offset(w * 0.66f, h * 0.14f) to 0.6f).forEach { (c, k) ->
            val r = h * 0.07f * k
            val cloud = Color.White.copy(alpha = 0.85f)
            drawCircle(cloud, r, c)
            drawCircle(cloud, r * 1.2f, Offset(c.x + r, c.y - r * 0.3f))
            drawCircle(cloud, r, Offset(c.x + r * 2.1f, c.y))
        }
        val back = Path().apply {
            moveTo(0f, h * 0.62f)
            cubicTo(w * 0.25f, h * 0.42f, w * 0.5f, h * 0.72f, w * 0.75f, h * 0.55f)
            cubicTo(w * 0.9f, h * 0.46f, w, h * 0.58f, w, h * 0.58f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(back, Color(p.hillBack))
        val front = Path().apply {
            moveTo(0f, h * 0.78f)
            cubicTo(w * 0.3f, h * 0.62f, w * 0.6f, h * 0.9f, w, h * 0.7f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(front, Color(p.hillFront))
        val rnd = Random(month * 31 + 7)
        val petal = Color(p.flower)
        repeat(38) {
            val x = rnd.nextFloat() * w
            val y = h * (0.78f + rnd.nextFloat() * 0.2f)
            val r = h * (0.012f + rnd.nextFloat() * 0.012f)
            for (i in 0 until 5) {
                val a = i * 2.0944f * 0.6f * 2f
                drawCircle(petal, r, Offset(x + kotlin.math.cos(a) * r * 1.3f, y + kotlin.math.sin(a) * r * 1.3f))
            }
            drawCircle(Color(0xFFFFD54F), r * 0.8f, Offset(x, y))
        }
    }
}
