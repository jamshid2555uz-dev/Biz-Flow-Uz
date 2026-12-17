package com.example.notifications

import com.example.R
import com.example.data.preferences.UserPreferencesRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BizFlowMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: "Biz Flow"
        val body = message.notification?.body ?: message.data["body"] ?: "Biznesingiz bir joyda."
        NotificationHelper.showNotification(
            context = applicationContext,
            id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            title = title,
            body = body
        )
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            runCatching {
                UserPreferencesRepository(applicationContext).setFcmToken(token)
                val uid = Firebase.auth.currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    val dbId = applicationContext.getString(R.string.firestore_database_id)
                    FirebaseFirestore.getInstance(dbId)
                        .collection("users")
                        .document(uid)
                        .update(
                            mapOf(
                                "fcmToken" to token.take(512),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                }
            }
        }
    }
}
