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
    private lateinit var btnSave: Button

    private var profileId: String? = null
    private lateinit var type: String

    private val repository = ProfileRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_profile)

        etName = findViewById(R.id.etName)
        btnSave = findViewById(R.id.btnSave)

        // 🔥 type intentből jön
        type = intent.getStringExtra("type") ?: "child"

        profileId = intent.getStringExtra("profileId")

        val existingName = intent.getStringExtra("name")

        if (existingName != null) {
            etName.setText(existingName)
        }

        btnSave.setOnClickListener {
            saveProfile()
        }
    }

    private fun saveProfile() {
        val name = etName.text.toString()

        if (name.isEmpty()) {
            Toast.makeText(this, "Adj meg nevet", Toast.LENGTH_SHORT).show()
            return
        }

        val familyId = intent.getStringExtra("familyId") ?: return

        val profile = Profile(
            familyId = familyId,
            name = name,
            type = type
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