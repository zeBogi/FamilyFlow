package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.applandeo.materialcalendarview.CalendarDay
import com.applandeo.materialcalendarview.CalendarView
import com.applandeo.materialcalendarview.listeners.OnCalendarDayClickListener
import com.applandeo.materialcalendarview.listeners.OnCalendarPageChangeListener
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.model.Profile
import com.zerenyi.familyflow.repository.ProfileRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

class CalendarActivity : AppCompatActivity() {

    private enum class CalendarFilter {
        ALL,
        MINE,
        CHILDREN
    }

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val profileRepository = ProfileRepository()

    private lateinit var calendarView: CalendarView
    private lateinit var fabAddEvent: FloatingActionButton
    private lateinit var listView: ListView
    private lateinit var scrollDayTimeline: ScrollView
    private lateinit var layoutTimelineHours: LinearLayout
    private lateinit var layoutTimelineGrid: FrameLayout
    private lateinit var spinnerCalendarFilter: Spinner

    private lateinit var btnPrevMonth: Button
    private lateinit var btnNextMonth: Button
    private lateinit var btnToggleView: Button
    private lateinit var btnToday: Button
    private lateinit var tvCurrentMonth: TextView
    private lateinit var weekViewContainer: View

    private lateinit var weekDayViews: List<TextView>
    private lateinit var weekMarkerViews: List<TextView>

    private var allEvents: List<Event> = emptyList()
    private var filteredEvents: List<Event> = emptyList()
    private var eventsForSelectedDate: List<Event> = emptyList()

    private var allProfiles: List<Profile> = emptyList()
    private var myProfileId: String? = null
    private var myProfileType: String? = null
    private var childrenProfileIds: Set<String> = emptySet()

    private var currentMonthCalendar: Calendar = Calendar.getInstance()
    private var currentWeekCalendar: Calendar = Calendar.getInstance()
    private var selectedDateCalendar: Calendar = Calendar.getInstance()

    private var isWeekView: Boolean = false
    private var currentFilter: CalendarFilter = CalendarFilter.ALL
    private var familyId: String? = null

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
        spinnerCalendarFilter = findViewById(R.id.spinnerCalendarFilter)
        fabAddEvent = findViewById(R.id.fabAddEvent)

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

        setupCurrentViewMode()
        setupFilterSpinner(listOf("Összes esemény"), false)
        updateMonthTitle()
        loadAllData()
        setupTimelineLongPress()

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

