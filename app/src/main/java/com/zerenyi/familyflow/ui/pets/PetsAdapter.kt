package com.zerenyi.familyflow.ui.pets

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import com.zerenyi.familyflow.R

class PetsAdapter(
    context: Context,
    private val pets: List<String>
) : ArrayAdapter<String>(context, 0, pets) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {

        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_pet, parent, false)

        val petName = pets[position]

        val nameText = view.findViewById<TextView>(R.id.tvPetName)
        val initialsText = view.findViewById<TextView>(R.id.tvPetInitials)
        val image = view.findViewById<ImageView>(R.id.imgPet)

        nameText.text = petName

        // monogram generálás
        val initials = petName
            .split(" ")
            .map { it.first() }
            .joinToString("")

        initialsText.text = initials

        // kép most még nincs
        image.visibility = View.GONE

        return view
    }
}