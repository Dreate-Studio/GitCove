package com.gitcove.app.ui.repos

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gitcove.app.di.AppContainer
import com.gitcove.app.domain.model.RemoteInfo
import com.gitcove.app.domain.model.Repository
import com.gitcove.app.i18n.LocalStrings
import com.gitcove.app.ui.components.CoveAlertDialog
import com.gitcove.app.ui.components.CoveDivider
import com.gitcove.app.ui.components.CoveEmptyState
import com.gitcove.app.ui.components.CoveSectionTitle
import com.gitcove.app.ui.components.CoveThinProgressBar
import com.gitcove.app.ui.components.CoveTopAppBar
import com.gitcove.app.ui.components.EmptyView
import com.gitcove.app.ui.components.RepoIcons
import com.gitcove.app.ui.nav.Routes
import com.gitcove.app.ui.repos.RepoListViewModel.Item
import com.gitcove.app.ui.theme.CoveTheme
import com.gitcove.app.util.relativeTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 仓库列表页（Material You）：M3 tonal 应用栏 + 分组标题条 + 单行仓库条目 + M3 FAB。
 *
 * - 刷新加载用 2dp 细线进度条（波浪形只留给克隆等有真实进度的场景）；
 * - 长按仓库弹出常用操作菜单：推送 / 拉取 / 获取 / 仓库设置 / 删除；
 *   长按推送 / 拉取 / 获取项可指定远程执行；
 * - 仓库有 Git 操作在跑（任意入口发起，含仓库页与后台任务）时，
 *   该仓库图标外圈显示 Material You 官方环形进度（图标保持可见）。
 */
