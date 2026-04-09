package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import kotlin.random.Random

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
            val name = familyName.text.toString().trim()
            val userId = auth.currentUser?.uid

            if (name.isEmpty() || userId == null) {
                Toast.makeText(this, "Adj meg családnevet!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            createButton.isEnabled = false

            generateUniqueInviteCode { inviteCode ->
                if (inviteCode == null) {
                    createButton.isEnabled = true
                    Toast.makeText(this, "Nem sikerült egyedi meghívókódot létrehozni", Toast.LENGTH_SHORT).show()
                    return@generateUniqueInviteCode
                }

                val family = hashMapOf(
                    "name" to name,
                    "ownerId" to userId,
                    "inviteCode" to inviteCode
                )

                db.collection("families")
                    .add(family)
                    .addOnSuccessListener { documentReference ->
                        val familyId = documentReference.id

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
                                                Toast.makeText(this, "Család létrehozva!", Toast.LENGTH_SHORT).show()

                                                val intent = Intent(this, FamilyDashboardActivity::class.java)
                                                startActivity(intent)
                                                finish()
                                            }
                                            .addOnFailureListener {
                                                createButton.isEnabled = true
                                                Toast.makeText(this, "A profil mentése nem sikerült", Toast.LENGTH_SHORT).show()
                                            }
                                    }
                                    .addOnFailureListener {
                                        createButton.isEnabled = true
                                        Toast.makeText(this, "A felhasználó familyId mentése nem sikerült", Toast.LENGTH_SHORT).show()
                                    }
                            }
                            .addOnFailureListener {
                                createButton.isEnabled = true
                                Toast.makeText(this, "Nem sikerült a felhasználói adatok betöltése", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .addOnFailureListener {
                        createButton.isEnabled = true
                        Toast.makeText(this, "Hiba történt", Toast.LENGTH_SHORT).show()
                    }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun generateUniqueInviteCode(
        maxAttempts: Int = 20,
        onResult: (String?) -> Unit
    ) {
        generateUniqueInviteCodeRecursive(
            attempt = 1,
            maxAttempts = maxAttempts,
            onResult = onResult
        )
    }

    private fun generateUniqueInviteCodeRecursive(
        attempt: Int,
        maxAttempts: Int,
        onResult: (String?) -> Unit
    ) {
        if (attempt > maxAttempts) {
            onResult(null)
            return
        }

        val candidateCode = createRandomInviteCode()

        db.collection("families")
            .whereEqualTo("inviteCode", candidateCode)
            .limit(1)
            .get()
            .addOnSuccessListener { result ->
                if (result.isEmpty) {
                    onResult(candidateCode)
                } else {
                    generateUniqueInviteCodeRecursive(
                        attempt = attempt + 1,
                        maxAttempts = maxAttempts,
                        onResult = onResult
                    )
                }
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    private fun createRandomInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val randomPart = (1..6)
            .map { chars[Random.nextInt(chars.length)] }
            .joinToString("")

        return "FAM$randomPart"
    }
}