package com.zerenyi.familyflow.ui.events

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import java.util.Calendar

class AddEventActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var selectedDate: String = ""
    private var selectedTime: String = ""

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

        // 📅 DÁTUM VÁLASZTÁS
        btnDate.setOnClickListener {

            val calendar = Calendar.getInstance()

            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePicker = DatePickerDialog(this, { _, y, m, d ->

                selectedDate = "$y.${m + 1}.$d"
                tvDate.text = selectedDate

            }, year, month, day)

            datePicker.show()
        }

        // ⏰ IDŐ VÁLASZTÁS
        btnTime.setOnClickListener {

            val calendar = Calendar.getInstance()

            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val minute = calendar.get(Calendar.MINUTE)

            val timePicker = TimePickerDialog(this, { _, h, m ->

                selectedTime = String.format("%02d:%02d", h, m)
                tvTime.text = selectedTime

            }, hour, minute, true)

            timePicker.show()
        }

        // 💾 MENTÉS
        saveButton.setOnClickListener {

            val title = titleInput.text.toString()
            val description = descriptionInput.text.toString()

            val userId = auth.currentUser?.uid

            if (title.isEmpty() || selectedDate.isEmpty() || selectedTime.isEmpty()) {
                Toast.makeText(this, "Adj meg minden adatot!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (userId != null) {

                db.collection("users")
                    .document(userId)
                    .get()
                    .addOnSuccessListener { userDoc ->

                        val familyId = userDoc.getString("familyId")

                        if (familyId != null) {

                            val event = hashMapOf(
                                "title" to title,
                                "description" to description,
                                "date" to selectedDate,
                                "time" to selectedTime
                            )

                            db.collection("families")
                                .document(familyId)
                                .collection("events")
                                .add(event)
                                .addOnSuccessListener {

                                    Toast.makeText(this, "Esemény mentve", Toast.LENGTH_SHORT).show()
                                    finish()

                                }
                        }
                    }
            }
        }
    }
}