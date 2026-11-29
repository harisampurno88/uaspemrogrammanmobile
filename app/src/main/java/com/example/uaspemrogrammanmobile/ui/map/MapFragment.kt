package com.example.uaspemrogrammanmobile.ui.map

import android.content.Intent
import android.os.Bundle
import android.preference.PreferenceManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.example.uaspemrogrammanmobile.data.model.Plant
import com.example.uaspemrogrammanmobile.databinding.FragmentMapBinding
import com.example.uaspemrogrammanmobile.ui.detail.DetailPlantActivity
import com.example.uaspemrogrammanmobile.ui.home.PlantViewModel
import com.example.uaspemrogrammanmobile.utils.Resource
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import kotlin.math.roundToInt

class MapFragment : Fragment() {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!

    private val viewModel: PlantViewModel by viewModels()

    // Koordinat default Kampus Bukit Indah Unimal
    private val defaultCampusPoint = GeoPoint(5.2014, 97.0637)

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext().applicationContext
        Configuration.getInstance().userAgentValue = "GeoFloraUnimal/1.0 (Android)"
        Configuration.getInstance().load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx))

        _binding = FragmentMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupMap()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
        viewModel.fetchAllPlants()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    private fun setupMap() {
        val osmHotSource = XYTileSource(
            "OSM-HOT",
            1, 19, 256, ".png",
            arrayOf(
                "https://a.tile.openstreetmap.fr/hot/",
                "https://b.tile.openstreetmap.fr/hot/",
                "https://c.tile.openstreetmap.fr/hot/"
            )
        )

        binding.mapView.apply {
            setTileSource(osmHotSource)
            setMultiTouchControls(true)
            controller.setZoom(16.5)
            controller.setCenter(defaultCampusPoint)
        }
    }

    private fun setupListeners() {
        binding.fabCenterCampus.setOnClickListener {
            binding.mapView.controller.animateTo(defaultCampusPoint)
            binding.mapView.controller.setZoom(16.5)
        }
    }

    private fun observeViewModel() {
        viewModel.plantsState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.progressBarMap.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBarMap.visibility = View.GONE
                    renderPlantMarkers(state.data)
                }
                is Resource.Error -> {
                    binding.progressBarMap.visibility = View.GONE
                    binding.tvMapSummary.text = state.message
                }
            }
        }
    }

    private fun renderPlantMarkers(plants: List<Plant>) {
        binding.mapView.overlays.clear()

        if (plants.isEmpty()) {
            binding.tvMapSummary.text = "Belum ada titik pohon yang dipetakan."
            binding.mapView.invalidate()
            return
        }

        binding.tvMapSummary.text = "Total ${plants.size} pohon terpetakan (Ketuk pin untuk detail)"

        // Kelompokkan koordinat berdekatan (~11 meter) agar pin tidak saling menimpa
        val groupedPlants = plants.groupBy { plant ->
            val latKey = (plant.latitude * 10000).roundToInt()
            val lngKey = (plant.longitude * 10000).roundToInt()
            "$latKey,$lngKey"
        }

        var lastPoint: GeoPoint? = null

        for ((_, cluster) in groupedPlants) {
            val primaryPlant = cluster.first()
            val point = GeoPoint(primaryPlant.latitude, primaryPlant.longitude)
            lastPoint = point

            val marker = Marker(binding.mapView).apply {
                position = point
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon?.setTint(android.graphics.Color.parseColor("#1B5E20"))

                if (cluster.size > 1) {
                    val speciesList = cluster.joinToString(", ") { it.namaSpesies }
                    title = "${cluster.size} Pohon di Titik Ini"
                    snippet = "$speciesList\n(Ketuk jendela ini untuk memilih pohon)"
                } else {
                    title = primaryPlant.namaSpesies
                    snippet = "${primaryPlant.kategori} • ${primaryPlant.kondisi}\n(Ketuk jendela ini untuk buka detail)"
                }

                setOnMarkerClickListener { m, mapView ->
                    if (m.isInfoWindowShown) {
                        if (cluster.size == 1) {
                            openPlantDetail(primaryPlant)
                        } else {
                            showClusterSelectionDialog(cluster)
                        }
                    } else {
                        m.showInfoWindow()
                        mapView.controller.animateTo(m.position)
                    }
                    true
                }
            }

            binding.mapView.overlays.add(marker)
        }

        lastPoint?.let {
            binding.mapView.controller.animateTo(it)
        }
        binding.mapView.invalidate()
    }

    // Dialog daftar pohon jika terdapat lebih dari 1 pohon pada koordinat yang sama
    private fun showClusterSelectionDialog(cluster: List<Plant>) {
        val itemLabels = cluster.mapIndexed { index, plant ->
            "${index + 1}. ${plant.namaSpesies} (${plant.kategori})"
        }.toTypedArray()

        val titleView = android.widget.TextView(requireContext()).apply {
            text = "Pilih Pohon di Lokasi Ini (${cluster.size})"
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(android.graphics.Color.WHITE)
            setPadding(56, 44, 56, 12)
        }

        val listAdapter = object : android.widget.ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_list_item_1,
            itemLabels
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                return (super.getView(position, convertView, parent) as android.widget.TextView).apply {
                    setTextColor(android.graphics.Color.parseColor("#E8F5E9"))
                }
            }
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setCustomTitle(titleView)
            .setAdapter(listAdapter) { _, which ->
                openPlantDetail(cluster[which])
            }
            .setNegativeButton("Tutup", null)
            .create()

        dialog.show()
        dialog.window?.setBackgroundDrawableResource(com.example.uaspemrogrammanmobile.R.drawable.bg_dialog_forest)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(android.graphics.Color.parseColor("#A5D6A7"))
    }

    private fun openPlantDetail(plant: Plant) {
        val intent = Intent(requireContext(), DetailPlantActivity::class.java)
        intent.putExtra(DetailPlantActivity.EXTRA_PLANT, plant)
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}