package com.example.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class TaskReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID).orEmpty()
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank { "Biz Flow" }
        val body = inputData.getString(KEY_BODY).orEmpty().ifBlank { "Biznesingiz bir joyda." }
        NotificationHelper.showNotification(
            context = applicationContext,
            id = taskId.hashCode(),
            title = title,
            body = body
        )
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val KEY_TITLE = "task_title"
        const val KEY_BODY = "task_body"
    }
}
