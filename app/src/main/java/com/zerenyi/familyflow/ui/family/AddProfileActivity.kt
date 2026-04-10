package com.zerenyi.familyflow.ui.family

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.storage.FirebaseStorage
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
    private lateinit var btnSelectProfileImage: Button
    private lateinit var tvAddProfileTitle: TextView
    private lateinit var tvAddProfileSubtitle: TextView
    private lateinit var imgProfilePreview: ImageView
    private lateinit var tvProfileInitials: TextView

    private var profileId: String? = null
    private lateinit var type: String
    private var selectedImageUri: Uri? = null
    private var loadedPhotoUrl: String = ""

    private val repository = ProfileRepository()
    private val storage = FirebaseStorage.getInstance()

    private val pickImageLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedImageUri = uri
                imgProfilePreview.visibility = View.VISIBLE
                tvProfileInitials.visibility = View.GONE

                Glide.with(this)
                    .load(uri)
                    .circleCrop()
                    .into(imgProfilePreview)
            }
        }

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
        btnSelectProfileImage = findViewById(R.id.btnSelectProfileImage)
        tvAddProfileTitle = findViewById(R.id.tvAddProfileTitle)
        tvAddProfileSubtitle = findViewById(R.id.tvAddProfileSubtitle)
        imgProfilePreview = findViewById(R.id.imgProfilePreview)
        tvProfileInitials = findViewById(R.id.tvProfileInitials)

        type = intent.getStringExtra("type") ?: "child"
        profileId = intent.getStringExtra("profileId")
        loadedPhotoUrl = intent.getStringExtra("photoUrl") ?: ""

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

        updatePreview(existingName ?: "", loadedPhotoUrl)

        etName.setOnFocusChangeListener { _, _ ->
            updatePreview(etName.text.toString().trim(), loadedPhotoUrl)
        }

        btnSelectProfileImage.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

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

    private fun updatePreview(name: String, photoUrl: String) {
        val initials = name.split(" ")
            .filter { it.isNotBlank() }
            .map { it.first() }
            .joinToString("")
            .ifBlank { "?" }

        tvProfileInitials.text = initials

        if (selectedImageUri != null) {
            imgProfilePreview.visibility = View.VISIBLE
            tvProfileInitials.visibility = View.GONE
            return
        }

        if (photoUrl.isNotBlank()) {
            imgProfilePreview.visibility = View.VISIBLE
            tvProfileInitials.visibility = View.GONE

            Glide.with(this)
                .load(photoUrl)
                .circleCrop()
                .into(imgProfilePreview)
        } else {
            imgProfilePreview.visibility = View.GONE
            tvProfileInitials.visibility = View.VISIBLE
        }
    }

    private fun saveProfile() {
        val name = etName.text.toString().trim()
        val familyId = intent.getStringExtra("familyId") ?: return

        if (name.isEmpty()) {
            Toast.makeText(this, "Adj meg nevet", Toast.LENGTH_SHORT).show()
            return
        }

        btnSave.isEnabled = false

        if (selectedImageUri != null) {
            uploadImageAndSaveProfile(name, familyId)
        } else {
            saveProfileToFirestore(name, familyId, loadedPhotoUrl)
        }
    }

    private fun uploadImageAndSaveProfile(name: String, familyId: String) {
        val fileName = "profiles/${familyId}_${profileId ?: System.currentTimeMillis()}.jpg"
        val imageRef = storage.reference.child(fileName)

        imageRef.putFile(selectedImageUri!!)
            .addOnSuccessListener {
                imageRef.downloadUrl
                    .addOnSuccessListener { downloadUri ->
                        val photoUrl = downloadUri.toString()
                        saveProfileToFirestore(name, familyId, photoUrl)
                    }
                    .addOnFailureListener {
                        btnSave.isEnabled = true
                        Toast.makeText(this, "A kép linkjének lekérése nem sikerült", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                btnSave.isEnabled = true
                Toast.makeText(this, "A kép feltöltése nem sikerült", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveProfileToFirestore(name: String, familyId: String, photoUrl: String) {
        val profile = Profile(
            id = profileId ?: "",
            familyId = familyId,
            name = name,
            type = type,
            breed = if (type == "animal") etBreed.text.toString().trim() else "",
            birthDate = etBirthDate.text.toString().trim(),
            schoolOrWork = if (type == "child") etSchoolOrWork.text.toString().trim() else "",
            favorites = if (type == "child") etFavorites.text.toString().trim() else "",
            note = etNote.text.toString().trim(),
            photoUrl = photoUrl
        )

        if (profileId == null) {
            repository.addProfile(profile)
            Toast.makeText(this, "Mentve", Toast.LENGTH_SHORT).show()
            finish()
        } else {
            repository.updateProfile(familyId, profileId!!, profile)
            Toast.makeText(this, "Mentve", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}