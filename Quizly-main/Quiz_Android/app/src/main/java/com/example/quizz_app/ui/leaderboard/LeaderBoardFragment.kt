package com.example.quizz_app.ui.leaderboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.airbnb.lottie.LottieAnimationView
import com.airbnb.lottie.LottieDrawable
import com.airbnb.lottie.RenderMode
import com.example.quizz_app.R
import com.example.quizz_app.remote.RetrofitClient
import androidx.cardview.widget.CardView
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

/**
 * Leaderboard (bottom nav). Shows top 200 ranks in RecyclerView and the current user's rank
 * (even if outside top 200). Data loaded from backend.
 */
class LeaderBoardFragment : Fragment() {

    companion object {
        const val MAX_LEADERBOARD_RANKS = 200
    }

    private lateinit var recycler: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var cardYourRank: CardView
    private lateinit var tvYourRankValue: TextView
    private lateinit var adapter: LeaderboardAdapter
    private lateinit var progressBar: ProgressBar
    private var swipeRefresh: SwipeRefreshLayout? = null

    private lateinit var podiumLayout: LinearLayout
    private lateinit var podiumDivider: View
    private lateinit var tvLeaderboardTitle: TextView

    private lateinit var lottieGold: LottieAnimationView
    private lateinit var lottieSilver: LottieAnimationView
    private lateinit var lottieBronze: LottieAnimationView

    private lateinit var tvFirstName: TextView
    private lateinit var tvFirstId: TextView
    private lateinit var tvFirstScore: TextView

    private lateinit var tvSecondName: TextView
    private lateinit var tvSecondId: TextView
    private lateinit var tvSecondScore: TextView

    private lateinit var tvThirdName: TextView
    private lateinit var tvThirdId: TextView
    private lateinit var tvThirdScore: TextView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_leader_board, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        recycler = view.findViewById(R.id.recyclerLeaderboard)
        emptyView = view.findViewById(R.id.tvLeaderboardEmpty)
        cardYourRank = view.findViewById(R.id.cardYourRank)
        tvYourRankValue = view.findViewById(R.id.tvYourRankValue)
        progressBar = view.findViewById(R.id.progressBar)
        swipeRefresh = view.findViewById(R.id.swipeRefresh)

        podiumLayout = view.findViewById(R.id.podiumLayout)
        podiumDivider = view.findViewById(R.id.podiumDivider)
        tvLeaderboardTitle = view.findViewById(R.id.tvLeaderboardTitle)

        lottieGold = view.findViewById(R.id.lottieGold)
        lottieSilver = view.findViewById(R.id.lottieSilver)
        lottieBronze = view.findViewById(R.id.lottieBronze)

        tvFirstName = view.findViewById(R.id.tvFirstName)
        tvFirstId = view.findViewById(R.id.tvFirstId)
        tvFirstScore = view.findViewById(R.id.tvFirstScore)

        tvSecondName = view.findViewById(R.id.tvSecondName)
        tvSecondId = view.findViewById(R.id.tvSecondId)
        tvSecondScore = view.findViewById(R.id.tvSecondScore)

        tvThirdName = view.findViewById(R.id.tvThirdName)
        tvThirdId = view.findViewById(R.id.tvThirdId)
        tvThirdScore = view.findViewById(R.id.tvThirdScore)

        adapter = LeaderboardAdapter()

        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        recycler.setHasFixedSize(true)

        swipeRefresh?.setOnRefreshListener {
            loadLeaderboard()
        }
        swipeRefresh?.setColorSchemeResources(R.color.mp_primary_purple, R.color.accent)
        swipeRefresh?.setProgressBackgroundColorSchemeResource(R.color.surface)

