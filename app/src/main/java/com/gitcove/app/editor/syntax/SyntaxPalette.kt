package com.gitcove.app.editor.syntax

import androidx.compose.ui.graphics.Color

/**
 * 语法风格的日 / 夜配色，取值参考 MT 管理器语法文件的内置风格表
 * （IntelliJ 日间 + Darcula 夜间，保证两种主题下都可读）。
 */
enum class TokenStyle(val day: Long, val night: Long) {
    COMMENT(0xFF8C8C8C, 0xFF808080),
    STRING(0xFF067D17, 0xFF6A8759),
    NUMBER(0xFF1750EB, 0xFF6897BB),
    KEYWORD(0xFF0033B3, 0xFFCC7832),
    KEYWORD2(0xFF871094, 0xFF9876AA),
    CONSTANT(0xFF007C7C, 0xFF6897BB),
    OPERATOR(0xFF101010, 0xFFA9B7C6),
    ANNOTATION(0xFF9E8809, 0xFFBBB529),
    DEFAULT(0xFF000000, 0xFFA9B7C6)
}

/** 解析 "#RRGGBB"；非法返回 null */
fun parseHexColor(hex: String?): Color? {
    val s = hex?.trim()?.removePrefix("#") ?: return null
    if (s.length != 6) return null
    return runCatching { Color(s.toLong(16) or 0xFF000000) }.getOrNull()
}

/** 按明暗主题解析一个风格色；def.styles 覆写优先，否则取内置表 */
fun styleColor(def: SyntaxDef?, style: TokenStyle, dark: Boolean): Color {
    val hex = def?.styles?.get(style.name)
    if (hex != null) {
        // "#日色/#夜色" 形式按主题取，单色则日夜同色
        if (hex.contains('/')) {
            val (d, n) = hex.split('/', limit = 2)
            parseHexColor(if (dark) n else d)?.let { return it }
        } else {
            parseHexColor(hex)?.let { return it }
        }
    }
    return Color(if (dark) style.night else style.day)
}
