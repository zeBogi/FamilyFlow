package com.zerenyi.familyflow.ui.events

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R

class EventDetailActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_detail)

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

        if (participantIds.isEmpty()) {
            tvParticipants.text = "Nincsenek résztvevők"
        } else {
            loadParticipantNames(participantIds, tvParticipants)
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