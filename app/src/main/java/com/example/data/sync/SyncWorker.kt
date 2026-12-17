package com.example.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.local.BizFlowDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.google.firebase.firestore.FirebaseFirestore

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val userId = inputData.getString(KEY_USER_ID).orEmpty()
        if (userId.isBlank()) return Result.success()

        val db = BizFlowDatabase.getInstance(applicationContext)
        val databaseId = applicationContext.getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(databaseId)
        val prefs = UserPreferencesRepository(applicationContext)
        val coordinator = SyncCoordinator(applicationContext, db, firestore, prefs)

        val result = coordinator.pushPending(userId)
        return if (result.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        const val KEY_USER_ID = "user_id"
    }
}
