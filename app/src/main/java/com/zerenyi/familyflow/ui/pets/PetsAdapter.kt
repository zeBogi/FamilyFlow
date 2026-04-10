package com.zerenyi.familyflow.ui.pets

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

class PetsAdapter(
    context: Context,
    private val pets: List<Profile>
) : ArrayAdapter<Profile>(context, 0, pets) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val view = convertView ?: LayoutInflater.from(context)
            .inflate(R.layout.item_pet, parent, false)

        val pet = pets[position]

        val tvPetName = view.findViewById<TextView>(R.id.tvPetName)
        val tvPetRole = view.findViewById<TextView>(R.id.tvPetRole)
        val tvPetInitials = view.findViewById<TextView>(R.id.tvPetInitials)
        val imgPet = view.findViewById<ImageView>(R.id.imgPet)

        tvPetName.text = pet.name
        tvPetRole.text = "Állat"

        val initials = pet.name.split(" ")
            .filter { it.isNotBlank() }
            .map { it.first() }
            .joinToString("")
            .ifBlank { "Á" }

        tvPetInitials.text = initials

        if (pet.photoUrl.isNotBlank()) {
            imgPet.visibility = View.VISIBLE
            tvPetInitials.visibility = View.GONE

            Glide.with(context)
                .load(pet.photoUrl)
                .circleCrop()
                .into(imgPet)
        } else {
            imgPet.visibility = View.GONE
            tvPetInitials.visibility = View.VISIBLE
        }

        return view
    }
}