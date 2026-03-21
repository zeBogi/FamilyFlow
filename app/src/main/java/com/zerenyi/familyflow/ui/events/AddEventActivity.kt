package com.zerenyi.familyflow.ui.events

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.model.Profile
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_event)

        // RecyclerView setup
        recyclerProfiles = findViewById(R.id.recyclerProfiles)
        recyclerProfiles.layoutManager = LinearLayoutManager(this)

        val titleInput = findViewById<EditText>(R.id.etTitle)
        val descriptionInput = findViewById<EditText>(R.id.etDescription)
        val saveButton = findViewById<Button>(R.id.btnSaveEvent)

        val btnDate = findViewById<Button>(R.id.btnPickDate)
        val tvDate = findViewById<TextView>(R.id.tvSelectedDate)

        val btnTime = findViewById<Button>(R.id.btnPickTime)
        val tvTime = findViewById<TextView>(R.id.tvSelectedTime)

        loadFamilyId {
            loadProfiles() // 🔥 csak akkor töltjük ha megvan a familyId
        }

        // 📅 DÁTUM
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

        // ⏰ IDŐ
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

        // 💾 MENTÉS
        saveButton.setOnClickListener {

            val title = titleInput.text.toString()
            val description = descriptionInput.text.toString()

            if (title.isEmpty() || selectedDate.isEmpty() || selectedTime.isEmpty()) {
                Toast.makeText(this, "Adj meg minden adatot!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (familyId.isEmpty()) {
                Toast.makeText(this, "Family betöltés folyamatban...", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 🔥 kiválasztott profilok
            val selectedProfiles = adapter.getSelectedProfiles()

            Log.d("EVENT", "Selected profiles: $selectedProfiles")


            val event = Event(
                familyId = familyId,
                title = title,
                description = description,
                date = selectedDate,
                time = selectedTime,
                participants = selectedProfiles
            )

            repository.addEvent(event) {
                Toast.makeText(this, "Esemény mentve", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    // 🔥 familyId betöltés callbackkel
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

    // 🔥 profilok betöltése
    private fun loadProfiles() {

        profileRepository.getProfiles(familyId) { profiles ->

            adapter = ProfileSelectAdapter(profiles)
            recyclerProfiles.adapter = adapter
        }
    }
}