package com.zerenyi.familyflow.ui.events

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.repository.EventRepository
import com.zerenyi.familyflow.repository.ProfileRepository
import java.util.Calendar

class AddEventActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val repository = EventRepository()
    private val profileRepository = ProfileRepository()

    private lateinit var recyclerProfiles: RecyclerView
    private lateinit var adapter: ProfileSelectAdapter

    private var selectedDate: String = ""
    private var selectedTime: String = ""
    private var familyId: String = ""

    private var eventId: String? = null
    private var existingParticipants: ArrayList<String> = arrayListOf()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_event)

        val titleInput = findViewById<EditText>(R.id.etTitle)
        val descriptionInput = findViewById<EditText>(R.id.etDescription)
        val saveButton = findViewById<Button>(R.id.btnSaveEvent)

        val btnDate = findViewById<Button>(R.id.btnPickDate)
        val tvDate = findViewById<TextView>(R.id.tvSelectedDate)

        val btnTime = findViewById<Button>(R.id.btnPickTime)
        val tvTime = findViewById<TextView>(R.id.tvSelectedTime)

        recyclerProfiles = findViewById(R.id.recyclerProfiles)
        recyclerProfiles.layoutManager = LinearLayoutManager(this)

        eventId = intent.getStringExtra("eventId")
        familyId = intent.getStringExtra("familyId") ?: ""
        existingParticipants = intent.getStringArrayListExtra("participants") ?: arrayListOf()

        val existingTitle = intent.getStringExtra("title") ?: ""
        val existingDescription = intent.getStringExtra("description") ?: ""
        val existingDate = intent.getStringExtra("date") ?: ""
        val existingTime = intent.getStringExtra("time") ?: ""

        if (eventId != null) {
            titleInput.setText(existingTitle)
            descriptionInput.setText(existingDescription)

            selectedDate = existingDate
            selectedTime = existingTime

            tvDate.text = if (existingDate.isNotEmpty()) existingDate else "Nincs kiválasztva"
            tvTime.text = if (existingTime.isNotEmpty()) existingTime else "Nincs kiválasztva"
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

        btnTime.setOnClickListener {
            val calendar = Calendar.getInstance()

            TimePickerDialog(
                this,
                { _, h, m ->
                    selectedTime = String.format("%02d:%02d", h, m)
                    tvTime.text = selectedTime
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            ).show()
        }

        saveButton.setOnClickListener {

            val title = titleInput.text.toString().trim()
            val description = descriptionInput.text.toString().trim()
            val userId = auth.currentUser?.uid

            if (title.isEmpty() || selectedDate.isEmpty() || selectedTime.isEmpty()) {
                Toast.makeText(this, "Adj meg minden adatot!", Toast.LENGTH_SHORT).show()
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

            val selectedProfiles = adapter.getSelectedProfiles()

            db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener { userDoc ->

                    val role = userDoc.getString("role") ?: "child"

                    val status = if (role == "parent") {
                        "approved"
                    } else {
                        "pending"
                    }

                    val event = Event(
                        id = eventId ?: "",
                        familyId = familyId,
                        createdBy = userId,
                        status = status,
                        title = title,
                        description = description,
                        date = selectedDate,
                        time = selectedTime,
                        participants = selectedProfiles
                    )

                    if (eventId == null) {
                        repository.addEvent(event) {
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
        }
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
            adapter = ProfileSelectAdapter(profiles)
            recyclerProfiles.adapter = adapter

            if (existingParticipants.isNotEmpty()) {
                adapter.setSelectedProfiles(existingParticipants)
            }
        }
    }
}