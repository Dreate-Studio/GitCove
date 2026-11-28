package com.gitcove.app.ui.theme

import androidx.compose.material.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * GitCove 调色板 / 字体 / 圆角层（Material You）。
 *
 * 颜色生成已迁至 [M3.kt]：M3 ColorScheme（动态取色或静态回退）→ CovePalette。
 * 本文件只保留 CovePalette 数据结构、强调色枚举、字体标尺与圆角标尺。
 */

/**
 * 静态回退方案的强调色（Android 12 以下 / 关闭动态取色时使用）；
 * Material You 动态取色开启时颜色由系统按壁纸生成，不使用本枚举。
 */
enum class Md2Accent(
    val value: Int,
    val darkPrimary: Color,
    val lightPrimary: Color
) {
    /** 天蓝：默认 */
    BLUE(0, Color(0xFF76D1FF), Color(0xFF14678F)),
    /** 湾青：GitCove 品牌色 */
    TEAL(1, Color(0xFF4DD8C0), Color(0xFF00695C)),
    /** 靛紫 */
    INDIGO(2, Color(0xFFB69CFF), Color(0xFF4F3BA8)),
    /** 珊瑚 */
    CORAL(3, Color(0xFFFF9E8A), Color(0xFFB23B27)),
    /** 琥珀 */
    AMBER(4, Color(0xFFF2C46B), Color(0xFF7A5400));

    companion object {
        fun from(value: Int) = entries.firstOrNull { it.value == value } ?: BLUE
    }
}

/**
 * GitCove 颜色令牌（M3 语义的扁平化视图）：
 * 全 app 通过 `CoveTheme.colors.xxx` 取色，映射规则见 [paletteFromScheme]。
 */
@Immutable
data class CovePalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val error: Color,
    val onError: Color,
    /** 顶部应用栏 / Tab 行（M3 tonal surface，无投影） */
    val appBar: Color,
    val onAppBar: Color,
    val isDark: Boolean
) {
    /** 转换到 MD2 MaterialTheme.colors（旧组件层仍基于 Compose Material 1.x） */
    fun toMaterialColors() = if (isDark) {
        androidx.compose.material.darkColors(
            primary = primary,
            secondary = secondary,
            background = background,
            surface = surface,
            error = error,
            onPrimary = onPrimary,
            onSecondary = onSecondary,
            onBackground = onBackground,
            onSurface = onSurface,
            onError = onError
        )
    } else {
        androidx.compose.material.lightColors(
            primary = primary,
            secondary = secondary,
            background = background,
            surface = surface,
            error = error,
            onPrimary = onPrimary,
            onSecondary = onSecondary,
            onBackground = onBackground,
            onSurface = onSurface,
            onError = onError
        )
    }
}

/** 感知亮度（0-1，Rec.601 系数）：状态栏图标明暗、色块对勾颜色判断用 */
fun Color.luminance(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

val LocalCovePalette = staticCompositionLocalOf {
    paletteFromScheme(coveColorScheme(dark = true, accent = Md2Accent.BLUE), dark = true)
}

/** 主题令牌访问入口：`CoveTheme.colors.primary` */
object CoveTheme {
    val colors: CovePalette
        @ReadOnlyComposable
        @androidx.compose.runtime.Composable
        get() = LocalCovePalette.current
}

/** Material You 字体标尺：工具型高信息密度界面，略紧凑于 M3 默认 */
val Md2Typography = Typography(
    h1 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, fontSize = 88.sp, lineHeight = 100.sp, letterSpacing = -1.5.sp),
    h2 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, fontSize = 56.sp, lineHeight = 64.sp, letterSpacing = -0.5.sp),
    h3 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = 0.sp),
    h4 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp, letterSpacing = 0.25.sp),
    h5 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = 0.sp),
    h6 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = 0.15.sp),
    subtitle1 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.15.sp),
    subtitle2 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 13.5.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    body1 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp, letterSpacing = 0.15.sp),
    body2 = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp, letterSpacing = 0.2.sp),
    button = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp),
    caption = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 11.5.sp, lineHeight = 15.sp, letterSpacing = 0.25.sp),
    overline = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.8.sp)
)

/** 主题模式：0 跟随系统 / 1 深色 / 2 浅色（展示文案见 Strings.themeSystem/themeDark/themeLight） */
enum class ThemeMode(val value: Int) {
    SYSTEM(0), DARK(1), LIGHT(2);

    companion object {
        fun from(value: Int) = entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

/** 圆角风格：0 标准（M3 默认 8/12/16） / 1 圆润 / 2 紧凑 */
enum class ShapeStyle(val value: Int) {
    STANDARD(0), ROUNDED(1), COMPACT(2);

    companion object {
        fun from(value: Int) = entries.firstOrNull { it.value == value } ?: STANDARD
    }
}

private fun shapesOf(small: Int, medium: Int, large: Int) = androidx.compose.material.Shapes(
    small = androidx.compose.foundation.shape.RoundedCornerShape(small.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(medium.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(large.dp)
)

/** M3 圆角标尺：标准 8/12/16，圆润 12/16/24，紧凑 4/6/8 */
fun coveShapes(style: ShapeStyle): androidx.compose.material.Shapes = when (style) {
    ShapeStyle.STANDARD -> shapesOf(8, 12, 16)
    ShapeStyle.ROUNDED -> shapesOf(12, 16, 24)
    ShapeStyle.COMPACT -> shapesOf(4, 6, 8)
}
