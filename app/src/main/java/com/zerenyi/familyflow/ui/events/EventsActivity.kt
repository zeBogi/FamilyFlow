package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.Spinner
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Event
import com.zerenyi.familyflow.viewmodel.EventsViewModel

class EventsActivity : AppCompatActivity() {

    private lateinit var listEvents: ListView
    private lateinit var spinnerEventFilter: Spinner
    private lateinit var viewModel: EventsViewModel

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private var allEvents: List<Event> = emptyList()
    private var myProfileId: String? = null
    private var currentDisplayedEvents: List<Event> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_events)

        listEvents = findViewById(R.id.listEvents)
        spinnerEventFilter = findViewById(R.id.spinnerEventFilter)

        val addEventButton = findViewById<FloatingActionButton>(R.id.fabAddEvent)
        addEventButton.setOnClickListener {
            val intent = Intent(this, AddEventActivity::class.java)
            startActivity(intent)
        }

        setupFilterSpinner()
        loadMyProfileId()

        viewModel = ViewModelProvider(this)[EventsViewModel::class.java]

        viewModel.events.observe(this) { eventList ->
            allEvents = eventList
            applyFilter()
        }

        listEvents.setOnItemClickListener { _, _, position, _ ->
            val event = currentDisplayedEvents.getOrNull(position) ?: return@setOnItemClickListener

            val intent = Intent(this, EventDetailActivity::class.java)
            intent.putExtra("eventId", event.id)
            intent.putExtra("familyId", event.familyId)
            intent.putExtra("title", event.title)
            intent.putExtra("date", event.date)
            intent.putExtra("location", event.location)
            intent.putExtra("startTime", event.startTime)
            intent.putExtra("endTime", event.endTime)
            intent.putExtra("description", event.description)
            intent.putStringArrayListExtra("requiredParticipants", ArrayList(event.requiredParticipants))
            intent.putStringArrayListExtra("optionalParticipants", ArrayList(event.optionalParticipants))
            intent.putExtra("status", event.status)
            intent.putExtra("createdBy", event.createdBy)
            startActivity(intent)
        }

        viewModel.observeEvents()
    }

    override fun onResume() {
        super.onResume()
        loadMyProfileId()
    }

    private fun setupFilterSpinner() {
        val filterOptions = listOf("Összes esemény", "Csak rám vonatkozó")
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            filterOptions
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerEventFilter.adapter = adapter

        spinnerEventFilter.onItemSelectedListener =
            object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: android.widget.AdapterView<*>?,
                    view: android.view.View?,
                    position: Int,
                    id: Long
                ) {
                    applyFilter()
                }

                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                }
            }
    }

    private fun loadMyProfileId() {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { userDoc ->
                val familyId = userDoc.getString("familyId") ?: return@addOnSuccessListener

                db.collection("families")
                    .document(familyId)
                    .collection("profiles")
                    .whereEqualTo("userId", userId)
                    .get()
                    .addOnSuccessListener { result ->
                        myProfileId = if (result.isEmpty) null else result.documents.first().id
                        applyFilter()
                    }
                    .addOnFailureListener {
                        myProfileId = null
                        applyFilter()
                    }
            }
            .addOnFailureListener {
                myProfileId = null
                applyFilter()
            }
    }

    private fun applyFilter() {
        val selectedFilter = spinnerEventFilter.selectedItem?.toString() ?: "Összes esemény"

        currentDisplayedEvents = when (selectedFilter) {
            "Csak rám vonatkozó" -> {
                val profileId = myProfileId
                if (profileId == null) {
                    emptyList()
                } else {
                    allEvents.filter { event ->
                        event.requiredParticipants.contains(profileId) ||
                                event.optionalParticipants.contains(profileId)
                    }
                }
            }

            else -> allEvents
        }

        val showParticipationType = selectedFilter == "Csak rám vonatkozó"

        val adapter = EventsListAdapter(
            this,
            currentDisplayedEvents,
            myProfileId,
            showParticipationType
        )
        listEvents.adapter = adapter
    }
}