package com.example.uaspemrogrammanmobile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.uaspemrogrammanmobile.databinding.ActivityMainBinding
import com.example.uaspemrogrammanmobile.ui.home.HomeFragment
import com.example.uaspemrogrammanmobile.ui.map.MapFragment
import com.example.uaspemrogrammanmobile.ui.profile.ProfileFragment
import com.example.uaspemrogrammanmobile.utils.ImageUrlHelper
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNavigation.itemIconTintList = null
        updateProfileNavIcon()

        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
        }

        binding.bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> replaceFragment(HomeFragment())
                R.id.nav_map -> replaceFragment(MapFragment())
                R.id.nav_profile -> replaceFragment(ProfileFragment())
            }
            true
        }
    }

    fun updateProfileNavIcon() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val prefs = getSharedPreferences("geoflora_profile", Context.MODE_PRIVATE)
        val photoUrl = prefs.getString("photo_${user.uid}", null) ?: user.photoUrl?.toString()

        if (!photoUrl.isNullOrEmpty()) {
            val proxyUrl = ImageUrlHelper.toProxyUrl(photoUrl)
            Glide.with(this)
                .asBitmap()
                .load(proxyUrl)
                .circleCrop()
                .into(object : CustomTarget<Bitmap>(96, 96) {
                    override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                        binding.bottomNavigation.menu.findItem(R.id.nav_profile)?.icon =
                            BitmapDrawable(resources, resource)
                    }

                    override fun onLoadCleared(placeholder: Drawable?) {}
                })
        }
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}