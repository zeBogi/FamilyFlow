package com.zerenyi.familyflow.ui.events

import android.content.Context
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event

class EventsListAdapter(
    context: Context,
    private val events: List<Event>,
    private val myProfileId: String? = null,
    private val showParticipationType: Boolean = false
) : ArrayAdapter<Event>(context, 0, events) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_event, parent, false)

        val tvEventTitle = view.findViewById<TextView>(R.id.tvEventTitle)
        val tvEventStatus = view.findViewById<TextView>(R.id.tvEventStatus)
        val tvParticipationType = view.findViewById<TextView>(R.id.tvParticipationType)

        val event = events[position]

        tvEventTitle.text = "${event.date} - ${event.startTime} - ${event.title}"
        tvEventTitle.paintFlags = tvEventTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()

        when (event.status) {
            "pending" -> {
                tvEventStatus.text = "Jóváhagyásra vár"
                tvEventTitle.alpha = 0.5f
                tvEventStatus.alpha = 0.5f
                tvParticipationType.alpha = 0.5f
            }

            "rejected" -> {
                tvEventStatus.text = "Elutasított"
                tvEventTitle.alpha = 0.6f
                tvEventStatus.alpha = 0.6f
                tvParticipationType.alpha = 0.6f
                tvEventTitle.paintFlags =
                    tvEventTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            }

            else -> {
                tvEventStatus.text = ""
                tvEventTitle.alpha = 1.0f
                tvEventStatus.alpha = 1.0f
                tvParticipationType.alpha = 1.0f
            }
        }

        if (showParticipationType && myProfileId != null) {
            if (event.requiredParticipants.contains(myProfileId)) {
                tvParticipationType.text = "• Kötelező"
                tvParticipationType.setTextColor(0xFFD32F2F.toInt())
                tvParticipationType.visibility = View.VISIBLE
            } else {
                tvParticipationType.visibility = View.GONE
            }
        } else {
            tvParticipationType.visibility = View.GONE
        }

        return view
    }
}