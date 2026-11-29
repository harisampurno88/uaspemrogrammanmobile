package com.example.uaspemrogrammanmobile.ui.home

import android.content.Intent
import android.graphics.Color // [DIUBAH] Import untuk warna teks search
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText // [DIUBAH] Import untuk EditText di dalam SearchView
import android.widget.TextView // [DIUBAH] Import untuk warna teks Spinner
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager // [DIUBAH] Diganti dari LinearLayoutManager ke GridLayoutManager
import com.example.uaspemrogrammanmobile.R
import com.example.uaspemrogrammanmobile.data.model.Plant
import com.example.uaspemrogrammanmobile.databinding.FragmentHomeBinding
import com.example.uaspemrogrammanmobile.ui.add.AddPlantActivity
import com.example.uaspemrogrammanmobile.ui.detail.DetailPlantActivity
import com.example.uaspemrogrammanmobile.utils.Resource

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PlantViewModel by viewModels()
    private lateinit var plantAdapter: PlantAdapter

    private var allPlants: List<Plant> = emptyList()
    private var currentQuery: String = ""
    private var selectedCategory: String = "Semua Kategori"

    private val filterCategories = arrayOf(
        "Semua Kategori",
        "Pohon Pelindung",
        "Tanaman Hias",
        "Apotek Hidup (TOGA)",
        "Pohon Buah"
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchAndFilter()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        viewModel.fetchAllPlants()
    }

    private fun setupRecyclerView() {
        plantAdapter = PlantAdapter { selectedPlant ->
            val intent = Intent(requireContext(), DetailPlantActivity::class.java)
            intent.putExtra(DetailPlantActivity.EXTRA_PLANT, selectedPlant)
            startActivity(intent)
        }
        binding.rvPlants.apply {
            // [DIUBAH] Ubah menjadi 2 kolom sejajar (Grid) agar mirip referensi
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = plantAdapter
        }
    }

    private fun setupSearchAndFilter() {
        // [DIUBAH] Ubah warna teks SearchView menjadi putih agar jelas di latar hijau gelap
        val searchEditText = binding.searchViewPlant.findViewById<EditText>(androidx.appcompat.R.id.search_src_text)
        // Ubah warna ikon kaca pembesar & tombol silang (X) menjadi putih
        val searchIcon = binding.searchViewPlant.findViewById<android.widget.ImageView>(androidx.appcompat.R.id.search_mag_icon)
        searchIcon.setColorFilter(Color.WHITE)

        val closeIcon = binding.searchViewPlant.findViewById<android.widget.ImageView>(androidx.appcompat.R.id.search_close_btn)
        closeIcon.setColorFilter(Color.WHITE)
        searchEditText.setTextColor(Color.WHITE)
        searchEditText.setHintTextColor(Color.parseColor("#B9DFC3"))

        binding.spinnerFilterCategory.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            filterCategories
        )

        binding.spinnerFilterCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // [DIUBAH] Pastikan teks pilihan Spinner berwarna putih
                (view as? TextView)?.setTextColor(Color.WHITE)
                selectedCategory = filterCategories[position]
                applyFilters()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.searchViewPlant.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                currentQuery = query.orEmpty().trim()
                applyFilters()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                currentQuery = newText.orEmpty().trim()
                applyFilters()
                return true
            }
        })
    }

    private fun setupListeners() {
        binding.fabAddPlant.setOnClickListener {
            startActivity(Intent(requireContext(), AddPlantActivity::class.java))
        }
    }

    private fun observeViewModel() {
        viewModel.plantsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.tvEmptyState.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    allPlants = state.data
                    applyFilters()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.tvEmptyState.visibility = View.VISIBLE
                    binding.tvEmptyState.text = state.message
                }
            }
        }
    }

    private fun applyFilters() {
        val filtered = allPlants.filter { plant ->
            val matchQuery = plant.namaSpesies.contains(currentQuery, ignoreCase = true) ||
                    plant.deskripsi.contains(currentQuery, ignoreCase = true)
            val matchCategory = selectedCategory == "Semua Kategori" ||
                    plant.kategori.equals(selectedCategory, ignoreCase = true)
            matchQuery && matchCategory
        }

        // [DIUBAH] Tampilkan jumlah spesies yang ditemukan pada teks besar kiri atas
        binding.tvResultCount.text = "Ditemukan\n${filtered.size} Spesies"

        plantAdapter.submitList(filtered)

        if (filtered.isEmpty()) {
            binding.tvEmptyState.visibility = View.VISIBLE
            binding.tvEmptyState.text = if (allPlants.isEmpty()) {
                getString(R.string.empty_plant_list)
            } else {
                "Data pohon tidak ditemukan."
            }
        } else {
            binding.tvEmptyState.visibility = View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}