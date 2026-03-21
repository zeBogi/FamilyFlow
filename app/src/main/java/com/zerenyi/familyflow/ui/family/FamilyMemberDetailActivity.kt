package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.ProfileRepository

class FamilyMemberDetailActivity : AppCompatActivity() {

    private val repository = ProfileRepository()

    private lateinit var profileId: String
    private lateinit var familyId: String
    private lateinit var name: String
    private lateinit var type: String
    private lateinit var birthDate: String
    private lateinit var note: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_family_member_detail)

        val tvName = findViewById<TextView>(R.id.tvName)
        val tvType = findViewById<TextView>(R.id.tvType)
        val tvBirthDate = findViewById<TextView>(R.id.tvBirthDate)
        val tvNote = findViewById<TextView>(R.id.tvNote)

        val btnEdit = findViewById<Button>(R.id.btnEdit)
        val btnDelete = findViewById<Button>(R.id.btnDelete)

        // 🔥 adatok
        profileId = intent.getStringExtra("profileId") ?: ""
        familyId = intent.getStringExtra("familyId") ?: ""
        name = intent.getStringExtra("name") ?: ""
        type = intent.getStringExtra("type") ?: ""
        birthDate = intent.getStringExtra("birthDate") ?: ""
        note = intent.getStringExtra("note") ?: ""

        tvName.text = name

        val typeText = if (type == "child") "Kisgyerek" else type
        tvType.text = "Típus: $typeText"

        tvBirthDate.text = "Születési dátum: $birthDate"
        tvNote.text = "Megjegyzés: $note"

        // ✏️ szerkesztés
        btnEdit.setOnClickListener {
            val intent = Intent(this, AddProfileActivity::class.java)
            intent.putExtra("profileId", profileId)
            intent.putExtra("name", name)
            intent.putExtra("type", type)
            intent.putExtra("familyId", familyId)
            intent.putExtra("birthDate", birthDate)
            intent.putExtra("note", note)
            startActivity(intent)
        }

        // 🗑 törlés
        btnDelete.setOnClickListener {
            repository.deleteProfile(familyId, profileId) {
                Toast.makeText(this, "Törölve", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}