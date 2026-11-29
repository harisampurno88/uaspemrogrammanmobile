package com.example.uaspemrogrammanmobile.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.uaspemrogrammanmobile.R
import com.example.uaspemrogrammanmobile.data.model.Plant
import com.example.uaspemrogrammanmobile.databinding.ItemPlantBinding

class PlantAdapter(
    private val onItemClick: (Plant) -> Unit
) : RecyclerView.Adapter<PlantAdapter.PlantViewHolder>() {

    private val plantList = mutableListOf<Plant>()

    fun submitList(newList: List<Plant>) {
        plantList.clear()
        plantList.addAll(newList)
        notifyDataSetChanged()
    }

    inner class PlantViewHolder(private val binding: ItemPlantBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(plant: Plant) {
            binding.tvItemSpecies.text = plant.namaSpesies
            binding.tvItemCategory.text = "${plant.kategori} • ${plant.kondisi}"
            binding.tvItemUploader.text = binding.root.context.getString(
                R.string.uploaded_by,
                plant.uploaderName.ifEmpty { "Mahasiswa Unimal" }
            )

            if (plant.imageUrl.isNotEmpty()) {
                val proxyUrl = com.example.uaspemrogrammanmobile.utils.ImageUrlHelper.toProxyUrl(plant.imageUrl)
                Glide.with(binding.root.context)
                    .load(proxyUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(binding.ivItemPlant)
            } else {
                binding.ivItemPlant.setImageResource(android.R.drawable.ic_menu_gallery)
            }

            binding.root.setOnClickListener {
                onItemClick(plant)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PlantViewHolder {
        val binding = ItemPlantBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return PlantViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PlantViewHolder, position: Int) {
        holder.bind(plantList[position])
    }

    override fun getItemCount(): Int = plantList.size
}