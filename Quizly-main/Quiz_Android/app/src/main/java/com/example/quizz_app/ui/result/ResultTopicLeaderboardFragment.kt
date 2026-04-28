package com.example.quizz_app.ui.result

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.R
import com.example.quizz_app.dto.TopicLeaderboardEntryDto
import com.example.quizz_app.dto.TopicStatsDto
import com.example.quizz_app.remote.RetrofitClient
import com.google.android.material.color.MaterialColors
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.launch

class ResultTopicLeaderboardFragment : Fragment(R.layout.fragment_result_topic_leaderboard) {

    private val vm: ResultFlowViewModel by viewModels({ requireParentFragment() })
    private var supplementalFetchFinished = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rv = view.findViewById<RecyclerView>(R.id.rvTopicLeaderboard)
        val empty = view.findViewById<TextView>(R.id.tvLeaderboardEmpty)
        val progress = view.findViewById<LinearProgressIndicator>(R.id.progressTopicLeaderboard)

        val adapter = TopicLeaderboardRowsAdapter()
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter
        rv.addItemDecoration(DividerItemDecoration(requireContext(), DividerItemDecoration.VERTICAL))

        fun bind(stats: TopicStatsDto?) {
            val entries = stats?.topEntries.orEmpty()
            when {
                !vm.showTopicLeaderboard -> {
                    rv.visibility = View.GONE
                    empty.visibility = View.GONE
                    progress.visibility = View.GONE
                }
                !vm.signedIn -> {
                    progress.visibility = View.GONE
                    rv.visibility = View.GONE
                    empty.visibility = View.VISIBLE
                    empty.setText(R.string.result_leaderboard_sign_in_prompt)
                }
                entries.isEmpty() -> {
                    rv.visibility = View.GONE
                    empty.visibility = View.VISIBLE
                    empty.setText(R.string.result_leaderboard_empty)
                }
                else -> {
                    progress.visibility = View.GONE
                    rv.visibility = View.VISIBLE
                    empty.visibility = View.GONE
                    adapter.setItems(entries)
                }
            }
        }

        fun trySupplementalFetch() {
            if (supplementalFetchFinished) return
            if (vm.syncInProgress.value == true) return
            if (!vm.showTopicLeaderboard || !vm.signedIn || vm.category.isBlank() || vm.total <= 0) {
                supplementalFetchFinished = true
                return
            }
            if (vm.topicStats.value?.topEntries?.isNotEmpty() == true) {
                supplementalFetchFinished = true
                return
            }
            supplementalFetchFinished = true
            progress.visibility = View.VISIBLE
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val api = RetrofitClient.create(requireContext())
                    val s = api.getTopicStats(vm.category, vm.total)
                    vm.postTopicStatsFromFetch(s)
                } catch (_: Exception) {
                    vm.postTopicStatsFromFetch(null)
                } finally {
                    progress.visibility = View.GONE
                }
            }
        }

        vm.topicStats.observe(viewLifecycleOwner) { bind(it) }
        vm.syncInProgress.observe(viewLifecycleOwner) {
            if (it == false) trySupplementalFetch()
        }

        bind(vm.topicStats.value)
        trySupplementalFetch()
    }

    private class TopicLeaderboardRowsAdapter : RecyclerView.Adapter<TopicLeaderboardRowsAdapter.VH>() {

        private var items: List<TopicLeaderboardEntryDto> = emptyList()

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvRank: TextView = v.findViewById(R.id.tvRank)
            val tvName: TextView = v.findViewById(R.id.tvDisplayName)
            val tvPub: TextView = v.findViewById(R.id.tvPublicId)
            val tvScore: TextView = v.findViewById(R.id.tvBestScore)
            val tvYou: TextView = v.findViewById(R.id.tvYouBadge)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = android.view.LayoutInflater.from(parent.context)
                .inflate(R.layout.item_topic_leaderboard_row, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val e = items[position]
            holder.tvRank.text = e.rank.toString()
            holder.tvName.text = e.displayName
            holder.tvPub.text = e.publicUserId ?: "—"
            holder.tvScore.text = e.bestScore.toString()
            holder.tvYou.visibility = if (e.you) View.VISIBLE else View.GONE

            val surface = MaterialColors.getColor(holder.itemView, com.google.android.material.R.attr.colorSurface)
            val highlight = MaterialColors.getColor(
                holder.itemView,
                com.google.android.material.R.attr.colorPrimaryContainer
            )
            holder.itemView.setBackgroundColor(if (e.you) highlight else surface)
        }

        fun setItems(list: List<TopicLeaderboardEntryDto>) {
            items = list
            notifyDataSetChanged()
        }
    }
}
