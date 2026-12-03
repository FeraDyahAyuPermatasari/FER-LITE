package com.example.fera_lite.sikuda.anggota.simpanan

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fera_lite.R
import com.example.fera_lite.databinding.ActivityRiwayatSimpananBinding
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.SimpananEntity
import com.example.fera_lite.sikuda.util.Format
import kotlinx.coroutines.launch

// Riwayat Simpanan satu anggota (SKPL UC05)
// Menampilkan saldo dan seluruh transaksi; klik transaksi untuk mengedit.
class RiwayatSimpananActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "anggotaId"
    }

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private lateinit var binding: ActivityRiwayatSimpananBinding
    private lateinit var db: AppDatabase
    private lateinit var adapter: TransaksiAdapter
    private val transaksiList = mutableListOf<SimpananEntity>()
    private var idAnggota = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiwayatSimpananBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // [MATERI P5 - TOOLBAR]
        setSupportActionBar(binding.header.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.header.txtSubjudul.text = "Riwayat Simpanan"
        binding.header.imgFoto.setImageResource(R.drawable.foto_sawit_udara)
        binding.header.btnKembali.setOnClickListener { finish() }

        idAnggota = intent.getIntExtra(EXTRA_ID, -1)
        db = AppDatabase.getInstance(this)

        // [MATERI P11 - RECYCLERVIEW] klik transaksi -> form edit
        adapter = TransaksiAdapter(transaksiList) { transaksi ->
            val intent = Intent(this, FormSimpananActivity::class.java)
            intent.putExtra(FormSimpananActivity.EXTRA_SIMPANAN_ID, transaksi.id)
            startActivity(intent)
        }
        binding.rvTransaksi.layoutManager = LinearLayoutManager(this)
        binding.rvTransaksi.adapter = adapter

        binding.fabTambah.setOnClickListener {
            val intent = Intent(this, FormSimpananActivity::class.java)
            intent.putExtra(FormSimpananActivity.EXTRA_ANGGOTA_ID, idAnggota)
            startActivity(intent)
        }
    }

    // [MATERI P13] onResume -> data terbaru setelah form ditutup
    override fun onResume() {
        super.onResume()
        fetchTransaksi()
    }

    private fun fetchTransaksi() {
        lifecycleScope.launch {
            val anggota = db.anggotaDao().getById(idAnggota)
            if (anggota == null) {
                finish()
                return@launch
            }
            val dao = db.simpananDao()
            val pokok = dao.totalJenisAnggota(idAnggota, SimpananEntity.JENIS_POKOK) ?: 0L
            val wajib = dao.totalJenisAnggota(idAnggota, SimpananEntity.JENIS_WAJIB) ?: 0L
            val ambil = dao.totalJenisAnggota(idAnggota, SimpananEntity.JENIS_PENGAMBILAN) ?: 0L
            val data = dao.getByAnggota(idAnggota)

            binding.header.txtJudul.text = anggota.nama
            binding.txtSaldo.text = Format.rupiah(pokok + wajib - ambil)
            binding.txtRincian.text = "Pokok ${Format.rupiah(pokok)} · Wajib ${Format.rupiah(wajib)} · Diambil ${Format.rupiah(ambil)}"

            transaksiList.clear()
            transaksiList.addAll(data)
            adapter.notifyDataSetChanged()
            binding.txtKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}
