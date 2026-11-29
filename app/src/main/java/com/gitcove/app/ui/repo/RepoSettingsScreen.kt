package com.gitcove.app.ui.repo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.gitcove.app.data.store.RepoSettings
import com.gitcove.app.di.AppContainer
import com.gitcove.app.domain.model.RemoteInfo
import com.gitcove.app.i18n.LocalStrings
import com.gitcove.app.ui.components.CoveAlertDialog
import com.gitcove.app.ui.components.CoveBackButton
import com.gitcove.app.ui.components.CoveChip
import com.gitcove.app.ui.components.CoveDivider
import com.gitcove.app.ui.components.CoveSectionTitle
import com.gitcove.app.ui.components.CoveTextField
import com.gitcove.app.ui.components.CoveTopAppBar
import com.gitcove.app.ui.components.RepoIcons
import com.gitcove.app.ui.theme.CoveTheme
import com.gitcove.app.work.AutoCommitWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 仓库独立设置页（v1.4.0）：独立于软件全局设置，每个仓库单独存储。
 *
 * - 基本信息：仓库名称（RepoStore）、图标 + 颜色（RepoSettingsStore）；
 * - 自动提交：开关 / 间隔 / 提交后自动推送 / 提交信息模板
 *   （AutoCommitWorker 周期任务，按仓库唯一名调度）；
 * - 远程管理：列表 / 添加 / 改 URL / 删除——直接写仓库 .git/config（JGit remote 命令），
 *   origin 变更同步回 RepoStore 的 remoteUrl 缓存。
 */
