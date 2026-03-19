package com.zerenyi.familyflow.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.model.Event

class EventRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun getEvents(onResult: (List<Event>) -> Unit) {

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

                        val events = mutableListOf<Event>()

                        for (doc in result) {

                            val event = Event(
                                title = doc.getString("title") ?: "",
                                date = doc.getString("date") ?: "",
                                time = doc.getString("time") ?: "",
                                description = doc.getString("description") ?: ""
                            )

                            events.add(event)
                        }

                        onResult(events)
                    }
                 }
            }
        }

