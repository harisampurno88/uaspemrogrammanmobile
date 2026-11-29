package com.example.uaspemrogrammanmobile.ui.detail

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.uaspemrogrammanmobile.R
import com.example.uaspemrogrammanmobile.data.model.Plant
import com.example.uaspemrogrammanmobile.data.repository.AuthRepository
import com.example.uaspemrogrammanmobile.databinding.ActivityDetailPlantBinding
import com.example.uaspemrogrammanmobile.ui.home.PlantViewModel
import com.example.uaspemrogrammanmobile.utils.Resource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailPlantActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailPlantBinding
    private val viewModel: PlantViewModel by viewModels()
    private val authRepository = AuthRepository()
    private lateinit var currentPlant: Plant

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailPlantBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val plant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra(EXTRA_PLANT, Plant::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra(EXTRA_PLANT) as? Plant
        }

        if (plant == null) {
            finish()
            return
        }
        currentPlant = plant

        displayPlantData(currentPlant)
        checkOwnership()
        setupListeners()
        observeViewModel()
    }

    private fun displayPlantData(plant: Plant) {
        binding.tvDetailSpecies.text = plant.namaSpesies
        binding.tvDetailCategoryCondition.text = "${plant.kategori} • ${plant.kondisi}"
        binding.tvDetailCoords.text = "Koordinat GPS: ${plant.latitude}, ${plant.longitude}"

        val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
        val dateStr = dateFormat.format(Date(plant.createdAt))
        binding.tvDetailUploader.text = "Didata oleh ${plant.uploaderName} pada $dateStr"
        binding.tvDetailDescription.text = plant.deskripsi

        val proxyUrl = com.example.uaspemrogrammanmobile.utils.ImageUrlHelper.toProxyUrl(plant.imageUrl)
        Glide.with(this)
            .load(proxyUrl)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .into(binding.ivDetailPlant) // sesuaikan dengan ID ImageView detail Anda
    }

    private fun checkOwnership() {
        val currentUid = authRepository.getCurrentUser()?.uid
        if (currentUid != null && currentUid == currentPlant.uploaderId) {
            binding.layoutOwnerActions.visibility = View.VISIBLE
        } else {
            binding.layoutOwnerActions.visibility = View.GONE
        }
    }

    private fun setupListeners() {
        binding.btnDeletePlant.setOnClickListener {
            val titleView = createForestDialogTitle(getString(R.string.confirm_delete_title))
            val msgView = TextView(this).apply {
                text = getString(R.string.confirm_delete_msg)
                setTextColor(Color.parseColor("#E8F5E9"))
                textSize = 14f
                setPadding(56, 20, 56, 12)
            }

            val deleteDialog = AlertDialog.Builder(this)
                .setCustomTitle(titleView)
                .setView(msgView)
                .setPositiveButton("Hapus") { _, _ ->
                    viewModel.deletePlantData(currentPlant.id)
                }
                .setNegativeButton("Batal", null)
                .create()

            deleteDialog.show()
            deleteDialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_forest)
            deleteDialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#EF9A9A"))
            deleteDialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.parseColor("#E0E0E0"))
        }

        binding.btnEditPlant.setOnClickListener {
            showEditDialog()
        }

        binding.btnBackDetail.setOnClickListener { finish() }
    }

    private fun showEditDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(56, 28, 56, 12)
        }

        val etName = EditText(this).apply {
            hint = "Nama Spesies"
            setText(currentPlant.namaSpesies)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#B9DFC3"))
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
        }

        val categories = arrayOf("Pohon Pelindung", "Tanaman Hias", "Apotek Hidup (TOGA)", "Pohon Buah")
        val spCategory = Spinner(this).apply {
            setBackgroundResource(R.drawable.bg_search_pill)
            setPopupBackgroundResource(R.drawable.bg_dialog_forest)
            setPadding(24, 16, 24, 16)
            adapter = object : ArrayAdapter<String>(this@DetailPlantActivity, android.R.layout.simple_spinner_dropdown_item, categories) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    return (super.getView(position, convertView, parent) as TextView).apply {
                        setTextColor(Color.WHITE)
                    }
                }

                override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                    return (super.getDropDownView(position, convertView, parent) as TextView).apply {
                        setTextColor(Color.WHITE)
                        setBackgroundColor(Color.TRANSPARENT)
                    }
                }
            }
            setSelection(categories.indexOf(currentPlant.kategori).coerceAtLeast(0))
        }

        val conditions = arrayOf("Sehat / Subur", "Perlu Perawatan", "Layu / Rusak")
        val spCondition = Spinner(this).apply {
            setBackgroundResource(R.drawable.bg_search_pill)
            setPopupBackgroundResource(R.drawable.bg_dialog_forest)
            setPadding(24, 16, 24, 16)
            adapter = object : ArrayAdapter<String>(this@DetailPlantActivity, android.R.layout.simple_spinner_dropdown_item, conditions) {
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    return (super.getView(position, convertView, parent) as TextView).apply {
                        setTextColor(Color.WHITE)
                    }
                }

                override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
                    return (super.getDropDownView(position, convertView, parent) as TextView).apply {
                        setTextColor(Color.WHITE)
                        setBackgroundColor(Color.TRANSPARENT)
                    }
                }
            }
            setSelection(conditions.indexOf(currentPlant.kondisi).coerceAtLeast(0))
        }

        val etDesc = EditText(this).apply {
            hint = "Deskripsi / Lokasi"
            setText(currentPlant.deskripsi)
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#B9DFC3"))
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
        }

        val lpSpace = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 28 }

        layout.addView(etName)
        layout.addView(spCategory, lpSpace)
        layout.addView(spCondition, lpSpace)
        layout.addView(etDesc, lpSpace)

        val editDialog = AlertDialog.Builder(this)
            .setCustomTitle(createForestDialogTitle(getString(R.string.title_edit_plant)))
            .setView(layout)
            .setPositiveButton("Simpan") { _, _ ->
                val updatedName = etName.text.toString().trim()
                if (updatedName.isEmpty()) {
                    Toast.makeText(this, "Nama spesies tidak boleh kosong", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val updatedPlant = currentPlant.copy(
                    namaSpesies = updatedName,
                    kategori = spCategory.selectedItem.toString(),
                    kondisi = spCondition.selectedItem.toString(),
                    deskripsi = etDesc.text.toString().trim()
                )
                currentPlant = updatedPlant
                viewModel.updatePlantData(updatedPlant, null)
            }
            .setNegativeButton("Batal", null)
            .create()

        editDialog.show()
        editDialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_forest)
        editDialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#81C784"))
        editDialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.parseColor("#E0E0E0"))
    }

    private fun createForestDialogTitle(titleText: String): TextView {
        return TextView(this).apply {
            text = titleText
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(56, 44, 56, 8)
        }
    }

    private fun observeViewModel() {
        viewModel.actionState.observe(this) { state ->
            when (state) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "Perubahan berhasil disimpan", Toast.LENGTH_SHORT).show()
                    displayPlantData(currentPlant)
                    finish()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    companion object {
        const val EXTRA_PLANT = "extra_plant"
    }
}