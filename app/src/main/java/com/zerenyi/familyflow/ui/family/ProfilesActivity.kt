package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile
import com.zerenyi.familyflow.repository.ProfileRepository
import android.content.Intent

class ProfilesActivity : AppCompatActivity() {

    private lateinit var listProfiles: ListView
    private val repository = ProfileRepository()
    private var profilesList: List<Profile> = listOf()

    private lateinit var familyId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profiles)

        listProfiles = findViewById(R.id.listProfiles)

        familyId = intent.getStringExtra("familyId") ?: ""

        if (familyId.isEmpty()) {
            Toast.makeText(this, "Nincs familyId!", Toast.LENGTH_SHORT).show()
            return
        }

        loadProfiles()

        listProfiles.setOnItemClickListener { _, _, position, _ ->

            val selectedProfile = profilesList[position]

            val intent = Intent(this, AddProfileActivity::class.java)
            intent.putExtra("familyId", familyId)
            intent.putExtra("profileId", selectedProfile.id)
            intent.putExtra("name", selectedProfile.name)
            intent.putExtra("type", selectedProfile.type)

            startActivity(intent)
        }

        listProfiles.setOnItemLongClickListener { _, _, position, _ ->

            val selectedProfile = profilesList[position]

            showDeleteDialog(selectedProfile)

            true
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfiles()
    }

    private fun loadProfiles() {

        repository.getProfiles(familyId) { profiles ->

            profilesList = profiles

            val names = profiles.map {
                "${it.name} (${it.type})"
            }

            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_list_item_1,
                names
            )

            listProfiles.adapter = adapter
        }
    }

    // 🔥 DIALOG
    private fun showDeleteDialog(profile: Profile) {

        AlertDialog.Builder(this)
            .setTitle("Törlés")
            .setMessage("Biztos törlöd: ${profile.name}?")
            .setPositiveButton("Igen") { _, _ ->
                deleteProfile(profile)
            }
            .setNegativeButton("Mégse", null)
            .show()
    }

    // 🔥 TÖRLÉS
    private fun deleteProfile(profile: Profile) {

        repository.deleteProfile(familyId, profile.id) {
            Toast.makeText(this, "Törölve", Toast.LENGTH_SHORT).show()
            loadProfiles()
        }
    }
}