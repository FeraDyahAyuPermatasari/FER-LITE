package com.example.fera_lite.sikuda.anggota.pendaftaran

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
import com.example.fera_lite.databinding.FragmentPendaftaranBinding
import com.example.fera_lite.sikuda.anggota.BaseActivity
import com.example.fera_lite.sikuda.anggota.data.AnggotaAdapter
import com.example.fera_lite.sikuda.anggota.verifikasi.DetailVerifikasiActivity
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import kotlinx.coroutines.launch

// [MATERI P7 - FRAGMENT] A2 · Pendaftaran Anggota (menu Daftar)
// Menampilkan semua pengajuan pendaftaran dari Room, bisa dicari (nama/NIK)
// dan difilter berdasarkan status menggunakan ChipGroup.
class PendaftaranFragment : Fragment() {

    // [MATERI P3 - VIEWBINDING] & [MATERI P7] Langkah 5: definisikan binding di fragment
    private var _binding: FragmentPendaftaranBinding? = null
    private val binding get() = _binding!!

    // [MATERI P13 - ROOM] Variabel database & Adapter
    private lateinit var db: AppDatabase
    private lateinit var adapter: AnggotaAdapter
    private val semuaData = mutableListOf<AnggotaEntity>()   // data asli dari database
    private val dataTampil = mutableListOf<AnggotaEntity>()  // data setelah dicari/difilter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPendaftaranBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // [MATERI P7] Langkah 6: Toolbar di setiap fragment
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.header.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Pendaftaran Anggota"
            setDisplayShowTitleEnabled(false) // judul memakai TextView custom sesuai Figma
        }
        binding.header.txtJudul.text = "Pendaftaran Anggota"
        binding.header.imgFoto.setImageResource(R.drawable.foto_kebun_sawit)
        binding.header.wadahCari.visibility = View.VISIBLE
        binding.header.inputCari.hint = "Cari nama / NIK pendaftar..."

        // Tombol back di header -> kembali ke menu Beranda
        binding.header.btnKembali.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.beranda)
        }

        // [MATERI P11 - RECYCLERVIEW] Adapter + LayoutManager
        db = AppDatabase.getInstance(requireContext())
        adapter = AnggotaAdapter(
            dataTampil,
            teksTanggal = { Format.tanggalPendek(it.tanggalDaftar) }
        ) { anggota ->
            // Klik item -> detail pengajuan (lihat berkas, terima/tolak, edit)
            val intent = Intent(requireContext(), DetailVerifikasiActivity::class.java)
            intent.putExtra(DetailVerifikasiActivity.EXTRA_ID, anggota.id)
            startActivity(intent)
        }
        binding.rvPendaftaran.layoutManager = LinearLayoutManager(requireContext())
        binding.rvPendaftaran.adapter = adapter

        // [MATERI P10 - CHIP] filter berubah -> tampilkan ulang daftar
        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, _ -> terapkanFilter() }
        // Pencarian langsung saat mengetik
        binding.header.inputCari.doAfterTextChanged { terapkanFilter() }

        // Tombol "Daftar Anggota" -> Form Pendaftaran (A3)
        binding.fabDaftar.setOnClickListener {
            startActivity(Intent(requireContext(), FormPendaftaranActivity::class.java))
        }
    }

    // [MATERI P13] Ambil ulang data setiap kali halaman tampil (misal setelah form disimpan)
    override fun onResume() {
        super.onResume()
        fetchPendaftaran()
    }

    private fun fetchPendaftaran() {
        lifecycleScope.launch {
            val data = db.anggotaDao().getAll() // pemanggilan query
            if (_binding == null) return@launch
            semuaData.clear()
            semuaData.addAll(data)

            val menunggu = data.count { it.status == AnggotaEntity.STATUS_MENUNGGU }
            binding.chipMenunggu.text = "Menunggu · $menunggu"
            terapkanFilter()
        }
    }

    private fun terapkanFilter() {
        if (_binding == null) return
        val kataCari = binding.header.inputCari.text.toString().trim().lowercase()
        val hasil = semuaData.filter { a ->
            val cocokStatus = when (binding.chipGroupStatus.checkedChipId) {
                R.id.chipMenunggu -> a.status == AnggotaEntity.STATUS_MENUNGGU
                R.id.chipDiterima -> a.status == AnggotaEntity.STATUS_AKTIF ||
                        a.status == AnggotaEntity.STATUS_PASIF || a.status == AnggotaEntity.STATUS_KELUAR
                R.id.chipDitolak -> a.status == AnggotaEntity.STATUS_DITOLAK
                else -> true
            }
            val cocokCari = kataCari.isEmpty() || a.nama.lowercase().contains(kataCari) || a.nik.contains(kataCari)
            cocokStatus && cocokCari
        }
        dataTampil.clear()
        dataTampil.addAll(hasil)
        adapter.notifyDataSetChanged()
        binding.txtKosong.visibility = if (hasil.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
