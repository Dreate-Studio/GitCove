package com.gitcove.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import android.app.Activity

/**
 * GitCove 主题（Material You / Material Design 3）。
 *
 * - **动态取色（核心）**：Android 12+ 默认开启 [dynamicColor]，用系统按 AOSP
 *   取色逻辑从壁纸生成的调色板，应用与 System UI 同源换色（官方文档要求）；
 *   Android 12 以下 / 用户关闭时退回强调色播种的静态 M3 方案；
 * - 颜色映射见 [M3.kt]：前景用 accent、背景用 neutral、层级靠 tonal 抬升；
 * - 字体：紧凑标尺（见 [Md2Typography]）；圆角：M3 标尺，设置里三档可调；
 * - 拉伸过度滚动（stretch overscroll）：Material You 动效，恢复系统默认行为
 *   （Android 12+ 拉伸、以下回弹），不再全局禁用。
 */
@Composable
fun GitCoveTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accent: Md2Accent = Md2Accent.BLUE,
    shapeStyle: ShapeStyle = ShapeStyle.STANDARD,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current
    val (scheme, palette) = remember(dark, accent, shapeStyle, dynamicColor, context) {
        val fallback = coveColorScheme(dark, accent)
        val scheme = if (dynamicColor) coveDynamicScheme(context, dark, fallback) else fallback
        scheme to paletteFromScheme(scheme, dark)
    }

    CompositionLocalProvider(LocalCovePalette provides palette) {
        SystemBars(palette)
        // M3 色彩上下文：material3 组件（FAB / TextField / Checkbox / Switch / …）
        // 从这里取色，与 CovePalette 同源（动态取色 / 静态播种同一份 scheme）。
        // M2 MaterialTheme 继续承载排版标尺与既有组件，两层嵌套互不干扰。
        androidx.compose.material3.MaterialTheme(
            colorScheme = scheme
        ) {
            MaterialTheme(
                colors = palette.toMaterialColors(),
                typography = Md2Typography,
                shapes = coveShapes(shapeStyle),
                content = content
            )
        }
    }
}

/**
 * 系统栏（Material You：状态栏与顶部应用栏同色、导航栏跟随背景，全 tonal 无色带）。
 *
 * v0.4.8 起全版本统一 edge-to-edge（见 MainActivity）：
 * - Android 15+：statusBarColor / navigationBarColor 为空操作（系统强制透明），
 *   状态栏透出 CoveTopAppBar 铺上去的 appBar 底色；
 * - Android 14-：颜色设置仍生效，配合 CoveTopAppBar 的 safeDrawing 顶部避让，
 *   同样呈现"状态栏与应用栏同色"的效果。
 * 内容避让统一由 WindowInsets 处理（safeDrawing / imePadding / Scaffold insets）。
 * 注意：这里绝不能再调 setDecorFitsSystemWindows(true) —— SideEffect 每次重组都会
 * 重跑，会把 MainActivity 设的 edge-to-edge(false) 改回去；正是此前"部分系统上
 * 顶部工具栏又被状态栏挡住"的根因（ROM 半生效时 insets 被清零）。
 */
@Composable
private fun SystemBars(palette: CovePalette) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = findActivity(view.context)?.window ?: return
    SideEffect {
        @Suppress("DEPRECATION")
        window.statusBarColor = palette.appBar.toArgb()
        @Suppress("DEPRECATION")
        window.navigationBarColor = palette.background.toArgb()
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !palette.isDark && palette.appBar.luminance() > 0.5f
            isAppearanceLightNavigationBars = !palette.isDark && palette.background.luminance() > 0.5f
        }
    }
}

private tailrec fun findActivity(context: android.content.Context?): Activity? = when (context) {
    null -> null
    is Activity -> context
    is android.content.ContextWrapper -> findActivity(context.baseContext)
    else -> null
}

/** 按当前主题取差异对比配色 */
@Composable
fun diffColors(): DiffColors =
    if (CoveTheme.colors.isDark) DiffColors.dark() else DiffColors.light()

data class DiffColors(
    val addBg: Color,
    val delBg: Color,
    val addFg: Color,
    val delFg: Color,
    val hunkFg: Color,
    val metaFg: Color
) {
    companion object {
        fun dark() = DiffColors(DiffAddBgDark, DiffDelBgDark, DiffAddFgDark, DiffDelFgDark, DiffHunkFgDark, DiffMetaFgDark)
        fun light() = DiffColors(DiffAddBgLight, DiffDelBgLight, DiffAddFgLight, DiffDelFgLight, DiffHunkFgLight, DiffMetaFgLight)
    }
}
