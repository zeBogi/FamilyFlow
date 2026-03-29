package com.zerenyi.familyflow.ui.events

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.model.Notification
import com.zerenyi.familyflow.repository.EventRepository
import com.zerenyi.familyflow.repository.NotificationRepository
import com.zerenyi.familyflow.repository.ProfileRepository
import java.util.Calendar

class AddEventActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val repository = EventRepository()
    private val profileRepository = ProfileRepository()
    private val notificationRepository = NotificationRepository()

    private lateinit var recyclerParticipants: RecyclerView
    private lateinit var participantAdapter: EventParticipantSelectAdapter
    private lateinit var btnSaveEvent: Button

    private var selectedDate: String = ""
    private var selectedStartTime: String = ""
    private var selectedEndTime: String = ""
    private var familyId: String = ""

    private var eventId: String? = null
    private var existingRequiredParticipants: ArrayList<String> = arrayListOf()
    private var existingOptionalParticipants: ArrayList<String> = arrayListOf()

    private var isSaving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_event)

        val titleInput = findViewById<EditText>(R.id.etTitle)
        val descriptionInput = findViewById<EditText>(R.id.etDescription)
        val locationInput = findViewById<EditText>(R.id.etLocation)
        btnSaveEvent = findViewById(R.id.btnSaveEvent)

        val btnDate = findViewById<Button>(R.id.btnPickDate)
        val tvDate = findViewById<TextView>(R.id.tvSelectedDate)

        val btnStartTime = findViewById<Button>(R.id.btnPickStartTime)
        val tvStartTime = findViewById<TextView>(R.id.tvSelectedStartTime)

        val btnEndTime = findViewById<Button>(R.id.btnPickEndTime)
        val tvEndTime = findViewById<TextView>(R.id.tvSelectedEndTime)

        recyclerParticipants = findViewById(R.id.recyclerParticipants)
        recyclerParticipants.layoutManager = LinearLayoutManager(this)

        eventId = intent.getStringExtra("eventId")
        familyId = intent.getStringExtra("familyId") ?: ""

        existingRequiredParticipants =
            intent.getStringArrayListExtra("requiredParticipants") ?: arrayListOf()

        existingOptionalParticipants =
            intent.getStringArrayListExtra("optionalParticipants") ?: arrayListOf()

        val existingTitle = intent.getStringExtra("title") ?: ""
        val existingDescription = intent.getStringExtra("description") ?: ""
        val existingLocation = intent.getStringExtra("location") ?: ""
        val existingDate = intent.getStringExtra("date") ?: ""
        val existingStartTime = intent.getStringExtra("startTime") ?: ""
        val existingEndTime = intent.getStringExtra("endTime") ?: ""

        if (eventId != null) {
            titleInput.setText(existingTitle)
            descriptionInput.setText(existingDescription)
            locationInput.setText(existingLocation)

            selectedDate = existingDate
            selectedStartTime = existingStartTime
            selectedEndTime = existingEndTime

            tvDate.text = if (existingDate.isNotEmpty()) existingDate else "Nincs kiválasztva"
            tvStartTime.text =
                if (existingStartTime.isNotEmpty()) existingStartTime else "Nincs kiválasztva"
            tvEndTime.text =
                if (existingEndTime.isNotEmpty()) existingEndTime else "Nincs kiválasztva"
        }

        if (familyId.isNotEmpty()) {
            loadProfiles()
        } else {
            loadFamilyId {
                loadProfiles()
            }
        }

        btnDate.setOnClickListener {
            val calendar = Calendar.getInstance()

            DatePickerDialog(
                this,
                { _, y, m, d ->
                    selectedDate = "$y.${m + 1}.$d"
                    tvDate.text = selectedDate
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        btnStartTime.setOnClickListener {
            pickTime { selected ->
                selectedStartTime = selected
                tvStartTime.text = selectedStartTime
            }
        }

        btnEndTime.setOnClickListener {
            pickTime { selected ->
                val start = timeToMinutes(selectedStartTime)
                val end = timeToMinutes(selected)

                if (start != -1 && end <= start) {
                    Toast.makeText(
                        this,
                        "A befejezési idő nem lehet korábbi!",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    selectedEndTime = selected
                    tvEndTime.text = selectedEndTime
                }
            }
        }

        btnSaveEvent.setOnClickListener {
            if (isSaving) return@setOnClickListener

            val title = titleInput.text.toString().trim()
            val description = descriptionInput.text.toString().trim()
            val location = locationInput.text.toString().trim()
            val userId = auth.currentUser?.uid

            if (title.isEmpty() || selectedDate.isEmpty() ||
                selectedStartTime.isEmpty() || selectedEndTime.isEmpty()
            ) {
                Toast.makeText(this, "Adj meg minden kötelező adatot!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val start = timeToMinutes(selectedStartTime)
            val end = timeToMinutes(selectedEndTime)

            if (start == -1 || end == -1) {
                Toast.makeText(this, "Hibás időformátum", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (end <= start) {
                Toast.makeText(
                    this,
                    "A befejezési idő későbbi kell legyen!",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            if (familyId.isEmpty()) {
                Toast.makeText(this, "Family betöltés folyamatban...", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (userId == null) {
                Toast.makeText(this, "Nincs bejelentkezett felhasználó", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            isSaving = true
            btnSaveEvent.isEnabled = false

            val requiredProfiles = participantAdapter.getRequiredProfiles()
            val optionalProfiles = participantAdapter.getOptionalProfiles()

            profileRepository.getProfiles(familyId) { profiles ->

                val invalidOptionalProfiles = profiles.filter {
                    optionalProfiles.contains(it.id) && it.userId.isNullOrEmpty()
                }

                if (invalidOptionalProfiles.isNotEmpty()) {
                    isSaving = false
                    btnSaveEvent.isEnabled = true

                    Toast.makeText(
                        this,
                        "A kisgyerekek és állatok csak kötelező résztvevők lehetnek.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@getProfiles
                }

                db.collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener { userDoc ->

                        val role = userDoc.getString("role") ?: "child"
                        val status = if (role == "parent") "approved" else "pending"

                        val event = Event(
                            id = eventId ?: "",
                            familyId = familyId,
                            createdBy = userId,
                            status = status,
                            title = title,
                            description = description,
                            date = selectedDate,
                            location = location,
                            startTime = selectedStartTime,
                            endTime = selectedEndTime,
                            requiredParticipants = requiredProfiles,
                            optionalParticipants = optionalProfiles,
                            optionalResponses = emptyMap()
                        )

                        if (eventId == null) {
                            repository.addEvent(event) { newEventId ->
                                createNewEventNotifications(
                                    creatorUserId = userId,
                                    familyId = familyId,
                                    title = title,
                                    eventId = newEventId
                                )
                                Toast.makeText(this, "Esemény mentve", Toast.LENGTH_SHORT).show()
                                finish()
                            }
                        } else {
                            repository.updateEvent(event) {
                                Toast.makeText(this, "Esemény frissítve", Toast.LENGTH_SHORT).show()
                                finish()
                            }
                        }
                    }
                    .addOnFailureListener {
                        isSaving = false
                        btnSaveEvent.isEnabled = true
                        Toast.makeText(
                            this,
                            "Hiba történt a mentés közben.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
        }
    }

    private fun createNewEventNotifications(
        creatorUserId: String,
        familyId: String,
        title: String,
        eventId: String
    ) {
        db.collection("users")
            .whereEqualTo("familyId", familyId)
            .get()
            .addOnSuccessListener { result ->
                for (doc in result.documents) {
                    val targetUserId = doc.id

                    if (targetUserId == creatorUserId) continue

                    val notification = Notification(
                        title = "Új esemény",
                        message = "Új esemény jött létre: $title",
                        type = "new_event",
                        eventId = eventId,
                        familyId = familyId,
                        createdAt = System.currentTimeMillis()
                    )

                    notificationRepository.createNotificationForUser(targetUserId, notification)
                }
            }
    }

    private fun pickTime(onSelected: (String) -> Unit) {
        val calendar = Calendar.getInstance()

        TimePickerDialog(
            this,
            { _, h, m ->
                val selected = String.format("%02d:%02d", h, m)
                onSelected(selected)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun loadFamilyId(onLoaded: () -> Unit) {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                familyId = userDoc.getString("familyId") ?: ""
                onLoaded()
            }
    }

    private fun loadProfiles() {
        profileRepository.getProfiles(familyId) { profiles ->
            participantAdapter = EventParticipantSelectAdapter(profiles)
            recyclerParticipants.adapter = participantAdapter

            participantAdapter.setSelections(
                existingRequiredParticipants,
                existingOptionalParticipants
            )
        }
    }

    private fun timeToMinutes(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return -1

        val hour = parts[0].toIntOrNull() ?: return -1
        val minute = parts[1].toIntOrNull() ?: return -1

        return hour * 60 + minute
    }
}