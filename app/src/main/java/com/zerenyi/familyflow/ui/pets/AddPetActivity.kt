package com.zerenyi.familyflow.ui.pets

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.zerenyi.familyflow.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AddPetActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_pet)

        val petName = findViewById<EditText>(R.id.etPetName)
        val petType = findViewById<EditText>(R.id.etPetType)
        val saveButton = findViewById<Button>(R.id.btnSavePet)

        saveButton.setOnClickListener {

            val name = petName.text.toString()
            val type = petType.text.toString()

            val userId = auth.currentUser?.uid

            if (name.isEmpty() || type.isEmpty() || userId == null) {
                Toast.makeText(this, "Adj meg minden adatot!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener { userDoc ->

                    val familyId = userDoc.getString("familyId")

                    if (familyId != null) {

                        val pet = hashMapOf(
                            "name" to name,
                            "type" to type
                        )

                        android.util.Log.d("PET_DEBUG", "Saving to FAMILY pets: $familyId")

                        db.collection("families")
                            .document(familyId)
                            .collection("pets")
                            .add(pet)
                            .addOnSuccessListener {

                                Toast.makeText(this, "Háziállat hozzáadva!", Toast.LENGTH_SHORT).show()
                                finish()

                            }
                    }
                }
        }
    }
}