package com.zerenyi.familyflow.ui.events

import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.TextView
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile

class OptionalParticipantResponseAdapter(
    context: Context,
    private val participants: List<Profile>,
    private val myProfileId: String?,
    private val responses: Map<String, String>,
    private val onResponseChanged: (String, String?) -> Unit
) : ArrayAdapter<Profile>(context, 0, participants) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_optional_participant_response, parent, false)

        val profile = participants[position]

        val tvParticipantName = view.findViewById<TextView>(R.id.tvParticipantName)
        val layoutMyResponseButtons = view.findViewById<LinearLayout>(R.id.layoutMyResponseButtons)
        val btnUnknown = view.findViewById<TextView>(R.id.btnUnknown)
        val btnAccepted = view.findViewById<TextView>(R.id.btnAccepted)
        val btnDeclined = view.findViewById<TextView>(R.id.btnDeclined)
        val tvOtherResponse = view.findViewById<TextView>(R.id.tvOtherResponse)

        tvParticipantName.text = profile.name

        val currentResponse = responses[profile.id]
        val isMe = myProfileId == profile.id

        if (isMe) {
            layoutMyResponseButtons.visibility = View.VISIBLE
            tvOtherResponse.visibility = View.GONE

            updateButtonStyles(btnUnknown, btnAccepted, btnDeclined, currentResponse)

            btnUnknown.setOnClickListener {
                onResponseChanged(profile.id, null)
            }

            btnAccepted.setOnClickListener {
                onResponseChanged(profile.id, "accepted")
            }

            btnDeclined.setOnClickListener {
                onResponseChanged(profile.id, "declined")
            }
        } else {
            layoutMyResponseButtons.visibility = View.GONE
            tvOtherResponse.visibility = View.VISIBLE

            when (currentResponse) {
                "accepted" -> {
                    tvOtherResponse.text = "✓"
                    tvOtherResponse.setTextColor(Color.parseColor("#2E7D32"))
                }
                "declined" -> {
                    tvOtherResponse.text = "X"
                    tvOtherResponse.setTextColor(Color.parseColor("#C62828"))
                }
                else -> {
                    tvOtherResponse.text = "?"
                    tvOtherResponse.setTextColor(Color.parseColor("#F9A825"))
                }
            }
        }

        return view
    }

    private fun updateButtonStyles(
        btnUnknown: TextView,
        btnAccepted: TextView,
        btnDeclined: TextView,
        currentResponse: String?
    ) {
        resetButton(btnUnknown)
        resetButton(btnAccepted)
        resetButton(btnDeclined)

        when (currentResponse) {
            "accepted" -> highlightButton(btnAccepted, "#2E7D32")
            "declined" -> highlightButton(btnDeclined, "#C62828")
            else -> highlightButton(btnUnknown, "#F9A825")
        }
    }

    private fun resetButton(view: TextView) {
        view.setBackgroundColor(Color.TRANSPARENT)
        view.setTextColor(Color.DKGRAY)
    }

    private fun highlightButton(view: TextView, colorHex: String) {
        view.setBackgroundColor(Color.parseColor(colorHex))
        view.setTextColor(Color.WHITE)
    }
}