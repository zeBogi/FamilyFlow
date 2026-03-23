package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R

class MyProfileActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var tvName: TextView
    private lateinit var tvType: TextView
    private lateinit var tvBirthDate: TextView
    private lateinit var tvSchoolOrWork: TextView
    private lateinit var tvFavorites: TextView
    private lateinit var tvNote: TextView
    private lateinit var btnEditMyProfile: Button

    private var familyId: String = ""
    private var userId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_my_profile)

        tvName = findViewById(R.id.tvMyName)
        tvType = findViewById(R.id.tvMyType)
        tvBirthDate = findViewById(R.id.tvMyBirthDate)
        tvSchoolOrWork = findViewById(R.id.tvMySchoolOrWork)
        tvFavorites = findViewById(R.id.tvMyFavorites)
        tvNote = findViewById(R.id.tvMyNote)
        btnEditMyProfile = findViewById(R.id.btnEditMyProfile)

        userId = auth.currentUser?.uid ?: return

        btnEditMyProfile.setOnClickListener {
            val intent = Intent(this, EditMyProfileActivity::class.java)
            intent.putExtra("familyId", familyId)
            intent.putExtra("userId", userId)
            intent.putExtra("name", tvName.text.toString())
            intent.putExtra("birthDate", tvBirthDate.text.toString().removePrefix("Születési dátum: "))
            intent.putExtra("schoolOrWork", tvSchoolOrWork.text.toString().removePrefix("Iskola / munkahely: "))
            intent.putExtra("favorites", tvFavorites.text.toString().removePrefix("Kedvencek: "))
            intent.putExtra("note", tvNote.text.toString().removePrefix("Megjegyzés: "))
            startActivity(intent)
        }

        loadMyProfile()
    }

    override fun onResume() {
        super.onResume()
        loadMyProfile()
    }

    private fun loadMyProfile() {
        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->

                familyId = userDoc.getString("familyId") ?: return@addOnSuccessListener

                db.collection("families")
                    .document(familyId)
                    .collection("profiles")
                    .document(userId)
                    .get()
                    .addOnSuccessListener { profileDoc ->

                        if (!profileDoc.exists()) return@addOnSuccessListener

                        val name = profileDoc.getString("name") ?: ""
                        val type = profileDoc.getString("type") ?: ""
                        val birthDate = profileDoc.getString("birthDate") ?: ""
                        val schoolOrWork = profileDoc.getString("schoolOrWork") ?: ""
                        val favorites = profileDoc.getString("favorites") ?: ""
                        val note = profileDoc.getString("note") ?: ""

                        tvName.text = name
                        tvType.text = "Szerepkör: ${typeToHungarian(type)}"
                        tvBirthDate.text = "Születési dátum: $birthDate"
                        tvSchoolOrWork.text = "Iskola / munkahely: $schoolOrWork"
                        tvFavorites.text = "Kedvencek: $favorites"
                        tvNote.text = "Megjegyzés: $note"
                    }
            }
    }

    private fun typeToHungarian(type: String): String {
        return when (type) {
            "parent" -> "Szülő"
            "grandparent" -> "Nagyszülő"
            "child" -> "Gyermek"
            "animal" -> "Állat"
            else -> type
        }
    }
}