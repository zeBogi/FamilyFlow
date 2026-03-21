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

        // ListView
        listEvents = findViewById(R.id.listEvents)

        // + Esemény gomb
        val addEventButton = findViewById<Button>(R.id.btnAddEvent)
        addEventButton.setOnClickListener {
            val intent = Intent(this, AddEventActivity::class.java)
            startActivity(intent)
        }

        // ✅ ViewModel inicializálás
        viewModel = ViewModelProvider(this)[EventsViewModel::class.java]

        // ✅ Observer (adat figyelése)
        viewModel.events.observe(this) { eventList ->

            val displayList = eventList.map {
                "${it.date} - ${it.time} - ${it.title}"
            }

            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_list_item_1,
                displayList
            )

            listEvents.adapter = adapter
        }

        // ✅ Klikk esemény → detail screen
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

                startActivity(intent)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadEvents()
    }
}