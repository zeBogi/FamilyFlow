package com.zerenyi.familyflow.ui.family

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.zerenyi.familyflow.R
import com.zerenyi.familyflow.model.Profile

class FamilyMembersAdapter(
    context: Context,
    private val members: List<Profile>
) : ArrayAdapter<Profile>(context, 0, members) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_member, parent, false)

        val nameText = view.findViewById<TextView>(R.id.tvName)
        val initialsText = view.findViewById<TextView>(R.id.tvInitials)
        val profileImage = view.findViewById<ImageView>(R.id.imgProfile)
        val roleText = view.findViewById<TextView>(R.id.tvRole)

        val profile = members[position]

        nameText.text = profile.name
        roleText.text = roleToHungarian(profile)

        val initials = profile.name.split(" ")
            .filter { it.isNotBlank() }
            .map { it.first() }
            .joinToString("")
            .ifBlank { "?" }

        initialsText.text = initials

        if (profile.photoUrl.isNotBlank()) {
            profileImage.visibility = View.VISIBLE
            initialsText.visibility = View.GONE

            Glide.with(context)
                .load(profile.photoUrl)
                .circleCrop()
                .into(profileImage)
        } else {
            profileImage.visibility = View.GONE
            initialsText.visibility = View.VISIBLE
        }

        return view
    }

    private fun roleToHungarian(profile: Profile): String {
        return when (profile.type) {
            "parent" -> "Szülő"
            "grandparent" -> "Nagyszülő"
            "child" -> if (profile.userId.isNullOrEmpty()) "Kisgyerek" else "Gyermek"
            else -> ""
        }
    }
}