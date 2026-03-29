package com.zerenyi.familyflow.ui.family

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.repository.NotificationRepository
import com.zerenyi.familyflow.ui.events.CalendarActivity
import com.zerenyi.familyflow.ui.events.EventsActivity
import com.zerenyi.familyflow.ui.login.LoginActivity
import com.zerenyi.familyflow.ui.pets.PetsActivity

class FamilyDashboardActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val notificationRepository = NotificationRepository()

    private var inviteCodeValue: String? = null
    private lateinit var familyId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContentView(R.layout.activity_family_dashboard)

        val familyText = findViewById<TextView>(R.id.tvFamilyName)
        val inviteCodeText = findViewById<TextView>(R.id.tvInviteCode)
        val copyButton = findViewById<Button>(R.id.btnCopyInvite)
        val notificationsButton = findViewById<Button>(R.id.btnNotifications)

        val userId = auth.currentUser?.uid

        if (userId != null) {

            notificationRepository.observeUnreadCount(userId) { unreadCount ->
                notificationsButton.text =
                    if (unreadCount > 0) {
                        "Értesítések ($unreadCount)"
                    } else {
                        "Értesítések"
                    }
            }

            db.collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener { userDoc ->

                    val fetchedFamilyId = userDoc.getString("familyId")

                    if (fetchedFamilyId != null) {
                        familyId = fetchedFamilyId

                        db.collection("families")
                            .document(familyId)
                            .get()
                            .addOnSuccessListener { familyDoc ->

                                val familyName = familyDoc.getString("name")
                                val inviteCode = familyDoc.getString("inviteCode")

                                inviteCodeValue = inviteCode

                                familyText.text = "Család: $familyName"
                                inviteCodeText.text = "Meghívó kód: $inviteCode"
                            }
                    }
                }
        }

        copyButton.setOnClickListener {
            if (inviteCodeValue != null) {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("inviteCode", inviteCodeValue)
                clipboard.setPrimaryClip(clip)

                Toast.makeText(this, "Kód kimásolva!", Toast.LENGTH_SHORT).show()
            }
        }

        val eventsButton = findViewById<Button>(R.id.btnEvents)
        eventsButton.setOnClickListener {
            val intent = Intent(this, EventsActivity::class.java)
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            startActivity(intent)
        }

        val membersButton = findViewById<Button>(R.id.btnMembers)
        membersButton.setOnClickListener {
            val intent = Intent(this, FamilyMembersActivity::class.java)
            startActivity(intent)
        }

        val calendarButton = findViewById<Button>(R.id.btnCalendar)
        calendarButton.setOnClickListener {
            val intent = Intent(this, CalendarActivity::class.java)
            startActivity(intent)
        }

        val myProfileButton = findViewById<Button>(R.id.btnMyProfile)
        myProfileButton.setOnClickListener {
            val intent = Intent(this, MyProfileActivity::class.java)
            startActivity(intent)
        }

        notificationsButton.setOnClickListener {
            val intent = Intent(this, NotificationsActivity::class.java)
            startActivity(intent)
        }

        val logoutButton = findViewById<Button>(R.id.btnLogout)
        logoutButton.setOnClickListener {
            FirebaseAuth.getInstance().signOut()

            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)

            finish()
        }

        val petsButton = findViewById<Button>(R.id.btnPets)
        petsButton.setOnClickListener {
            val intent = Intent(this, PetsActivity::class.java)
            intent.putExtra("familyId", familyId)
            startActivity(intent)
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}