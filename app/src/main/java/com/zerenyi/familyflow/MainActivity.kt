package com.zerenyi.familyflow

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.ui.family.CreateFamilyActivity
import com.zerenyi.familyflow.ui.family.FamilyDashboardActivity
import com.zerenyi.familyflow.ui.family.JoinFamilyActivity
import com.zerenyi.familyflow.ui.login.LoginActivity
import com.zerenyi.familyflow.utils.EventValidatorManualTest
import com.zerenyi.familyflow.utils.TimeUtilsManualTest
import com.zerenyi.familyflow.utils.EventInputValidatorManualTest

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var welcomeText: TextView
    private lateinit var logoutButton: Button
    private lateinit var createFamilyButton: Button
    private lateinit var joinFamilyButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        welcomeText = findViewById(R.id.tvWelcome)
        logoutButton = findViewById(R.id.btnLogout)
        createFamilyButton = findViewById(R.id.btnCreateFamily)
        joinFamilyButton = findViewById(R.id.btnJoinFamily)

        createFamilyButton.visibility = View.GONE
        joinFamilyButton.visibility = View.GONE

        logoutButton.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }

        createFamilyButton.setOnClickListener {
            val intent = Intent(this, CreateFamilyActivity::class.java)
            startActivity(intent)
        }

        joinFamilyButton.setOnClickListener {
            val intent = Intent(this, JoinFamilyActivity::class.java)
            startActivity(intent)
        }
//        TimeUtilsManualTest.runTests()
//        EventValidatorManualTest.runTests()
//        EventInputValidatorManualTest.runTests()
    }

    override fun onResume() {
        super.onResume()
        checkUserState()
    }

    private fun checkUserState() {
        val userId = auth.currentUser?.uid

        if (userId == null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                val name = document.getString("name") ?: ""
                val familyId = document.getString("familyId") ?: ""
                val role = document.getString("role") ?: ""

                welcomeText.text = "Szia $name!"

                if (familyId.isNotBlank()) {
                    val intent = Intent(this, FamilyDashboardActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    joinFamilyButton.visibility = View.VISIBLE

                    if (role == "parent") {
                        createFamilyButton.visibility = View.VISIBLE
                    } else {
                        createFamilyButton.visibility = View.GONE
                    }
                }
            }
            .addOnFailureListener {
                welcomeText.text = "Szia!"
                createFamilyButton.visibility = View.GONE
                joinFamilyButton.visibility = View.GONE
            }
    }
}