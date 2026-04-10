package com.zerenyi.familyflow.ui.family

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.zerenyi.familyflow.R
import java.util.UUID

class EditMyProfileActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private var selectedImageUri: Uri? = null
    private var uploadedPhotoUrl: String = ""

    private lateinit var imgMyProfilePhoto: ImageView
    private lateinit var tvMyProfileInitials: TextView
    private lateinit var btnPickMyProfilePhoto: Button

    private val imagePickerLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                selectedImageUri = uri
                imgMyProfilePhoto.setImageURI(uri)
                imgMyProfilePhoto.visibility = ImageView.VISIBLE
                tvMyProfileInitials.visibility = TextView.GONE
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_my_profile)

        val etBirthDate = findViewById<EditText>(R.id.etMyBirthDate)
        val etSchoolOrWork = findViewById<EditText>(R.id.etMySchoolOrWork)
        val etFavorites = findViewById<EditText>(R.id.etMyFavorites)
        val etNote = findViewById<EditText>(R.id.etMyNote)
        val btnSave = findViewById<Button>(R.id.btnSaveMyProfile)

        imgMyProfilePhoto = findViewById(R.id.imgMyProfilePhoto)
        tvMyProfileInitials = findViewById(R.id.tvMyProfileInitials)
        btnPickMyProfilePhoto = findViewById(R.id.btnPickMyProfilePhoto)

        val familyId = intent.getStringExtra("familyId") ?: ""
        val userId = intent.getStringExtra("userId") ?: ""
        val profileName = intent.getStringExtra("name") ?: ""
        val currentPhotoUrl = intent.getStringExtra("photoUrl") ?: ""

        uploadedPhotoUrl = currentPhotoUrl

        etBirthDate.setText(intent.getStringExtra("birthDate") ?: "")
        etSchoolOrWork.setText(intent.getStringExtra("schoolOrWork") ?: "")
        etFavorites.setText(intent.getStringExtra("favorites") ?: "")
        etNote.setText(intent.getStringExtra("note") ?: "")

        val initials = profileName.split(" ")
            .filter { it.isNotBlank() }
            .map { it.first() }
            .joinToString("")
            .ifBlank { "?" }

        tvMyProfileInitials.text = initials

        if (currentPhotoUrl.isNotBlank()) {
            imgMyProfilePhoto.visibility = ImageView.VISIBLE
            tvMyProfileInitials.visibility = TextView.GONE

            Glide.with(this)
                .load(currentPhotoUrl)
                .circleCrop()
                .into(imgMyProfilePhoto)
        } else {
            imgMyProfilePhoto.visibility = ImageView.GONE
            tvMyProfileInitials.visibility = TextView.VISIBLE
        }

        btnPickMyProfilePhoto.setOnClickListener {
            imagePickerLauncher.launch("image/*")
        }

        btnSave.setOnClickListener {
            if (familyId.isEmpty() || userId.isEmpty()) {
                Toast.makeText(this, "Hiányzó profilazonosító", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (selectedImageUri != null) {
                uploadImageAndSaveProfile(
                    familyId = familyId,
                    userId = userId,
                    birthDate = etBirthDate.text.toString().trim(),
                    schoolOrWork = etSchoolOrWork.text.toString().trim(),
                    favorites = etFavorites.text.toString().trim(),
                    note = etNote.text.toString().trim()
                )
            } else {
                saveProfileData(
                    familyId = familyId,
                    userId = userId,
                    birthDate = etBirthDate.text.toString().trim(),
                    schoolOrWork = etSchoolOrWork.text.toString().trim(),
                    favorites = etFavorites.text.toString().trim(),
                    note = etNote.text.toString().trim(),
                    photoUrl = uploadedPhotoUrl
                )
            }
        }
    }

    private fun uploadImageAndSaveProfile(
        familyId: String,
        userId: String,
        birthDate: String,
        schoolOrWork: String,
        favorites: String,
        note: String
    ) {
        val uri = selectedImageUri ?: return

        val fileName = "profile_photos/$familyId/$userId-${UUID.randomUUID()}.jpg"
        val ref = storage.reference.child(fileName)

        ref.putFile(uri)
            .addOnSuccessListener {
                ref.downloadUrl
                    .addOnSuccessListener { downloadUri ->
                        uploadedPhotoUrl = downloadUri.toString()

                        saveProfileData(
                            familyId = familyId,
                            userId = userId,
                            birthDate = birthDate,
                            schoolOrWork = schoolOrWork,
                            favorites = favorites,
                            note = note,
                            photoUrl = uploadedPhotoUrl
                        )
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "A kép URL lekérése nem sikerült", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "A kép feltöltése nem sikerült", Toast.LENGTH_SHORT).show()
            }
    }

    private fun saveProfileData(
        familyId: String,
        userId: String,
        birthDate: String,
        schoolOrWork: String,
        favorites: String,
        note: String,
        photoUrl: String
    ) {
        val updates = hashMapOf<String, Any>(
            "birthDate" to birthDate,
            "schoolOrWork" to schoolOrWork,
            "favorites" to favorites,
            "note" to note,
            "photoUrl" to photoUrl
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