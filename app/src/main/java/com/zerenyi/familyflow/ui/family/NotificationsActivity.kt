package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Notification
import com.zerenyi.familyflow.repository.NotificationRepository
import com.zerenyi.familyflow.ui.events.EventDetailActivity

class NotificationsActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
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

            repository.markAsRead(userId, notification.id) {
                openNotificationTarget(notification)
            }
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