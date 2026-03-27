package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.applandeo.materialcalendarview.CalendarDay
import com.applandeo.materialcalendarview.CalendarView
import com.applandeo.materialcalendarview.listeners.OnCalendarDayClickListener
import com.applandeo.materialcalendarview.listeners.OnCalendarPageChangeListener
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var calendarView: CalendarView
    private lateinit var listView: ListView
    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var tvCurrentMonth: TextView

    private var allEvents: List<Event> = emptyList()
    private var eventsForSelectedDate: List<Event> = emptyList()
    private var currentMonthCalendar: Calendar = Calendar.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)

        calendarView = findViewById(R.id.calendarView)
        listView = findViewById(R.id.listEventsByDate)
        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        tvCurrentMonth = findViewById(R.id.tvCurrentMonth)

        updateMonthTitle()
        loadAllEvents()

        calendarView.setOnCalendarDayClickListener(object : OnCalendarDayClickListener {
            override fun onClick(calendarDay: CalendarDay) {
                val clickedCalendar = calendarDay.calendar
                val selectedDate = formatCalendarDate(clickedCalendar)
                showEventsForDate(selectedDate)
            }
        })

        calendarView.setOnPreviousPageChangeListener(object : OnCalendarPageChangeListener {
            override fun onChange() {
                currentMonthCalendar.add(Calendar.MONTH, -1)
                updateMonthTitle()
            }
        })

        calendarView.setOnForwardPageChangeListener(object : OnCalendarPageChangeListener {
            override fun onChange() {
                currentMonthCalendar.add(Calendar.MONTH, 1)
                updateMonthTitle()
            }
        })

        btnPrevMonth.setOnClickListener {
            currentMonthCalendar.add(Calendar.MONTH, -1)
            calendarView.setDate(currentMonthCalendar)
            updateMonthTitle()
        }

        btnNextMonth.setOnClickListener {
            currentMonthCalendar.add(Calendar.MONTH, 1)
            calendarView.setDate(currentMonthCalendar)
            updateMonthTitle()
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val event = eventsForSelectedDate.getOrNull(position) ?: return@setOnItemClickListener

            val intent = Intent(this, EventDetailActivity::class.java)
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
            startActivity(intent)
        }
    }

    private fun loadAllEvents() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                val familyId = userDoc.getString("familyId") ?: return@addOnSuccessListener

                db.collection("families")
                    .document(familyId)
                    .collection("events")
                    .get()
                    .addOnSuccessListener { result ->

                        val events = result.map { doc ->
                            Event(
                                id = doc.id,
                                familyId = familyId,
                                createdBy = doc.getString("createdBy") ?: "",
                                status = doc.getString("status") ?: "pending",
                                title = doc.getString("title") ?: "",
                                description = doc.getString("description") ?: "",
                                date = doc.getString("date") ?: "",
                                location = doc.getString("location") ?: "",
                                startTime = doc.getString("startTime") ?: "",
                                endTime = doc.getString("endTime") ?: "",
                                requiredParticipants = doc.get("requiredParticipants") as? List<String> ?: emptyList(),
                                optionalParticipants = doc.get("optionalParticipants") as? List<String> ?: emptyList()
                            )
                        }

                        allEvents = events
                        markEventDays(events)

                        val today = Calendar.getInstance()
                        currentMonthCalendar = today.clone() as Calendar
                        updateMonthTitle()
                        showEventsForDate(formatCalendarDate(today))
                    }
            }
    }

    private fun markEventDays(events: List<Event>) {
        val eventsByDate = events.groupBy { it.date }
        val calendarDays = mutableListOf<CalendarDay>()

        for ((date, dayEvents) in eventsByDate) {
            val calendar = parseEventDate(date) ?: continue
            val calendarDay = CalendarDay(calendar)

            val hasPending = dayEvents.any { it.status == "pending" }
            val hasApproved = dayEvents.any { it.status == "approved" }

            val iconRes = when {
                hasPending -> android.R.drawable.presence_away
                hasApproved -> android.R.drawable.presence_online
                else -> null
            }

            if (iconRes != null) {
                calendarDay.imageResource = iconRes
                calendarDays.add(calendarDay)
            }
        }

        calendarView.setCalendarDays(calendarDays)
    }

    private fun showEventsForDate(date: String) {
        val events = allEvents
            .filter { it.date == date }
            .sortedBy { timeToSortableNumber(it.startTime) }

        eventsForSelectedDate = events

        if (events.isEmpty()) {
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_list_item_1,
                listOf("Nincs esemény ezen a napon")
            )
            listView.adapter = adapter
        } else {
            val adapter = CalendarDayEventsAdapter(this, events)
            listView.adapter = adapter
        }
    }

    private fun updateMonthTitle() {
        val formatter = SimpleDateFormat("yyyy. MMMM", Locale("hu"))
        tvCurrentMonth.text = formatter.format(currentMonthCalendar.time)
    }

    private fun parseEventDate(date: String): Calendar? {
        val parts = date.split(".")
        if (parts.size != 3) return null

        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        val day = parts[2].toIntOrNull() ?: return null

        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun formatCalendarDate(calendar: Calendar): String {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return "$year.$month.$day"
    }

    private fun timeToSortableNumber(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return Int.MAX_VALUE

        val hour = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val minute = parts[1].toIntOrNull() ?: return Int.MAX_VALUE

        return hour * 100 + minute
    }
}