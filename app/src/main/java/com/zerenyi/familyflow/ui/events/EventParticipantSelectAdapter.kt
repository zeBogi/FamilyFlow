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
        val canBeOptional = !profile.userId.isNullOrEmpty()

        holder.tvName.text = profile.name

        holder.radioGroupType.setOnCheckedChangeListener(null)

        holder.rbOptional.isEnabled = canBeOptional
        holder.rbOptional.alpha = if (canBeOptional) 1.0f else 0.4f

        if (!canBeOptional && optionalProfiles.contains(profile.id)) {
            optionalProfiles.remove(profile.id)
        }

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
                R.id.rbOptional -> {
                    if (canBeOptional) {
                        optionalProfiles.add(profile.id)
                    } else {
                        holder.radioGroupType.clearCheck()
                    }
                }
            }
        }
    }

    private fun buildDisplayName(profile: Profile, canBeOptional: Boolean): String {
        val typeText = when (profile.type) {
            "animal" -> "Állat"
            "child" -> if (profile.userId.isNullOrEmpty()) "Kisgyerek" else "Gyermek"
            "parent" -> "Szülő"
            "grandparent" -> "Nagyszülő"
            else -> profile.type
        }

        return if (canBeOptional) {
            "${profile.name} ($typeText)"
        } else {
            "${profile.name} ($typeText, csak kötelező)"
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

        val disallowedOptionalIds = profiles
            .filter { it.userId.isNullOrEmpty() }
            .map { it.id }
            .toSet()

        optionalProfiles.removeAll(disallowedOptionalIds)

        notifyDataSetChanged()
    }
}