package com.zerenyi.familyflow.ui.events

import android.content.Context
import android.graphics.Paint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan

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

        val event = events[position]

        tvEventTitle.text = "${event.date} - ${event.startTime} - ${event.title}"
        tvEventTitle.paintFlags =
            tvEventTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()

        val isRequired = myProfileId != null &&
                event.requiredParticipants.contains(myProfileId)

        val statusText = when (event.status) {
            "pending" -> "Jóváhagyásra vár"
            "rejected" -> "Elutasított"
            else -> "Jóváhagyott"
        }

        if (showParticipationType && isRequired) {

            val fullText = "$statusText • Kötelező"
            val spannable = SpannableString(fullText)

            val start = fullText.indexOf("Kötelező")
            val end = start + "Kötelező".length

            spannable.setSpan(
                ForegroundColorSpan(Color.RED),
                start,
                end,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )

            tvEventStatus.text = spannable

        } else {
            tvEventStatus.text = statusText
            tvEventStatus.setTextColor(Color.DKGRAY)
        }

        when (event.status) {
            "pending" -> {
                tvEventTitle.alpha = 0.5f
                tvEventStatus.alpha = 0.5f
            }

            "rejected" -> {
                tvEventTitle.alpha = 0.6f
                tvEventStatus.alpha = 0.6f
                tvEventTitle.paintFlags =
                    tvEventTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            }

            else -> {
                tvEventTitle.alpha = 1.0f
                tvEventStatus.alpha = 1.0f
            }
        }

        return view
    }
}