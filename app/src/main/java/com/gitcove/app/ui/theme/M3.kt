package com.gitcove.app.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import android.content.Context

/**
 * Material You（Material Design 3）色板内核。
 *
 * 严格践行 source.android.com 的 Material You 规范：
 * - **动态取色**：Android 12+ 上用系统按 AOSP 取色逻辑生成的
 *   dynamicLight/DarkColorScheme（5 个色调调色板 × 13 色阶 → 65 属性），
 *   应用随壁纸换色，与 System UI 同源；
 * - **前景用 accent、背景用 neutral**：背景/表面取 neutral 调色板
 *   （dynamic scheme 的 surface 系），强调与容器色取 accent 调色板；
 * - **层级靠色调不靠投影**：背景 = surface，卡片 = surfaceContainerLow，
 *   应用栏 / 分组条 / 输入框底 = surfaceContainer，全用 tonal 抬升；
 * - **暗色主题**：同一源色按明暗映射到对应色阶（primary 浅色取低明阶、
 *   深色取高明阶），保证对比度。
 *
 * 无法动态取色时（Android 12 以下 / 用户关闭），退回 [Md2Accent] 播种的
 * 静态 M3 方案，形态与动态方案一致。
 */

/** 静态方案的 accent 种子（亮色用低明阶深种、暗色用高明阶亮种） */
private fun accentSeed(dark: Boolean, accent: Md2Accent): Color =
    if (dark) accent.darkPrimary else accent.lightPrimary

private fun Color.onColorFor(): Color =
    if (luminance() > 0.5f) Color(0xFF10151A) else Color.White

private fun Color.mix(other: Color, ratio: Float): Color = Color(
    red + (other.red - red) * ratio,
    green + (other.green - green) * ratio,
    blue + (other.blue - blue) * ratio,
    alpha
)

/** 静态 M3 中性面板：与动态方案的层级结构对齐（背景 < 卡片 < 应用栏/输入框底） */
private fun neutralColors(dark: Boolean): ColorScheme {
    return if (dark) darkColorScheme(
        background = Color(0xFF101418),
        surface = Color(0xFF101418),
        onBackground = Color(0xFFE2E6E9),
        onSurface = Color(0xFFE2E6E9),
        surfaceContainerLowest = Color(0xFF0B0E11),
        surfaceContainerLow = Color(0xFF171C21),
        surfaceContainer = Color(0xFF1B2127),
        surfaceContainerHigh = Color(0xFF262D34),
        surfaceContainerHighest = Color(0xFF31383F),
        surfaceVariant = Color(0xFF232B31),
        onSurfaceVariant = Color(0xFFA3AEB5),
        outline = Color(0xFF8A97A0),
        outlineVariant = Color(0xFF3B464C),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF5C1109)
    ) else lightColorScheme(
        background = Color(0xFFF6F8FA),
        surface = Color(0xFFF6F8FA),
        onBackground = Color(0xFF12181C),
        onSurface = Color(0xFF12181C),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF1F5F8),
        surfaceContainer = Color(0xFFE9EEF2),
        surfaceContainerHigh = Color(0xFFE1E7EC),
        surfaceContainerHighest = Color(0xFFD8DFE5),
        surfaceVariant = Color(0xFFE9EEF2),
        onSurfaceVariant = Color(0xFF4A555B),
        outline = Color(0xFF6B7780),
        outlineVariant = Color(0xFFC3CBD1),
        error = Color(0xFFB3261E),
        onError = Color.White
    )
}

/** 强调色三件套（primary / secondary / tertiary + 容器色）按 M3 语义落到静态方案 */
private fun accentColors(scheme: ColorScheme, dark: Boolean, accent: Md2Accent): ColorScheme {
    val p = accentSeed(dark, accent)
    val s = if (dark) p.mix(Color(0xFF9ADBC4), 0.55f) else Color(0xFF0F7A65)
    val t = if (dark) Color(0xFFF2C46B) else Color(0xFF8A6100)
    val pContainer = p.mix(if (dark) Color.Black else Color.White, if (dark) 0.72f else 0.82f)
    val sContainer = if (dark) Color(0xFF12312B) else Color(0xFFC9F0E4)
    val tContainer = if (dark) Color(0xFF3A2E12) else Color(0xFFFFE7B3)
    return with(scheme) {
        copy(
            primary = p,
            onPrimary = p.onColorFor(),
            primaryContainer = pContainer,
            onPrimaryContainer = p.mix(if (dark) Color.White else Color.Black, if (dark) 0.55f else 0.45f),
            secondary = s,
            onSecondary = s.onColorFor(),
            secondaryContainer = sContainer,
            onSecondaryContainer = if (dark) Color(0xFFA8E6D2) else Color(0xFF00332A),
            tertiary = t,
            onTertiary = t.onColorFor(),
            tertiaryContainer = tContainer,
            onTertiaryContainer = if (dark) Color(0xFFFFE3AE) else Color(0xFF2C2000)
        )
    }
}

/** 静态 M3 色方案（Android 12 以下 / 关闭动态取色时的回退） */
fun coveColorScheme(dark: Boolean, accent: Md2Accent): ColorScheme =
    accentColors(neutralColors(dark), dark, accent)

/**
 * Material You 动态取色：Android 12+ 由系统按 AOSP 逻辑从壁纸提取，
 * 与 System UI 同一调色板；低版本 / 取色异常（如测试环境）回退静态方案。
 */
fun coveDynamicScheme(context: Context, dark: Boolean, fallback: ColorScheme): ColorScheme {
    if (Build.VERSION.SDK_INT < 31) return fallback
    return runCatching {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }.getOrDefault(fallback)
}

/**
 * M3 ColorScheme → CovePalette 映射（文档语义落地）：
 * 前景元素取 accent 色（primary/secondary/tertiary 系），
 * 背景元素取 neutral 色（surface/surfaceContainer 系），
 * 层级 = tonal 抬升（containerLow < container < containerHigh）。
 */
fun paletteFromScheme(scheme: ColorScheme, dark: Boolean): CovePalette = CovePalette(
    primary = scheme.primary,
    onPrimary = scheme.onPrimary,
    primaryContainer = scheme.primaryContainer,
    onPrimaryContainer = scheme.onPrimaryContainer,
    secondary = scheme.secondary,
    onSecondary = scheme.onSecondary,
    secondaryContainer = scheme.secondaryContainer,
    onSecondaryContainer = scheme.onSecondaryContainer,
    tertiary = scheme.tertiary,
    onTertiary = scheme.onTertiary,
    tertiaryContainer = scheme.tertiaryContainer,
    onTertiaryContainer = scheme.onTertiaryContainer,
    background = scheme.surface,                 // neutral1：最常用背景
    onBackground = scheme.onSurface,
    surface = scheme.surfaceContainerLow,        // 卡片 / 编辑器：略抬升面
    onSurface = scheme.onSurface,
    surfaceVariant = scheme.surfaceContainer,    // 分组条 / 输入框底：更高抬升面（neutral2）
    onSurfaceVariant = scheme.onSurfaceVariant,
    outline = scheme.outlineVariant,             // 描边 / 分隔线用 M3 outlineVariant
    error = scheme.error,
    onError = scheme.onError,
    appBar = scheme.surfaceContainer,            // M3 顶栏：tonal surface，无投影
    onAppBar = scheme.onSurface,
    isDark = dark
)
