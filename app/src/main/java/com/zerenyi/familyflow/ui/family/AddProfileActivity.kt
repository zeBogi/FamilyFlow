package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile
import com.zerenyi.familyflow.repository.ProfileRepository

class AddProfileActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etBreed: EditText
    private lateinit var etBirthDate: EditText
    private lateinit var etSchoolOrWork: EditText
    private lateinit var etFavorites: EditText
    private lateinit var etNote: EditText
    private lateinit var btnSave: Button
    private lateinit var tvAddProfileTitle: TextView
    private lateinit var tvAddProfileSubtitle: TextView

    private var profileId: String? = null
    private lateinit var type: String

    private val repository = ProfileRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_profile)

        etName = findViewById(R.id.etName)
        etBreed = findViewById(R.id.etBreed)
        etBirthDate = findViewById(R.id.etBirthDate)
        etSchoolOrWork = findViewById(R.id.etSchoolOrWork)
        etFavorites = findViewById(R.id.etFavorites)
        etNote = findViewById(R.id.etNote)
        btnSave = findViewById(R.id.btnSave)
        tvAddProfileTitle = findViewById(R.id.tvAddProfileTitle)
        tvAddProfileSubtitle = findViewById(R.id.tvAddProfileSubtitle)

        type = intent.getStringExtra("type") ?: "child"
        profileId = intent.getStringExtra("profileId")

        setupHeaderTexts()
        setupFieldsByType()

        val existingName = intent.getStringExtra("name")
        val existingBreed = intent.getStringExtra("breed")
        val existingBirthDate = intent.getStringExtra("birthDate")
        val existingSchoolOrWork = intent.getStringExtra("schoolOrWork")
        val existingFavorites = intent.getStringExtra("favorites")
        val existingNote = intent.getStringExtra("note")

        if (existingName != null) etName.setText(existingName)
        if (existingBreed != null) etBreed.setText(existingBreed)
        if (existingBirthDate != null) etBirthDate.setText(existingBirthDate)
        if (existingSchoolOrWork != null) etSchoolOrWork.setText(existingSchoolOrWork)
        if (existingFavorites != null) etFavorites.setText(existingFavorites)
        if (existingNote != null) etNote.setText(existingNote)

        btnSave.setOnClickListener {
            saveProfile()
        }
    }

    private fun setupHeaderTexts() {
        val isEditing = profileId != null

        val typeText = when (type) {
            "animal" -> "állat"
            else -> "profil"
        }

        tvAddProfileTitle.text = if (isEditing) {
            "Profil szerkesztése"
        } else {
            "Új profil"
        }

        tvAddProfileSubtitle.text = if (isEditing) {
            "Módosítsd a $typeText adatait"
        } else {
            "Add meg a $typeText adatait"
        }
    }

    private fun setupFieldsByType() {
        if (type == "child") {
            etBreed.visibility = View.GONE
            etSchoolOrWork.visibility = View.VISIBLE
            etFavorites.visibility = View.VISIBLE
        } else if (type == "animal") {
            etBreed.visibility = View.VISIBLE
            etSchoolOrWork.visibility = View.GONE
            etFavorites.visibility = View.GONE
        }
    }

    private fun saveProfile() {
        val name = etName.text.toString().trim()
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
            breed = if (type == "animal") etBreed.text.toString().trim() else "",
            birthDate = etBirthDate.text.toString().trim(),
            schoolOrWork = if (type == "child") etSchoolOrWork.text.toString().trim() else "",
            favorites = if (type == "child") etFavorites.text.toString().trim() else "",
            note = etNote.text.toString().trim()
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