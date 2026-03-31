package com.zerenyi.familyflow.ui.events

import android.app.AlertDialog
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
        val tvStatus: TextView = view.findViewById(R.id.tvStatus)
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

        val statusText = when {
            requiredProfiles.contains(profile.id) -> "Kötelező"
            optionalProfiles.contains(profile.id) -> "Opcionális"
            else -> "Nem résztvevő"
        }

        holder.tvStatus.text = statusText

        when (statusText) {
            "Kötelező" -> holder.tvStatus.setTextColor(Color.parseColor("#C62828"))
            "Opcionális" -> holder.tvStatus.setTextColor(Color.parseColor("#1565C0"))
            else -> holder.tvStatus.setTextColor(Color.parseColor("#757575"))
        }

        holder.itemView.setOnClickListener {
            showSelectionDialog(holder.itemView, profile, canBeOptional)
        }
    }

    private fun showSelectionDialog(view: View, profile: Profile, canBeOptional: Boolean) {
        val context = view.context

        val options = if (canBeOptional) {
            arrayOf("Nem résztvevő", "Kötelező", "Opcionális")
        } else {
            arrayOf("Nem résztvevő", "Kötelező")
        }

        val checkedItem = when {
            requiredProfiles.contains(profile.id) -> 1
            optionalProfiles.contains(profile.id) && canBeOptional -> 2
            else -> 0
        }

        AlertDialog.Builder(context)
            .setTitle(profile.name)
            .setSingleChoiceItems(options, checkedItem) { dialog, which ->
                requiredProfiles.remove(profile.id)
                optionalProfiles.remove(profile.id)

                when (options[which]) {
                    "Kötelező" -> requiredProfiles.add(profile.id)
                    "Opcionális" -> {
                        if (canBeOptional) {
                            optionalProfiles.add(profile.id)
                        }
                    }
                }

                notifyDataSetChanged()
                dialog.dismiss()
            }
            .setNegativeButton("Mégse", null)
            .show()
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