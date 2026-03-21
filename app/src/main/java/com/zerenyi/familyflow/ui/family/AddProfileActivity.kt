package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile
import com.zerenyi.familyflow.repository.ProfileRepository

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
        etBreed = findViewById(R.id.etBreed)
        etBirthDate = findViewById(R.id.etBirthDate)
        etNote = findViewById(R.id.etNote)
        btnSave = findViewById(R.id.btnSave)

        type = intent.getStringExtra("type") ?: "child"
        profileId = intent.getStringExtra("profileId")

        // 🔥 HA GYEREK → mezők elrejtése
        if (type == "child") {
            etBreed.visibility = View.GONE   // csak ezt rejtjük el
        }

        val existingName = intent.getStringExtra("name")
        val existingBreed = intent.getStringExtra("breed")
        val existingBirthDate = intent.getStringExtra("birthDate")
        val existingNote = intent.getStringExtra("note")

        if (existingName != null) etName.setText(existingName)
        if (existingBreed != null) etBreed.setText(existingBreed)
        if (existingBirthDate != null) etBirthDate.setText(existingBirthDate)
        if (existingNote != null) etNote.setText(existingNote)

        btnSave.setOnClickListener {
            saveProfile()
        }
    }

    private fun saveProfile() {

        val name = etName.text.toString()
        val familyId = intent.getStringExtra("familyId") ?: return

        if (name.isEmpty()) {
            Toast.makeText(this, "Adj meg nevet", Toast.LENGTH_SHORT).show()
            return
        }

        val profile = Profile(
                id = profileId ?: "",
            familyId = familyId,
            name = name,
            type = type,
            breed = etBreed.text.toString(),
            birthDate = etBirthDate.text.toString(),
            note = etNote.text.toString()
//            id = profileId ?: "",
//            familyId = familyId,
//            name = name,
//            type = type,
//            breed = if (type == "animal") etBreed.text.toString() else "",
//
//            birthDate = if (type == "animal") etBirthDate.text.toString() else "",
//            note = if (type == "animal") etNote.text.toString() else ""


        )

        if (profileId == null) {
            repository.addProfile(profile)
        } else {
            repository.updateProfile(familyId, profileId!!, profile)
        }

        Toast.makeText(this, "Mentve", Toast.LENGTH_SHORT).show()
        finish()
    }
}