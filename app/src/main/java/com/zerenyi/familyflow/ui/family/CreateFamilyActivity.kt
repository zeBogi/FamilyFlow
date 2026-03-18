package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.zerenyi.familyflow.R
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.ui.family.FamilyDashboardActivity

class CreateFamilyActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_create_family)

        val familyName = findViewById<EditText>(R.id.etFamilyName)
        val createButton = findViewById<Button>(R.id.btnCreateFamily)

        createButton.setOnClickListener {

            val name = familyName.text.toString()
            val userId = auth.currentUser?.uid

            if (name.isEmpty() || userId == null) {
                Toast.makeText(this, "Adj meg családnevet!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val inviteCode = "FAM" + (1000..9999).random()

            val family = hashMapOf(
                "name" to name,
                "ownerId" to userId,
                "inviteCode" to inviteCode
            )

            db.collection("families")
                .add(family)
                .addOnSuccessListener { documentReference ->

                    val familyId = documentReference.id

                    val userId = auth.currentUser?.uid

                    if (userId != null) {

                        db.collection("users")
                            .document(userId)
                            .update("familyId", familyId)
                    }

                    Toast.makeText(this, "Család létrehozva!", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this, FamilyDashboardActivity::class.java)
                    startActivity(intent)
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Hiba történt", Toast.LENGTH_SHORT).show()
                }
        }


        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}