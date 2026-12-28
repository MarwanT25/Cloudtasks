package com.example.petservicetemp

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class CoCoFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["message"]
            ?: ""

        Log.d(TAG, "FCM message received: title=$title, body=$body")
        if (body.isNotEmpty() || title.isNotEmpty()) {
            NotificationHelper.showNotification(applicationContext, title, body)
        }
    }

    companion object {
        private const val TAG = "CoCoFCM"
    }
}
