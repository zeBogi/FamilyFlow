package com.zerenyi.familyflow.ui.events

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.repository.EventRepository
import java.util.Calendar

class AddEventActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val repository = EventRepository()

    private var selectedDate: String = ""
    private var selectedTime: String = ""
    private var familyId: String = ""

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

        // 🔥 familyId betöltése egyszer
        loadFamilyId()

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

            val event = Event(
                familyId = familyId,
                title = title,
                description = description,
                date = selectedDate,
                time = selectedTime
            )

            repository.addEvent(event) {
                Toast.makeText(this, "Esemény mentve", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    // 🔥 külön függvény → tiszta logika
    private fun loadFamilyId() {

        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                familyId = userDoc.getString("familyId") ?: ""
            }
    }
}