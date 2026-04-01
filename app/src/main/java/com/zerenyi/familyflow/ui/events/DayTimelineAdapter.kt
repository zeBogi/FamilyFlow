package com.zerenyi.familyflow.ui.events

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import kotlin.math.max

class DayTimelineAdapter(
    private val context: Context,
    private val events: List<Event>
) : RecyclerView.Adapter<DayTimelineAdapter.HourViewHolder>() {

    private val hours = (6..22).toList()

    private val hourHeightDp = 120
    private val minuteHeightPx by lazy { dpToPx(hourHeightDp).toFloat() / 60f }

    inner class HourViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvHourLabel: TextView = view.findViewById(R.id.tvHourLabel)
        val layoutHourEvents: FrameLayout = view.findViewById(R.id.layoutHourEvents)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HourViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_timeline_hour, parent, false)
        return HourViewHolder(view)
    }

    override fun onBindViewHolder(holder: HourViewHolder, position: Int) {
        val hour = hours[position]
        holder.tvHourLabel.text = String.format("%02d:00", hour)
        holder.layoutHourEvents.removeAllViews()

        val eventsStartingThisHour = events
            .filter { extractHour(it.startTime) == hour }
            .sortedBy { timeToSortableNumber(it.startTime) }

        for (event in eventsStartingThisHour) {
            val cardView = LayoutInflater.from(context)
                .inflate(R.layout.item_timeline_event_card, holder.layoutHourEvents, false)

            val tvCardTitle = cardView.findViewById<TextView>(R.id.tvCardTitle)
            val tvCardTime = cardView.findViewById<TextView>(R.id.tvCardTime)
            val tvCardStatus = cardView.findViewById<TextView>(R.id.tvCardStatus)
            val tvCardLocation = cardView.findViewById<TextView>(R.id.tvCardLocation)

            tvCardTitle.text = "${event.startTime} - ${event.title}"
            tvCardTime.text = "${event.startTime} - ${event.endTime}"

            when (event.status) {
                "pending" -> {
                    tvCardStatus.text = "Jóváhagyásra vár"
                    tvCardTitle.alpha = 0.6f
                    tvCardTime.alpha = 0.6f
                    tvCardStatus.alpha = 0.6f
                }

                "rejected" -> {
                    tvCardStatus.text = "Elutasított"
                    tvCardTitle.alpha = 0.5f
                    tvCardTime.alpha = 0.5f
                    tvCardStatus.alpha = 0.5f
                    tvCardTitle.paintFlags =
                        tvCardTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                }

                else -> {
                    tvCardStatus.text = "Jóváhagyott"
                    tvCardTitle.alpha = 1.0f
                    tvCardTime.alpha = 1.0f
                    tvCardStatus.alpha = 1.0f
                }
            }

            if (event.location.isNotBlank()) {
                tvCardLocation.visibility = View.VISIBLE
                tvCardLocation.text = "Helyszín: ${event.location}"
            } else {
                tvCardLocation.visibility = View.GONE
            }

            val startMinutes = extractMinuteOfDay(event.startTime) ?: 0
            val endMinutes = extractMinuteOfDay(event.endTime) ?: startMinutes + 60
            val durationMinutes = max(30, endMinutes - startMinutes)

            val startMinuteInHour = startMinutes % 60
            val topMarginPx = (startMinuteInHour * minuteHeightPx).toInt()
            val heightPx = max(dpToPx(56), (durationMinutes * minuteHeightPx).toInt())

            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                heightPx
            )
            params.topMargin = topMarginPx
            params.marginEnd = dpToPx(4)

            cardView.layoutParams = params

            cardView.setOnClickListener {
                val intent = Intent(context, EventDetailActivity::class.java)
                intent.putExtra("eventId", event.id)
                intent.putExtra("familyId", event.familyId)
                intent.putExtra("title", event.title)
                intent.putExtra("date", event.date)
                intent.putExtra("location", event.location)
                intent.putExtra("startTime", event.startTime)
                intent.putExtra("endTime", event.endTime)
                intent.putExtra("description", event.description)
                intent.putStringArrayListExtra("requiredParticipants", ArrayList(event.requiredParticipants))
                intent.putStringArrayListExtra("optionalParticipants", ArrayList(event.optionalParticipants))
                intent.putExtra("status", event.status)
                intent.putExtra("createdBy", event.createdBy)
                context.startActivity(intent)
            }

            holder.layoutHourEvents.addView(cardView)
        }
    }

    override fun getItemCount(): Int = hours.size

    private fun extractHour(time: String): Int? {
        val parts = time.split(":")
        if (parts.size != 2) return null
        return parts[0].toIntOrNull()
    }

    private fun extractMinuteOfDay(time: String): Int? {
        val parts = time.split(":")
        if (parts.size != 2) return null

        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null

        return hour * 60 + minute
    }

    private fun timeToSortableNumber(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return Int.MAX_VALUE

        val hour = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val minute = parts[1].toIntOrNull() ?: return Int.MAX_VALUE

        return hour * 100 + minute
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * context.resources.displayMetrics.density).toInt()
    }
}