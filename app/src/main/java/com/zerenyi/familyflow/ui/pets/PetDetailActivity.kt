package com.zerenyi.familyflow.ui.pets

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.ProfileRepository
import com.zerenyi.familyflow.ui.family.AddProfileActivity

class PetDetailActivity : AppCompatActivity() {

    private val repository = ProfileRepository()

    private lateinit var profileId: String
    private lateinit var familyId: String
    private lateinit var name: String
    private lateinit var type: String

    private lateinit var breed: String
    private lateinit var birthDate: String
    private lateinit var note: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_detail)

        val tvName = findViewById<TextView>(R.id.tvName)
        val tvType = findViewById<TextView>(R.id.tvType)
        val btnEdit = findViewById<Button>(R.id.btnEdit)
        val btnDelete = findViewById<Button>(R.id.btnDelete)

        val tvBreed = findViewById<TextView>(R.id.tvBreed)
        val tvBirthDate = findViewById<TextView>(R.id.tvBirthDate)
        val tvNote = findViewById<TextView>(R.id.tvNote)

        // 🔥 ADATOK ÁTVÉTELE ITT (HELYES)
        profileId = intent.getStringExtra("profileId") ?: ""
        familyId = intent.getStringExtra("familyId") ?: ""
        name = intent.getStringExtra("name") ?: ""
        type = intent.getStringExtra("type") ?: ""

        breed = intent.getStringExtra("breed") ?: ""
        birthDate = intent.getStringExtra("birthDate") ?: ""
        note = intent.getStringExtra("note") ?: ""

        // 🔥 UI KITÖLTÉS
        tvName.text = name
        tvType.text = "Típus: $type"

        tvBreed.text = "Fajta: $breed"
        tvBirthDate.text = "Születési dátum: $birthDate"
        tvNote.text = "Megjegyzés: $note"

        // ✏️ SZERKESZTÉS
        btnEdit.setOnClickListener {
            val intent = Intent(this, AddProfileActivity::class.java)

            intent.putExtra("profileId", profileId)
            intent.putExtra("name", name)
            intent.putExtra("type", type)
            intent.putExtra("familyId", familyId)

            intent.putExtra("breed", breed)
            intent.putExtra("birthDate", birthDate)
            intent.putExtra("note", note)

            startActivity(intent)
        }

        // 🗑 TÖRLÉS
        btnDelete.setOnClickListener {
            repository.deleteProfile(familyId, profileId) {
                Toast.makeText(this, "Törölve", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}