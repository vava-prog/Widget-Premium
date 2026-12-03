package com.vava.widgetpremium

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Color

/** Bảng màu sáng của ứng dụng: nền trắng xanh xám nhạt, xanh dương chủ đạo. */
object AppColors {
    val Blue = Color(0xFF2F6FE4)
    val BlueSoft = Color(0xFFE3EDFD)
    val Background = Color(0xFFF4F7FB)
    val Card = Color.White
    val Tile = Color(0xFFF3F6FB)
    val Ink = Color(0xFF16202E)
    val Muted = Color(0xFF6B7A8F)
    /** Chữ ngày âm trong lưới lịch: đậm hơn Muted để đạt tương phản khoảng 8:1 trên nền trắng. */
    val LunarText = Color(0xFF3E4C60)
    val Amber = Color(0xFFF2A516)
    val Orange = Color(0xFFF26B3A)
}

/** Giao diện sáng cố định (không đổi theo chế độ tối của hệ thống). */
@Composable
fun WidgetPremiumTheme(textPercent: Int = AppTextScale.DEFAULT, content: @Composable () -> Unit) {
    val base = LocalDensity.current
    val density = Density(base.density, base.fontScale * AppTextScale.factor(textPercent))
    CompositionLocalProvider(LocalDensity provides density) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = AppColors.Blue,
            onPrimary = Color.White,
            primaryContainer = AppColors.BlueSoft,
            onPrimaryContainer = Color(0xFF123A8A),
            secondaryContainer = AppColors.BlueSoft,
            onSecondaryContainer = Color(0xFF123A8A),
            background = AppColors.Background,
            onBackground = AppColors.Ink,
            surface = AppColors.Card,
            onSurface = AppColors.Ink,
            surfaceVariant = AppColors.Tile,
            onSurfaceVariant = AppColors.Muted,
            surfaceContainerHighest = AppColors.Card,
            surfaceContainerHigh = AppColors.Card,
            surfaceContainer = AppColors.Tile,
            outline = Color(0xFFC5D0DE),
            outlineVariant = Color(0xFFE1E8F1)
        ),
        content = content
    )
    }
}
