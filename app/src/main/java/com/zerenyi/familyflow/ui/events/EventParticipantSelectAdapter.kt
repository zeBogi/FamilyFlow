package com.zerenyi.familyflow.ui.events

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile

class EventParticipantSelectAdapter(
    profiles: List<Profile>
) : RecyclerView.Adapter<EventParticipantSelectAdapter.ViewHolder>() {

    private val profiles: List<Profile> = profiles.sortedWith(
        compareBy<Profile> { if (it.type == "animal") 1 else 0 }
            .thenBy { it.name.lowercase() }
    )

    private val requiredProfiles = mutableSetOf<String>()
    private val optionalProfiles = mutableSetOf<String>()

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvName)
        val radioGroupType: RadioGroup = view.findViewById(R.id.radioGroupType)
        val rbRequired: RadioButton = view.findViewById(R.id.rbRequired)
        val rbOptional: RadioButton = view.findViewById(R.id.rbOptional)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event_participant_select, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = profiles.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val profile = profiles[position]

        holder.tvName.text = buildDisplayName(profile)

        holder.radioGroupType.setOnCheckedChangeListener(null)

        when {
            requiredProfiles.contains(profile.id) -> holder.rbRequired.isChecked = true
            optionalProfiles.contains(profile.id) -> holder.rbOptional.isChecked = true
            else -> holder.radioGroupType.clearCheck()
        }

        holder.radioGroupType.setOnCheckedChangeListener { _, checkedId ->
            requiredProfiles.remove(profile.id)
            optionalProfiles.remove(profile.id)

            when (checkedId) {
                R.id.rbRequired -> requiredProfiles.add(profile.id)
                R.id.rbOptional -> optionalProfiles.add(profile.id)
            }
        }
    }

    private fun buildDisplayName(profile: Profile): String {
        return if (profile.type == "animal") {
            "${profile.name} (Állat)"
        } else {
            profile.name
        }
    }

    fun getRequiredProfiles(): List<String> {
        return requiredProfiles.toList()
    }

    fun getOptionalProfiles(): List<String> {
        return optionalProfiles.toList()
    }

    fun setSelections(requiredIds: List<String>, optionalIds: List<String>) {
        requiredProfiles.clear()
        optionalProfiles.clear()

        requiredProfiles.addAll(requiredIds)
        optionalProfiles.addAll(optionalIds)

        notifyDataSetChanged()
    }
}