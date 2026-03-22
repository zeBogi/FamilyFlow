package com.zerenyi.familyflow.ui.events

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile

class ProfileSelectAdapter(
    private val profiles: List<Profile>
) : RecyclerView.Adapter<ProfileSelectAdapter.ViewHolder>() {

    private val selectedProfiles = mutableSetOf<String>()

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val checkBox: CheckBox = view.findViewById(R.id.checkBox)
        val tvName: TextView = view.findViewById(R.id.tvName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_profile_select, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = profiles.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val profile = profiles[position]

        holder.tvName.text = profile.name

        holder.checkBox.setOnCheckedChangeListener(null)
        holder.checkBox.isChecked = selectedProfiles.contains(profile.id)

        holder.checkBox.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                selectedProfiles.add(profile.id)
            } else {
                selectedProfiles.remove(profile.id)
            }
        }

        holder.itemView.setOnClickListener {
            holder.checkBox.isChecked = !holder.checkBox.isChecked
        }
    }

    fun getSelectedProfiles(): List<String> {
        return selectedProfiles.toList()
    }

    fun setSelectedProfiles(profileIds: List<String>) {
        selectedProfiles.clear()
        selectedProfiles.addAll(profileIds)
        notifyDataSetChanged()
    }
}