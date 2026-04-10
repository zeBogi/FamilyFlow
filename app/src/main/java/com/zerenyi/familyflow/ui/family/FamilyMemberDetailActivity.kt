package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.ProfileRepository

class FamilyMemberDetailActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val repository = ProfileRepository()

    private lateinit var profileId: String
    private lateinit var familyId: String

    private lateinit var tvName: TextView
    private lateinit var tvType: TextView
    private lateinit var tvBirthDate: TextView
    private lateinit var tvSchoolOrWork: TextView
    private lateinit var tvFavorites: TextView
    private lateinit var tvNote: TextView
    private lateinit var btnEdit: Button
    private lateinit var btnDelete: Button

    private lateinit var imgProfile: ImageView
    private lateinit var tvInitials: TextView

    private var loadedName: String = ""
    private var loadedType: String = ""
    private var loadedBirthDate: String = ""
    private var loadedSchoolOrWork: String = ""
    private var loadedFavorites: String = ""
    private var loadedNote: String = ""
    private var loadedUserId: String? = null
    private var loadedPhotoUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_family_member_detail)

        profileId = intent.getStringExtra("profileId") ?: ""
        familyId = intent.getStringExtra("familyId") ?: ""

        tvName = findViewById(R.id.tvName)
        tvType = findViewById(R.id.tvType)
        tvBirthDate = findViewById(R.id.tvBirthDate)
        tvSchoolOrWork = findViewById(R.id.tvSchoolOrWork)
        tvFavorites = findViewById(R.id.tvFavorites)
        tvNote = findViewById(R.id.tvNote)
        btnEdit = findViewById(R.id.btnEdit)
        btnDelete = findViewById(R.id.btnDelete)

        imgProfile = findViewById(R.id.imgProfile)
        tvInitials = findViewById(R.id.tvInitials)

        loadProfileDetails()
    }

    override fun onResume() {
        super.onResume()
        loadProfileDetails()
    }

    private fun loadProfileDetails() {
        if (profileId.isEmpty() || familyId.isEmpty()) {
            Toast.makeText(this, "Hiányzó profilazonosító", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .document(profileId)
            .get()
            .addOnSuccessListener { profileDoc ->

                if (!profileDoc.exists()) {
                    Toast.makeText(this, "A profil nem található", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }

                loadedName = profileDoc.getString("name") ?: ""
                loadedType = profileDoc.getString("type") ?: ""
                loadedUserId = profileDoc.getString("userId")
                loadedBirthDate = profileDoc.getString("birthDate") ?: ""
                loadedSchoolOrWork = profileDoc.getString("schoolOrWork") ?: ""
                loadedFavorites = profileDoc.getString("favorites") ?: ""
                loadedNote = profileDoc.getString("note") ?: ""
                loadedPhotoUrl = profileDoc.getString("photoUrl") ?: ""

                tvName.text = loadedName
                tvType.text = typeToHungarian(loadedType, loadedUserId)
                tvBirthDate.text = "Születési dátum: $loadedBirthDate"
                tvSchoolOrWork.text = "Iskola / munkahely: $loadedSchoolOrWork"
                tvFavorites.text = "Kedvencek: $loadedFavorites"
                tvNote.text = "Megjegyzés: $loadedNote"

                showProfileImage(loadedName, loadedPhotoUrl)

                val hasUser = !loadedUserId.isNullOrEmpty()

                if (hasUser) {
                    btnEdit.visibility = View.GONE
                    btnDelete.visibility = View.GONE
                } else {
                    btnEdit.visibility = View.VISIBLE
                    btnDelete.visibility = View.VISIBLE

                    btnEdit.setOnClickListener {
                        val intent = Intent(this, AddProfileActivity::class.java)
                        intent.putExtra("profileId", profileId)
                        intent.putExtra("familyId", familyId)
                        intent.putExtra("name", loadedName)
                        intent.putExtra("type", loadedType)
                        intent.putExtra("birthDate", loadedBirthDate)
                        intent.putExtra("schoolOrWork", loadedSchoolOrWork)
                        intent.putExtra("favorites", loadedFavorites)
                        intent.putExtra("note", loadedNote)
                        startActivity(intent)
                    }

                    btnDelete.setOnClickListener {
                        repository.deleteProfile(familyId, profileId) {
                            Toast.makeText(this, "Profil törölve", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }
            }
    }

    private fun showProfileImage(name: String, photoUrl: String) {
        val initials = name.split(" ")
            .filter { it.isNotBlank() }
            .map { it.first() }
            .joinToString("")
            .ifBlank { "?" }

        tvInitials.text = initials

        if (photoUrl.isBlank()) {
            imgProfile.visibility = View.GONE
            tvInitials.visibility = View.VISIBLE
        } else {
            imgProfile.visibility = View.VISIBLE
            tvInitials.visibility = View.GONE

            Glide.with(this)
                .load(photoUrl)
                .circleCrop()
                .into(imgProfile)
        }
    }

    private fun typeToHungarian(type: String, userId: String?): String {
        return when (type) {
            "parent" -> "Szülő"
            "grandparent" -> "Nagyszülő"
            "child" -> {
                if (userId.isNullOrEmpty()) "Kisgyerek" else "Gyermek"
            }
            "animal" -> "Állat"
            else -> type
        }
    }
}