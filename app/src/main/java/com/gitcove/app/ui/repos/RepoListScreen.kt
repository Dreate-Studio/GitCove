package com.gitcove.app.ui.repos

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gitcove.app.di.AppContainer
import com.gitcove.app.i18n.LocalStrings
import com.gitcove.app.ui.components.CoveAlertDialog
import com.gitcove.app.ui.components.CoveDivider
import com.gitcove.app.ui.components.CoveEmptyState
import com.gitcove.app.ui.components.CoveProgressBar
import com.gitcove.app.ui.components.CoveSectionTitle
import com.gitcove.app.ui.components.CoveTopAppBar
import com.gitcove.app.ui.components.CoveWavyCircularProgress
import com.gitcove.app.ui.components.EmptyView
import com.gitcove.app.ui.nav.Routes
import com.gitcove.app.ui.repos.RepoListViewModel.Item
import com.gitcove.app.ui.theme.CoveTheme
import com.gitcove.app.util.relativeTime
import kotlinx.coroutines.launch

/**
 * 仓库列表页（Material You）：M3 tonal 应用栏 + 分组标题条 + 单行仓库条目 + M3 FAB。
 *
 * - 长按仓库弹出常用操作菜单：推送 / 拉取 / 获取 / 删除；
 * - 仓库有 Git 操作在跑（任意入口发起，含仓库页与后台自动同步）时，
 *   该仓库图标位置显示圆波浪进度条（AppContainer.busyRepoIds 全局标记）。
 */
