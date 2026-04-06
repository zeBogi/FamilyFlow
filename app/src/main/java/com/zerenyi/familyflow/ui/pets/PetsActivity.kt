package com.zerenyi.familyflow.ui.pets

import android.content.Intent
import android.os.Bundle
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.ProfileRepository

class PetsActivity : AppCompatActivity() {

    private lateinit var listPets: ListView
    private val repository = ProfileRepository()

    private lateinit var familyId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pets)

        listPets = findViewById(R.id.listPets)
        familyId = intent.getStringExtra("familyId") ?: ""

        if (familyId.isEmpty()) {
            Toast.makeText(this, "Nincs familyId!", Toast.LENGTH_SHORT).show()
            return
        }

        loadPets()

        val fab = findViewById<FloatingActionButton>(R.id.fabAddPet)
        fab.setOnClickListener {
            val intent = Intent(this, com.zerenyi.familyflow.ui.family.AddProfileActivity::class.java)
            intent.putExtra("type", "animal")
            intent.putExtra("familyId", familyId)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        loadPets()
    }

    private fun loadPets() {
        repository.getProfiles(familyId) { profiles ->
            val animals = profiles.filter { it.type == "animal" }

            val adapter = PetsAdapter(this, animals)
            listPets.adapter = adapter

            listPets.setOnItemClickListener { _, _, position, _ ->
                val selected = animals[position]

                val intent = Intent(this, PetDetailActivity::class.java)
                intent.putExtra("profileId", selected.id)
                intent.putExtra("name", selected.name)
                intent.putExtra("type", selected.type)
                intent.putExtra("familyId", familyId)
                intent.putExtra("breed", selected.breed)
                intent.putExtra("birthDate", selected.birthDate)
                intent.putExtra("note", selected.note)
                startActivity(intent)
            }
        }
    }
}