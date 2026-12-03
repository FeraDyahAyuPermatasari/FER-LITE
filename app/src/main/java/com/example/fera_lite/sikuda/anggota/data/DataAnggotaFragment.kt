package com.example.fera_lite.sikuda.anggota.data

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
import com.example.fera_lite.databinding.FragmentDataAnggotaBinding
import com.example.fera_lite.sikuda.anggota.BaseActivity
import com.example.fera_lite.sikuda.anggota.detail.DetailAnggotaActivity
import com.example.fera_lite.sikuda.anggota.laporan.LaporanAnggotaActivity
import com.example.fera_lite.sikuda.anggota.pendaftaran.FormPendaftaranActivity
import com.example.fera_lite.sikuda.anggota.tracking.TrackingFragment
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import kotlinx.coroutines.launch

// [MATERI P7 - FRAGMENT] A6 · Data Anggota (menu Anggota)
// Daftar anggota resmi (aktif/pasif/keluar) dengan pencarian dan filter ChipGroup.
// Klik anggota -> Detail Anggota (edit, ubah status, hapus, riwayat simpanan).
class DataAnggotaFragment : Fragment() {

    // [MATERI P3 - VIEWBINDING] & [MATERI P7] Langkah 5: definisikan binding di fragment
    private var _binding: FragmentDataAnggotaBinding? = null
    private val binding get() = _binding!!

    // [MATERI P13 - ROOM] Variabel database & Adapter
    private lateinit var db: AppDatabase
    private lateinit var adapter: AnggotaAdapter
    private val semuaData = mutableListOf<AnggotaEntity>()
    private val dataTampil = mutableListOf<AnggotaEntity>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDataAnggotaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // [MATERI P7] Langkah 6: Toolbar di setiap fragment
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.header.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Data Anggota"
            setDisplayShowTitleEnabled(false) // judul memakai TextView custom sesuai Figma
        }
        binding.header.txtJudul.text = "Data Anggota"
        binding.header.imgFoto.setImageResource(R.drawable.foto_jalan_sawit)
        binding.header.wadahCari.visibility = View.VISIBLE
        binding.header.inputCari.hint = "Cari nama, NIK, atau no. HP..."

        // Tombol unduh di header -> Laporan Data Anggota (PDF)
        binding.header.btnAksi.visibility = View.VISIBLE
        binding.header.imgAksi.setImageResource(R.drawable.ic_download)
        binding.header.btnAksi.setOnClickListener {
            startActivity(Intent(requireContext(), LaporanAnggotaActivity::class.java))
        }

        // Tombol back di header -> kembali ke menu Beranda
        binding.header.btnKembali.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.beranda)
        }

        // Buka Tracking Aktivitas (A8) di dalam fragment_container (menu Anggota tetap aktif)
        binding.btnTracking.setOnClickListener {
            (requireActivity() as BaseActivity).replaceFragment(TrackingFragment())
        }

        // [MATERI P11 - RECYCLERVIEW] Adapter + LayoutManager
        db = AppDatabase.getInstance(requireContext())
        adapter = AnggotaAdapter(
            dataTampil,
            teksTanggal = { "Sejak ${Format.tanggalPendek(it.tanggalDaftar)}" }
        ) { anggota ->
            val intent = Intent(requireContext(), DetailAnggotaActivity::class.java)
            intent.putExtra(DetailAnggotaActivity.EXTRA_ID, anggota.id)
            startActivity(intent)
        }
        binding.rvAnggota.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAnggota.adapter = adapter

        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, _ -> terapkanFilter() }
        binding.header.inputCari.doAfterTextChanged { terapkanFilter() }

        // Tambah anggota lama (konversi data dari buku manual)
        binding.fabAnggotaLama.setOnClickListener {
            val intent = Intent(requireContext(), FormPendaftaranActivity::class.java)
            intent.putExtra(FormPendaftaranActivity.EXTRA_ANGGOTA_LAMA, true)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        fetchAnggota()
    }

    private fun fetchAnggota() {
        lifecycleScope.launch {
            val data = db.anggotaDao().getAnggotaResmi()
            if (_binding == null) return@launch
            semuaData.clear()
            semuaData.addAll(data)
            binding.header.txtSubjudul.text = "Admin Anggota · ${Format.angka(data.size)} terdaftar"
            binding.chipAktif.text = "Aktif · ${data.count { it.status == AnggotaEntity.STATUS_AKTIF }}"
            binding.chipPasif.text = "Pasif · ${data.count { it.status == AnggotaEntity.STATUS_PASIF }}"
            binding.chipKeluar.text = "Keluar · ${data.count { it.status == AnggotaEntity.STATUS_KELUAR }}"
            terapkanFilter()
        }
    }

    private fun terapkanFilter() {
        if (_binding == null) return
        val kataCari = binding.header.inputCari.text.toString().trim().lowercase()
        val hasil = semuaData.filter { a ->
            val cocokStatus = when (binding.chipGroupStatus.checkedChipId) {
                R.id.chipAktif -> a.status == AnggotaEntity.STATUS_AKTIF
                R.id.chipPasif -> a.status == AnggotaEntity.STATUS_PASIF
                R.id.chipKeluar -> a.status == AnggotaEntity.STATUS_KELUAR
                else -> true
            }
            val cocokCari = kataCari.isEmpty() || a.nama.lowercase().contains(kataCari) ||
                    a.nik.contains(kataCari) || a.telepon.contains(kataCari)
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
