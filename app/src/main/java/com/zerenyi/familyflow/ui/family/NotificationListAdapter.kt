package com.zerenyi.familyflow.ui.family

import android.content.Context
import android.graphics.Typeface
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Notification
import java.util.Date

class NotificationListAdapter(
    context: Context,
    private val notifications: List<Notification>
) : ArrayAdapter<Notification>(context, 0, notifications) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_notification, parent, false)

        val container = view.findViewById<LinearLayout>(R.id.notificationContainer)
        val tvTitle = view.findViewById<TextView>(R.id.tvNotificationTitle)
        val tvMessage = view.findViewById<TextView>(R.id.tvNotificationMessage)
        val tvDate = view.findViewById<TextView>(R.id.tvNotificationDate)

        val notification = notifications[position]

        tvTitle.text = buildDisplayTitle(notification)
        tvMessage.text = notification.message
        tvDate.text = DateFormat.format("yyyy.MM.dd HH:mm", Date(notification.createdAt))

        applyTypeBackground(notification, container)
        applyReadStyle(notification, tvTitle, tvMessage, tvDate)

        return view
    }

    private fun buildDisplayTitle(notification: Notification): String {
        return when (notification.type) {
            "event_created" -> "📅 Új esemény"
            "event_pending_approval" -> "⏳ Jóváhagyásra vár"
            "event_approved" -> "✅ Esemény jóváhagyva"
            "event_rejected" -> "❌ Esemény elutasítva"
            "event_updated" -> "✏️ Esemény módosítva"
            "event_deleted" -> "🗑️ Esemény törölve"
            "participant_added" -> "➕ Hozzáadtak egy eseményhez"
            "participant_removed" -> "➖ Eltávolítottak egy eseményből"
            "participant_response_updated" -> "💬 Résztvevői visszajelzés"
            "join_request_pending" -> "👤 Csatlakozási kérelem"
            "join_request_approved" -> "✅ Csatlakozás jóváhagyva"
            "join_request_rejected" -> "❌ Csatlakozás elutasítva"
            else -> notification.title
        }
    }

    private fun applyTypeBackground(
        notification: Notification,
        container: LinearLayout
    ) {
        val backgroundRes = when (notification.type) {
            "event_approved" -> R.drawable.bg_notification_success
            "event_rejected" -> R.drawable.bg_notification_error
            "event_deleted" -> R.drawable.bg_notification_error
            "join_request_rejected" -> R.drawable.bg_notification_error
            "event_updated" -> R.drawable.bg_notification_warning
            "event_pending_approval" -> R.drawable.bg_notification_warning
            "join_request_pending" -> R.drawable.bg_notification_warning
            "participant_added" -> R.drawable.bg_notification_info
            "participant_removed" -> R.drawable.bg_notification_info
            "participant_response_updated" -> R.drawable.bg_notification_info
            "join_request_approved" -> R.drawable.bg_notification_success
            "event_created" -> R.drawable.bg_notification_default
            else -> R.drawable.bg_notification_default
        }

        container.setBackgroundResource(backgroundRes)
    }

    private fun applyReadStyle(
        notification: Notification,
        tvTitle: TextView,
        tvMessage: TextView,
        tvDate: TextView
    ) {
        if (notification.isRead) {
            tvTitle.setTypeface(null, Typeface.NORMAL)
            tvMessage.setTypeface(null, Typeface.NORMAL)

            tvTitle.alpha = 0.65f
            tvMessage.alpha = 0.65f
            tvDate.alpha = 0.65f
        } else {
            tvTitle.setTypeface(null, Typeface.BOLD)
            tvMessage.setTypeface(null, Typeface.NORMAL)

            tvTitle.alpha = 1.0f
            tvMessage.alpha = 1.0f
            tvDate.alpha = 1.0f
        }
    }
}