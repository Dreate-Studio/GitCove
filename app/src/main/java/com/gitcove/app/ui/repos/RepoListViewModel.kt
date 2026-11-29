package com.gitcove.app.ui.repos

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gitcove.app.di.AppContainer
import com.gitcove.app.domain.model.Repository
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
        val notGit: Boolean = false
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
                val dir = File(repo.path)
                if (!dir.exists()) Item(repo, broken = true)
                else if (!c.gitCore.isValidRepo(dir)) Item(repo, notGit = true)
                else {
                    val st = c.gitCore.status(dir).getOrNull()
                    Item(
                        repo = repo,
                        dirty = st?.dirtyCount ?: 0,
                        conflicts = st?.conflicts?.size ?: 0,
                        ahead = st?.ahead ?: 0,
                        behind = st?.behind ?: 0,
                        broken = st == null
                    )
                }
            }
            loading = false
        }
    }

    /** 功能 6：删除仓库（可选删除文件） */
    fun delete(repo: Repository, deleteFiles: Boolean, onDone: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            if (deleteFiles) File(repo.path).deleteRecursively()
            c.repoStore.remove(repo.id)
            c.opLog.append("repo", "Delete: ${repo.name}")
            onDone(c.strings.deleted(repo.name))
            refresh()
        }
    }

    // ── 主页长按菜单：常用同步操作（推送 / 拉取 / 获取） ──

    /**
     * 主页发起的同步操作不经过仓库页的 RepoViewModel（不同作用域），但忙碌标记走
     * 同一个 AppContainer.busyRepoIds——操作期间主页仓库图标位置显示圆波浪进度，
     * 从仓库页发起的推送/拉取/获取在主页同样可见。完成后刷新列表更新 ↑↓ 徽标。
     */
    fun pushRepo(repo: Repository, onDone: (String) -> Unit) {
        if (repo.remoteUrl.isNullOrBlank()) { onDone(c.strings.noRemoteForSync); return }
        runRepoOp(repo, onDone) { dir ->
            c.gitCore.push(dir) { }.getOrThrow()
            c.repoStore.updateLastSync(repo.id, System.currentTimeMillis())
            c.strings.pushDone
        }
    }

    fun pullRepo(repo: Repository, onDone: (String) -> Unit) {
        if (repo.remoteUrl.isNullOrBlank()) { onDone(c.strings.noRemoteForSync); return }
        runRepoOp(repo, onDone) { dir ->
            c.gitCore.pull(dir).getOrThrow()
            c.repoStore.updateLastSync(repo.id, System.currentTimeMillis())
            c.strings.pullDone
        }
    }

    fun fetchRepo(repo: Repository, onDone: (String) -> Unit) {
        if (repo.remoteUrl.isNullOrBlank()) { onDone(c.strings.noRemoteForSync); return }
        runRepoOp(repo, onDone) { dir ->
            c.gitCore.fetch(dir) { }.getOrThrow()
            c.strings.fetchDone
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
