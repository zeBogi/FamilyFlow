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

class CalendarDayEventsAdapter(
    context: Context,
    private val events: List<Event>
) : ArrayAdapter<Event>(context, 0, events) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_event, parent, false)

        val tvEventTitle = view.findViewById<TextView>(R.id.tvEventTitle)
        val tvEventStatus = view.findViewById<TextView>(R.id.tvEventStatus)

        val event = events[position]

        tvEventTitle.text = "${event.startTime} - ${event.title}"
        tvEventTitle.paintFlags =
            tvEventTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()

        when (event.status) {
            "pending" -> {
                tvEventStatus.text = "Jóváhagyásra vár"
                tvEventTitle.alpha = 0.5f
                tvEventStatus.alpha = 0.5f
            }

            "rejected" -> {
                tvEventStatus.text = "Elutasított"
                tvEventTitle.alpha = 0.6f
                tvEventStatus.alpha = 0.6f
                tvEventTitle.paintFlags =
                    tvEventTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            }

            else -> {
                tvEventStatus.text = "Jóváhagyott"
                tvEventTitle.alpha = 1.0f
                tvEventStatus.alpha = 1.0f
            }
        }

        return view
    }
}