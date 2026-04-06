package com.zerenyi.familyflow.ui.family

import android.content.Intent
import android.os.Bundle
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile
import com.zerenyi.familyflow.repository.ProfileRepository

class FamilyMembersActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val profileRepository = ProfileRepository()

    private lateinit var familyId: String
    private lateinit var listMembers: ListView
    private var membersList: List<Profile> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_family_members)

        listMembers = findViewById(R.id.listMembers)

        val fab = findViewById<FloatingActionButton>(R.id.fabAddChild)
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

                profileRepository.getProfiles(familyId) { profiles ->
                    val members = profiles.filter {
                        it.type == "parent" || it.type == "grandparent" || it.type == "child"
                    }

                    membersList = members

                    val names = members.map { profile ->
                        val roleText = when (profile.type) {
                            "parent" -> "Szülő"
                            "grandparent" -> "Nagyszülő"
                            "child" -> {
                                if (profile.userId.isNullOrEmpty()) "Kisgyerek" else "Gyermek"
                            }
                            else -> ""
                        }

                        "${profile.name} ($roleText)"
                    }

                    val adapter = FamilyMembersAdapter(this, names)
                    listMembers.adapter = adapter

                    listMembers.setOnItemClickListener { _, _, position, _ ->
                        val profile = membersList[position]

                        val intent = Intent(this, FamilyMemberDetailActivity::class.java)
                        intent.putExtra("profileId", profile.id)
                        intent.putExtra("familyId", familyId)
                        startActivity(intent)
                    }
                }
            }
    }
}