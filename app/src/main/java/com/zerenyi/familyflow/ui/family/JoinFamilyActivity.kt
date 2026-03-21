package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R

class JoinFamilyActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_join_family)

        val inviteCodeInput = findViewById<EditText>(R.id.etFamilyId)
        val joinButton = findViewById<Button>(R.id.btnJoinFamily)

        joinButton.setOnClickListener {

            val code = inviteCodeInput.text.toString().trim()
            val userId = auth.currentUser?.uid

            if (code.isEmpty() || userId == null) {
                Toast.makeText(this, "Adj meg család kódot!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            db.collection("families")
                .whereEqualTo("inviteCode", code)
                .get()
                .addOnSuccessListener { documents ->

                    if (documents.isEmpty) {
                        Toast.makeText(this, "Hibás kód!", Toast.LENGTH_SHORT).show()
                        return@addOnSuccessListener
                    }

                    val familyId = documents.documents[0].id

                    db.collection("users")
                        .document(userId)
                        .get()
                        .addOnSuccessListener { userDoc ->

                            val userName = userDoc.getString("name") ?: ""
                            val userRole = userDoc.getString("role") ?: "child"

                            db.collection("users")
                                .document(userId)
                                .update("familyId", familyId)
                                .addOnSuccessListener {

                                    val profile = hashMapOf(
                                        "id" to userId,
                                        "familyId" to familyId,
                                        "userId" to userId,
                                        "name" to userName,
                                        "type" to userRole,
                                        "birthDate" to "",
                                        "breed" to "",
                                        "note" to ""
                                    )

                                    db.collection("families")
                                        .document(familyId)
                                        .collection("profiles")
                                        .document(userId)
                                        .set(profile)
                                        .addOnSuccessListener {
                                            Toast.makeText(this, "Sikeres csatlakozás!", Toast.LENGTH_SHORT).show()

                                            val intent = Intent(this, FamilyDashboardActivity::class.java)
                                            startActivity(intent)
                                            finish()
                                        }
                                        .addOnFailureListener {
                                            Toast.makeText(this, "A profil mentése nem sikerült", Toast.LENGTH_SHORT).show()
                                        }
                                }
                        }
                }
        }
    }
}