package com.example.fera_lite.sikuda.auth.onboarding

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.example.fera_lite.databinding.ActivityOnboardingBinding
import com.example.fera_lite.sikuda.guest.beranda.MainActivity

// [MATERI P11 - ONBOARD SCREEN] Langkah 3: Activity berisi ViewPager2 + DotsIndicator.
// Tampil otomatis saat aplikasi pertama kali dibuka, dan bisa dibuka lagi dari Pengaturan.
class OnboardingActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_DARI_PENGATURAN = "dariPengaturan"
        const val PREF_APLIKASI = "app_pref"          // tidak ikut terhapus saat logout
        const val KEY_SUDAH_ONBOARDING = "sudahOnboarding"
    }

    // [MATERI P3 - VIEWBINDING]
    private lateinit var binding: ActivityOnboardingBinding
    private var dariPengaturan = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dariPengaturan = intent.getBooleanExtra(EXTRA_DARI_PENGATURAN, false)

        // Setup ViewPager2 dengan adapter
        val fragmentsList = listOf(Onboarding1Fragment(), Onboarding2Fragment(), Onboarding3Fragment())
        val adapter = OnboardingAdapter(this, fragmentsList)
        binding.onboardingViewPager.adapter = adapter

        // [MATERI P11 - DOTSINDICATOR] Hubungkan DotsIndicator dengan ViewPager2
        binding.dotIndicator.attachTo(binding.onboardingViewPager)

        // Tulisan tombol berubah menjadi "Mulai" pada halaman terakhir
        binding.onboardingViewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                binding.btnLanjut.text = if (position == fragmentsList.size - 1) "Mulai Sekarang" else "Lanjut"
            }
        })

        binding.btnLanjut.setOnClickListener {
            val posisi = binding.onboardingViewPager.currentItem
            if (posisi < fragmentsList.size - 1) {
                binding.onboardingViewPager.currentItem = posisi + 1
            } else {
                selesai()
            }
        }
        binding.btnLewati.setOnClickListener { selesai() }
    }

    private fun selesai() {
        // [MATERI P6 - SHAREDPREFERENCES] tandai onboarding sudah pernah dilihat
        getSharedPreferences(PREF_APLIKASI, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_SUDAH_ONBOARDING, true)
            .apply()

        if (!dariPengaturan) {
            startActivity(Intent(this, MainActivity::class.java))
        }
        finish()
    }
}
