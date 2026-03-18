package com.zerenyi.familyflow.ui.events

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import android.content.Intent
import android.widget.Button
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EventsActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private lateinit var listEvents: ListView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_events)

        listEvents = findViewById(R.id.listEvents)

        val addEventButton = findViewById<Button>(R.id.btnAddEvent)

        addEventButton.setOnClickListener {

            val intent = Intent(this, AddEventActivity::class.java)
            startActivity(intent)

        }
    }

    override fun onResume() {
        super.onResume()
        loadEvents()
    }

    private fun loadEvents() {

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

                        val eventNames = mutableListOf<String>()

                        for (doc in result) {

                            val title = doc.getString("title")
                            val date = doc.getString("date")
                            val time = doc.getString("time")

                            if (title != null && date != null && time != null) {
                                eventNames.add("$date - $time - $title")
                            }

                            if (title != null) {
                                eventNames.add(title)
                            }
                        }

                        val adapter = ArrayAdapter(
                            this,
                            android.R.layout.simple_list_item_1,
                            eventNames
                        )

                        listEvents.adapter = adapter
                    }
            }
    }
}