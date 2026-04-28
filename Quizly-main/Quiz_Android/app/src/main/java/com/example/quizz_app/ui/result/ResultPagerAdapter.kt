package com.example.quizz_app.ui.result

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter

class ResultPagerAdapter(
    fragment: Fragment,
    private val showLeaderboardTab: Boolean
) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = if (showLeaderboardTab) 3 else 2

    override fun createFragment(position: Int): Fragment = when {
        position == 0 -> ResultAnalysisFragment()
        position == 1 -> ResultSolutionsFragment()
        else -> ResultTopicLeaderboardFragment()
    }
}