@Composable
fun RepoListScreen(container: AppContainer, nav: androidx.navigation.NavHostController) {
    val S = LocalStrings.current
    val c = CoveTheme.colors
    val vm: RepoListViewModel = viewModel(factory = com.gitcove.app.util.vmFactory { RepoListViewModel(container) })
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var deleteTarget by remember { mutableStateOf<Item?>(null) }
    // 默认仅从列表移除；勾选才连磁盘文件一起删（防误删整个仓库目录）
    var deleteFiles by remember { mutableStateOf(false) }
    // 全局忙碌仓库：直接订阅容器状态，仓库页发起的同步也能在这里看到
    val busyIds = container.busyRepoIds.value

    fun feedback(msg: String) = scope.launch { snackbar.showSnackbar(msg) }

    LaunchedEffect(Unit) { vm.refresh() }

    Scaffold(
        topBar = {
            CoveTopAppBar(
                title = S.appName,
                actions = {
                    IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) {
                        Icon(Icons.Filled.Settings, contentDescription = S.settings, modifier = Modifier.size(20.dp))
                    }
                }
            )
        },
        floatingActionButton = {
            // M3 FAB：primaryContainer 药丸方圆造型，tonal 无投影（层级靠色）
            FloatingActionButton(
                onClick = { nav.navigate(Routes.CLONE) },
                containerColor = c.primaryContainer,
                contentColor = c.onPrimaryContainer
            ) {
                Icon(Icons.Filled.Add, contentDescription = S.cloneOrCreate, modifier = Modifier.size(22.dp))
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
        backgroundColor = c.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (vm.loading) {
                CoveProgressBar()
            }
            if (vm.items.isEmpty() && !vm.loading) {
                EmptyView(
                    text = S.emptyRepos,
                    icon = Icons.Outlined.AccountTree,
                    action = {
                        TextButton(onClick = { nav.navigate(Routes.CLONE) }) {
                            Text(S.cloneOrCreateRepo, style = MaterialTheme.typography.button, color = c.primary)
                        }
                    }
                )
            } else {
                CoveSectionTitle(text = S.sectionRepos, trailing = "${vm.items.size}")
                LazyColumn(Modifier.fillMaxSize()) {
                    items(vm.items, key = { it.repo.id }) { item ->
                        RepoRow(
                            item = item,
                            busy = item.repo.id in busyIds,
                            onClick = { nav.navigate(Routes.repo(item.repo.id)) },
                            onPush = { vm.pushRepo(item.repo) { feedback(it) } },
                            onPull = { vm.pullRepo(item.repo) { feedback(it) } },
                            onFetch = { vm.fetchRepo(item.repo) { feedback(it) } },
                            onDelete = { deleteTarget = item }
                        )
                        CoveDivider()
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        CoveAlertDialog(
            onDismiss = { deleteTarget = null },
            title = S.deleteRepo,
            content = {
                Text(S.deleteRepoConfirm(target.repo.name), style = MaterialTheme.typography.body2)
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = deleteFiles,
                        onCheckedChange = { deleteFiles = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = c.error,
                            checkmarkColor = c.onError
                        )
                    )
                    Text(
                        S.deleteRepoAlsoFiles,
                        style = MaterialTheme.typography.caption,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            },
            confirmLabel = S.delete,
            danger = true,
            onConfirm = {
                vm.delete(target.repo, deleteFiles) { feedback(it) }
                deleteTarget = null
            },
            dismissLabel = S.cancel
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RepoRow(
    item: Item,
    busy: Boolean,
    onClick: () -> Unit,
    onPush: () -> Unit,
    onPull: () -> Unit,
    onFetch: () -> Unit,
    onDelete: () -> Unit
) {
    val S = LocalStrings.current
    val c = CoveTheme.colors
    var menu by remember { mutableStateOf(false) }
    // 无远端或目录异常时同步操作置灰（删除始终可用）
    val canSync = !item.broken && !item.notGit && item.repo.remoteUrl != null && !busy
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧图标位：M3 圆形 tonal 底 + 图标；该仓库有 Git 操作在跑时
            // 原位换圆波浪进度（推送 / 拉取 / 获取 / 提交 / 自动同步）
            Box(
                Modifier
                    .size(32.dp)
                    .background(c.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (busy) {
                    CoveWavyCircularProgress(progress = null, diameter = 24.dp)
                } else {
                    Icon(
                        Icons.Outlined.AccountTree,
                        contentDescription = null,
                        tint = c.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.repo.name,
                    style = MaterialTheme.typography.subtitle2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    if (item.broken) append(S.repoDirUnavailable)
                    else if (item.notGit) append(S.notGitRepoMeta)
                    else {
                        append(item.repo.currentBranch.ifBlank { S.unknownBranch })
                        item.repo.remoteUrl?.let { append("  ·  ").append(it.substringAfter("://").substringBefore('/')) }
                        item.repo.lastSync?.let { append("  ·  ").append(S.syncedAt(relativeTime(it, S))) }
                    }
                }
                Text(
                    meta,
                    style = MaterialTheme.typography.caption,
                    color = c.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (item.conflicts > 0) {
                BadgeText(S.conflictsBadge(item.conflicts), c.error)
                Spacer(Modifier.width(5.dp))
            }
            if (item.dirty > 0) {
                BadgeText(S.changesBadge(item.dirty), c.tertiary)
                Spacer(Modifier.width(5.dp))
            }
            if (item.ahead > 0) BadgeText("↑${item.ahead}", c.secondary)
            if (item.behind > 0) BadgeText("↓${item.behind}", c.secondary)
        }
        // 长按弹出常用操作菜单（M3：同步四件套 + 删除；无远端时同步置灰）
        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false }
        ) {
            DropdownMenuItem(
                text = { Text(S.actPush) },
                leadingIcon = { Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp)) },
                enabled = canSync,
                onClick = { menu = false; onPush() }
            )
            DropdownMenuItem(
                text = { Text(S.actPull) },
                leadingIcon = { Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp)) },
                enabled = canSync,
                onClick = { menu = false; onPull() }
            )
            DropdownMenuItem(
                text = { Text(S.actFetch) },
                leadingIcon = { Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp)) },
                enabled = canSync,
                onClick = { menu = false; onFetch() }
            )
            CoveDivider()
            DropdownMenuItem(
                text = { Text(S.delete, color = c.error) },
                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = c.error, modifier = Modifier.size(18.dp)) },
                onClick = { menu = false; onDelete() }
            )
        }
    }
}

@Composable
private fun BadgeText(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.overline,
        color = color,
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    )
}
