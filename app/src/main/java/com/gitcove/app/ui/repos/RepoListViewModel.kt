package com.gitcove.app.ui.repos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.di.AppContainer
import com.gitcove.app.domain.model.Repository
import com.gitcove.app.work.AutoCommitWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File

/**
 * 仓库列表 ViewModel（文档 5.3：仓库名 / 当前分支 / 待提交数量）
 */
class RepoListViewModel(private val c: AppContainer) : ViewModel() {

    data class Item(
        val repo: Repository,
        val dirty: Int = 0,
        val conflicts: Int = 0,
        val ahead: Int = 0,
        val behind: Int = 0,
        val broken: Boolean = false,
        val notGit: Boolean = false,
        /** 每仓库设置的图标键（仓库设置页可改，见 RepoIcons） */
        val iconKey: String = "account_tree",
        /** 图标颜色 ARGB；0 = 跟随主题 primary */
        val iconColor: Int = 0
    )

    var items by mutableStateOf<List<Item>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set

    init { refresh() }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            loading = true
            val repos = c.repoStore.list()
            items = repos.map { repo ->
                val st0 = c.repoSettings.get(repo.id)
                val dir = File(repo.path)
                if (!dir.exists()) Item(repo, iconKey = st0.iconKey, iconColor = st0.iconColor, broken = true)
                else if (!c.gitCore.isValidRepo(dir)) Item(repo, iconKey = st0.iconKey, iconColor = st0.iconColor, notGit = true)
                else {
                    val st = c.gitCore.status(dir).getOrNull()
                    Item(
                        repo = repo,
                        dirty = st?.dirtyCount ?: 0,
                        conflicts = st?.conflicts?.size ?: 0,
                        ahead = st?.ahead ?: 0,
                        behind = st?.behind ?: 0,
                        broken = st == null,
                        iconKey = st0.iconKey,
                        iconColor = st0.iconColor
                    )
                }
            }
            loading = false
        }
    }

    /** 功能 6：删除仓库（可选删除文件）；顺带清理每仓库设置与自动提交任务 */
    fun delete(repo: Repository, deleteFiles: Boolean, onDone: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            if (deleteFiles) File(repo.path).deleteRecursively()
            c.repoStore.remove(repo.id)
            c.repoSettings.remove(repo.id)
            AutoCommitWorker.cancel(c.appContext, repo.id)
            c.opLog.append("repo", "Delete: ${repo.name}")
            onDone(c.strings.deleted(repo.name))
            refresh()
        }
    }

    // ── 主页长按菜单：常用同步操作（推送 / 拉取 / 获取） ──

    /**
     * 主页发起的同步操作不经过仓库页的 RepoViewModel（不同作用域），但忙碌标记走
     * 同一个 AppContainer.busyRepoIds——操作期间主页仓库图标外圈显示环形进度，
     * 从仓库页发起的推送/拉取/获取在主页同样可见。[remote] 指定远程名
     * （长按菜单项弹出远程选择），null = 默认 origin。完成后刷新列表更新 ↑↓ 徽标。
     */
    fun pushRepo(repo: Repository, remote: String? = null, onDone: (String) -> Unit) {
        if (repo.remoteUrl.isNullOrBlank()) { onDone(c.strings.noRemoteForSync); return }
        runRepoOp(repo, onDone) { dir ->
            val r = remote ?: "origin"
            c.gitCore.push(dir, false, r) { }.getOrThrow()
            c.repoStore.updateLastSync(repo.id, System.currentTimeMillis())
            remote?.let { c.strings.pushedTo(it) } ?: c.strings.pushDone
        }
    }

    fun pullRepo(repo: Repository, remote: String? = null, onDone: (String) -> Unit) {
        if (repo.remoteUrl.isNullOrBlank()) { onDone(c.strings.noRemoteForSync); return }
        runRepoOp(repo, onDone) { dir ->
            val r = remote ?: "origin"
            c.gitCore.pull(dir, r).getOrThrow()
            c.repoStore.updateLastSync(repo.id, System.currentTimeMillis())
            remote?.let { c.strings.pulledFrom(it) } ?: c.strings.pullDone
        }
    }

    fun fetchRepo(repo: Repository, remote: String? = null, onDone: (String) -> Unit) {
        if (repo.remoteUrl.isNullOrBlank()) { onDone(c.strings.noRemoteForSync); return }
        runRepoOp(repo, onDone) { dir ->
            val r = remote ?: "origin"
            c.gitCore.fetch(dir, r) { }.getOrThrow()
            remote?.let { c.strings.fetchedFrom(it) } ?: c.strings.fetchDone
        }
    }

    /** 统一执行器：防重复触发 → 全局忙碌标记 → IO 执行 → 结果回调 → 刷新 */
    private fun runRepoOp(
        repo: Repository,
        onDone: (String) -> Unit,
        op: suspend (File) -> String
    ) {
        if (repo.id in c.busyRepoIds.value) return  // 该仓库已有操作在跑
        c.setRepoBusy(repo.id, true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                onDone(op(File(repo.path)))
            } catch (e: Throwable) {
                onDone(e.message ?: c.strings.opFailedNamed(e.javaClass.simpleName))
            } finally {
                c.setRepoBusy(repo.id, false)
                refresh()
            }
        }
    }
}
