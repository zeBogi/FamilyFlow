package com.zerenyi.familyflow

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.ui.login.LoginActivity
import com.zerenyi.familyflow.ui.family.CreateFamilyActivity
import com.zerenyi.familyflow.ui.family.FamilyDashboardActivity
import com.zerenyi.familyflow.ui.family.JoinFamilyActivity

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val welcomeText = findViewById<TextView>(R.id.tvWelcome)
        val logoutButton = findViewById<Button>(R.id.btnLogout)
        val createFamilyButton = findViewById<Button>(R.id.btnCreateFamily)
        val joinFamilyButton = findViewById<Button>(R.id.btnJoinFamily)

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

                val name = document.getString("name")
                val familyId = document.getString("familyId")

                welcomeText.text = "Szia ${name ?: ""}!"

                if (!familyId.isNullOrEmpty()) {
                    val intent = Intent(this, FamilyDashboardActivity::class.java)
                    startActivity(intent)
                    finish()
                }
            }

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
    }
}