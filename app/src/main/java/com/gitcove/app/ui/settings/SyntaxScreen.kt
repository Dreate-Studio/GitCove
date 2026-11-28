package com.gitcove.app.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gitcove.app.di.AppContainer
import com.gitcove.app.editor.syntax.SyntaxDef
import com.gitcove.app.editor.syntax.SyntaxRegistry
import com.gitcove.app.i18n.LocalStrings
import com.gitcove.app.ui.components.CoveAlertDialog
import com.gitcove.app.ui.components.CoveBackButton
import com.gitcove.app.ui.components.CoveButton
import com.gitcove.app.ui.components.CoveDivider
import com.gitcove.app.ui.components.CoveSectionTitle
import com.gitcove.app.ui.components.CoveTopAppBar
import com.gitcove.app.ui.theme.CoveTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 语法高亮管理页（设置二级页）：
 * - 列出内置与导入的语法（名称 · 扩展名 · 来源）；
 * - 通过系统文件选择器导入 JSON 语法文件（同名覆盖更新）；
 * - 导入的语法可删除；编辑器 / 差异 / 冲突视图即刻生效（注册表统一缓存）。
 */
@Composable
fun SyntaxScreen(
    container: AppContainer,
    nav: androidx.navigation.NavHostController
) {
    val S = LocalStrings.current
    val c = CoveTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    // 版本号驱动列表刷新（导入 / 删除后 +1）
    var version by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<SyntaxDef?>(null) }
    var toast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toast) {
        toast?.let {
            snackbar.showSnackbar(it)
            toast = null
        }
    }

    // 系统文件选择器导入（SAF，单选；内容校验失败给可读提示）
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { ins ->
                    ins.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()
            val def = text?.let { SyntaxRegistry.import(context, it) }
            withContext(Dispatchers.Main) {
                toast = if (def != null) S.syntaxImportedDone(def.name) else S.syntaxImportFailed
                version++
            }
        }
    }

    Scaffold(
        topBar = {
            CoveTopAppBar(
                title = S.navSyntax,
                navigationIcon = { CoveBackButton { nav.popBackStack() } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        backgroundColor = c.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                CoveButton(
                    text = S.syntaxImportBtn,
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    S.syntaxHint,
                    style = MaterialTheme.typography.caption,
                    color = c.onSurfaceVariant
                )
            }
            CoveSectionTitle(S.navSyntax)

            // 导入 / 删除后 version 变化 → 重新读取注册表
            val syntaxes = remember(version) { SyntaxRegistry.all(context) }
            LazyColumn(Modifier.fillMaxSize()) {
                items(syntaxes, key = { it.name }) { def ->
                    val imported = remember(def.name, version) { SyntaxRegistry.isImported(context, def) }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                S.syntaxBadgeOf(def.name, def.extensions.joinToString(" ") { ".$it" }),
                                style = MaterialTheme.typography.subtitle2
                            )
                            Text(
                                if (imported) S.syntaxImported else S.syntaxBuiltIn,
                                style = MaterialTheme.typography.caption,
                                color = if (imported) c.primary else c.onSurfaceVariant
                            )
                        }
                        if (imported) {
                            IconButton(onClick = { pendingDelete = def }) {
                                Icon(
                                    Icons.Outlined.Delete,
                                    contentDescription = S.delete,
                                    tint = c.error,
                                    modifier = Modifier.width(24.dp)
                                )
                            }
                        }
                    }
                    CoveDivider(insetStart = 12)
                }
            }
        }
    }

    if (pendingDelete != null) {
        val def = pendingDelete!!
        CoveAlertDialog(
            onDismiss = { pendingDelete = null },
            title = S.delete,
            content = { Text(S.syntaxDeleteConfirm(def.name), style = MaterialTheme.typography.body2) },
            confirmLabel = S.delete,
            danger = true,
            onConfirm = {
                SyntaxRegistry.delete(context, def.name)
                pendingDelete = null
                toast = S.syntaxDeleted
                version++
            },
            dismissLabel = S.cancel
        )
    }
}
