package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile
import com.zerenyi.familyflow.repository.EventNotificationHelper
import com.zerenyi.familyflow.repository.EventRepository

class EventDetailActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val repository = EventRepository()

    private val eventNotificationHelper = EventNotificationHelper()

    private lateinit var eventId: String
    private lateinit var familyId: String

    private lateinit var tvTitle: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvTimeRange: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvDescription: TextView
    private lateinit var tvRequiredParticipants: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvCreatedBy: TextView
    private lateinit var listOptionalParticipants: ListView

    private lateinit var btnDeleteEvent: Button
    private lateinit var btnEditEvent: Button
    private lateinit var btnApproveEvent: Button
    private lateinit var btnRejectEvent: Button

    private var currentCreatedBy: String = ""
    private var currentRequiredParticipantIds: List<String> = emptyList()
    private var currentOptionalParticipantIds: List<String> = emptyList()
    private var currentOptionalResponses: Map<String, String> = emptyMap()

    private var myProfileId: String? = null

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
        tvStatus = findViewById(R.id.tvStatus)
        tvCreatedBy = findViewById(R.id.tvCreatedBy)
        listOptionalParticipants = findViewById(R.id.listOptionalParticipants)

        btnDeleteEvent = findViewById(R.id.btnDeleteEvent)
        btnEditEvent = findViewById(R.id.btnEditEvent)
        btnApproveEvent = findViewById(R.id.btnApproveEvent)
        btnRejectEvent = findViewById(R.id.btnRejectEvent)

        btnDeleteEvent.setOnClickListener {
            if (eventId.isEmpty() || familyId.isEmpty()) {
                Toast.makeText(this, "Hiányzó eseményazonosító", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val deleterUserId = auth.currentUser?.uid ?: return@setOnClickListener

            val eventToDelete = com.zerenyi.familyflow.model.Event(
                id = eventId,
                familyId = familyId,
                createdBy = currentCreatedBy,
                title = tvTitle.text.toString(),
                description = normalizeDisplayedText(tvDescription.text.toString()),
                date = tvDate.text.toString(),
                location = normalizeDisplayedText(tvLocation.text.toString()),
                startTime = extractStartTime(tvTimeRange.text.toString()),
                endTime = extractEndTime(tvTimeRange.text.toString()),
                requiredParticipants = currentRequiredParticipantIds,
                optionalParticipants = currentOptionalParticipantIds,
                optionalResponses = currentOptionalResponses
            )

            repository.deleteEvent(familyId, eventId) {
                eventNotificationHelper.notifyEventDeleted(
                    event = eventToDelete,
                    deleterUserId = deleterUserId
                )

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
            intent.putExtra("location", normalizeDisplayedText(tvLocation.text.toString()))
            intent.putExtra("startTime", extractStartTime(tvTimeRange.text.toString()))
            intent.putExtra("endTime", extractEndTime(tvTimeRange.text.toString()))
            intent.putExtra("description", tvDescription.text.toString())
            intent.putStringArrayListExtra(
                "requiredParticipants",
                ArrayList(currentRequiredParticipantIds)
            )
            intent.putStringArrayListExtra(
                "optionalParticipants",
                ArrayList(currentOptionalParticipantIds)
            )
            startActivity(intent)
        }

        btnApproveEvent.setOnClickListener {
            val approvedEvent = com.zerenyi.familyflow.model.Event(
                id = eventId,
                familyId = familyId,
                createdBy = currentCreatedBy,
                status = "approved",
                title = tvTitle.text.toString(),
                description = normalizeDisplayedText(tvDescription.text.toString()),
                date = tvDate.text.toString(),
                location = normalizeDisplayedText(tvLocation.text.toString()),
                startTime = extractStartTime(tvTimeRange.text.toString()),
                endTime = extractEndTime(tvTimeRange.text.toString()),
                requiredParticipants = currentRequiredParticipantIds,
                optionalParticipants = currentOptionalParticipantIds,
                optionalResponses = currentOptionalResponses
            )

            repository.approveEvent(familyId, eventId) {
                eventNotificationHelper.notifyEventApproved(approvedEvent)
                Toast.makeText(this, "Esemény jóváhagyva", Toast.LENGTH_SHORT).show()
                loadEventDetails()
            }
        }

        btnRejectEvent.setOnClickListener {
            val rejectedEvent = com.zerenyi.familyflow.model.Event(
                id = eventId,
                familyId = familyId,
                createdBy = currentCreatedBy,
                status = "rejected",
                title = tvTitle.text.toString(),
                description = normalizeDisplayedText(tvDescription.text.toString()),
                date = tvDate.text.toString(),
                location = normalizeDisplayedText(tvLocation.text.toString()),
                startTime = extractStartTime(tvTimeRange.text.toString()),
                endTime = extractEndTime(tvTimeRange.text.toString()),
                requiredParticipants = currentRequiredParticipantIds,
                optionalParticipants = currentOptionalParticipantIds,
                optionalResponses = currentOptionalResponses
            )

            repository.rejectEvent(familyId, eventId) {
                eventNotificationHelper.notifyEventRejected(rejectedEvent)
                Toast.makeText(this, "Esemény elutasítva", Toast.LENGTH_SHORT).show()
                loadEventDetails()
            }
        }

        loadMyProfileId {
            loadEventDetails()
        }
    }

    override fun onResume() {
        super.onResume()
        loadMyProfileId {
            loadEventDetails()
        }
    }

    private fun loadMyProfileId(onLoaded: () -> Unit) {
        val userId = auth.currentUser?.uid ?: run {
            myProfileId = null
            onLoaded()
            return
        }

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                val loadedFamilyId = userDoc.getString("familyId") ?: familyId

                db.collection("families")
                    .document(loadedFamilyId)
                    .collection("profiles")
                    .whereEqualTo("userId", userId)
                    .get()
                    .addOnSuccessListener { result ->
                        myProfileId = if (result.isEmpty) null else result.documents.first().id
                        onLoaded()
                    }
                    .addOnFailureListener {
                        myProfileId = null
                        onLoaded()
                    }
            }
            .addOnFailureListener {
                myProfileId = null
                onLoaded()
            }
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
                val optionalResponses =
                    document.get("optionalResponses") as? Map<String, String> ?: emptyMap()
                val status = document.getString("status") ?: "pending"
                val createdBy = document.getString("createdBy") ?: ""

                currentCreatedBy = createdBy
                currentRequiredParticipantIds = requiredParticipantIds
                currentOptionalParticipantIds = optionalParticipantIds
                currentOptionalResponses = optionalResponses

                tvTitle.text = title
                tvDate.text = date
                tvLocation.text = if (location.isBlank()) "Nincs megadva" else location
                tvTimeRange.text =
                    if (startTime.isBlank() && endTime.isBlank()) "Nincs megadva"
                    else "$startTime - $endTime"
                tvDescription.text = description
                tvStatus.text = statusToHungarian(status)

                loadCreatorName(createdBy)
                loadParticipantDisplays(requiredParticipantIds, optionalParticipantIds, optionalResponses)
                setupPermissions(status)
            }
            .addOnFailureListener {
                Toast.makeText(this, "Hiba történt az esemény betöltésekor", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadParticipantDisplays(
        requiredParticipantIds: List<String>,
        optionalParticipantIds: List<String>,
        optionalResponses: Map<String, String>
    ) {
        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .get()
            .addOnSuccessListener { result ->

                val requiredNames = mutableListOf<String>()
                val optionalProfiles = mutableListOf<Profile>()

                for (doc in result) {
                    val profile = Profile(
                        id = doc.id,
                        familyId = familyId,
                        userId = doc.getString("userId"),
                        type = doc.getString("type") ?: "",
                        name = doc.getString("name") ?: "",
                        breed = doc.getString("breed") ?: "",
                        birthDate = doc.getString("birthDate") ?: "",
                        note = doc.getString("note") ?: ""
                    )

                    if (requiredParticipantIds.contains(doc.id)) {
                        requiredNames.add(profile.name)
                    }

                    if (optionalParticipantIds.contains(doc.id)) {
                        optionalProfiles.add(profile)
                    }
                }

                tvRequiredParticipants.text =
                    if (requiredNames.isEmpty()) "Nincsenek kötelező résztvevők"
                    else requiredNames.joinToString(", ")

                val adapter = OptionalParticipantResponseAdapter(
                    context = this,
                    participants = optionalProfiles.sortedBy { it.name.lowercase() },
                    myProfileId = myProfileId,
                    responses = optionalResponses
                ) { profileId, response ->
                    repository.setOptionalResponse(familyId, eventId, profileId, response) {
                        eventNotificationHelper.notifyOptionalResponseChanged(
                            familyId = familyId,
                            eventId = eventId,
                            eventTitle = tvTitle.text.toString(),
                            responderProfileId = profileId,
                            response = response,
                            eventCreatedBy = currentCreatedBy
                        )

                        val message = when (response) {
                            "accepted" -> "Részvétel visszajelezve"
                            "declined" -> "Lemondás rögzítve"
                            else -> "Visszajelzés törölve"
                        }

                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                        loadEventDetails()
                    }
                }

                listOptionalParticipants.adapter = adapter
                setListViewHeightBasedOnChildren(listOptionalParticipants)
            }
            .addOnFailureListener {
                tvRequiredParticipants.text = "Nincsenek kötelező résztvevők"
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

        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .whereEqualTo("userId", createdBy)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    tvCreatedBy.text = "Ismeretlen"
                } else {
                    val creatorName = result.documents.first().getString("name") ?: "Ismeretlen"
                    tvCreatedBy.text = creatorName
                }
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

    private fun normalizeDisplayedText(text: String): String {
        return if (text == "Nincs megadva") "" else text
    }

    private fun setListViewHeightBasedOnChildren(listView: ListView) {
        val adapter = listView.adapter ?: return
        var totalHeight = 0

        for (i in 0 until adapter.count) {
            val listItem = adapter.getView(i, null, listView)
            listItem.measure(
                View.MeasureSpec.makeMeasureSpec(listView.width, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.UNSPECIFIED
            )
            totalHeight += listItem.measuredHeight
        }

        val params = listView.layoutParams
        params.height = totalHeight + (listView.dividerHeight * (adapter.count - 1))
        listView.layoutParams = params
        listView.requestLayout()
    }
}