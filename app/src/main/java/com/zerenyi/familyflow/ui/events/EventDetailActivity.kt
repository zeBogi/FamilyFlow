package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.os.Bundle
import android.view.View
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

    private lateinit var eventId: String
    private lateinit var familyId: String

    private lateinit var tvTitle: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvTimeRange: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvDescription: TextView
    private lateinit var tvRequiredParticipants: TextView
    private lateinit var tvOptionalParticipants: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvCreatedBy: TextView

    private lateinit var btnDeleteEvent: Button
    private lateinit var btnEditEvent: Button
    private lateinit var btnApproveEvent: Button
    private lateinit var btnRejectEvent: Button

    private var currentCreatedBy: String = ""
    private var currentRequiredParticipantIds: List<String> = emptyList()
    private var currentOptionalParticipantIds: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_detail)

        eventId = intent.getStringExtra("eventId") ?: ""
        familyId = intent.getStringExtra("familyId") ?: ""

        tvTitle = findViewById(R.id.tvTitle)
        tvDate = findViewById(R.id.tvDate)
        tvTimeRange = findViewById(R.id.tvTimeRange)
        tvLocation = findViewById(R.id.tvLocation)
        tvDescription = findViewById(R.id.tvDescription)
        tvRequiredParticipants = findViewById(R.id.tvRequiredParticipants)
        tvOptionalParticipants = findViewById(R.id.tvOptionalParticipants)
        tvStatus = findViewById(R.id.tvStatus)
        tvCreatedBy = findViewById(R.id.tvCreatedBy)

        btnDeleteEvent = findViewById(R.id.btnDeleteEvent)
        btnEditEvent = findViewById(R.id.btnEditEvent)
        btnApproveEvent = findViewById(R.id.btnApproveEvent)
        btnRejectEvent = findViewById(R.id.btnRejectEvent)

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
            val intent = Intent(this, AddEventActivity::class.java)
            intent.putExtra("eventId", eventId)
            intent.putExtra("familyId", familyId)
            intent.putExtra("title", tvTitle.text.toString())
            intent.putExtra("date", tvDate.text.toString())
            intent.putExtra("location", tvLocation.text.toString())
            intent.putExtra("startTime", extractStartTime(tvTimeRange.text.toString()))
            intent.putExtra("endTime", extractEndTime(tvTimeRange.text.toString()))
            intent.putExtra("description", tvDescription.text.toString())
            intent.putStringArrayListExtra("requiredParticipants", ArrayList(currentRequiredParticipantIds))
            intent.putStringArrayListExtra("optionalParticipants", ArrayList(currentOptionalParticipantIds))
            startActivity(intent)
        }

        btnApproveEvent.setOnClickListener {
            repository.approveEvent(familyId, eventId) {
                Toast.makeText(this, "Esemény jóváhagyva", Toast.LENGTH_SHORT).show()
                loadEventDetails()
            }
        }

        btnRejectEvent.setOnClickListener {
            repository.rejectEvent(familyId, eventId) {
                Toast.makeText(this, "Esemény elutasítva", Toast.LENGTH_SHORT).show()
                loadEventDetails()
            }
        }

        loadEventDetails()
    }

    override fun onResume() {
        super.onResume()
        loadEventDetails()
    }

    private fun loadEventDetails() {
        if (eventId.isEmpty() || familyId.isEmpty()) {
            Toast.makeText(this, "Hiányzó eseményadat", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("families")
            .document(familyId)
            .collection("events")
            .document(eventId)
            .get()
            .addOnSuccessListener { document ->

                if (!document.exists()) {
                    Toast.makeText(this, "Az esemény nem található", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }

                val title = document.getString("title") ?: ""
                val date = document.getString("date") ?: ""
                val location = document.getString("location") ?: ""
                val startTime = document.getString("startTime") ?: ""
                val endTime = document.getString("endTime") ?: ""
                val description = document.getString("description") ?: ""
                val requiredParticipantIds =
                    document.get("requiredParticipants") as? List<String> ?: emptyList()
                val optionalParticipantIds =
                    document.get("optionalParticipants") as? List<String> ?: emptyList()
                val status = document.getString("status") ?: "pending"
                val createdBy = document.getString("createdBy") ?: ""

                currentCreatedBy = createdBy
                currentRequiredParticipantIds = requiredParticipantIds
                currentOptionalParticipantIds = optionalParticipantIds

                tvTitle.text = title
                tvDate.text = date
                tvLocation.text =
                    if (location.isBlank()) "Nincs megadva" else location
                tvTimeRange.text =
                    if (startTime.isBlank() && endTime.isBlank()) "Nincs megadva"
                    else "$startTime - $endTime"
                tvDescription.text = description
                tvStatus.text = statusToHungarian(status)

                loadCreatorName(createdBy)
                loadParticipantNames(requiredParticipantIds, optionalParticipantIds)
                setupPermissions(status)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Hiba történt az esemény betöltésekor", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadParticipantNames(
        requiredParticipantIds: List<String>,
        optionalParticipantIds: List<String>
    ) {
        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .get()
            .addOnSuccessListener { result ->

                val requiredNames = mutableListOf<String>()
                val optionalNames = mutableListOf<String>()

                for (doc in result) {
                    val name = doc.getString("name") ?: continue

                    if (requiredParticipantIds.contains(doc.id)) {
                        requiredNames.add(name)
                    }

                    if (optionalParticipantIds.contains(doc.id)) {
                        optionalNames.add(name)
                    }
                }

                tvRequiredParticipants.text =
                    if (requiredNames.isEmpty()) "Nincsenek kötelező résztvevők"
                    else requiredNames.joinToString(", ")

                tvOptionalParticipants.text =
                    if (optionalNames.isEmpty()) "Nincsenek opcionális résztvevők"
                    else optionalNames.joinToString(", ")
            }
            .addOnFailureListener {
                tvRequiredParticipants.text = "Nincsenek kötelező résztvevők"
                tvOptionalParticipants.text = "Nincsenek opcionális résztvevők"
            }
    }

    private fun setupPermissions(status: String) {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->

                val role = userDoc.getString("role") ?: ""
                val isParent = role == "parent"
                val isCreator = userId == currentCreatedBy

                if (isParent || isCreator) {
                    btnEditEvent.visibility = View.VISIBLE
                    btnDeleteEvent.visibility = View.VISIBLE
                } else {
                    btnEditEvent.visibility = View.GONE
                    btnDeleteEvent.visibility = View.GONE
                }

                val shouldShowDecisionButtons = status == "pending" && isParent
                btnApproveEvent.visibility = if (shouldShowDecisionButtons) View.VISIBLE else View.GONE
                btnRejectEvent.visibility = if (shouldShowDecisionButtons) View.VISIBLE else View.GONE
            }
            .addOnFailureListener {
                btnEditEvent.visibility = View.GONE
                btnDeleteEvent.visibility = View.GONE
                btnApproveEvent.visibility = View.GONE
                btnRejectEvent.visibility = View.GONE
            }
    }

    private fun loadCreatorName(createdBy: String) {
        if (createdBy.isEmpty()) {
            tvCreatedBy.text = "Ismeretlen"
            return
        }

        db.collection("users")
            .document(createdBy)
            .get()
            .addOnSuccessListener { userDoc ->
                val creatorName = userDoc.getString("name") ?: "Ismeretlen"
                tvCreatedBy.text = creatorName
            }
            .addOnFailureListener {
                tvCreatedBy.text = "Ismeretlen"
            }
    }

    private fun statusToHungarian(status: String): String {
        return when (status) {
            "approved" -> "Jóváhagyott"
            "pending" -> "Jóváhagyásra vár"
            "rejected" -> "Elutasított"
            else -> status
        }
    }

    private fun extractStartTime(timeRange: String): String {
        return timeRange.split(" - ").getOrNull(0) ?: ""
    }

    private fun extractEndTime(timeRange: String): String {
        return timeRange.split(" - ").getOrNull(1) ?: ""
    }
}