        loadLeaderboard()
    }

    private fun configurePodiumLottie(view: LottieAnimationView) {
        view.setRenderMode(RenderMode.AUTOMATIC)
        view.repeatCount = LottieDrawable.INFINITE
        view.setFailureListener { err ->
            android.util.Log.e("LeaderBoard", "Lottie failed: ${view.id}", err)
            view.setRenderMode(RenderMode.SOFTWARE)
            view.cancelAnimation()
            view.playAnimation()
        }
    }

    private fun playPodiumLottie() {
        listOf(lottieGold, lottieSilver, lottieBronze).forEach { v ->
            configurePodiumLottie(v)
            v.cancelAnimation()
            v.progress = 0f
            v.playAnimation()
        }
    }

    private fun bindPodiumEntry(
        entry: LeaderboardEntry?,
        nameTv: TextView,
        idTv: TextView,
        scoreTv: TextView,
        lottie: LottieAnimationView
    ) {
        if (entry == null) {
            nameTv.text = getString(R.string.leaderboard_podium_placeholder)
            idTv.text = ""
            scoreTv.text = ""
            lottie.alpha = 0.4f
        } else {
            nameTv.text = entry.displayName
            idTv.text = entry.publicUserId.orEmpty()
            scoreTv.text = getString(
                R.string.leaderboard_podium_line,
                entry.points,
                "%.1f".format(entry.accuracyPercent)
            )
            lottie.alpha = 1f
        }
    }

    private fun loadLeaderboard() {
        val currentUserId = FirebaseAuth.getInstance().currentUser?.uid

        showLoading(true)

        lifecycleScope.launch {
            try {
                val response = RetrofitClient.create(requireContext())
                    .getLeaderboard(currentUserId)

                val topEntries = response.topPlayers.map { entry ->
                    LeaderboardEntry(
                        rank = entry.rank,
                        displayName = entry.displayName,
                        publicUserId = entry.publicUserId,
                        points = entry.points,
                        accuracyPercent = entry.accuracyPercent
                    )
                }

                if (topEntries.isEmpty()) {
                    podiumLayout.visibility = View.GONE
                    podiumDivider.visibility = View.GONE
                    recycler.visibility = View.GONE
                    emptyView.visibility = View.VISIBLE
                } else {
                    emptyView.visibility = View.GONE

                    // Show podium whenever there is at least one player (1–2 slots show placeholders).
                    podiumLayout.visibility = View.VISIBLE
                    podiumDivider.visibility = View.VISIBLE

                    val first = topEntries.getOrNull(0)
                    val second = topEntries.getOrNull(1)
                    val third = topEntries.getOrNull(2)

                    bindPodiumEntry(first, tvFirstName, tvFirstId, tvFirstScore, lottieGold)
                    bindPodiumEntry(second, tvSecondName, tvSecondId, tvSecondScore, lottieSilver)
                    bindPodiumEntry(third, tvThirdName, tvThirdId, tvThirdScore, lottieBronze)

                    if (isAdded) {
                        podiumLayout.post { playPodiumLottie() }
                    }

                    tvLeaderboardTitle.text = getString(R.string.leaderboard_title_format, topEntries.size)
                    adapter.submitList(topEntries)
                    recycler.visibility = View.VISIBLE
                }

                if (response.currentUser != null && response.currentUserRank > 0) {
                    cardYourRank.visibility = View.VISIBLE
                    val cu = response.currentUser
                    val acc = "%.1f".format(cu.accuracyPercent)
                    tvYourRankValue.text = getString(
                        R.string.leaderboard_your_rank_summary,
                        response.currentUserRank,
                        cu.points,
                        acc
                    )
                } else {
                    cardYourRank.visibility = View.GONE
                }
            } catch (e: Exception) {
                e.printStackTrace()
                podiumLayout.visibility = View.GONE
                podiumDivider.visibility = View.GONE
                emptyView.text = "Failed to load leaderboard.\nPull to refresh."
                emptyView.visibility = View.VISIBLE
                recycler.visibility = View.GONE
                cardYourRank.visibility = View.GONE
            } finally {
                showLoading(false)
            }
        }
    }

    private fun showLoading(loading: Boolean) {
        if (loading) {
            progressBar.visibility = View.VISIBLE
            podiumLayout.visibility = View.GONE
            podiumDivider.visibility = View.GONE
            recycler.visibility = View.GONE
            emptyView.visibility = View.GONE
            cardYourRank.visibility = View.GONE
        } else {
            progressBar.visibility = View.GONE
            swipeRefresh?.isRefreshing = false
        }
    }
}
