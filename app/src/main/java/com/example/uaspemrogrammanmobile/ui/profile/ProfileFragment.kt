package com.example.uaspemrogrammanmobile.ui.profile

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.example.uaspemrogrammanmobile.MainActivity
import com.example.uaspemrogrammanmobile.R
import com.example.uaspemrogrammanmobile.data.repository.AuthRepository
import com.example.uaspemrogrammanmobile.databinding.FragmentProfileBinding
import com.example.uaspemrogrammanmobile.ui.home.PlantViewModel
import com.example.uaspemrogrammanmobile.utils.ImageUrlHelper
import com.example.uaspemrogrammanmobile.utils.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val authRepository = AuthRepository()
    private val viewModel: PlantViewModel by viewModels()

    private val pickProfileImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            binding.ivProfileAvatar.setPadding(0, 0, 0, 0)
            Glide.with(this)
                .load(uri)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .circleCrop()
                .into(binding.ivProfileAvatar)

            uploadAndSaveProfilePhoto(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadUserProfile()
        observeContributionStats()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        viewModel.fetchAllPlants()
    }

    private fun getSavedProfilePhotoUrl(): String? {
        val user = authRepository.getCurrentUser() ?: return null
        val prefs = requireContext().getSharedPreferences("geoflora_profile", Context.MODE_PRIVATE)
        return prefs.getString("photo_${user.uid}", null) ?: user.photoUrl?.toString()
    }

    private fun loadUserProfile() {
        val user = authRepository.getCurrentUser()
        binding.tvProfileName.text = user?.displayName?.takeIf { it.isNotBlank() } ?: "Mahasiswa Unimal"
        binding.tvProfileEmail.text = user?.email ?: "-"

        val finalPhotoUrl = getSavedProfilePhotoUrl()
        if (!finalPhotoUrl.isNullOrEmpty()) {
            val proxyUrl = ImageUrlHelper.toProxyUrl(finalPhotoUrl)
            binding.ivProfileAvatar.setPadding(0, 0, 0, 0)
            Glide.with(this)
                .load(proxyUrl)
                .circleCrop()
                .placeholder(R.drawable.user)
                .error(R.drawable.user)
                .into(binding.ivProfileAvatar)
        }
    }

    private fun observeContributionStats() {
        val currentUid = authRepository.getCurrentUser()?.uid
        viewModel.plantsState.observe(viewLifecycleOwner) { state ->
            if (state is Resource.Success) {
                val allPlants = state.data
                val myPlantsCount = allPlants.count { it.uploaderId == currentUid }
                binding.tvMyPlantCount.text = myPlantsCount.toString()
                binding.tvTotalPlantCount.text = allPlants.size.toString()
            }
        }
    }

    private fun setupListeners() {
        binding.ivProfileAvatar.setOnClickListener {
            showPhotoOptionsDialog()
        }

        binding.btnLogout.setOnClickListener {
            val titleView = TextView(requireContext()).apply {
                text = "Konfirmasi Keluar"
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(56, 44, 56, 12)
            }

            val msgView = TextView(requireContext()).apply {
                text = "Apakah Anda yakin ingin keluar dari akun ini?"
                setTextColor(Color.parseColor("#E8F5E9"))
                textSize = 14f
                setPadding(56, 16, 56, 12)
            }

            val dialog = AlertDialog.Builder(requireContext())
                .setCustomTitle(titleView)
                .setView(msgView)
                .setPositiveButton("Keluar") { _, _ ->
                    FirebaseAuth.getInstance().signOut()
                    val restartIntent = requireContext().packageManager
                        .getLaunchIntentForPackage(requireContext().packageName)
                    restartIntent?.let { intent ->
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        startActivity(intent)
                    }
                }
                .setNegativeButton("Batal", null)
                .create()

            dialog.show()
            dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_forest)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#EF9A9A"))
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.parseColor("#E0E0E0"))
        }
    }

    private fun showPhotoOptionsDialog() {
        val options = arrayOf("Lihat Foto Profil", "Ganti Foto Profil")

        val titleView = TextView(requireContext()).apply {
            text = "Foto Profil"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(56, 44, 56, 12)
        }

        val adapter = object : ArrayAdapter<String>(
            requireContext(),
            android.R.layout.simple_list_item_1,
            options
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                return (super.getView(position, convertView, parent) as TextView).apply {
                    setTextColor(Color.parseColor("#E8F5E9"))
                }
            }
        }

        val dialog = AlertDialog.Builder(requireContext())
            .setCustomTitle(titleView)
            .setAdapter(adapter) { _, which ->
                when (which) {
                    0 -> showFullPhotoPreview()
                    1 -> pickProfileImageLauncher.launch("image/*")
                }
            }
            .setNegativeButton("Batal", null)
            .create()

        dialog.show()
        dialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_forest)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(Color.parseColor("#A5D6A7"))
    }

    private fun showFullPhotoPreview() {
        val photoUrl = getSavedProfilePhotoUrl()
        val imageView = ImageView(requireContext()).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                750
            )
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(32, 32, 32, 16)
        }

        if (!photoUrl.isNullOrEmpty()) {
            val proxyUrl = ImageUrlHelper.toProxyUrl(photoUrl)
            Glide.with(this)
                .load(proxyUrl)
                .placeholder(R.drawable.user)
                .error(R.drawable.user)
                .into(imageView)
        } else {
            imageView.setImageResource(R.drawable.user)
        }

        val titleView = TextView(requireContext()).apply {
            text = binding.tvProfileName.text
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(56, 40, 56, 8)
        }

        val previewDialog = AlertDialog.Builder(requireContext())
            .setCustomTitle(titleView)
            .setView(imageView)
            .setPositiveButton("Tutup", null)
            .create()

        previewDialog.show()
        previewDialog.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_forest)
        previewDialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(Color.parseColor("#A5D6A7"))
    }

    private fun uploadAndSaveProfilePhoto(imageUri: Uri) {
        val appContext = requireContext().applicationContext
        val currentUser = FirebaseAuth.getInstance().currentUser
        Toast.makeText(appContext, "Mengunggah foto profil...", Toast.LENGTH_SHORT).show()

        Thread {
            try {
                val inputStream = appContext.contentResolver.openInputStream(imageUri)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                val scaled = Bitmap.createScaledBitmap(bitmap, 400, 400, true)
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, baos)
                val base64Image = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT)

                val imgbbApiKey = "e057d3b9be5faf259cab48f38a6b56cb"
                val url = URL("https://api.imgbb.com/1/upload")
                val postData = "key=$imgbbApiKey&image=" + URLEncoder.encode(base64Image, "UTF-8")

                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    outputStream.write(postData.toByteArray())
                }

                val responseText = conn.inputStream.bufferedReader().readText()
                val dataObj = JSONObject(responseText).getJSONObject("data")
                val imageUrl = dataObj.optString("display_url", dataObj.getString("url"))

                currentUser?.uid?.let { uid ->
                    appContext.getSharedPreferences("geoflora_profile", Context.MODE_PRIVATE)
                        .edit()
                        .putString("photo_$uid", imageUrl)
                        .apply()
                }

                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setPhotoUri(Uri.parse(imageUrl))
                    .build()

                currentUser?.updateProfile(profileUpdates)
                    ?.addOnSuccessListener {
                        activity?.runOnUiThread {
                            if (_binding != null) {
                                val proxyUrl = ImageUrlHelper.toProxyUrl(imageUrl)
                                binding.ivProfileAvatar.setPadding(0, 0, 0, 0)
                                Glide.with(this@ProfileFragment)
                                    .load(proxyUrl)
                                    .circleCrop()
                                    .into(binding.ivProfileAvatar)
                            }
                            (activity as? MainActivity)?.updateProfileNavIcon()
                            Toast.makeText(appContext, "Foto profil berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                        }
                    }
                    ?.addOnFailureListener { e ->
                        activity?.runOnUiThread {
                            Toast.makeText(appContext, "Gagal simpan ke akun: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                    }
            } catch (e: Exception) {
                activity?.runOnUiThread {
                    Toast.makeText(appContext, "Gagal mengunggah: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }.start()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}