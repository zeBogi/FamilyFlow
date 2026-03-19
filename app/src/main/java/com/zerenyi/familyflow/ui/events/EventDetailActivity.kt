package com.zerenyi.familyflow.ui.events

import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.zerenyi.familyflow.R

class EventDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_detail)

        val title = intent.getStringExtra("title")
        val date = intent.getStringExtra("date")
        val time = intent.getStringExtra("time")
        val description = intent.getStringExtra("description")

        findViewById<TextView>(R.id.tvTitle).text = title
        findViewById<TextView>(R.id.tvDate).text = date
        findViewById<TextView>(R.id.tvTime).text = time
        findViewById<TextView>(R.id.tvDescription).text = description
    }
}