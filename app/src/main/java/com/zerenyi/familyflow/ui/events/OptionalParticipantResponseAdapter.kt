package com.zerenyi.familyflow.ui.events

import android.content.Context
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
                    tvOtherResponse.setBackgroundResource(R.drawable.bg_response_accept)
                }

                "declined" -> {
                    tvOtherResponse.text = "X"
                    tvOtherResponse.setBackgroundResource(R.drawable.bg_response_decline)
                }

                else -> {
                    tvOtherResponse.text = "?"
                    tvOtherResponse.setBackgroundResource(R.drawable.bg_response_unknown)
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
        btnUnknown.alpha = 0.45f
        btnAccepted.alpha = 0.45f
        btnDeclined.alpha = 0.45f

        when (currentResponse) {
            "accepted" -> btnAccepted.alpha = 1.0f
            "declined" -> btnDeclined.alpha = 1.0f
            else -> btnUnknown.alpha = 1.0f
        }
    }
}