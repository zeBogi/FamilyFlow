package com.zerenyi.familyflow.ui.family

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Notification
import com.zerenyi.familyflow.repository.NotificationRepository
import com.zerenyi.familyflow.ui.events.EventDetailActivity

class NotificationsActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val repository = NotificationRepository()

    private lateinit var listNotifications: ListView
    private lateinit var btnMarkAllAsRead: Button
    private lateinit var btnDeleteReadNotifications: Button

    private var currentNotifications = emptyList<Notification>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notifications)

        listNotifications = findViewById(R.id.listNotifications)
        btnMarkAllAsRead = findViewById(R.id.btnMarkAllAsRead)
        btnDeleteReadNotifications = findViewById(R.id.btnDeleteReadNotifications)

        val userId = auth.currentUser?.uid
        if (userId == null) {
            Toast.makeText(this, "Nincs bejelentkezett felhasználó", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        repository.observeNotifications(userId) { notifications ->
            currentNotifications = notifications
            val adapter = NotificationListAdapter(this, notifications)
            listNotifications.adapter = adapter

            val hasUnread = notifications.any { !it.isRead }
            val hasRead = notifications.any { it.isRead }

            btnMarkAllAsRead.isEnabled = hasUnread
            btnDeleteReadNotifications.isEnabled = hasRead

            btnMarkAllAsRead.alpha = if (hasUnread) 1.0f else 0.55f
            btnDeleteReadNotifications.alpha = if (hasRead) 1.0f else 0.55f
        }

        btnMarkAllAsRead.setOnClickListener {
            repository.markAllAsRead(userId) {
                Toast.makeText(this, "Minden értesítés olvasott", Toast.LENGTH_SHORT).show()
            }
        }

        btnDeleteReadNotifications.setOnClickListener {
            repository.deleteReadNotifications(userId) {
                Toast.makeText(this, "Az elolvasott értesítések törölve", Toast.LENGTH_SHORT).show()
            }
        }

        listNotifications.setOnItemClickListener { _, _, position, _ ->
            val notification = currentNotifications.getOrNull(position) ?: return@setOnItemClickListener

            if (notification.type == "join_request_pending") {
                showJoinRequestDecisionDialog(notification)
            } else {
                repository.markAsRead(userId, notification.id) {
                    openNotificationTarget(notification)
                }
            }
        }
    }

    private fun showJoinRequestDecisionDialog(notification: Notification) {
        val userId = auth.currentUser?.uid ?: return

        AlertDialog.Builder(this)
            .setTitle("Csatlakozási kérelem")
            .setMessage(notification.message)
            .setPositiveButton("Jóváhagyás") { _, _ ->
                approveJoinRequest(
                    currentUserId = userId,
                    notification = notification
                )
            }
            .setNegativeButton("Elutasítás") { _, _ ->
                rejectJoinRequest(
                    currentUserId = userId,
                    notification = notification
                )
            }
            .setNeutralButton("Mégse", null)
            .show()
    }

    private fun approveJoinRequest(
        currentUserId: String,
        notification: Notification
    ) {
        val familyId = notification.familyId
        val requestId = notification.joinRequestId
        val requesterUserId = notification.requesterUserId

        if (familyId.isBlank() || requestId.isBlank() || requesterUserId.isBlank()) {
            Toast.makeText(this, "Hiányzó csatlakozási kérelem adatok", Toast.LENGTH_SHORT).show()
            return
        }

        val requestRef = db.collection("families")
            .document(familyId)
            .collection("joinRequests")
            .document(requestId)

        requestRef.get()
            .addOnSuccessListener { requestDoc ->
                if (!requestDoc.exists()) {
                    Toast.makeText(this, "A kérelem nem található", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val status = requestDoc.getString("status") ?: "pending"
                if (status != "pending") {
                    Toast.makeText(this, "Ez a kérelem már feldolgozásra került", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val requesterName = requestDoc.getString("userName") ?: "Ismeretlen"
                val requesterRole = requestDoc.getString("userRole") ?: "child"

                db.collection("users")
                    .document(requesterUserId)
                    .update("familyId", familyId)
                    .addOnSuccessListener {
                        val profile = hashMapOf(
                            "id" to requesterUserId,
                            "familyId" to familyId,
                            "userId" to requesterUserId,
                            "name" to requesterName,
                            "type" to requesterRole,
                            "birthDate" to "",
                            "breed" to "",
                            "note" to ""
                        )

                        db.collection("families")
                            .document(familyId)
                            .collection("profiles")
                            .document(requesterUserId)
                            .set(profile)
                            .addOnSuccessListener {
                                requestRef.update(
                                    mapOf(
                                        "status" to "approved",
                                        "approvedBy" to currentUserId,
                                        "approvedAt" to System.currentTimeMillis()
                                    )
                                ).addOnSuccessListener {
                                    repository.markAsRead(currentUserId, notification.id)

                                    repository.createNotificationForUser(
                                        requesterUserId,
                                        com.zerenyi.familyflow.model.Notification(
                                            title = "Csatlakozás jóváhagyva",
                                            message = "A családhoz csatlakozási kérelmedet jóváhagyták.",
                                            type = "join_request_approved",
                                            familyId = familyId,
                                            joinRequestId = requestId,
                                            requesterUserId = requesterUserId,
                                            isRead = false
                                        )
                                    )

                                    Toast.makeText(this, "A csatlakozás jóváhagyva", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .addOnFailureListener {
                                Toast.makeText(this, "A profil létrehozása nem sikerült", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "A felhasználó családhoz rendelése nem sikerült", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "A kérelem betöltése nem sikerült", Toast.LENGTH_SHORT).show()
            }
    }

    private fun rejectJoinRequest(
        currentUserId: String,
        notification: Notification
    ) {
        val familyId = notification.familyId
        val requestId = notification.joinRequestId
        val requesterUserId = notification.requesterUserId

        if (familyId.isBlank() || requestId.isBlank() || requesterUserId.isBlank()) {
            Toast.makeText(this, "Hiányzó csatlakozási kérelem adatok", Toast.LENGTH_SHORT).show()
            return
        }

        val requestRef = db.collection("families")
            .document(familyId)
            .collection("joinRequests")
            .document(requestId)

        requestRef.get()
            .addOnSuccessListener { requestDoc ->
                if (!requestDoc.exists()) {
                    Toast.makeText(this, "A kérelem nem található", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val status = requestDoc.getString("status") ?: "pending"
                if (status != "pending") {
                    Toast.makeText(this, "Ez a kérelem már feldolgozásra került", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                requestRef.update(
                    mapOf(
                        "status" to "rejected",
                        "approvedBy" to currentUserId,
                        "approvedAt" to System.currentTimeMillis()
                    )
                ).addOnSuccessListener {
                    repository.markAsRead(currentUserId, notification.id)

                    repository.createNotificationForUser(
                        requesterUserId,
                        com.zerenyi.familyflow.model.Notification(
                            title = "Csatlakozás elutasítva",
                            message = "A családhoz csatlakozási kérelmedet elutasították.",
                            type = "join_request_rejected",
                            familyId = familyId,
                            joinRequestId = requestId,
                            requesterUserId = requesterUserId,
                            isRead = false
                        )
                    )

                    Toast.makeText(this, "A csatlakozási kérelem elutasítva", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "A kérelem betöltése nem sikerült", Toast.LENGTH_SHORT).show()
            }
    }

    private fun openNotificationTarget(notification: Notification) {
        val hasEventTarget =
            notification.eventId.isNotBlank() && notification.familyId.isNotBlank()

        if (!hasEventTarget) {
            return
        }

        val intent = Intent(this, EventDetailActivity::class.java)
        intent.putExtra("eventId", notification.eventId)
        intent.putExtra("familyId", notification.familyId)
        startActivity(intent)
    }
}