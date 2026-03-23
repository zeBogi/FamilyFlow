package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.CalendarView
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event

class CalendarActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var calendarView: CalendarView
    private lateinit var listView: ListView

    private var eventsForSelectedDate: List<Event> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)

        calendarView = findViewById(R.id.calendarView)
        listView = findViewById(R.id.listEventsByDate)

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->
            val selectedDate = "$year.${month + 1}.$dayOfMonth"
            loadEventsForDate(selectedDate)
        }

        listView.setOnItemClickListener { _, _, position, _ ->
            val event = eventsForSelectedDate.getOrNull(position) ?: return@setOnItemClickListener

            val intent = Intent(this, EventDetailActivity::class.java)
            intent.putExtra("eventId", event.id)
            intent.putExtra("familyId", event.familyId)
            intent.putExtra("title", event.title)
            intent.putExtra("date", event.date)
            intent.putExtra("time", event.time)
            intent.putExtra("description", event.description)
            intent.putStringArrayListExtra("participants", ArrayList(event.participants))
            intent.putExtra("status", event.status)
            intent.putExtra("createdBy", event.createdBy)
            startActivity(intent)
        }
    }

    private fun loadEventsForDate(date: String) {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->

                val familyId = userDoc.getString("familyId") ?: return@addOnSuccessListener

                db.collection("families")
                    .document(familyId)
                    .collection("events")
                    .whereEqualTo("date", date)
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
                                time = doc.getString("time") ?: "",
                                participants = doc.get("participants") as? List<String> ?: emptyList()
                            )
                        }.sortedBy { timeToSortableNumber(it.time) }

                        eventsForSelectedDate = events

                        val displayList = events.map {
                            val statusText =
                                if (it.status == "pending") " (jóváhagyásra vár)" else ""
                            "${it.time} - ${it.title}$statusText"
                        }

                        val adapter = ArrayAdapter(
                            this,
                            android.R.layout.simple_list_item_1,
                            displayList
                        )

                        listView.adapter = adapter
                    }
            }
    }

    private fun timeToSortableNumber(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return Int.MAX_VALUE

        val hour = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val minute = parts[1].toIntOrNull() ?: return Int.MAX_VALUE

        return hour * 100 + minute
    }
}