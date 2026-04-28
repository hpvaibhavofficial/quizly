package com.example.quizz_app.ui.result

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.bumptech.glide.Glide
import com.example.quizz_app.R
import com.example.quizz_app.dto.QuizSubmitResponse
import com.example.quizz_app.dto.TopicStatsDto
import androidx.cardview.widget.CardView

class ResultAnalysisFragment : Fragment(R.layout.fragment_result_analysis) {

    private val vm: ResultFlowViewModel by viewModels({ requireParentFragment() })

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvPoints = view.findViewById<TextView>(R.id.tvPoints)
        val tvPrimaryStatLabel = view.findViewById<TextView>(R.id.tvPrimaryStatLabel)
        val tvAccuracyValue = view.findViewById<TextView>(R.id.tvAccuracyValue)
        val tvXpSummary = view.findViewById<TextView>(R.id.tvXpSummary)
        val tvCorrect = view.findViewById<TextView>(R.id.tvCorrect)
        val tvTotal = view.findViewById<TextView>(R.id.tvTotal)
        val tvWrong = view.findViewById<TextView>(R.id.tvWrong)
        val tvUnanswered = view.findViewById<TextView>(R.id.tvUnanswered)
        val tvExamModeTag = view.findViewById<TextView>(R.id.tvExamModeTag)
        val tvNegativeDisclaimer = view.findViewById<TextView>(R.id.tvNegativeMarkingDisclaimer)
        val tvBadge = view.findViewById<TextView>(R.id.tvBadge)
        val ivTrophy = view.findViewById<ImageView>(R.id.ivTrophy)
        val tvTitle = view.findViewById<TextView>(R.id.tvTitle)
        val cardTopic = view.findViewById<CardView>(R.id.cardTopicStats)
        val tvTopicRank = view.findViewById<TextView>(R.id.tvTopicRank)
        val tvTopicScoreContext = view.findViewById<TextView>(R.id.tvTopicScoreContext)
        val tvTopicBeat = view.findViewById<TextView>(R.id.tvTopicBeatPercent)

        tvTitle.text = getString(R.string.result_quiz_completed_title)

        tvCorrect.text = vm.score.toString()
        tvWrong.text = vm.wrongCount.toString()
        tvUnanswered.text = vm.unansweredCount.toString()
        tvTotal.text = getString(R.string.result_questions_in_quiz, vm.total)
        tvExamModeTag.text =
            if (vm.examMode) getString(R.string.result_mode_exam) else getString(R.string.result_mode_practice)
        tvNegativeDisclaimer.visibility =
            if (vm.negativeMarkingRequested) View.VISIBLE else View.GONE

        tvBadge.visibility = View.GONE

        loadTrophyGif(ivTrophy)

        fun bindTopicStats(stats: TopicStatsDto?) {
            if (vm.showTopicLeaderboard && stats != null && stats.totalParticipants > 0) {
                cardTopic.visibility = View.VISIBLE
                tvTopicRank.text = getString(
                    R.string.result_topic_rank_format,
                    stats.userRank,
                    stats.totalParticipants
                )
                tvTopicScoreContext.text = getString(
                    R.string.result_topic_score_context,
                    stats.averageScoreAcrossAttempts,
                    stats.bestScoreInTopic
                )
                tvTopicBeat.text = getString(
                    R.string.result_topic_beat_format,
                    stats.percentilePlayersBelowYou
                )
            } else {
                cardTopic.visibility = View.GONE
            }
        }

        fun applyServerSuccess(res: QuizSubmitResponse) {
            val exam = vm.examScoreResponse.value
            if (vm.examMode && exam != null) {
                tvPoints.text = formatExamMarksPrimary(exam.totalMarks)
                tvPrimaryStatLabel.text = getString(R.string.result_label_marks_this_quiz)
            } else {
                tvPoints.text = getString(R.string.result_xp_earned_format, res.normalizedXpEarned)
                tvPrimaryStatLabel.text = getString(R.string.result_label_xp_this_quiz)
            }
            tvAccuracyValue.text = getString(R.string.result_accuracy_percent_format, res.accuracyPercent)
            tvXpSummary.text = getString(
                R.string.result_xp_summary,
                res.totalNormalizedXpAfter.toString(),
                res.levelAfter,
                res.accountPointsAfter.toString()
            )
            tvBadge.text = badgeForAccuracy(res.accuracyPercent)
            tvBadge.visibility = View.VISIBLE
        }

        fun refreshXpRow() {
            val res = vm.submitResponse.value
            val loading = vm.syncInProgress.value == true
            when {
                res != null -> applyServerSuccess(res)
                loading -> {
                    tvPoints.text = getString(R.string.result_dash)
                    tvAccuracyValue.text = getString(R.string.result_dash)
                    tvXpSummary.text = getString(R.string.result_syncing)
                    cardTopic.visibility = View.GONE
                }
                !vm.hadPendingSubmit -> {
                    tvPoints.text = getString(R.string.result_dash)
                    tvAccuracyValue.text = getString(R.string.result_dash)
                    tvXpSummary.text = getString(R.string.result_offline_xp)
                    cardTopic.visibility = View.GONE
                }
                !vm.signedIn -> {
                    tvPoints.text = getString(R.string.result_dash)
                    tvAccuracyValue.text = getString(R.string.result_dash)
                    tvXpSummary.text = getString(R.string.result_sign_in_for_xp)
                    cardTopic.visibility = View.GONE
                }
                vm.syncFailed.value == true -> {
                    val localAcc =
                        if (vm.total > 0) vm.score * 100.0 / vm.total else 0.0
                    tvPoints.text = getString(R.string.result_dash)
                    tvAccuracyValue.text =
                        getString(R.string.result_accuracy_percent_format, localAcc)
                    tvXpSummary.text = getString(R.string.result_sync_failed)
                    tvBadge.text = badgeForAccuracy(localAcc)
                    tvBadge.visibility = View.VISIBLE
                    bindTopicStats(vm.topicStats.value)
                }
                else -> {
                    tvPoints.text = getString(R.string.result_dash)
                    tvAccuracyValue.text = getString(R.string.result_dash)
                    tvXpSummary.text = getString(R.string.result_syncing)
                    cardTopic.visibility = View.GONE
                }
            }
        }

        vm.submitResponse.observe(viewLifecycleOwner) { refreshXpRow() }
        vm.examScoreResponse.observe(viewLifecycleOwner) { refreshXpRow() }
        vm.topicStats.observe(viewLifecycleOwner) { bindTopicStats(it) }
        vm.syncInProgress.observe(viewLifecycleOwner) { refreshXpRow() }
        vm.syncFailed.observe(viewLifecycleOwner) { refreshXpRow() }

        refreshXpRow()
    }

    private fun formatExamMarksPrimary(total: Double): String =
        if (total == kotlin.math.floor(total)) total.toInt().toString()
        else "%.1f".format(total)

    private fun badgeForAccuracy(accuracyPercent: Double): String = when {
        accuracyPercent >= 90.0 -> "🏆"
        accuracyPercent >= 70.0 -> "🥇"
        accuracyPercent >= 50.0 -> "🥈"
        accuracyPercent >= 30.0 -> "🥉"
        else -> "📝"
    }

    private fun loadTrophyGif(imageView: ImageView) {
        Glide.with(requireContext())
            .asGif()
            .load(R.drawable.trophy)
            .into(imageView)
    }
}
