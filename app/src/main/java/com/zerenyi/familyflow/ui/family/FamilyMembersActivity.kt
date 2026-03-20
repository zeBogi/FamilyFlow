package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.ProfileRepository

class FamilyMembersActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val profileRepository = ProfileRepository()

    // 🔥 EZ HIÁNYZOTT
    private lateinit var familyId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_family_members)

        val listMembers = findViewById<ListView>(R.id.listMembers)

        val userId = auth.currentUser?.uid

        if (userId != null) {

            db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener { userDoc ->

                    // 🔥 JAVÍTVA
                    familyId = userDoc.getString("familyId") ?: ""

                    if (familyId.isNotEmpty()) {

                        // 🔹 1. USERS betöltése
                        db.collection("users")
                            .whereEqualTo("familyId", familyId)
                            .get()
                            .addOnSuccessListener { userResult ->

                                val memberNames = mutableListOf<String>()

                                for (doc in userResult) {

                                    val name = doc.getString("name")
                                    val role = doc.getString("role")

                                    if (name != null) {

                                        val roleText = when (role) {
                                            "parent" -> "Szülő"
                                            "grandparent" -> "Nagyszülő"
                                            "child" -> "Gyermek"
                                            else -> ""
                                        }

                                        memberNames.add("$name ($roleText)")
                                    }
                                }

                                // 🔹 2. PROFILE-ok betöltése (child)
                                profileRepository.getProfiles(familyId) { profiles ->

                                    val children = profiles.filter {
                                        it.type == "child"
                                    }

                                    for (child in children) {
                                        memberNames.add("${child.name} (Kisgyerek)")
                                    }

                                    val adapter = FamilyMembersAdapter(this, memberNames)
                                    listMembers.adapter = adapter
                                }
                            }
                    }
                }
        }

        // 🔥 FAB
        val fab = findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabAddChild)

        fab.setOnClickListener {

            if (::familyId.isInitialized) {

                val intent = Intent(this, AddProfileActivity::class.java)
                intent.putExtra("type", "child")
                intent.putExtra("familyId", familyId)
                startActivity(intent)

            }
        }
    }
}