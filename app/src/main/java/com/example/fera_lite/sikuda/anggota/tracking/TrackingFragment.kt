package com.example.fera_lite.sikuda.anggota.tracking

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fera_lite.R
import com.example.fera_lite.databinding.FragmentTrackingBinding
import com.example.fera_lite.sikuda.anggota.BaseActivity
import com.example.fera_lite.sikuda.anggota.data.DataAnggotaFragment
import com.example.fera_lite.sikuda.anggota.detail.DetailAnggotaActivity
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

// [MATERI P7 - FRAGMENT] A8 · Tracking Aktivitas (sub-halaman menu Anggota)
// Untuk setiap anggota aktif dihitung total TBS (kg), transaksi terakhir,
// lalu dievaluasi: Aktif / Pasif (3 bulan tidak transaksi) / Belum ada transaksi.
class TrackingFragment : Fragment() {

    // [MATERI P3 - VIEWBINDING] & [MATERI P7] Langkah 5: definisikan binding di fragment
    private var _binding: FragmentTrackingBinding? = null
    private val binding get() = _binding!!

    // [MATERI P13 - ROOM] Variabel database & Adapter
    private lateinit var db: AppDatabase
    private lateinit var adapter: TrackingAdapter
    private val semuaData = mutableListOf<TrackingModel>()
    private val dataTampil = mutableListOf<TrackingModel>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTrackingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // [MATERI P7] Langkah 6: Toolbar di setiap fragment
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.header.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Tracking Aktivitas"
            setDisplayShowTitleEnabled(false) // judul memakai TextView custom sesuai Figma
        }
        binding.header.txtSubjudul.text = "Evaluasi keaktifan anggota"
        binding.header.txtJudul.text = "Tracking Aktivitas"
        binding.header.imgFoto.setImageResource(R.drawable.foto_kebun_sawit)
        binding.header.wadahCari.visibility = View.VISIBLE
        binding.header.inputCari.hint = "Cari nama anggota..."

        // Tombol back di header -> kembali ke Data Anggota
        binding.header.btnKembali.setOnClickListener {
            (requireActivity() as BaseActivity).replaceFragment(DataAnggotaFragment())
        }

        db = AppDatabase.getInstance(requireContext())
        adapter = TrackingAdapter(dataTampil) { item -> tampilkanDetail(item) }
        binding.rvTracking.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTracking.adapter = adapter

        binding.chipGroupEvaluasi.setOnCheckedStateChangeListener { _, _ -> terapkanFilter() }
        binding.header.inputCari.doAfterTextChanged { terapkanFilter() }
    }

    override fun onResume() {
        super.onResume()
        fetchTracking()
    }

    private fun fetchTracking() {
        lifecycleScope.launch {
            val tbsDao = db.penjualanTbsDao()
            val data = db.anggotaDao().getByStatus(AnggotaEntity.STATUS_AKTIF).map { a ->
                val terakhir = tbsDao.transaksiTerakhir(a.id)
                TrackingModel(
                    anggota = a,
                    totalKg = tbsDao.totalBerat(a.id) ?: 0.0,
                    jumlahTransaksi = tbsDao.jumlahTransaksi(a.id),
                    transaksiTerakhir = terakhir,
                    evaluasi = AksiAnggota.evaluasiKeaktifan(terakhir)
                )
            }.sortedByDescending { it.totalKg }
            if (_binding == null) return@launch

            semuaData.clear()
            semuaData.addAll(data)

            val aktif = data.count { it.evaluasi == AksiAnggota.EVAL_AKTIF }
            val persen = if (data.isEmpty()) 0 else aktif * 100 / data.size
            binding.txtPersenAktif.text = "$persen%"
            binding.txtPerluPerhatian.text = (data.size - aktif).toString()
            terapkanFilter()
        }
    }

    private fun terapkanFilter() {
        if (_binding == null) return
        val kataCari = binding.header.inputCari.text.toString().trim().lowercase()
        val hasil = semuaData.filter { item ->
            val cocokEvaluasi = when (binding.chipGroupEvaluasi.checkedChipId) {
                R.id.chipAktif -> item.evaluasi == AksiAnggota.EVAL_AKTIF
                R.id.chipPasif -> item.evaluasi == AksiAnggota.EVAL_PASIF
                R.id.chipBelum -> item.evaluasi == AksiAnggota.EVAL_BELUM
                else -> true
            }
            cocokEvaluasi && (kataCari.isEmpty() || item.anggota.nama.lowercase().contains(kataCari))
        }
        dataTampil.clear()
        dataTampil.addAll(hasil)
        adapter.notifyDataSetChanged()
        binding.txtKosong.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    // [MATERI P4 - ALERTDIALOG] detail jumlah transaksi penjualan TBS anggota
    private fun tampilkanDetail(item: TrackingModel) {
        val terakhir = item.transaksiTerakhir?.let { Format.tanggalPendek(it) } ?: "-"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(item.anggota.nama)
            .setMessage(
                "Status evaluasi: ${item.evaluasi}\n\n" +
                        "Jumlah transaksi TBS: ${item.jumlahTransaksi} kali\n" +
                        "Total berat TBS: ${Format.kg(item.totalKg)}\n" +
                        "Transaksi terakhir: $terakhir"
            )
            .setNegativeButton("Tutup") { dialog, _ -> dialog.dismiss() }
            .setPositiveButton("Lihat anggota") { dialog, _ ->
                dialog.dismiss()
                val intent = Intent(requireContext(), DetailAnggotaActivity::class.java)
                intent.putExtra(DetailAnggotaActivity.EXTRA_ID, item.anggota.id)
                startActivity(intent)
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
