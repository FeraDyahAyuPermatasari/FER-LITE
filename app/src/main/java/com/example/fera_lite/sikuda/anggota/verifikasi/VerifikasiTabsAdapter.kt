package com.example.fera_lite.sikuda.anggota.verifikasi

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.fera_lite.sikuda.data.entity.AnggotaEntity

// [MATERI P11 - TABLAYOUT & VIEWPAGER2] Adapter pengatur fragment untuk setiap tab.
// Karena ViewPager2 berada di dalam fragment, konstruktor memakai Fragment (bukan Activity).
class VerifikasiTabsAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> VerifikasiTabFragment.baru(AnggotaEntity.STATUS_MENUNGGU)
            1 -> VerifikasiTabFragment.baru(AnggotaEntity.STATUS_AKTIF)
            else -> VerifikasiTabFragment.baru(AnggotaEntity.STATUS_DITOLAK)
        }
    }
}
