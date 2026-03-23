package com.zerenyi.familyflow.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.model.Event

class EventRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun addEvent(event: Event, onSuccess: () -> Unit) {

        db.collection("families")
            .document(event.familyId)
            .collection("events")
            .add(event)
            .addOnSuccessListener {
                onSuccess()
            }
    }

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
                        }

                        onResult(events)
                    }
            }
    }

    fun observeEvents(onResult: (List<Event>) -> Unit) {

        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->

                val familyId = userDoc.getString("familyId") ?: return@addOnSuccessListener

                db.collection("families")
                    .document(familyId)
                    .collection("events")
                    .addSnapshotListener { result, _ ->

                        if (result == null) return@addSnapshotListener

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
                        }

                        onResult(events)
                    }
            }
    }

    fun updateEvent(event: Event, onSuccess: () -> Unit) {
        db.collection("families")
            .document(event.familyId)
            .collection("events")
            .document(event.id)
            .set(event)
            .addOnSuccessListener {
                onSuccess()
            }
    }

    fun deleteEvent(familyId: String, eventId: String, onSuccess: () -> Unit) {
        db.collection("families")
            .document(familyId)
            .collection("events")
            .document(eventId)
            .delete()
            .addOnSuccessListener {
                onSuccess()
            }
    }

    fun approveEvent(familyId: String, eventId: String, onSuccess: () -> Unit) {
        db.collection("families")
            .document(familyId)
            .collection("events")
            .document(eventId)
            .update("status", "approved")
            .addOnSuccessListener {
                onSuccess()
            }
    }
}

