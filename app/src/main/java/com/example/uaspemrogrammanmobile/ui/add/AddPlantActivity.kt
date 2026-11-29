package com.example.uaspemrogrammanmobile.ui.add

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.uaspemrogrammanmobile.R
import com.example.uaspemrogrammanmobile.data.model.Plant
import com.example.uaspemrogrammanmobile.data.repository.AuthRepository
import com.example.uaspemrogrammanmobile.databinding.ActivityAddPlantBinding
import com.example.uaspemrogrammanmobile.ui.home.PlantViewModel
import com.example.uaspemrogrammanmobile.utils.Resource
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.io.File
import java.io.FileOutputStream

class AddPlantActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddPlantBinding
    private val viewModel: PlantViewModel by viewModels()
    private val authRepository = AuthRepository()

    private var currentPhotoFile: File? = null
    private var currentPhotoUri: Uri? = null

    private var currentLat: Double = 5.2014
    private var currentLng: Double = 97.0637

    private val categories = arrayOf("Pohon Pelindung", "Tanaman Hias", "Apotek Hidup (TOGA)", "Pohon Buah")
    private val conditions = arrayOf("Sehat / Subur", "Perlu Perawatan", "Layu / Rusak")

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (locationGranted) {
            fetchCurrentLocation()
        } else {
            binding.tvGpsStatus.text = "Izin lokasi ditolak. Menggunakan titik default Kampus Unimal."
        }
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && currentPhotoFile != null) {
            val compressed = compressImageFile(currentPhotoFile!!)
            currentPhotoFile = compressed

            // [DITAMBAHKAN] Hapus padding & tint ikon kamera agar foto asli tampil penuh
            binding.ivPreviewPlant.setPadding(0, 0, 0, 0)
            binding.ivPreviewPlant.imageTintList = null
            binding.ivPreviewPlant.scaleType = ImageView.ScaleType.CENTER_CROP
            binding.ivPreviewPlant.setImageURI(Uri.fromFile(compressed))
        } else {
            currentPhotoFile = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddPlantBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSpinners()
        checkAndRequestPermissions()
        setupListeners()
        observeViewModel()
    }

    private fun setupSpinners() {
        val categoryAdapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, categories) {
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
        binding.spinnerCategory.apply {
            adapter = categoryAdapter
            setPopupBackgroundResource(R.drawable.bg_dialog_forest)
        }

        val conditionAdapter = object : ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, conditions) {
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
        binding.spinnerCondition.apply {
            adapter = conditionAdapter
            setPopupBackgroundResource(R.drawable.bg_dialog_forest)
        }
    }

    private fun checkAndRequestPermissions() {
        val neededPermissions = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            neededPermissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            neededPermissions.add(Manifest.permission.CAMERA)
        }

        if (neededPermissions.isNotEmpty()) {
            requestPermissionsLauncher.launch(neededPermissions.toTypedArray())
        } else {
            fetchCurrentLocation()
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchCurrentLocation() {
        binding.tvGpsStatus.text = getString(R.string.status_getting_gps)
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    currentLat = location.latitude
                    currentLng = location.longitude
                    binding.tvGpsStatus.text = getString(R.string.status_gps_ready, currentLat, currentLng)
                } else {
                    binding.tvGpsStatus.text = "GPS belum terkunci (indoor). Menggunakan titik default kampus."
                }
            }
            .addOnFailureListener {
                binding.tvGpsStatus.text = "Gagal membaca GPS. Menggunakan titik default kampus."
            }
    }

    private fun setupListeners() {
        // [DITAMBAHKAN] Tombol kembali di pojok kiri atas
        binding.btnBackAdd.setOnClickListener {
            finish()
        }

        binding.btnTakePhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                openCamera()
            } else {
                Toast.makeText(this, "Izin kamera belum diberikan", Toast.LENGTH_SHORT).show()
                requestPermissionsLauncher.launch(arrayOf(Manifest.permission.CAMERA))
            }
        }

        binding.btnSavePlant.setOnClickListener {
            val speciesName = binding.etSpeciesName.text.toString().trim()
            val description = binding.etDescription.text.toString().trim()

            if (speciesName.isEmpty()) {
                binding.tilSpeciesName.error = "Nama spesies pohon wajib diisi"
                return@setOnClickListener
            }
            binding.tilSpeciesName.error = null

            val user = authRepository.getCurrentUser()
            val newPlant = Plant(
                namaSpesies = speciesName,
                kategori = binding.spinnerCategory.selectedItem.toString(),
                kondisi = binding.spinnerCondition.selectedItem.toString(),
                deskripsi = description.ifEmpty { "Tidak ada catatan tambahan." },
                latitude = currentLat,
                longitude = currentLng,
                uploaderId = user?.uid ?: "",
                uploaderName = user?.displayName ?: "Mahasiswa Unimal"
            )

            viewModel.savePlantWithPhoto(newPlant, currentPhotoFile)
        }
    }

    private fun openCamera() {
        val tempFile = File.createTempFile("plant_${System.currentTimeMillis()}", ".jpg", cacheDir)
        currentPhotoFile = tempFile
        val uri = FileProvider.getUriForFile(this, "${applicationContext.packageName}.fileprovider", tempFile)
        currentPhotoUri = uri
        takePictureLauncher.launch(uri)
    }

    private fun compressImageFile(file: File): File {
        val bitmap = BitmapFactory.decodeFile(file.path)
        val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 800, (bitmap.height * (800.0 / bitmap.width)).toInt(), true)
        val compressedFile = File(cacheDir, "compressed_${file.name}")
        FileOutputStream(compressedFile).use { out ->
            scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, out)
        }
        return compressedFile
    }

    private fun observeViewModel() {
        viewModel.actionState.observe(this) { state ->
            when (state) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSavePlant.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "Data pohon berhasil disimpan!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSavePlant.isEnabled = true
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}