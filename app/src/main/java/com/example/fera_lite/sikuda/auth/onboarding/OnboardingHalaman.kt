package com.example.fera_lite.sikuda.auth.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.fragment.app.Fragment
import com.example.fera_lite.R
import com.example.fera_lite.databinding.FragmentOnboardingBinding

// [MATERI P11 - ONBOARD SCREEN] Langkah 1: 3 fragment untuk 3 halaman pengenalan.
// Ketiganya memakai layout yang sama (fragment_onboarding.xml) dengan isi berbeda.
abstract class OnboardingHalaman : Fragment() {

    abstract val langkah: Int
    @get:DrawableRes abstract val ikon: Int
    abstract val judul: String
    abstract val deskripsi: String

    // [MATERI P3 - VIEWBINDING] binding di fragment
    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.imgIkon.setImageResource(ikon)
        binding.txtLangkah.text = "Langkah $langkah dari 3"
        binding.txtJudul.text = judul
        binding.txtDeskripsi.text = deskripsi
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class Onboarding1Fragment : OnboardingHalaman() {
    override val langkah = 1
    override val ikon = R.drawable.ic_user_plus
    override val judul = "Daftarkan calon anggota"
    override val deskripsi = "Input data calon anggota KUD Lubuk Karya langsung dari HP. Tanggal dipilih dari kalender dan berkas KTP, KK, serta Surat Pernyataan diambil dari penyimpanan HP."
}

class Onboarding2Fragment : OnboardingHalaman() {
    override val langkah = 2
    override val ikon = R.drawable.ic_check
    override val judul = "Verifikasi berkas dengan cepat"
    override val deskripsi = "Periksa data dan dokumen setiap pengajuan, lalu Terima atau Tolak. Anggota yang diterima otomatis tercatat simpanan pokok Rp100.000."
}

class Onboarding3Fragment : OnboardingHalaman() {
    override val langkah = 3
    override val ikon = R.drawable.ic_wallet
    override val judul = "Kelola simpanan & keaktifan"
    override val deskripsi = "Catat simpanan pokok, wajib, dan pengambilan, pantau keaktifan penjualan TBS anggota, lalu unduh laporan dalam format PDF, Excel, atau Word."
}
