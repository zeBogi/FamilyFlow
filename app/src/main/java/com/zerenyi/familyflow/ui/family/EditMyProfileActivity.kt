package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R

class EditMyProfileActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_my_profile)

        val etBirthDate = findViewById<EditText>(R.id.etMyBirthDate)
        val etSchoolOrWork = findViewById<EditText>(R.id.etMySchoolOrWork)
        val etFavorites = findViewById<EditText>(R.id.etMyFavorites)
        val etNote = findViewById<EditText>(R.id.etMyNote)
        val btnSave = findViewById<Button>(R.id.btnSaveMyProfile)

        val familyId = intent.getStringExtra("familyId") ?: ""
        val userId = intent.getStringExtra("userId") ?: ""

        etBirthDate.setText(intent.getStringExtra("birthDate") ?: "")
        etSchoolOrWork.setText(intent.getStringExtra("schoolOrWork") ?: "")
        etFavorites.setText(intent.getStringExtra("favorites") ?: "")
        etNote.setText(intent.getStringExtra("note") ?: "")

        btnSave.setOnClickListener {
            if (familyId.isEmpty() || userId.isEmpty()) {
                Toast.makeText(this, "Hiányzó profilazonosító", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val updates = hashMapOf<String, Any>(
                "birthDate" to etBirthDate.text.toString().trim(),
                "schoolOrWork" to etSchoolOrWork.text.toString().trim(),
                "favorites" to etFavorites.text.toString().trim(),
                "note" to etNote.text.toString().trim()
            )

            db.collection("families")
                .document(familyId)
                .collection("profiles")
                .document(userId)
                .update(updates)
                .addOnSuccessListener {
                    Toast.makeText(this, "Profil frissítve", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Hiba történt mentés közben", Toast.LENGTH_SHORT).show()
                }
        }
    }
}