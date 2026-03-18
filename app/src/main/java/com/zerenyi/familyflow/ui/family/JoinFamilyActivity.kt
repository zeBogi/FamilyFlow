package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import android.content.Intent
import com.zerenyi.familyflow.ui.family.FamilyDashboardActivity

class JoinFamilyActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_join_family)

        val inviteCodeInput = findViewById<EditText>(R.id.etFamilyId)
        val joinButton = findViewById<Button>(R.id.btnJoinFamily)

        joinButton.setOnClickListener {

            val code = inviteCodeInput.text.toString()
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
                        .update("familyId", familyId)
                        .addOnSuccessListener {

                            Toast.makeText(this, "Sikeres csatlakozás!", Toast.LENGTH_SHORT).show()

                            val intent = Intent(this, FamilyDashboardActivity::class.java)
                            startActivity(intent)

                            finish()
                        }
                }
        }
    }
}