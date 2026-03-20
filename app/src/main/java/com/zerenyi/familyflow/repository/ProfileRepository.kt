package com.zerenyi.familyflow.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.model.Profile

class ProfileRepository {

    private val db = FirebaseFirestore.getInstance()

    fun addProfile(profile: Profile) {
        db.collection("families")
            .document(profile.familyId)
            .collection("profiles")
            .add(profile)
    }

    fun getProfiles(familyId: String, onResult: (List<Profile>) -> Unit) {
        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .get()
            .addOnSuccessListener { result ->

                val profiles = mutableListOf<Profile>()

                for (document in result) {
                    val profile = document.toObject(Profile::class.java)
                        .copy(id = document.id)

                    profiles.add(profile)
                }

                onResult(profiles)
            }
    }

    fun deleteProfile(familyId: String, profileId: String, onComplete: () -> Unit) {
        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .document(profileId)
            .delete()
            .addOnSuccessListener {
                onComplete()
            }
    }

    fun updateProfile(familyId: String, profileId: String, profile: Profile) {
        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .document(profileId)
            .set(profile)
    }
}