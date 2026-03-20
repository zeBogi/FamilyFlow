package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.ProfileRepository
import com.zerenyi.familyflow.model.Profile

class AddProfileActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etBreed: EditText
    private lateinit var etBirthDate: EditText
    private lateinit var etNote: EditText
    private lateinit var btnSave: Button

    private var profileId: String? = null
    private lateinit var type: String

    private val repository = ProfileRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_profile)

        etName = findViewById(R.id.etName)
        btnSave = findViewById(R.id.btnSave)

        etBreed = findViewById(R.id.etBreed)
        etBirthDate = findViewById(R.id.etBirthDate)
        etNote = findViewById(R.id.etNote)

        // 🔥 type intentből jön
        type = intent.getStringExtra("type") ?: "child"

        profileId = intent.getStringExtra("profileId")

        val existingName = intent.getStringExtra("name")
        val existingBreed = intent.getStringExtra("breed")
        val existingBirthDate = intent.getStringExtra("birthDate")
        val existingNote = intent.getStringExtra("note")

        if (existingBreed != null) etBreed.setText(existingBreed)
        if (existingBirthDate != null) etBirthDate.setText(existingBirthDate)
        if (existingNote != null) etNote.setText(existingNote)

        if (existingName != null) {
            etName.setText(existingName)
        }

        btnSave.setOnClickListener {
            saveProfile()
        }
    }

    private fun saveProfile() {
        val name = etName.text.toString()
        val breed = etBreed.text.toString()
        val birthDate = etBirthDate.text.toString()
        val note = etNote.text.toString()

        if (name.isEmpty()) {
            Toast.makeText(this, "Adj meg nevet", Toast.LENGTH_SHORT).show()
            return
        }

        val familyId = intent.getStringExtra("familyId") ?: return

        val profile = Profile(
            id = profileId ?: "",
            familyId = familyId,
            name = name,
            type = type,
            breed = breed,
            birthDate = birthDate,
            note = note
        )

        if (profileId == null) {
            repository.addProfile(profile)
        } else {
            repository.updateProfile(familyId, profileId!!, profile)
        }

        Toast.makeText(this, "Profil mentve", Toast.LENGTH_SHORT).show()
        finish()
    }
}