        fabAddEvent.setOnClickListener {
            openAddEventForSelectedDate()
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
        loadAllData()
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

    private fun setupTimelineLongPress() {
        val handler = android.os.Handler(mainLooper)
        val longPressDelay = 4000L
        val touchSlop = android.view.ViewConfiguration.get(this).scaledTouchSlop

        var downX = 0f
        var downY = 0f
        var downRawY = 0f

        var isPointerDown = false
        var hasMoved = false
        var longPressTriggered = false

        val longPressRunnable = Runnable {
            if (!isWeekView) return@Runnable
            if (!isPointerDown) return@Runnable
            if (hasMoved) return@Runnable
            if (longPressTriggered) return@Runnable

            longPressTriggered = true

            val startTime = calculateTimeFromTimelineY(downY)
            val endTime = addHoursToTime(startTime, 1)

            openAddEventForSelectedDateTime(
                date = formatCalendarDate(selectedDateCalendar),
                startTime = startTime,
                endTime = endTime
            )
        }

        scrollDayTimeline.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    isPointerDown = true
                    hasMoved = false
                    longPressTriggered = false

                    downX = event.x
                    downY = event.y + scrollDayTimeline.scrollY
                    downRawY = event.rawY

                    handler.removeCallbacks(longPressRunnable)
                    handler.postDelayed(longPressRunnable, longPressDelay)

                    false
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = abs(event.x - downX)
                    val dy = abs(event.rawY - downRawY)

                    if (dx > touchSlop || dy > touchSlop) {
                        hasMoved = true
                        handler.removeCallbacks(longPressRunnable)
                    }

                    false
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    isPointerDown = false
                    hasMoved = false
                    handler.removeCallbacks(longPressRunnable)

                    false
                }

                else -> false
            }
        }
    }

    private fun calculateTimeFromTimelineY(y: Float): String {
        val hourHeightPx = dpToPx(hourHeightDp).toFloat()
        val minuteHeightPx = hourHeightPx / 60f

        val minutesFromStart = (y / minuteHeightPx).toInt()
        val absoluteMinutes = startHour * 60 + minutesFromStart

        val roundedMinutes = roundToNearest15Minutes(absoluteMinutes)
            .coerceIn(startHour * 60, (endHour - 1) * 60)

        return minutesToTimeString(roundedMinutes)
    }

    private fun roundToNearest15Minutes(totalMinutes: Int): Int {
        return ((totalMinutes + 7) / 15) * 15
    }

    private fun minutesToTimeString(totalMinutes: Int): String {
        val hour = totalMinutes / 60
        val minute = totalMinutes % 60
        return String.format("%02d:%02d", hour, minute)
    }

    private fun addHoursToTime(time: String, hoursToAdd: Int): String {
        val minutes = parseTimeToMinutes(time) ?: return time
        val newMinutes = (minutes + hoursToAdd * 60).coerceAtMost(endHour * 60)
        return minutesToTimeString(newMinutes)
    }

    private fun openAddEventForSelectedDateTime(date: String, startTime: String, endTime: String) {
        val intent = Intent(this, AddEventActivity::class.java)
        intent.putExtra("selectedDate", date)
        intent.putExtra("selectedStartTime", startTime)
        intent.putExtra("selectedEndTime", endTime)
        startActivity(intent)
    }

    private fun loadAllData() {
        allEvents = emptyList()
        filteredEvents = emptyList()
        eventsForSelectedDate = emptyList()
        allProfiles = emptyList()
        myProfileId = null
        myProfileType = null
        childrenProfileIds = emptySet()

        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                val loadedFamilyId = userDoc.getString("familyId") ?: return@addOnSuccessListener
                familyId = loadedFamilyId

                loadProfilesAndEvents(loadedFamilyId, userId)
            }
    }

    private fun openAddEventForSelectedDate() {
        val selectedDate = formatCalendarDate(selectedDateCalendar)

        val intent = Intent(this, AddEventActivity::class.java)
        intent.putExtra("selectedDate", selectedDate)
        startActivity(intent)
    }

    private fun loadProfilesAndEvents(familyId: String, userId: String) {
        profileRepository.getProfiles(familyId) { profiles ->
            allProfiles = profiles

            val myProfile = profiles.firstOrNull { it.userId == userId }
            myProfileId = myProfile?.id
            myProfileType = myProfile?.type

            childrenProfileIds = profiles
                .filter { isChildType(it.type) }
                .map { it.id }
                .toSet()

            setupFilterOptions()

            loadEvents(familyId)
        }
    }

    private fun loadEvents(familyId: String) {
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
                applyCurrentFilterAndRefresh()
            }
    }

    private fun setupFilterOptions() {
        val isParent = isParentType(myProfileType)

        val options = mutableListOf(
            "Összes esemény",
            "Saját eseményeim"
        )

        if (isParent) {
            options.add("Gyerekek eseményei")
        }

        setupFilterSpinner(options, true)
    }

    private fun setupFilterSpinner(options: List<String>, enableListener: Boolean) {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            options
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerCalendarFilter.adapter = adapter

        val selectedIndex = when (currentFilter) {
            CalendarFilter.ALL -> options.indexOf("Összes esemény")
            CalendarFilter.MINE -> options.indexOf("Saját eseményeim")
            CalendarFilter.CHILDREN -> options.indexOf("Gyerekek eseményei")
        }.takeIf { it >= 0 } ?: 0

        spinnerCalendarFilter.setSelection(selectedIndex, false)

        if (enableListener) {
            spinnerCalendarFilter.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    currentFilter = when (parent?.getItemAtPosition(position).toString()) {
                        "Saját eseményeim" -> CalendarFilter.MINE
                        "Gyerekek eseményei" -> CalendarFilter.CHILDREN
                        else -> CalendarFilter.ALL
                    }
                    applyCurrentFilterAndRefresh()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
            }
        }
    }

    private fun applyCurrentFilterAndRefresh() {
        filteredEvents = applyFilter(allEvents, currentFilter)
        markEventDays(filteredEvents)

        if (isWeekView) {
            renderWeek()
        } else {
            updateMonthTitle()
            calendarView.setDate(currentMonthCalendar)
        }

        showEventsForDate(formatCalendarDate(selectedDateCalendar))
    }

    private fun applyFilter(events: List<Event>, filter: CalendarFilter): List<Event> {
        return when (filter) {
            CalendarFilter.ALL -> {
                events
            }

            CalendarFilter.MINE -> {
                val myId = myProfileId ?: return emptyList()
                events.filter { event ->
                    event.requiredParticipants.contains(myId) ||
                            event.optionalParticipants.contains(myId)
                }
            }

            CalendarFilter.CHILDREN -> {
                if (!isParentType(myProfileType)) return emptyList()

                events.filter { event ->
                    event.requiredParticipants.any { it in childrenProfileIds } ||
                            event.optionalParticipants.any { it in childrenProfileIds }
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
            val dayEvents = filteredEvents.filter { it.date == dateString && it.status != "rejected" }

            val hasPending = dayEvents.any { it.status == "pending" }
            val hasApproved = dayEvents.any { it.status == "approved" }

            markerView.text = when {
                hasPending -> "◐"
                hasApproved -> "●"
                else -> ""
            }
            when {
                hasPending -> markerView.setTextColor(getColor(R.color.accent_warm))
                hasApproved -> markerView.setTextColor(getColor(R.color.brown_primary))
                else -> markerView.setTextColor(getColor(R.color.text_secondary))
            }

            if (isSameDay(dayCalendar, selectedDateCalendar)) {
                textView.setBackgroundResource(R.drawable.bg_week_day_selected)
                textView.setTextColor(getColor(R.color.navy_primary))
            } else if (isSameDay(dayCalendar, Calendar.getInstance())) {
                textView.setBackgroundResource(R.drawable.bg_week_day_today)
                textView.setTextColor(getColor(R.color.navy_primary))
            } else {
                textView.setBackgroundResource(R.drawable.bg_week_day_default)
                textView.setTextColor(getColor(R.color.text_primary))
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
                setTextColor(getColor(R.color.text_secondary))
                setPadding(0, dpToPx(4), 0, 0)
            }

            layoutTimelineHours.addView(hourLabel)
        }

        for (i in 0..totalHours) {
            val line = View(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(1)
                ).apply {
                    topMargin = i * hourHeightPx
                }
                alpha = 0.7f
                setBackgroundColor(getColor(R.color.border_soft))
            }

            layoutTimelineGrid.addView(line)
        }
    }

    private fun showEventsForDate(date: String) {
        val events = filteredEvents
            .filter { it.date == date && it.status != "rejected" }
            .sortedBy { timeToSortableNumber(it.startTime) }

        eventsForSelectedDate = events

        if (isWeekView) {
            buildEmptyDayTimeline()
            renderEventsOnTimeline(events)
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

    private fun renderEventsOnTimeline(events: List<Event>) {
        val hourHeightPx = dpToPx(hourHeightDp).toFloat()
        val minuteHeightPx = hourHeightPx / 60f

        for (event in events) {
            val startMinutes = parseTimeToMinutes(event.startTime) ?: continue
            val endMinutes = parseTimeToMinutes(event.endTime) ?: (startMinutes + 60)

            val dayStartMinutes = startHour * 60
            val dayEndMinutes = endHour * 60

            if (endMinutes <= dayStartMinutes || startMinutes >= dayEndMinutes) {
                continue
            }

            val clampedStart = max(startMinutes, dayStartMinutes)
            val clampedEnd = min(endMinutes, dayEndMinutes)

            val topPx = ((clampedStart - dayStartMinutes) * minuteHeightPx).toInt()
            val heightPx = max(dpToPx(72), ((clampedEnd - clampedStart) * minuteHeightPx).toInt())

            val eventView = createTimelineEventView(event)

            val params = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                heightPx
            ).apply {
                topMargin = topPx
                leftMargin = dpToPx(8)
                rightMargin = dpToPx(8)
            }

            eventView.layoutParams = params
            layoutTimelineGrid.addView(eventView)
        }

        scrollDayTimeline.post {
            val firstEventMinutes = parseTimeToMinutes(events.firstOrNull()?.startTime ?: "${startHour}:00")
                ?: (startHour * 60)
            val dayStartMinutes = startHour * 60
            val targetY = (((firstEventMinutes - dayStartMinutes) * minuteHeightPx).toInt() - dpToPx(40))
                .coerceAtLeast(0)
            scrollDayTimeline.smoothScrollTo(0, targetY)
        }
    }

    private fun createTimelineEventView(event: Event): LinearLayout {
        val backgroundDrawable = GradientDrawable().apply {
            cornerRadius = dpToPx(16).toFloat()

            when (event.status) {
                "pending" -> setColor(getColor(R.color.accent_soft))
                else -> setColor(getColor(R.color.surface_primary))
            }

            setStroke(dpToPx(1), getColor(R.color.border_soft))
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(12), dpToPx(10), dpToPx(12), dpToPx(10))
            elevation = dpToPx(2).toFloat()
            background = backgroundDrawable
        }

        val titleView = TextView(this).apply {
            text = event.title.ifBlank { "Névtelen esemény" }
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(getColor(R.color.text_primary))
        }

        val timeView = TextView(this).apply {
            text = "${event.startTime} - ${event.endTime}"
            textSize = 14f
            setTextColor(getColor(R.color.text_secondary))
            setPadding(0, dpToPx(4), 0, 0)
        }

        val statusView = TextView(this).apply {
            text = when (event.status) {
                "pending" -> "Jóváhagyásra vár"
                else -> "Jóváhagyott"
            }
            textSize = 13f
            setTextColor(
                when (event.status) {
                    "pending" -> getColor(R.color.accent_warm_dark)
                    else -> getColor(R.color.brown_primary)
                }
            )
            setPadding(0, dpToPx(4), 0, 0)
        }

        val locationView = TextView(this).apply {
            if (event.location.isNotBlank()) {
                text = "Helyszín: ${event.location}"
                visibility = View.VISIBLE
                textSize = 13f
                setTextColor(getColor(R.color.text_secondary))
                setPadding(0, dpToPx(4), 0, 0)
            } else {
                visibility = View.GONE
            }
        }

        container.addView(titleView)
        container.addView(timeView)
        container.addView(statusView)
        container.addView(locationView)

        container.setOnClickListener {
            openEventDetail(event)
        }

        return container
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
        val eventsByDate = events
            .filter { it.status != "rejected" }
            .groupBy { it.date }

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

    private fun parseTimeToMinutes(time: String): Int? {
        val parts = time.split(":")
        if (parts.size != 2) return null

        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null

        return hour * 60 + minute
    }

    private fun isParentType(type: String?): Boolean {
        if (type.isNullOrBlank()) return false

        val normalized = type.trim().lowercase()

        return normalized in setOf(
            "szülő",
            "szulo",
            "parent"
        )
    }

    private fun isChildType(type: String?): Boolean {
        if (type.isNullOrBlank()) return false

        val normalized = type.trim().lowercase()

        return normalized in setOf(
            "gyermek",
            "gyerek",
            "child"
        )
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}