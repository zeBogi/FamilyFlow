package com.zerenyi.familyflow.ui.family

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Notification
import com.zerenyi.familyflow.repository.NotificationRepository

class JoinFamilyActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val notificationRepository = NotificationRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_join_family)

        val inviteCodeInput = findViewById<EditText>(R.id.etFamilyId)
        val joinButton = findViewById<Button>(R.id.btnJoinFamily)

        joinButton.setOnClickListener {
            val code = inviteCodeInput.text.toString().trim().uppercase()
            val userId = auth.currentUser?.uid

            if (code.isEmpty() || userId == null) {
                Toast.makeText(this, "Adj meg család kódot!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            joinButton.isEnabled = false

            db.collection("families")
                .whereEqualTo("inviteCode", code)
                .get()
                .addOnSuccessListener { documents ->
                    if (documents.isEmpty) {
                        joinButton.isEnabled = true
                        Toast.makeText(this, "Hibás kód!", Toast.LENGTH_SHORT).show()
                        return@addOnSuccessListener
                    }

                    val familyDoc = documents.documents[0]
                    val familyId = familyDoc.id
                    val familyName = familyDoc.getString("name") ?: "Ismeretlen család"

                    checkExistingPendingRequest(
                        familyId = familyId,
                        userId = userId,
                        onResult = { alreadyPending ->
                            if (alreadyPending) {
                                joinButton.isEnabled = true
                                Toast.makeText(
                                    this,
                                    "Már van függőben lévő csatlakozási kérelmed ehhez a családhoz.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@checkExistingPendingRequest
                            }

                            createJoinRequest(
                                familyId = familyId,
                                familyName = familyName,
                                userId = userId,
                                onFinished = {
                                    joinButton.isEnabled = true
                                }
                            )
                        }
                    )
                }
                .addOnFailureListener {
                    joinButton.isEnabled = true
                    Toast.makeText(this, "Hiba történt", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun checkExistingPendingRequest(
        familyId: String,
        userId: String,
        onResult: (Boolean) -> Unit
    ) {
        db.collection("families")
            .document(familyId)
            .collection("joinRequests")
            .whereEqualTo("userId", userId)
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener { result ->
                onResult(!result.isEmpty)
            }
            .addOnFailureListener {
                onResult(false)
            }
    }

    private fun createJoinRequest(
        familyId: String,
        familyName: String,
        userId: String,
        onFinished: () -> Unit
    ) {
        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                val userName = userDoc.getString("name") ?: "Ismeretlen"
                val userRole = userDoc.getString("role") ?: "child"
                val currentFamilyId = userDoc.getString("familyId") ?: ""

                if (currentFamilyId.isNotBlank()) {
                    onFinished()
                    Toast.makeText(
                        this,
                        "Már tartozol egy családhoz.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@addOnSuccessListener
                }

                val requestRef = db.collection("families")
                    .document(familyId)
                    .collection("joinRequests")
                    .document()

                val joinRequest = hashMapOf(
                    "id" to requestRef.id,
                    "familyId" to familyId,
                    "userId" to userId,
                    "userName" to userName,
                    "userRole" to userRole,
                    "status" to "pending",
                    "createdAt" to System.currentTimeMillis(),
                    "approvedBy" to "",
                    "approvedAt" to 0L
                )

                requestRef.set(joinRequest)
                    .addOnSuccessListener {
                        notifyParentsAboutJoinRequest(
                            familyId = familyId,
                            requestId = requestRef.id,
                            requesterUserId = userId,
                            requesterName = userName,
                            familyName = familyName,
                            onFinished = {
                                Toast.makeText(
                                    this,
                                    "A csatlakozási kérelmed elküldve. Egy szülő jóváhagyása szükséges.",
                                    Toast.LENGTH_LONG
                                ).show()
                                finish()
                            }
                        )
                    }
                    .addOnFailureListener {
                        onFinished()
                        Toast.makeText(
                            this,
                            "A csatlakozási kérelem mentése nem sikerült.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            }
            .addOnFailureListener {
                onFinished()
                Toast.makeText(this, "Nem sikerült betölteni a felhasználói adatokat.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun notifyParentsAboutJoinRequest(
        familyId: String,
        requestId: String,
        requesterUserId: String,
        requesterName: String,
        familyName: String,
        onFinished: () -> Unit
    ) {
        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .get()
            .addOnSuccessListener { result ->
                val parentUserIds = result.documents
                    .filter { doc ->
                        val type = doc.getString("type") ?: ""
                        isParentType(type)
                    }
                    .mapNotNull { it.getString("userId") }
                    .filter { it != requesterUserId }
                    .distinct()

                if (parentUserIds.isEmpty()) {
                    onFinished()
                    return@addOnSuccessListener
                }

                val notification = Notification(
                    title = "Csatlakozási kérelem",
                    message = "$requesterName csatlakozni szeretne a(z) $familyName családhoz.",
                    type = "join_request_pending",
                    familyId = familyId,
                    joinRequestId = requestId,
                    requesterUserId = requesterUserId,
                    isRead = false
                )

                notificationRepository.createNotificationForUsers(
                    parentUserIds,
                    notification,
                    onSuccess = {
                        onFinished()
                    },
                    onFailure = {
                        onFinished()
                        Toast.makeText(
                            this,
                            "A szülői értesítés küldése nem sikerült.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
            .addOnFailureListener {
                onFinished()
            }
         }

    private fun isParentType(type: String): Boolean {
        val normalized = type.trim().lowercase()

        return normalized in setOf(
            "parent",
            "szülő",
            "szulo"
        )
    }
    }