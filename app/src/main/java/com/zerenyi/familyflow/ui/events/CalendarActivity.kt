package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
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
    private lateinit var scrollDayTimeline: ScrollView
    private lateinit var layoutTimelineHours: LinearLayout
    private lateinit var layoutTimelineGrid: FrameLayout

    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var btnToggleView: Button
    private lateinit var btnToday: Button
    private lateinit var tvCurrentMonth: TextView
    private lateinit var weekViewContainer: View

    private lateinit var weekDayViews: List<TextView>
    private lateinit var weekMarkerViews: List<TextView>

    private var allEvents: List<Event> = emptyList()
    private var eventsForSelectedDate: List<Event> = emptyList()
    private var currentMonthCalendar: Calendar = Calendar.getInstance()
    private var currentWeekCalendar: Calendar = Calendar.getInstance()
    private var selectedDateCalendar: Calendar = Calendar.getInstance()

    private var isWeekView: Boolean = false

    private val startHour = 6
    private val endHour = 22
    private val hourHeightDp = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)

        calendarView = findViewById(R.id.calendarView)
        listView = findViewById(R.id.listEventsByDate)
        scrollDayTimeline = findViewById(R.id.scrollDayTimeline)
        layoutTimelineHours = findViewById(R.id.layoutTimelineHours)
        layoutTimelineGrid = findViewById(R.id.layoutTimelineGrid)

        btnPrevMonth = findViewById(R.id.btnPrevMonth)
        btnNextMonth = findViewById(R.id.btnNextMonth)
        btnToggleView = findViewById(R.id.btnToggleView)
        btnToday = findViewById(R.id.btnToday)
        tvCurrentMonth = findViewById(R.id.tvCurrentMonth)
        weekViewContainer = findViewById(R.id.weekViewContainer)

        weekDayViews = listOf(
            findViewById(R.id.tvWeekDay1),
            findViewById(R.id.tvWeekDay2),
            findViewById(R.id.tvWeekDay3),
            findViewById(R.id.tvWeekDay4),
            findViewById(R.id.tvWeekDay5),
            findViewById(R.id.tvWeekDay6),
            findViewById(R.id.tvWeekDay7)
        )

        weekMarkerViews = listOf(
            findViewById(R.id.tvWeekMarker1),
            findViewById(R.id.tvWeekMarker2),
            findViewById(R.id.tvWeekMarker3),
            findViewById(R.id.tvWeekMarker4),
            findViewById(R.id.tvWeekMarker5),
            findViewById(R.id.tvWeekMarker6),
            findViewById(R.id.tvWeekMarker7)
        )

        updateMonthTitle()
        setupCurrentViewMode()
        loadAllEvents()

        calendarView.setOnCalendarDayClickListener(object : OnCalendarDayClickListener {
            override fun onClick(calendarDay: CalendarDay) {
                val clickedCalendar = calendarDay.calendar
                selectedDateCalendar = clickedCalendar.clone() as Calendar
                showEventsForDate(formatCalendarDate(clickedCalendar))
            }
        })

        calendarView.setOnPreviousPageChangeListener(object : OnCalendarPageChangeListener {
            override fun onChange() {
                if (!isWeekView) {
                    currentMonthCalendar.add(Calendar.MONTH, -1)
                    updateMonthTitle()
                }
            }
        })

        calendarView.setOnForwardPageChangeListener(object : OnCalendarPageChangeListener {
            override fun onChange() {
                if (!isWeekView) {
                    currentMonthCalendar.add(Calendar.MONTH, 1)
                    updateMonthTitle()
                }
            }
        })

        btnPrevMonth.setOnClickListener {
            if (isWeekView) {
                currentWeekCalendar.add(Calendar.WEEK_OF_YEAR, -1)
                selectedDateCalendar = getStartOfWeek(currentWeekCalendar).clone() as Calendar
                renderWeek()
                showEventsForDate(formatCalendarDate(selectedDateCalendar))
            } else {
                currentMonthCalendar.add(Calendar.MONTH, -1)
                calendarView.setDate(currentMonthCalendar)
                updateMonthTitle()
            }
        }

        btnNextMonth.setOnClickListener {
            if (isWeekView) {
                currentWeekCalendar.add(Calendar.WEEK_OF_YEAR, 1)
                selectedDateCalendar = getStartOfWeek(currentWeekCalendar).clone() as Calendar
                renderWeek()
                showEventsForDate(formatCalendarDate(selectedDateCalendar))
            } else {
                currentMonthCalendar.add(Calendar.MONTH, 1)
                calendarView.setDate(currentMonthCalendar)
                updateMonthTitle()
            }
        }

        btnToggleView.setOnClickListener {
            isWeekView = !isWeekView
            setupCurrentViewMode()

            if (isWeekView) {
                currentWeekCalendar = selectedDateCalendar.clone() as Calendar
                renderWeek()
                buildEmptyDayTimeline()
            } else {
                currentMonthCalendar = selectedDateCalendar.clone() as Calendar
                calendarView.setDate(currentMonthCalendar)
                updateMonthTitle()
            }

            showEventsForDate(formatCalendarDate(selectedDateCalendar))
        }

        btnToday.setOnClickListener {
            val today = Calendar.getInstance()
            selectedDateCalendar = today.clone() as Calendar
            currentMonthCalendar = today.clone() as Calendar
            currentWeekCalendar = today.clone() as Calendar

            if (isWeekView) {
                renderWeek()
                buildEmptyDayTimeline()
            } else {
                calendarView.setDate(currentMonthCalendar)
                updateMonthTitle()
            }

            showEventsForDate(formatCalendarDate(today))
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val event = eventsForSelectedDate.getOrNull(position) ?: return@setOnItemClickListener
            openEventDetail(event)
        }
    }

    override fun onResume() {
        super.onResume()
        loadAllEvents()
    }

    private fun setupCurrentViewMode() {
        if (isWeekView) {
            calendarView.visibility = View.GONE
            weekViewContainer.visibility = View.VISIBLE
            listView.visibility = View.GONE
            scrollDayTimeline.visibility = View.VISIBLE
            btnToggleView.text = "Havi nézet"
        } else {
            calendarView.visibility = View.VISIBLE
            weekViewContainer.visibility = View.GONE
            listView.visibility = View.VISIBLE
            scrollDayTimeline.visibility = View.GONE
            btnToggleView.text = "Heti nézet"
        }

        btnToday.visibility = View.VISIBLE
    }

    private fun loadAllEvents() {
        allEvents = emptyList()
        eventsForSelectedDate = emptyList()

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

                        val currentSelectedDate = selectedDateCalendar.clone() as Calendar
                        showEventsForDate(formatCalendarDate(currentSelectedDate))

                        if (isWeekView) {
                            renderWeek()
                            buildEmptyDayTimeline()
                        } else {
                            updateMonthTitle()
                            calendarView.setDate(currentMonthCalendar)
                        }
                    }
            }
    }

    private fun renderWeek() {
        val startOfWeek = getStartOfWeek(currentWeekCalendar)
        tvCurrentMonth.text = formatWeekRange(startOfWeek)

        for (i in 0 until 7) {
            val dayCalendar = startOfWeek.clone() as Calendar
            dayCalendar.add(Calendar.DAY_OF_MONTH, i)

            val textView = weekDayViews[i]
            val markerView = weekMarkerViews[i]

            textView.text = dayCalendar.get(Calendar.DAY_OF_MONTH).toString()

            val dateString = formatCalendarDate(dayCalendar)
            val dayEvents = allEvents.filter { it.date == dateString }

            val hasPending = dayEvents.any { it.status == "pending" }
            val hasApproved = dayEvents.any { it.status == "approved" }

            markerView.text = when {
                hasPending -> "◐"
                hasApproved -> "●"
                else -> ""
            }

            if (isSameDay(dayCalendar, selectedDateCalendar)) {
                textView.setBackgroundResource(R.drawable.circle_background)
            } else {
                textView.setBackgroundResource(android.R.color.transparent)
            }

            textView.setOnClickListener {
                selectedDateCalendar = dayCalendar.clone() as Calendar
                renderWeek()
                showEventsForDate(formatCalendarDate(selectedDateCalendar))
            }
        }
    }

    private fun buildEmptyDayTimeline() {
        layoutTimelineHours.removeAllViews()
        layoutTimelineGrid.removeAllViews()

        val hourHeightPx = dpToPx(hourHeightDp)
        val totalHours = endHour - startHour
        val totalHeight = totalHours * hourHeightPx

        layoutTimelineGrid.layoutParams = layoutTimelineGrid.layoutParams.apply {
            height = totalHeight
        }

        for (hour in startHour..endHour) {
            val hourLabel = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    hourHeightPx
                )
                text = String.format("%02d:00", hour)
                textSize = 14f
                setPadding(0, dpToPx(4), 0, 0)
            }

            layoutTimelineHours.addView(hourLabel)
        }

        for (i in 0 until totalHours) {
            val line = View(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(1)
                ).apply {
                    topMargin = i * hourHeightPx
                }
                alpha = 0.15f
                setBackgroundColor(Color.GRAY)
            }

            layoutTimelineGrid.addView(line)
        }
    }

    private fun showEventsForDate(date: String) {
        val events = allEvents
            .filter { it.date == date }
            .sortedBy { timeToSortableNumber(it.startTime) }

        eventsForSelectedDate = events

        if (isWeekView) {
            buildEmptyDayTimeline()
        } else {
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
    }

    private fun openEventDetail(event: Event) {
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

    private fun formatWeekRange(startOfWeek: Calendar): String {
        val endOfWeek = startOfWeek.clone() as Calendar
        endOfWeek.add(Calendar.DAY_OF_MONTH, 6)

        val sameYear = startOfWeek.get(Calendar.YEAR) == endOfWeek.get(Calendar.YEAR)
        val sameMonth = startOfWeek.get(Calendar.MONTH) == endOfWeek.get(Calendar.MONTH)

        return when {
            sameYear && sameMonth -> {
                val monthFormat = SimpleDateFormat("yyyy. MMMM", Locale("hu"))
                "${monthFormat.format(startOfWeek.time)} ${startOfWeek.get(Calendar.DAY_OF_MONTH)}–${endOfWeek.get(Calendar.DAY_OF_MONTH)}."
            }
            sameYear -> {
                val startFormat = SimpleDateFormat("yyyy. MMM d.", Locale("hu"))
                val endFormat = SimpleDateFormat("MMM d.", Locale("hu"))
                "${startFormat.format(startOfWeek.time)} – ${endFormat.format(endOfWeek.time)}"
            }
            else -> {
                val format = SimpleDateFormat("yyyy. MMM d.", Locale("hu"))
                "${format.format(startOfWeek.time)} – ${format.format(endOfWeek.time)}"
            }
        }
    }

    private fun getStartOfWeek(calendar: Calendar): Calendar {
        val start = calendar.clone() as Calendar
        start.firstDayOfWeek = Calendar.MONDAY

        while (start.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            start.add(Calendar.DAY_OF_MONTH, -1)
        }

        start.set(Calendar.HOUR_OF_DAY, 0)
        start.set(Calendar.MINUTE, 0)
        start.set(Calendar.SECOND, 0)
        start.set(Calendar.MILLISECOND, 0)

        return start
    }

    private fun isSameDay(first: Calendar, second: Calendar): Boolean {
        return first.get(Calendar.YEAR) == second.get(Calendar.YEAR) &&
                first.get(Calendar.DAY_OF_YEAR) == second.get(Calendar.DAY_OF_YEAR)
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

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}