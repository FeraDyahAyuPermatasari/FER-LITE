package com.example.fera_lite.sikuda.auth.onboarding

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

// [MATERI P11 - ONBOARD SCREEN] Langkah 2: adapter penghubung ViewPager2 dengan daftar fragment
class OnboardingAdapter(
    activity: OnboardingActivity,
    private val fragments: List<Fragment>
) : FragmentStateAdapter(activity) {

    override fun getItemCount(): Int {
        return fragments.size
    }

    override fun createFragment(position: Int): Fragment {
        return fragments[position]
    }
}
