package com.example.fera_lite.sikuda.keuangan.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityDashboardKeuanganBinding
import com.example.fera_lite.sikuda.guest.beranda.MainActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class DashboardKeuanganActivity : AppCompatActivity() {

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityDashboardKeuanganBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardKeuanganBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Data dari LoginActivity (putExtra)
        val nama = intent.getStringExtra("nama") ?: "Admin"

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = getString(R.string.judul_dash_keuangan)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        binding.txtSapaan.text = getString(R.string.sapaan, nama)

        // Menu cepat
        binding.menuKasHarian.setOnClickListener { fiturSegera("Kas Harian") }
        binding.menuPembelian.setOnClickListener { fiturSegera("Pembelian") }
        binding.menuPenjualanTbs.setOnClickListener { fiturSegera("Penjualan TBS") }
        binding.menuPenyaluran.setOnClickListener { fiturSegera("Penyaluran Dana") }

        binding.btnLogout.setOnClickListener {
            tampilkanDialogLogout()
        }
    }

    // Menu logout di Toolbar
    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_dashboard, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }

            R.id.action_logout -> {
                tampilkanDialogLogout()
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    // AlertDialog konfirmasi logout
    private fun tampilkanDialogLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.konfirmasi))
            .setMessage(getString(R.string.logout_pesan))
            .setPositiveButton(getString(R.string.ya_keluar)) { dialog, _ ->
                dialog.dismiss()
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton(getString(R.string.batal)) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }

    private fun fiturSegera(namaFitur: String) {
        Snackbar.make(binding.root, getString(R.string.fitur_segera, namaFitur), Snackbar.LENGTH_SHORT).show()
    }
}
