package com.zerenyi.familyflow.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.model.Notification

class NotificationRepository {

    private val db = FirebaseFirestore.getInstance()

    fun createNotificationForUser(
        userId: String,
        notification: Notification,
        onSuccess: () -> Unit = {}
    ) {
        db.collection("users")
            .document(userId)
            .collection("notifications")
            .add(notification)
            .addOnSuccessListener {
                onSuccess()
            }
    }

    fun observeNotifications(
        userId: String,
        onResult: (List<Notification>) -> Unit
    ) {
        db.collection("users")
            .document(userId)
            .collection("notifications")
            .addSnapshotListener { result, _ ->
                if (result == null) return@addSnapshotListener

                val notifications = result.documents.map { doc ->
                    Notification(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        message = doc.getString("message") ?: "",
                        type = doc.getString("type") ?: "",
                        eventId = doc.getString("eventId") ?: "",
                        familyId = doc.getString("familyId") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L,
                        isRead = doc.getBoolean("isRead") ?: false
                    )
                }.sortedByDescending { it.createdAt }

                onResult(notifications)
            }
    }

    fun observeUnreadCount(
        userId: String,
        onResult: (Int) -> Unit
    ) {
        db.collection("users")
            .document(userId)
            .collection("notifications")
            .addSnapshotListener { result, _ ->
                if (result == null) return@addSnapshotListener

                val unreadCount = result.documents.count { doc ->
                    doc.getBoolean("isRead") != true
                }

                onResult(unreadCount)
            }
    }

    fun markAsRead(
        userId: String,
        notificationId: String,
        onSuccess: () -> Unit = {}
    ) {
        db.collection("users")
            .document(userId)
            .collection("notifications")
            .document(notificationId)
            .update("isRead", true)
            .addOnSuccessListener {
                onSuccess()
            }
    }

    fun markAllAsRead(
        userId: String,
        onSuccess: () -> Unit = {}
    ) {
        db.collection("users")
            .document(userId)
            .collection("notifications")
            .get()
            .addOnSuccessListener { result ->
                val unreadDocs = result.documents.filter {
                    it.getBoolean("isRead") != true
                }

                if (unreadDocs.isEmpty()) {
                    onSuccess()
                    return@addOnSuccessListener
                }

                val batch = db.batch()

                for (doc in unreadDocs) {
                    batch.update(doc.reference, "isRead", true)
                }

                batch.commit().addOnSuccessListener {
                    onSuccess()
                }
            }
    }

    fun deleteReadNotifications(
        userId: String,
        onSuccess: () -> Unit = {}
    ) {
        db.collection("users")
            .document(userId)
            .collection("notifications")
            .get()
            .addOnSuccessListener { result ->
                val readDocs = result.documents.filter {
                    it.getBoolean("isRead") == true
                }

                if (readDocs.isEmpty()) {
                    onSuccess()
                    return@addOnSuccessListener
                }

                val batch = db.batch()

                for (doc in readDocs) {
                    batch.delete(doc.reference)
                }

                batch.commit().addOnSuccessListener {
                    onSuccess()
                }
            }
    }
}