package com.mayank.studyflow

import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Lightweight Firebase Cloud Messaging receiver for live announcements sent from
 * Firebase Console -> Messaging (topic: "all_users").
 */
class StudyFlowMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        runCatching {
            if (FirebaseApp.getApps(applicationContext).isNotEmpty()) {
                FirebaseMessaging.getInstance().subscribeToTopic(StudyFlowApp.TOPIC_ALL_USERS)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        runCatching {
            val data = message.data
            val title = message.notification?.title
                ?.takeIf { it.isNotBlank() }
                ?: data["title"]?.takeIf { it.isNotBlank() }
                ?: "StudyFlow"
            val body = message.notification?.body
                ?.takeIf { it.isNotBlank() }
                ?: data["body"]?.takeIf { it.isNotBlank() }
                ?: data["message"]?.takeIf { it.isNotBlank() }
                ?: return@runCatching
            val actionRoute = data["actionRoute"].orEmpty().trim()
            val tag = data["id"]?.takeIf { it.isNotBlank() }
                ?: message.messageId.orEmpty()

            NotificationHelper.showNotification(
                context = applicationContext,
                title = title,
                body = body,
                tag = tag,
                channelId = StudyFlowApp.CHANNEL_ANNOUNCEMENTS,
                actionRoute = actionRoute
            )
        }
    }
}
