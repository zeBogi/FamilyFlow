package com.zerenyi.familyflow.ui.pets

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import android.content.Intent
import android.widget.Button
import com.zerenyi.familyflow.ui.pets.PetsAdapter

class PetsActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pets)

        val addPetButton = findViewById<Button>(R.id.btnAddPet)

        addPetButton.setOnClickListener {

            val intent = Intent(this, AddPetActivity::class.java)
            startActivity(intent)

        }
    }

    override fun onResume() {
        super.onResume()
        loadPets()
    }

    private fun loadPets() {

        val listPets = findViewById<ListView>(R.id.listPets)

        val userId = auth.currentUser?.uid

        if (userId != null) {

            db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener { userDoc ->

                    val familyId = userDoc.getString("familyId")

                    if (familyId != null) {

                        android.util.Log.d("PET_DEBUG", "Saving to FAMILY pets: $familyId")

                        db.collection("families")
                            .document(familyId)
                            .collection("pets")
                            .get()
                            .addOnSuccessListener { result ->

                                val petNames = mutableListOf<String>()

                                for (doc in result) {
                                    val name = doc.getString("name")
                                    if (name != null) {
                                        petNames.add(name)
                                    }
                                }

                                val adapter = PetsAdapter(this, petNames)

                                listPets.adapter = adapter
                            }
                    }
                }
        }
    }
}