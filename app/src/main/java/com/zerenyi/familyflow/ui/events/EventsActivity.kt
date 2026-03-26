package com.zerenyi.familyflow.ui.events

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.viewmodel.EventsViewModel

class EventsActivity : AppCompatActivity() {

    private lateinit var listEvents: ListView
    private lateinit var viewModel: EventsViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_events)

        listEvents = findViewById(R.id.listEvents)

        val addEventButton = findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabAddEvent)
        addEventButton.setOnClickListener {
            val intent = Intent(this, AddEventActivity::class.java)
            startActivity(intent)
        }

        viewModel = ViewModelProvider(this)[EventsViewModel::class.java]

        viewModel.events.observe(this) { eventList ->
            val adapter = EventsListAdapter(this, eventList)
            listEvents.adapter = adapter
        }

        listEvents.setOnItemClickListener { _, _, position, _ ->

            val event = viewModel.events.value?.get(position)

            if (event != null) {
                val intent = Intent(this, EventDetailActivity::class.java)

                intent.putExtra("eventId", event.id)
                intent.putExtra("familyId", event.familyId)
                intent.putExtra("title", event.title)
                intent.putExtra("date", event.date)
                intent.putExtra("time", event.time)
                intent.putExtra("description", event.description)
                intent.putStringArrayListExtra("participants", ArrayList(event.participants))
                intent.putExtra("status", event.status)
                intent.putExtra("createdBy", event.createdBy)

                startActivity(intent)
            }
        }

        viewModel.observeEvents()
    }
}