@OptIn(ExperimentalFoundationApi::class)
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
    // 长按推送/拉取/获取后待选远程的操作
    var remotePick by remember { mutableStateOf<RemotePickOp?>(null) }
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
                // 通用刷新指示：细线进度条（波浪形占用空间大，只留给真进度场景）
                CoveThinProgressBar()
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
                            onLongPush = { remotePick = RemotePickOp(item.repo, RemoteOpKind.PUSH) },
                            onLongPull = { remotePick = RemotePickOp(item.repo, RemoteOpKind.PULL) },
                            onLongFetch = { remotePick = RemotePickOp(item.repo, RemoteOpKind.FETCH) },
                            onSettings = { nav.navigate(Routes.repoSettings(item.repo.id)) },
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

    // 长按推送 / 拉取 / 获取 → 选择远程执行
    remotePick?.let { op ->
        var remotes by remember(op) { mutableStateOf<List<RemoteInfo>>(emptyList()) }
        LaunchedEffect(op) {
            remotes = withContext(Dispatchers.IO) {
                runCatching { container.gitCore.listRemotes(File(op.repo.path)) }.getOrDefault(emptyList())
            }
        }
        CoveAlertDialog(
            onDismiss = { remotePick = null },
            title = S.pickRemoteTitle,
            content = {
                Text(S.pickRemoteHint, style = MaterialTheme.typography.caption, color = c.onSurfaceVariant)
                Spacer(Modifier.size(4.dp))
                if (remotes.isEmpty()) {
                    Text(S.remoteEmpty, style = MaterialTheme.typography.body2, modifier = Modifier.padding(top = 8.dp))
                } else {
                    remotes.forEach { r ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .combinedClickable(onClick = {
                                    remotePick = null
                                    when (op.kind) {
                                        RemoteOpKind.PUSH -> vm.pushRepo(op.repo, r.name) { feedback(it) }
                                        RemoteOpKind.PULL -> vm.pullRepo(op.repo, r.name) { feedback(it) }
                                        RemoteOpKind.FETCH -> vm.fetchRepo(op.repo, r.name) { feedback(it) }
                                    }
                                })
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                when (op.kind) {
                                    RemoteOpKind.PUSH -> Icons.Filled.CloudUpload
                                    RemoteOpKind.PULL -> Icons.Filled.CloudDownload
                                    RemoteOpKind.FETCH -> Icons.Filled.Sync
                                },
                                contentDescription = null,
                                tint = c.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    r.name + if (r.isDefault) " · ${S.remoteDefaultTag}" else "",
                                    style = MaterialTheme.typography.subtitle2
                                )
                                Text(
                                    r.url,
                                    style = MaterialTheme.typography.caption,
                                    color = c.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmLabel = S.close,
            onConfirm = { remotePick = null },
            dismissLabel = S.cancel
        )
    }
}

/** 长按同步菜单项后待执行的远程操作 */
private enum class RemoteOpKind { PUSH, PULL, FETCH }

private data class RemotePickOp(val repo: Repository, val kind: RemoteOpKind)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RepoRow(
    item: Item,
    busy: Boolean,
    onClick: () -> Unit,
    onPush: () -> Unit,
    onPull: () -> Unit,
    onFetch: () -> Unit,
    onLongPush: () -> Unit,
    onLongPull: () -> Unit,
    onLongFetch: () -> Unit,
    onSettings: () -> Unit,
    onDelete: () -> Unit
) {
    val S = LocalStrings.current
    val c = CoveTheme.colors
    var menu by remember { mutableStateOf(false) }
    // 长按菜单的落点：手指按下处（行内 px 坐标）。此前菜单固定贴在行首弹出，
    // 手指在哪都从同一个位置冒出来；现在弹出位置跟着手指走。
    var pressPos by remember { mutableStateOf(Offset.Zero) }
    // 行高（px）：Popup 的 y 以锚点下沿为基准，要减掉一行高才正好落在手指处
    var rowHeight by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    // 无远端或目录异常时同步操作置灰（设置 / 删除始终可用）
    val canSync = !item.broken && !item.notGit && item.repo.remoteUrl != null && !busy
    // 长按选远程：菜单项外层挂 pointerInput 长按手势，单击仍由菜单项自身处理
    fun longPress(onLong: () -> Unit): Modifier = Modifier.pointerInput(Unit) {
        detectTapGestures(onLongPress = { onLong() })
    }
    // 每仓库自定义图标（仓库设置页可改；0 = 跟随主题 primary）
    val iconTint = RepoIcons.colorOf(item.iconColor).takeIf { it != Color.Unspecified } ?: c.primary

    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { rowHeight = it.height }
                // 只旁观按下位置、不消费事件：单击/长按判定仍由下面的 combinedClickable 负责
                // （水波纹、无障碍语义都不受影响）
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            if (e.type == PointerEventType.Press) {
                                e.changes.firstOrNull()?.let { pressPos = it.position }
                            }
                        }
                    }
                }
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧图标位：仓库图标（可自定义）保持可见；该仓库有 Git 操作在跑时
            // 图标外圈套 Material You 官方环形进度（M3 追逐弧动画）
            Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(26.dp)
                        .background(iconTint.copy(alpha = 0.13f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        RepoIcons.iconOf(item.iconKey),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                }
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 2.5.dp,
                        color = c.primary,
                        trackColor = Color.Transparent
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
        // 长按弹出常用操作菜单：同步三项可长按指定远程；附仓库设置与删除
        // 菜单从长按处冒出来（Popup 的 x 以锚点左沿、y 以锚点下沿为基准）
        DropdownMenu(
            expanded = menu,
            onDismissRequest = { menu = false },
            offset = with(density) {
                DpOffset(
                    x = pressPos.x.toDp(),
                    y = (pressPos.y - rowHeight).toDp()
                )
            }
        ) {
            SyncMenuItem(
                label = S.actPush,
                icon = Icons.Filled.CloudUpload,
                enabled = canSync,
                modifier = if (canSync) longPress { menu = false; onLongPush() } else Modifier
            ) { menu = false; onPush() }
            SyncMenuItem(
                label = S.actPull,
                icon = Icons.Filled.CloudDownload,
                enabled = canSync,
                modifier = if (canSync) longPress { menu = false; onLongPull() } else Modifier
            ) { menu = false; onPull() }
            SyncMenuItem(
                label = S.actFetch,
                icon = Icons.Filled.Sync,
                enabled = canSync,
                modifier = if (canSync) longPress { menu = false; onLongFetch() } else Modifier
            ) { menu = false; onFetch() }
            DropdownMenuItem(
                text = { Text(S.repoSettingsTitle) },
                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                onClick = { menu = false; onSettings() }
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

/**
 * 长按菜单里的同步项（推送 / 拉取 / 获取）。
 *
 * M3 的 DropdownMenuItem 虽然会把 `enabled=false` 的配色写进
 * `androidx.compose.material3.LocalContentColor`，但本项目的 Text / Icon 来自 Material 2，
 * 读的是另一个 CompositionLocal——所以只传 `enabled=false` 时点击被拦住、颜色却一点不变，
 * 看上去和可用项一模一样（实测文字色完全相同）。这里按 Material 规范显式压到 38% 不透明度，
 * 让「没有远端就不能同步」在视觉上看得出来。
 */
@Composable
private fun SyncMenuItem(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val c = CoveTheme.colors
    val color = if (enabled) c.onSurface else c.onSurface.copy(alpha = 0.38f)
    DropdownMenuItem(
        text = { Text(label, color = color) },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        },
        enabled = enabled,
        onClick = onClick,
        modifier = modifier
    )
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
