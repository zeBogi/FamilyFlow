package com.zerenyi.familyflow.ui.pets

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
import com.zerenyi.familyflow.ui.family.AddProfileActivity

class PetDetailActivity : AppCompatActivity() {

    private val repository = ProfileRepository()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var profileId: String
    private lateinit var familyId: String

    private lateinit var tvName: TextView
    private lateinit var tvType: TextView
    private lateinit var tvBreed: TextView
    private lateinit var tvBirthDate: TextView
    private lateinit var tvNote: TextView
    private lateinit var btnEdit: Button
    private lateinit var btnDelete: Button
    private lateinit var imgPet: ImageView
    private lateinit var tvPetInitials: TextView

    private var loadedName: String = ""
    private var loadedType: String = ""
    private var loadedBreed: String = ""
    private var loadedBirthDate: String = ""
    private var loadedNote: String = ""
    private var loadedPhotoUrl: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pet_detail)

        profileId = intent.getStringExtra("profileId") ?: ""
        familyId = intent.getStringExtra("familyId") ?: ""

        tvName = findViewById(R.id.tvName)
        tvType = findViewById(R.id.tvType)
        tvBreed = findViewById(R.id.tvBreed)
        tvBirthDate = findViewById(R.id.tvBirthDate)
        tvNote = findViewById(R.id.tvNote)
        btnEdit = findViewById(R.id.btnEdit)
        btnDelete = findViewById(R.id.btnDelete)
        imgPet = findViewById(R.id.imgPet)
        tvPetInitials = findViewById(R.id.tvPetInitials)

        loadPetDetails()
    }

    override fun onResume() {
        super.onResume()
        loadPetDetails()
    }

    private fun loadPetDetails() {
        if (profileId.isEmpty() || familyId.isEmpty()) {
            Toast.makeText(this, "Hiányzó azonosító", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .document(profileId)
            .get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    Toast.makeText(this, "A háziállat nem található", Toast.LENGTH_SHORT).show()
                    finish()
                    return@addOnSuccessListener
                }

                loadedName = doc.getString("name") ?: ""
                loadedType = doc.getString("type") ?: "animal"
                loadedBreed = doc.getString("breed") ?: ""
                loadedBirthDate = doc.getString("birthDate") ?: ""
                loadedNote = doc.getString("note") ?: ""
                loadedPhotoUrl = doc.getString("photoUrl") ?: ""

                tvName.text = loadedName
                tvType.text = "Állat"
                tvBreed.text = "Fajta: $loadedBreed"
                tvBirthDate.text = "Születési dátum: $loadedBirthDate"
                tvNote.text = "Megjegyzés: $loadedNote"

                showPetImage(loadedName, loadedPhotoUrl)

                btnEdit.setOnClickListener {
                    val intent = Intent(this, AddProfileActivity::class.java)
                    intent.putExtra("profileId", profileId)
                    intent.putExtra("name", loadedName)
                    intent.putExtra("type", loadedType)
                    intent.putExtra("familyId", familyId)
                    intent.putExtra("breed", loadedBreed)
                    intent.putExtra("birthDate", loadedBirthDate)
                    intent.putExtra("note", loadedNote)
                    intent.putExtra("photoUrl", loadedPhotoUrl)
                    startActivity(intent)
                }

                btnDelete.setOnClickListener {
                    repository.deleteProfile(familyId, profileId) {
                        Toast.makeText(this, "Törölve", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Nem sikerült betölteni az adatokat", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showPetImage(name: String, photoUrl: String) {
        val initials = name.split(" ")
            .filter { it.isNotBlank() }
            .map { it.first() }
            .joinToString("")
            .ifBlank { "Á" }

        tvPetInitials.text = initials

        if (photoUrl.isBlank()) {
            imgPet.visibility = View.GONE
            tvPetInitials.visibility = View.VISIBLE
        } else {
            imgPet.visibility = View.VISIBLE
            tvPetInitials.visibility = View.GONE

            Glide.with(this)
                .load(photoUrl)
                .circleCrop()
                .into(imgPet)
        }
    }
}