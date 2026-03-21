package com.zerenyi.familyflow.ui.events

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.EventRepository

class EventDetailActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val repository = EventRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_detail)

        val eventId = intent.getStringExtra("eventId") ?: ""
        val familyId = intent.getStringExtra("familyId") ?: ""

        val title = intent.getStringExtra("title") ?: ""
        val date = intent.getStringExtra("date") ?: ""
        val time = intent.getStringExtra("time") ?: ""
        val description = intent.getStringExtra("description") ?: ""
        val participantIds = intent.getStringArrayListExtra("participants") ?: arrayListOf()

        findViewById<TextView>(R.id.tvTitle).text = title
        findViewById<TextView>(R.id.tvDate).text = date
        findViewById<TextView>(R.id.tvTime).text = time
        findViewById<TextView>(R.id.tvDescription).text = description

        val tvParticipants = findViewById<TextView>(R.id.tvParticipants)
        val btnDeleteEvent = findViewById<Button>(R.id.btnDeleteEvent)
        val btnEditEvent = findViewById<Button>(R.id.btnEditEvent)

        if (participantIds.isEmpty()) {
            tvParticipants.text = "Nincsenek résztvevők"
        } else {
            loadParticipantNames(participantIds, tvParticipants)
        }

        btnDeleteEvent.setOnClickListener {
            if (eventId.isEmpty() || familyId.isEmpty()) {
                Toast.makeText(this, "Hiányzó eseményazonosító", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            repository.deleteEvent(familyId, eventId) {
                Toast.makeText(this, "Esemény törölve", Toast.LENGTH_SHORT).show()
                finish()
            }
        }

        btnEditEvent.setOnClickListener {
            Toast.makeText(this, "A szerkesztést következő lépésben kötjük be", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadParticipantNames(participantIds: List<String>, tvParticipants: TextView) {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->

                val familyId = userDoc.getString("familyId") ?: return@addOnSuccessListener

                db.collection("families")
                    .document(familyId)
                    .collection("profiles")
                    .get()
                    .addOnSuccessListener { result ->

                        val names = mutableListOf<String>()

                        for (doc in result) {
                            if (participantIds.contains(doc.id)) {
                                val name = doc.getString("name")
                                if (name != null) {
                                    names.add(name)
                                }
                            }
                        }

                        tvParticipants.text =
                            if (names.isEmpty()) "Nincsenek résztvevők"
                            else names.joinToString(", ")
                    }
            }
    }
}