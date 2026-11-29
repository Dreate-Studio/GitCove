package com.gitcove.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.gitcove.app.GitCoveApp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 每仓库自动提交（v1.4.0，仓库设置页开启）：
 * 周期把未提交改动全部提交到当前分支（默认 Git 身份），可选提交后自动推送 origin。
 * 与全局自动同步（SyncWorker）互相独立；运行期间进全局忙碌标记，
 * 主页该仓库图标外圈显示环形进度。
 */
class AutoCommitWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? GitCoveApp ?: return Result.failure()
        val c = app.container
        val repoId = inputData.getLong(KEY_REPO_ID, -1L)
        if (repoId <= 0) return Result.failure()
        val repo = c.repoStore.get(repoId) ?: return Result.success()
        val dir = File(repo.path)
        if (!dir.isDirectory || !c.gitCore.isValidRepo(dir)) return Result.success()
        val settings = c.repoSettings.get(repoId)
        if (!settings.autoCommitEnabled) return Result.success()

        c.setRepoBusy(repoId, true)
        try {
            val template = settings.autoCommitMessage.trim()
            val message = if (template.contains("%s") || template.contains("%1\$s")) {
                template.format(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()))
            } else "自动提交: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())}"
            val committed = c.gitCore.commitAll(dir, message).getOrNull()
            if (committed == null) {
                c.opLog.append("auto-commit", "${repo.name}: 无改动，跳过")
            } else {
                c.opLog.append("auto-commit", "${repo.name}: 已提交 $committed")
                if (settings.autoCommitPush) {
                    runCatching { c.gitCore.push(dir) }
                        .onSuccess { c.repoStore.updateLastSync(repoId, System.currentTimeMillis()) }
                        .onFailure { c.opLog.append("auto-commit", "${repo.name} 推送失败: ${it.message}") }
                }
            }
        } finally {
            c.setRepoBusy(repoId, false)
        }
        return Result.success()
    }

    companion object {
        private const val KEY_REPO_ID = "repoId"

        /** 开启 / 更新某仓库的自动提交周期任务（下限 15 分钟，WorkManager 约束） */
        fun schedule(context: Context, repoId: Long, intervalMin: Int) {
            val request = androidx.work.PeriodicWorkRequestBuilder<AutoCommitWorker>(
                intervalMin.coerceAtLeast(15).toLong(), java.util.concurrent.TimeUnit.MINUTES
            )
                .setInputData(workDataOf(KEY_REPO_ID to repoId))
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                workName(repoId), ExistingPeriodicWorkPolicy.UPDATE, request
            )
        }

        /** 关闭某仓库的自动提交（设置开关关闭 / 删除仓库时调用） */
        fun cancel(context: Context, repoId: Long) {
            WorkManager.getInstance(context).cancelUniqueWork(workName(repoId))
        }

        private fun workName(repoId: Long) = "gitcove_auto_commit_$repoId"
    }
}
