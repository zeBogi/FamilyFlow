package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.ui.family.FamilyMembersAdapter

class FamilyMembersActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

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

                    val familyId = userDoc.getString("familyId")

                    if (familyId != null) {

                        db.collection("users")
                            .whereEqualTo("familyId", familyId)
                            .get()
                            .addOnSuccessListener { result ->

                                val memberNames = mutableListOf<String>()

                                for (doc in result) {

                                    val name = doc.getString("name")
                                    val role = doc.getString("role")

                                    if (name != null) {

                                        val roleText = when(role) {
                                            "parent" -> " Szülő"
                                            "grandparent" -> " Nagyszülő"
                                            "child" -> " Gyermek"
                                            "animal" -> " Állat"
                                            else -> ""
                                        }

                                        memberNames.add("$name ($roleText)")
                                    }
                                }

                                val adapter = FamilyMembersAdapter(this, memberNames)

                                listMembers.adapter = adapter
                            }
                    }
                }
        }
    }
}