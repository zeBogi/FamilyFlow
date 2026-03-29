package com.zerenyi.familyflow.ui.family

import android.content.Context
import android.graphics.Typeface
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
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

        val tvTitle = view.findViewById<TextView>(R.id.tvNotificationTitle)
        val tvMessage = view.findViewById<TextView>(R.id.tvNotificationMessage)
        val tvDate = view.findViewById<TextView>(R.id.tvNotificationDate)

        val notification = notifications[position]

        tvTitle.text = notification.title
        tvMessage.text = notification.message
        tvDate.text = DateFormat.format("yyyy.MM.dd HH:mm", Date(notification.createdAt))

        if (notification.isRead) {
            tvTitle.setTypeface(null, Typeface.NORMAL)
            tvMessage.setTypeface(null, Typeface.NORMAL)

            tvTitle.alpha = 0.55f
            tvMessage.alpha = 0.55f
            tvDate.alpha = 0.55f
        } else {
            tvTitle.setTypeface(null, Typeface.BOLD)
            tvMessage.setTypeface(null, Typeface.NORMAL)

            tvTitle.alpha = 1.0f
            tvMessage.alpha = 1.0f
            tvDate.alpha = 1.0f
        }

        return view
    }
}