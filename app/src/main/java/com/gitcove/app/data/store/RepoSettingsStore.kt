package com.gitcove.app.data.store

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 每仓库独立设置（v1.4.0）：与全局软件设置分开，按仓库 id 各存一个 JSON。
 *
 * - 图标：主页/仓库列表显示用（iconKey 选内置图标，iconColor 为 ARGB，0 = 跟随主题色）；
 * - 自动提交：开关 + 间隔（分钟）+ 提交后自动推送 + 自定义提交信息模板；
 *   调度见 work/AutoCommitWorker（WorkManager 周期任务，unique name 按 repoId 区分）。
 *
 * 文件位置：内部私有目录 repo_settings/<repoId>.json（随仓库删除一并清理）。
 */
@Serializable
data class RepoSettings(
    /** 内置图标键，见 ui/components/RepoIcons.keys */
    val iconKey: String = "account_tree",
    /** 图标颜色 ARGB；0 = 跟随主题 primary */
    val iconColor: Int = 0,
    val autoCommitEnabled: Boolean = false,
    val autoCommitIntervalMin: Int = 30,
    val autoCommitPush: Boolean = false,
    /** 自动提交信息模板；空 = 默认「自动提交: yyyy-MM-dd HH:mm」 */
    val autoCommitMessage: String = ""
)

class RepoSettingsStore(context: Context) {

    private val dir = File(context.filesDir, "repo_settings")
    private val json = Json { ignoreUnknownKeys = true }

    fun get(repoId: Long): RepoSettings = runCatching {
        val f = fileFor(repoId)
        if (f.exists()) json.decodeFromString<RepoSettings>(f.readText()) else RepoSettings()
    }.getOrDefault(RepoSettings())

    fun save(repoId: Long, settings: RepoSettings) {
        dir.mkdirs()
        fileFor(repoId).writeText(json.encodeToString(settings))
    }

    /** 删除仓库时清理对应设置文件 */
    fun remove(repoId: Long) {
        fileFor(repoId).delete()
    }

    private fun fileFor(repoId: Long) = File(dir, "$repoId.json")
}