@Composable
fun RepoSettingsScreen(container: AppContainer, nav: androidx.navigation.NavHostController, repoId: Long) {
    val S = LocalStrings.current
    val c = CoveTheme.colors
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var repoName by remember { mutableStateOf("") }
    var settings by remember { mutableStateOf(RepoSettings()) }
    var remotes by remember { mutableStateOf<List<RemoteInfo>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    // 远程编辑对话框：null=关；editingRemote=null+open=新增，非空=编辑
    var remoteDialogOpen by remember { mutableStateOf(false) }
    var editingRemote by remember { mutableStateOf<RemoteInfo?>(null) }
    var deleteRemoteTarget by remember { mutableStateOf<RemoteInfo?>(null) }

    fun feedback(msg: String) = scope.launch { snackbar.showSnackbar(msg) }

    fun reload() {
        scope.launch(Dispatchers.IO) {
            val repo = container.repoStore.get(repoId)
            repoName = repo?.name.orEmpty()
            settings = container.repoSettings.get(repoId)
            remotes = repo?.let { container.gitCore.listRemotes(File(it.path)) } ?: emptyList()
            loaded = true
        }
    }
    LaunchedEffect(repoId) { reload() }

    /** 保存设置并按需重排自动提交任务 */
    fun saveSettings(s: RepoSettings) {
        settings = s
        scope.launch(Dispatchers.IO) {
            container.repoSettings.save(repoId, s)
            if (s.autoCommitEnabled) AutoCommitWorker.schedule(container.appContext, repoId, s.autoCommitIntervalMin)
            else AutoCommitWorker.cancel(container.appContext, repoId)
        }
    }

    Scaffold(
        topBar = {
            CoveTopAppBar(
                title = S.repoSettingsTitle,
                navigationIcon = { CoveBackButton { nav.popBackStack() } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        backgroundColor = c.background
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            if (!loaded) return@Column

            // ── 基本信息：名称 ──
            CoveSectionTitle(S.sectionBasic)
            var nameDraft by remember(repoName) { mutableStateOf(repoName) }
            Column(Modifier.padding(horizontal = 12.dp)) {
                CoveTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = S.repoNameLabel,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        val n = nameDraft.trim()
                        if (n.isNotEmpty()) {
                            scope.launch(Dispatchers.IO) {
                                container.repoStore.updateName(repoId, n)
                                container.opLog.append("repo", "Rename: $n")
                            }
                            feedback(S.nameSaved)
                        }
                    },
                    enabled = nameDraft.trim().isNotEmpty() && nameDraft.trim() != repoName
                ) { Text(S.save) }
            }
            Spacer(Modifier.height(8.dp))

            // ── 图标：内置图标网格 + 调色板 ──
            CoveSectionTitle(S.iconLabel)
            val iconColorResolved = settings.iconColor.takeIf { it != 0 }?.let { Color(it) } ?: c.primary
            Column(Modifier.padding(horizontal = 12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
                    RepoIcons.keys.forEach { key ->
                        val selected = settings.iconKey == key
                        Box(
                            Modifier
                                .padding(horizontal = 5.dp)
                                .size(42.dp)
                                .background(iconColorResolved.copy(alpha = if (selected) 0.17f else 0.09f), CircleShape)
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) c.primary else c.outline.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable { saveSettings(settings.copy(iconKey = key)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                RepoIcons.iconOf(key),
                                contentDescription = key,
                                tint = iconColorResolved,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(S.iconColorLabel, style = MaterialTheme.typography.caption, color = c.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                LazyRow {
                    item {
                        // 首项 = 跟随主题
                        Box(
                            Modifier
                                .padding(end = 10.dp)
                                .size(28.dp)
                                .background(c.primary.copy(alpha = 0.16f), CircleShape)
                                .border(
                                    width = if (settings.iconColor == 0) 2.dp else 1.dp,
                                    color = if (settings.iconColor == 0) c.primary else c.outline.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable { saveSettings(settings.copy(iconColor = 0)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = c.primary, modifier = Modifier.size(14.dp))
                        }
                    }
                    items(RepoIcons.palette) { color ->
                        val argb = color.toArgb()
                        Box(
                            Modifier
                                .padding(end = 10.dp)
                                .size(28.dp)
                                .background(color, CircleShape)
                                .border(
                                    width = if (settings.iconColor == argb) 2.dp else 1.dp,
                                    color = if (settings.iconColor == argb) c.primary else c.outline.copy(alpha = 0.5f),
                                    shape = CircleShape
                                )
                                .clickable { saveSettings(settings.copy(iconColor = argb)) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // ── 自动提交 ──
            CoveSectionTitle(S.autoCommitSection)
            Column(Modifier.padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(S.autoCommitDesc, style = MaterialTheme.typography.caption, color = c.onSurfaceVariant)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            if (settings.autoCommitEnabled) S.autoCommitOn(settings.autoCommitIntervalMin) else S.autoCommitOff,
                            style = MaterialTheme.typography.caption,
                            color = c.primary
                        )
                    }
                    Switch(
                        checked = settings.autoCommitEnabled,
                        onCheckedChange = { on -> saveSettings(settings.copy(autoCommitEnabled = on)) }
                    )
                }
                if (settings.autoCommitEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Row {
                        listOf(15, 30, 60).forEach { min ->
                            CoveChip(
                                label = S.everyNMinutes(min),
                                selected = settings.autoCommitIntervalMin == min,
                                onClick = { saveSettings(settings.copy(autoCommitIntervalMin = min)) },
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(S.autoCommitPushLabel, style = MaterialTheme.typography.body2)
                            Text(S.autoCommitPushDesc, style = MaterialTheme.typography.caption, color = c.onSurfaceVariant)
                        }
                        Switch(
                            checked = settings.autoCommitPush,
                            onCheckedChange = { on -> saveSettings(settings.copy(autoCommitPush = on)) }
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    CoveTextField(
                        value = settings.autoCommitMessage,
                        onValueChange = { saveSettings(settings.copy(autoCommitMessage = it)) },
                        label = S.autoCommitMessageLabel,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            // ── 远程管理（写 .git/config） ──
            CoveSectionTitle(S.remoteSection)
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(S.remoteHint, style = MaterialTheme.typography.caption, color = c.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                if (remotes.isEmpty()) {
                    Text(S.remoteEmpty, style = MaterialTheme.typography.body2, modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    remotes.forEach { r ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    r.name + if (r.isDefault) " · ${S.remoteDefaultTag}" else "",
                                    style = MaterialTheme.typography.subtitle2
                                )
                                Text(
                                    r.url,
                                    style = MaterialTheme.typography.caption,
                                    color = c.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = S.editRemote,
                                tint = c.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable {
                                        editingRemote = r
                                        remoteDialogOpen = true
                                    }
                            )
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = S.deleteRemoteTitle,
                                tint = c.error,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { deleteRemoteTarget = r }
                            )
                        }
                        CoveDivider()
                    }
                }
                TextButton(onClick = { editingRemote = null; remoteDialogOpen = true }) {
                    Text(S.addRemote, color = c.primary)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // ── 添加 / 编辑远程对话框 ──
    if (remoteDialogOpen) {
        var nameDraft by remember { mutableStateOf(editingRemote?.name.orEmpty()) }
        var urlDraft by remember { mutableStateOf(editingRemote?.url.orEmpty()) }
        CoveAlertDialog(
            onDismiss = { remoteDialogOpen = false },
            title = if (editingRemote == null) S.addRemote else S.editRemote,
            content = {
                CoveTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = S.remoteNameLabel,
                    singleLine = true,
                    enabled = editingRemote == null,  // Git 惯例：remote 名不重命名，删了重加
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                CoveTextField(
                    value = urlDraft,
                    onValueChange = { urlDraft = it },
                    label = S.remoteUrlLabel,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmLabel = S.save,
            confirmEnabled = nameDraft.trim().matches(Regex("[A-Za-z0-9._-]+")) && urlDraft.trim().isNotEmpty(),
            onConfirm = {
                val name = nameDraft.trim()
                val url = urlDraft.trim()
                scope.launch(Dispatchers.IO) {
                    val dir = container.repoStore.get(repoId)?.let { File(it.path) }
                    if (dir != null) {
                        val result = if (editingRemote == null) {
                            container.gitCore.addRemote(dir, name, url)
                                .map { container.strings.remoteAdded(name) }
                        } else {
                            container.gitCore.setRemoteUrl(dir, name, url)
                                .map { container.strings.remoteUpdated(name) }
                        }
                        // origin 变更同步回仓库元数据的 remoteUrl 缓存
                        if (name == "origin") container.repoStore.updateRemote(repoId, url)
                        withContext(Dispatchers.Main) {
                            remoteDialogOpen = false
                            feedback(result.getOrElse { it.message ?: "error" })
                            reload()
                        }
                    }
                }
            },
            dismissLabel = S.cancel
        )
    }

    // ── 删除远程确认 ──
    deleteRemoteTarget?.let { target ->
        CoveAlertDialog(
            onDismiss = { deleteRemoteTarget = null },
            title = S.deleteRemoteTitle,
            content = { Text(S.deleteRemoteConfirm(target.name)) },
            confirmLabel = S.delete,
            danger = true,
            onConfirm = {
                scope.launch(Dispatchers.IO) {
                    val dir = container.repoStore.get(repoId)?.let { File(it.path) }
                    if (dir != null) {
                        container.gitCore.removeRemote(dir, target.name)
                        if (target.isDefault) container.repoStore.updateRemote(repoId, null)
                        withContext(Dispatchers.Main) {
                            deleteRemoteTarget = null
                            feedback(S.remoteDeleted(target.name))
                            reload()
                        }
                    }
                }
            },
            dismissLabel = S.cancel
        )
    }
}
