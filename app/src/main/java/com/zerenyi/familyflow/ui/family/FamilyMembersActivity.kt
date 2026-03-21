package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.ProfileRepository

class FamilyMembersActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val profileRepository = ProfileRepository()

    private lateinit var familyId: String
    private lateinit var listMembers: ListView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_family_members)

        listMembers = findViewById(R.id.listMembers)

        val fab = findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabAddChild)

        fab.setOnClickListener {
            if (familyId.isNotEmpty()) {
                val intent = Intent(this, AddProfileActivity::class.java)
                intent.putExtra("type", "child")
                intent.putExtra("familyId", familyId)
                startActivity(intent)
            } else {
                Toast.makeText(this, "Betöltés folyamatban...", Toast.LENGTH_SHORT).show()
            }
        }

        loadMembers()
    }

    override fun onResume() {
        super.onResume()
        loadMembers()
    }

    private fun loadMembers() {

        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->

                familyId = userDoc.getString("familyId") ?: ""

                if (familyId.isEmpty()) return@addOnSuccessListener

                db.collection("users")
                    .whereEqualTo("familyId", familyId)
                    .get()
                    .addOnSuccessListener { userResult ->

                        val members = mutableListOf<Pair<String, com.zerenyi.familyflow.model.Profile?>>()

                        // 🔹 USERS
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

                                members.add(Pair("$name ($roleText)", null))
                            }
                        }

                        // 🔹 PROFILE (gyerekek)
                        profileRepository.getProfiles(familyId) { profiles ->

                            val children = profiles.filter {
                                it.type == "child"
                            }

                            for (child in children) {
                                members.add(Pair("${child.name} (Kisgyerek)", child))
                            }

                            // 🔥 ADAPTER
                            val names = members.map { it.first }
                            val adapter = FamilyMembersAdapter(this, names)
                            listMembers.adapter = adapter

                            // 🔥 KATTINTÁS
                            listMembers.setOnItemClickListener { _, _, position, _ ->

                                val selected = members[position]
                                val profile = selected.second

                                if (profile != null) {
                                    val intent = Intent(this, FamilyMemberDetailActivity::class.java)
                                    intent.putExtra("profileId", profile.id)
                                    intent.putExtra("name", profile.name)
                                    intent.putExtra("type", profile.type)
                                    intent.putExtra("familyId", familyId)
                                    intent.putExtra("birthDate", profile.birthDate)
                                    intent.putExtra("note", profile.note)
//                                    intent.putExtra("type", "child")
                                    startActivity(intent)
                                } else {
                                    Toast.makeText(this, selected.first, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
            }
    }
}