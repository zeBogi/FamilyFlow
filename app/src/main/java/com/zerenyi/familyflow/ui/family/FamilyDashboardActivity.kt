package com.zerenyi.familyflow.ui.family

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.repository.EventRepository
import com.zerenyi.familyflow.repository.NotificationRepository
import com.zerenyi.familyflow.ui.events.AddEventActivity
import com.zerenyi.familyflow.ui.events.CalendarActivity
import com.zerenyi.familyflow.ui.events.EventsActivity
import com.zerenyi.familyflow.ui.login.LoginActivity
import com.zerenyi.familyflow.ui.pets.PetsActivity

class FamilyDashboardActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val notificationRepository = NotificationRepository()
    private val eventRepository = EventRepository()

    private lateinit var tvFamilyName: TextView
    private lateinit var tvInviteCode: TextView
    private lateinit var tvNotificationCount: TextView
    private lateinit var tvMyNextEvent: TextView
    private lateinit var tvFamilyNextEvent: TextView

    private lateinit var btnCopyInvite: ImageButton
    private lateinit var btnLogout: ImageButton

    private lateinit var cardNotifications: LinearLayout
    private lateinit var cardMyNextEvent: LinearLayout
    private lateinit var cardFamilyNextEvent: LinearLayout

    private lateinit var btnCalendar: LinearLayout
    private lateinit var btnAddEvent: LinearLayout
    private lateinit var btnProfile: LinearLayout
    private lateinit var btnMembers: LinearLayout
    private lateinit var btnPets: LinearLayout
    private lateinit var btnEvents: LinearLayout

    private var loadedFamilyId: String = ""
    private var loadedInviteCode: String = ""
    private var myProfileId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_family_dashboard)

        tvFamilyName = findViewById(R.id.tvFamilyName)
        tvInviteCode = findViewById(R.id.tvInviteCode)
        tvNotificationCount = findViewById(R.id.tvNotificationCount)
        tvMyNextEvent = findViewById(R.id.tvMyNextEvent)
        tvFamilyNextEvent = findViewById(R.id.tvFamilyNextEvent)

        btnCopyInvite = findViewById(R.id.btnCopyInvite)
        btnLogout = findViewById(R.id.btnLogout)

        cardNotifications = findViewById(R.id.cardNotifications)
        cardMyNextEvent = findViewById(R.id.cardMyNextEvent)
        cardFamilyNextEvent = findViewById(R.id.cardFamilyNextEvent)

        btnCalendar = findViewById(R.id.btnCalendar)
        btnAddEvent = findViewById(R.id.btnAddEvent)
        btnProfile = findViewById(R.id.btnProfile)
        btnMembers = findViewById(R.id.btnMembers)
        btnPets = findViewById(R.id.btnPets)
        btnEvents = findViewById(R.id.btnEvents)

        setupClickListeners()
        loadDashboardData()
    }

    override fun onResume() {
        super.onResume()
        loadDashboardData()
    }

    private fun loadDashboardData() {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                loadedFamilyId = userDoc.getString("familyId") ?: ""

                if (loadedFamilyId.isEmpty()) {
                    Toast.makeText(this, "Nem található család", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                loadFamilyData(loadedFamilyId)
                loadMyProfileId(userId, loadedFamilyId)
                loadUnreadNotificationCount(userId)
            }
            .addOnFailureListener {
                Toast.makeText(
                    this,
                    "Nem sikerült betölteni a dashboard adatokat",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun loadFamilyData(familyId: String) {
        db.collection("families")
            .document(familyId)
            .get()
            .addOnSuccessListener { familyDoc ->
                val familyName = familyDoc.getString("name") ?: "Ismeretlen"
                loadedInviteCode = familyDoc.getString("inviteCode") ?: "-"

                tvFamilyName.text = "$familyName család"
                tvInviteCode.text = "Meghívó kód: $loadedInviteCode"

                loadNextEvents()
            }
            .addOnFailureListener {
                tvFamilyName.text = "Család"
                tvInviteCode.text = "Meghívó kód: -"
                tvMyNextEvent.text = "Nincs esemény"
                tvFamilyNextEvent.text = "Nincs esemény"
            }
    }

    private fun loadMyProfileId(userId: String, familyId: String) {
        db.collection("families")
            .document(familyId)
            .collection("profiles")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { result ->
                myProfileId = if (result.isEmpty) null else result.documents.first().id
                loadNextEvents()
            }
            .addOnFailureListener {
                myProfileId = null
                loadNextEvents()
            }
    }

    private fun loadUnreadNotificationCount(userId: String) {
        notificationRepository.observeUnreadCount(userId) { count ->
            tvNotificationCount.text = if (count > 0) {
                "$count új"
            } else {
                "Nincs új"
            }
        }
    }

    private fun loadNextEvents() {
        eventRepository.getEvents { events ->
            val validEvents = events.filter { it.status == "approved" || it.status == "pending" }

            val myNext = selectMyNextEvent(validEvents, myProfileId)
            val familyNext = selectFamilyNextEvent(validEvents, myProfileId)

            tvMyNextEvent.text = if (myNext == null) {
                "Nincs esemény"
            } else {
                "${myNext.title}\n${myNext.date} ${myNext.startTime}"
            }

            tvFamilyNextEvent.text = if (familyNext == null) {
                "Nincs esemény"
            } else {
                "${familyNext.title}\n${familyNext.date} ${familyNext.startTime}"
            }
        }
    }

    private fun selectMyNextEvent(events: List<Event>, myProfileId: String?): Event? {
        if (myProfileId.isNullOrBlank()) return null

        val myOnlyEvents = events.filter { event ->
            val allParticipants = (event.requiredParticipants + event.optionalParticipants).distinct()
            allParticipants.contains(myProfileId) && allParticipants.size == 1
        }

        return myOnlyEvents.minByOrNull { eventSortValue(it) }
    }

    private fun selectFamilyNextEvent(events: List<Event>, myProfileId: String?): Event? {
        val familyEvents = events.filter { event ->
            val allParticipants = (event.requiredParticipants + event.optionalParticipants).distinct()

            when {
                myProfileId.isNullOrBlank() -> allParticipants.size >= 2
                else -> allParticipants.contains(myProfileId) && allParticipants.size >= 2
            }
        }

        return familyEvents.minByOrNull { eventSortValue(it) }
    }

    private fun eventSortValue(event: Event): Int {
        val dateValue = dateToSortableNumber(event.date)
        val timeValue = timeToSortableNumber(event.startTime)

        return dateValue * 10000 + timeValue
    }

    private fun dateToSortableNumber(date: String): Int {
        val parts = date.split(".")
        if (parts.size != 3) return Int.MAX_VALUE

        val year = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val month = parts[1].toIntOrNull() ?: return Int.MAX_VALUE
        val day = parts[2].toIntOrNull() ?: return Int.MAX_VALUE

        return year * 10000 + month * 100 + day
    }

    private fun timeToSortableNumber(time: String): Int {
        val parts = time.split(":")
        if (parts.size != 2) return Int.MAX_VALUE

        val hour = parts[0].toIntOrNull() ?: return Int.MAX_VALUE
        val minute = parts[1].toIntOrNull() ?: return Int.MAX_VALUE

        return hour * 100 + minute
    }

    private fun setupClickListeners() {
        btnCopyInvite.setOnClickListener {
            if (loadedInviteCode.isBlank() || loadedInviteCode == "-") {
                Toast.makeText(this, "Nincs másolható meghívókód", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("inviteCode", loadedInviteCode)
            clipboard.setPrimaryClip(clip)

            Toast.makeText(this, "A meghívókód a vágólapra került", Toast.LENGTH_SHORT).show()
        }

        cardNotifications.setOnClickListener {
            startActivity(Intent(this, NotificationsActivity::class.java))
        }

        cardMyNextEvent.setOnClickListener {
            startActivity(Intent(this, EventsActivity::class.java))
        }

        cardFamilyNextEvent.setOnClickListener {
            startActivity(Intent(this, EventsActivity::class.java))
        }

        btnCalendar.setOnClickListener {
            startActivity(Intent(this, CalendarActivity::class.java))
        }

        btnAddEvent.setOnClickListener {
            val intent = Intent(this, AddEventActivity::class.java)
            if (loadedFamilyId.isNotBlank()) {
                intent.putExtra("familyId", loadedFamilyId)
            }
            startActivity(intent)
        }

        btnProfile.setOnClickListener {
            startActivity(Intent(this, MyProfileActivity::class.java))
        }

        btnMembers.setOnClickListener {
            startActivity(Intent(this, FamilyMembersActivity::class.java))
        }

        btnPets.setOnClickListener {
            if (loadedFamilyId.isBlank()) {
                Toast.makeText(
                    this,
                    "A család azonosító még nem töltődött be",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            val intent = Intent(this, PetsActivity::class.java)
            intent.putExtra("familyId", loadedFamilyId)
            startActivity(intent)
        }

        btnEvents.setOnClickListener {
            startActivity(Intent(this, EventsActivity::class.java))
        }

        btnLogout.setOnClickListener {
            auth.signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}