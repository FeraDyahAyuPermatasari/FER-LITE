package com.example.fera_lite.sikuda.anggota.verifikasi

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.fera_lite.R
import com.example.fera_lite.databinding.FragmentVerifikasiBinding
import com.example.fera_lite.sikuda.anggota.BaseActivity
import com.example.fera_lite.sikuda.data.AppDatabase
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity
import com.example.fera_lite.sikuda.util.Format
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

// [MATERI P7 - FRAGMENT] A4 · Antrian Verifikasi (menu Verifikasi)
// Menampilkan 3 statistik (menunggu, diterima hari ini, ditolak hari ini)
// dan daftar pengajuan per status memakai TabLayout + ViewPager2 (Materi P11).
class VerifikasiFragment : Fragment() {

    // [MATERI P3 - VIEWBINDING] akses komponen layout tanpa findViewById
    private var _binding: FragmentVerifikasiBinding? = null
    private val binding get() = _binding!!

    private lateinit var db: AppDatabase

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentVerifikasiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // [MATERI P7] Langkah 6: Toolbar di setiap fragment
        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.header.toolbar)
        (requireActivity() as AppCompatActivity).supportActionBar?.apply {
            title = "Verifikasi Anggota"
            setDisplayShowTitleEnabled(false)
        }
        binding.header.txtJudul.text = "Verifikasi Anggota"
        binding.header.imgFoto.setImageResource(R.drawable.foto_sawit_jalan_setapak)
        binding.header.btnKembali.setOnClickListener {
            (requireActivity() as BaseActivity).bukaMenu(R.id.beranda)
        }

        db = AppDatabase.getInstance(requireContext())

        // [MATERI P11 - TABLAYOUT] Hubungkan TabLayout, ViewPager2 dan adapter
        binding.viewPager.adapter = VerifikasiTabsAdapter(this)
        TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            tab.text = when (position) {
                0 -> "Menunggu"
                1 -> "Diterima"
                else -> "Ditolak"
            }
        }.attach()
    }

    override fun onResume() {
        super.onResume()
        muatStatistik()
    }

    // Dipanggil juga dari VerifikasiTabFragment setelah admin menolak pengajuan
    fun muatStatistik() {
        lifecycleScope.launch {
            val dao = db.anggotaDao()
            val awalHari = Format.awalHariIni()
            val menunggu = dao.hitungStatus(AnggotaEntity.STATUS_MENUNGGU)
            val diterima = dao.hitungVerifikasiSejak(AnggotaEntity.STATUS_AKTIF, awalHari)
            val ditolak = dao.hitungVerifikasiSejak(AnggotaEntity.STATUS_DITOLAK, awalHari)
            if (_binding == null) return@launch
            binding.txtJumlahMenunggu.text = menunggu.toString()
            binding.txtJumlahDiterima.text = diterima.toString()
            binding.txtJumlahDitolak.text = ditolak.toString()

            // [MATERI P11] badge jumlah pada judul tab Menunggu
            val tabMenunggu = binding.tabLayout.getTabAt(0)
            if (tabMenunggu != null) {
                if (menunggu > 0) {
                    tabMenunggu.orCreateBadge.number = menunggu
                } else {
                    tabMenunggu.removeBadge()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
