package com.example.fera_lite.sikuda.anggota.verifikasi

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fera_lite.databinding.FragmentVerifikasiTabBinding
import com.example.fera_lite.sikuda.data.AksiAnggota
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

// [MATERI P11 - TABLAYOUT] Konten satu tab di Antrian Verifikasi.
// Status tab (Menunggu / Diterima / Ditolak) dikirim lewat arguments.
class VerifikasiTabFragment : Fragment() {

    companion object {
        private const val ARG_STATUS = "status"

        fun baru(status: String): VerifikasiTabFragment {
            val fragment = VerifikasiTabFragment()
            fragment.arguments = Bundle().apply { putString(ARG_STATUS, status) }
            return fragment
        }
    }

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private var _binding: FragmentVerifikasiTabBinding? = null
    private val binding get() = _binding!!

    // [MATERI P13 - ROOM] Variabel database & Adapter
    private lateinit var db: AppDatabase
    private lateinit var adapter: VerifikasiAdapter
    private val pengajuanList = mutableListOf<AnggotaEntity>()
    private var status = AnggotaEntity.STATUS_MENUNGGU

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVerifikasiTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        status = arguments?.getString(ARG_STATUS) ?: AnggotaEntity.STATUS_MENUNGGU

        db = AppDatabase.getInstance(requireContext())
        adapter = VerifikasiAdapter(
            pengajuanList,
            onTinjau = { anggota ->
                val intent = Intent(requireContext(), DetailVerifikasiActivity::class.java)
                intent.putExtra(DetailVerifikasiActivity.EXTRA_ID, anggota.id)
                startActivity(intent)
            },
            onTolak = { anggota ->
                DialogTolak.tampilkan(requireContext(), anggota.nama) { alasan ->
                    lifecycleScope.launch {
                        AksiAnggota.tolak(db, anggota, alasan)
                        fetchPengajuan()
                        (parentFragment as? VerifikasiFragment)?.muatStatistik()
                        if (_binding != null) {
                            Snackbar.make(binding.root, "Anggota ditolak!", Snackbar.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        )
        binding.rvVerifikasi.layoutManager = LinearLayoutManager(requireContext())
        binding.rvVerifikasi.adapter = adapter

        binding.txtKosong.text = when (status) {
            AnggotaEntity.STATUS_MENUNGGU -> "Tidak ada pengajuan yang menunggu verifikasi."
            AnggotaEntity.STATUS_AKTIF -> "Belum ada pengajuan yang diterima."
            else -> "Belum ada pengajuan yang ditolak."
        }
    }

    // [MATERI P13] Data dimuat ulang setiap tab tampil / kembali dari halaman detail
    override fun onResume() {
        super.onResume()
        fetchPengajuan()
    }

    private suspend fun ambilData(): List<AnggotaEntity> {
        val dao = db.anggotaDao()
        return when (status) {
            // Tab Diterima: pengajuan yang sudah menjadi anggota (aktif/pasif/keluar)
            AnggotaEntity.STATUS_AKTIF -> dao.getAnggotaResmi().sortedByDescending { it.tanggalVerifikasi }
            else -> dao.getByStatus(status)
        }
    }

    private fun fetchPengajuan() {
        lifecycleScope.launch {
            val data = ambilData()
            if (_binding == null) return@launch
            pengajuanList.clear()
            pengajuanList.addAll(data)
            adapter.notifyDataSetChanged()
            binding.txtKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
