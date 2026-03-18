package com.zerenyi.familyflow.ui.events

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.CalendarView
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import java.text.SimpleDateFormat
import java.util.*

class CalendarActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)

        val calendarView = findViewById<CalendarView>(R.id.calendarView)
        val listView = findViewById<ListView>(R.id.listEventsByDate)

        calendarView.setOnDateChangeListener { _, year, month, dayOfMonth ->

            val selectedDate = "$year.${month + 1}.$dayOfMonth"

            loadEventsForDate(selectedDate, listView)
        }
    }

    private fun loadEventsForDate(date: String, listView: ListView) {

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

                        val events = mutableListOf<String>()

                        for (doc in result) {
                            val title = doc.getString("title")
                            val time = doc.getString("time")

                            if (title != null && time != null) {
                                events.add("$time - $title")
                            }
                        }

                        val adapter = ArrayAdapter(
                            this,
                            android.R.layout.simple_list_item_1,
                            events
                        )

                        listView.adapter = adapter
                    }
            }
    }
}