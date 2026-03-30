package com.zerenyi.familyflow.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.model.Event
import java.util.Calendar

class EventRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    fun addEvent(event: Event, onSuccess: (String) -> Unit) {
        db.collection("families")
            .document(event.familyId)
            .collection("events")
            .add(event)
            .addOnSuccessListener { documentReference ->
                onSuccess(documentReference.id)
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
                                location = doc.getString("location") ?: "",
                                startTime = doc.getString("startTime") ?: "",
                                endTime = doc.getString("endTime") ?: "",
                                requiredParticipants = doc.get("requiredParticipants") as? List<String> ?: emptyList(),
                                optionalParticipants = doc.get("optionalParticipants") as? List<String> ?: emptyList(),
                                optionalResponses = doc.get("optionalResponses") as? Map<String, String> ?: emptyMap()
                            )
                        }
                            .filter { isUpcomingOrOngoingEvent(it) }
                            .sortedWith(
                                compareBy<Event> { dateToSortableNumber(it.date) }
                                    .thenBy { timeToSortableNumber(it.startTime) }
                            )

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
                                location = doc.getString("location") ?: "",
                                startTime = doc.getString("startTime") ?: "",
                                endTime = doc.getString("endTime") ?: "",
                                requiredParticipants = doc.get("requiredParticipants") as? List<String> ?: emptyList(),
                                optionalParticipants = doc.get("optionalParticipants") as? List<String> ?: emptyList(),
                                optionalResponses = doc.get("optionalResponses") as? Map<String, String> ?: emptyMap()
                            )
                        }
                            .filter { isUpcomingOrOngoingEvent(it) }
                            .sortedWith(
                                compareBy<Event> { dateToSortableNumber(it.date) }
                                    .thenBy { timeToSortableNumber(it.startTime) }
                            )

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

    fun rejectEvent(familyId: String, eventId: String, onSuccess: () -> Unit) {
        db.collection("families")
            .document(familyId)
            .collection("events")
            .document(eventId)
            .update("status", "rejected")
            .addOnSuccessListener {
                onSuccess()
            }
    }

    fun setOptionalResponse(
        familyId: String,
        eventId: String,
        profileId: String,
        response: String?,
        onSuccess: () -> Unit
    ) {
        val eventRef = db.collection("families")
            .document(familyId)
            .collection("events")
            .document(eventId)

        eventRef.get().addOnSuccessListener { document ->
            val currentResponses =
                document.get("optionalResponses") as? Map<String, String> ?: emptyMap()

            val updatedResponses = currentResponses.toMutableMap()

            if (response == null) {
                updatedResponses.remove(profileId)
            } else {
                updatedResponses[profileId] = response
            }

            eventRef.update("optionalResponses", updatedResponses)
                .addOnSuccessListener {
                    onSuccess()
                }
        }
    }

    private fun isUpcomingOrOngoingEvent(event: Event): Boolean {
        val eventDateNumber = dateToSortableNumber(event.date)
        if (eventDateNumber == Int.MAX_VALUE) return false

        val now = Calendar.getInstance()
        val todayNumber = now.get(Calendar.YEAR) * 10000 +
                (now.get(Calendar.MONTH) + 1) * 100 +
                now.get(Calendar.DAY_OF_MONTH)

        return when {
            eventDateNumber > todayNumber -> true
            eventDateNumber < todayNumber -> false
            else -> {
                val nowTimeNumber = now.get(Calendar.HOUR_OF_DAY) * 100 + now.get(Calendar.MINUTE)
                val eventEndTimeNumber = timeToSortableNumber(event.endTime)

                if (eventEndTimeNumber == Int.MAX_VALUE) {
                    true
                } else {
                    eventEndTimeNumber >= nowTimeNumber
                }
            }
        }
    }

    private fun dateToSortableNumber(date: String): Int {
        val parts = date.split(".")
        if (parts.size != 3) return Int.MAX_VALUE

        val year = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val month = parts[1].toIntOrNull() ?: return Int.MAX_VALUE
        val day = parts[2].toIntOrNull() ?: return Int.MAX_VALUE

        return year * 10000 + month * 100 + day
    }

    private fun timeToSortableNumber(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return Int.MAX_VALUE

        val hour = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val minute = parts[1].toIntOrNull() ?: return Int.MAX_VALUE

        return hour * 100 + minute
    }
}