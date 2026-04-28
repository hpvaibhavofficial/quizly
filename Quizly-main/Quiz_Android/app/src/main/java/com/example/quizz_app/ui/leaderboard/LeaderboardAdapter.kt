package com.example.quizz_app.ui.leaderboard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.R

/** One row: rank, name, public id, XP (end), accuracy % (subtitle). */
data class LeaderboardEntry(
    val rank: Int,
    val displayName: String,
    val publicUserId: String? = null,
    val points: Long = 0,
    val accuracyPercent: Double = 0.0
)

class LeaderboardAdapter : ListAdapter<LeaderboardEntry, LeaderboardAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_leaderboard, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvRank: TextView = itemView.findViewById(R.id.tvRank)
        private val tvPlayerInitial: TextView = itemView.findViewById(R.id.tvPlayerInitial)
        private val tvPlayerName: TextView = itemView.findViewById(R.id.tvPlayerName)
        private val tvPlayerId: TextView = itemView.findViewById(R.id.tvPlayerId)
        private val tvPlayerScore: TextView = itemView.findViewById(R.id.tvPlayerScore)
        private val tvScore: TextView = itemView.findViewById(R.id.tvScore)

        fun bind(entry: LeaderboardEntry) {
            tvRank.text = when (entry.rank) {
                1 -> "🥇"
                2 -> "🥈"
                3 -> "🥉"
                else -> entry.rank.toString()
            }
            tvPlayerInitial.text = entry.displayName
                .firstOrNull { it.isLetter() }
                ?.uppercaseChar()
                ?.toString() ?: "?"
            tvPlayerName.text = entry.displayName
            tvPlayerId.text = entry.publicUserId?.takeIf { it.isNotBlank() } ?: "—"
            tvPlayerId.visibility = View.VISIBLE
            val acc = "%.1f".format(entry.accuracyPercent)
            tvPlayerScore.text = itemView.context.getString(R.string.leaderboard_row_accuracy, acc)
            tvScore.text = entry.points.toString()
        }
    }

    private object DiffCallback : DiffUtil.ItemCallback<LeaderboardEntry>() {
        override fun areItemsTheSame(a: LeaderboardEntry, b: LeaderboardEntry) = a.rank == b.rank
        override fun areContentsTheSame(a: LeaderboardEntry, b: LeaderboardEntry) = a == b
    }
}
