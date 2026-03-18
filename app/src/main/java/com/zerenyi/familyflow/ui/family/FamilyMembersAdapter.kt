package com.zerenyi.familyflow.ui.family

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import com.zerenyi.familyflow.R

class FamilyMembersAdapter(
    context: Context,
    private val members: List<String>
) : ArrayAdapter<String>(context, 0, members) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_member, parent, false)

        val nameText = view.findViewById<TextView>(R.id.tvName)
        val initialsText = view.findViewById<TextView>(R.id.tvInitials)
        val profileImage = view.findViewById<ImageView>(R.id.imgProfile)

        val fullName = members[position]

        val name = fullName.substringBefore("(").trim()
        val role = fullName.substringAfter("(").replace(")", "")

        nameText.text = name

        val roleText = view.findViewById<TextView>(R.id.tvRole)
        roleText.text = role

        // monogram generálás
        val initials = name.split(" ")
            .map { it.first() }
            .joinToString("")

        initialsText.text = initials

        // ha később lesz kép, itt jelenítjük meg
        profileImage.visibility = View.GONE

        return view
    }
}