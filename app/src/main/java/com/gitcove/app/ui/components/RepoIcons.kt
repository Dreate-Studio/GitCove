package com.gitcove.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * 仓库图标（每仓库设置，v1.4.0）：10 个内置图标键 + 10 色调色板。
 * iconKey 存 RepoSettings.iconKey；iconColor 存 ARGB（0 = 跟随主题 primary）。
 */
object RepoIcons {

    val keys = listOf(
        "account_tree", "folder", "code", "description", "cloud",
        "terminal", "book", "star", "lock", "analytics"
    )

    fun iconOf(key: String): ImageVector = when (key) {
        "folder" -> Icons.Outlined.Folder
        "code" -> Icons.Outlined.Code
        "description" -> Icons.Outlined.Description
        "cloud" -> Icons.Outlined.Cloud
        "terminal" -> Icons.Outlined.Terminal
        "book" -> Icons.Outlined.MenuBook
        "star" -> Icons.Outlined.Star
        "lock" -> Icons.Outlined.Lock
        "analytics" -> Icons.Outlined.Analytics
        else -> Icons.Outlined.AccountTree
    }

    /** 调色板（ARGB），与 RepoSettings.iconColor 对应；index 0-9 */
    val palette: List<Color> = listOf(
        Color(0xFF4C8DFF), Color(0xFF22A06B), Color(0xFF9B6BFF), Color(0xFFFF8A3D),
        Color(0xFFE5484D), Color(0xFF00A5CF), Color(0xFFE36BAE), Color(0xFFB8860B),
        Color(0xFF6B7DE3), Color(0xFF7A8A99)
    )

    /** 设置里的颜色取整条调色板 */
    fun colorOf(argb: Int): Color =
        if (argb == 0) Color.Unspecified else Color(argb)
}
