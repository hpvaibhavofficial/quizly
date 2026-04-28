package com.example.quizz_app.ui.home

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.ImageView
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.example.quizz_app.QuizzActivity
import com.example.quizz_app.R
import com.example.quizz_app.remote.RetrofitClient
import androidx.cardview.widget.CardView
import com.google.android.material.chip.ChipGroup
import com.example.quizz_app.utils.postForDialogWindow
import com.example.quizz_app.utils.quizMaterialDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

class HomeFragment : Fragment(R.layout.fragment_home) {

    private val floatAnimators = mutableListOf<ValueAnimator>()
    private var quizConfigDialog: AlertDialog? = null
    private var dailyChallengeCountDown: CountDownTimer? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val tvGreeting = view.findViewById<TextView>(R.id.tvGreeting)
        val tvPoints = view.findViewById<TextView>(R.id.tvPoints)
        val tvAvatarLetter = view.findViewById<TextView>(R.id.tvAvatarLetter)
        val tvLevelBadge = view.findViewById<TextView>(R.id.tvLevelBadge)
        val tvStreak = view.findViewById<TextView>(R.id.tvStreak)
        val tvXpProgress = view.findViewById<TextView>(R.id.tvXpProgress)
        val tvXpToNextLevel = view.findViewById<TextView>(R.id.tvXpToNextLevel)
        val progressXp = view.findViewById<ProgressBar>(R.id.progressXp)
        val cardDailyChallenge = view.findViewById<CardView>(R.id.cardDailyChallenge)
        val tvDailyChallengeTitle = view.findViewById<TextView>(R.id.tvDailyChallengeTitle)
        val tvDailyChallengeTimer = view.findViewById<TextView>(R.id.tvDailyChallengeTimer)

        val user = FirebaseAuth.getInstance().currentUser
        val displayName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Quizzer"
        tvGreeting.text = getString(R.string.hello_username, displayName)

        tvAvatarLetter.text = displayName.firstOrNull()?.uppercase() ?: "Q"

        tvDailyChallengeTitle.text =
            "${DailyChallengeFragment.todayChallenge().displayName} Quiz"

        dailyChallengeCountDown?.cancel()
        dailyChallengeCountDown =
            DailyChallengeCountdown.start(tvDailyChallengeTimer, homeBannerStyle = true)

        cardDailyChallenge.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_dailyChallengeFragment)
        }

        lifecycleScope.launch {
            try {
                val uid = user?.uid
                val response = HomePrefetch.takeLeaderboardIfMatches(uid)
                    ?: RetrofitClient.create(requireContext()).getLeaderboard(uid)
                val cu = response.currentUser
                val points = cu?.points ?: 0L
                tvPoints.text = getString(R.string.points_format, points.toInt().coerceAtLeast(0))

                val level = cu?.level?.takeIf { it > 0 } ?: 1
                val xpInto = cu?.xpIntoCurrentLevel ?: 0L
                val xpSpan = (cu?.xpRequiredInCurrentLevel ?: 100L).coerceAtLeast(1L)
                val progress = ((xpInto.toFloat() / xpSpan.toFloat()) * 100f).toInt()

                tvLevelBadge.text = "Lvl $level"
                tvXpProgress.text = "$xpInto/$xpSpan XP"
                val remaining = (xpSpan - xpInto).coerceAtLeast(0L)
                tvXpToNextLevel.text = "$remaining XP to Level ${level + 1}"
                progressXp.progress = progress.coerceIn(0, 100)

                val streak = (cu?.streakDays ?: 0).coerceAtLeast(0)
                tvStreak.text = getString(R.string.home_streak_days_format, streak)
            } catch (_: Exception) {
                tvPoints.text = getString(R.string.points_format, 0)
                tvLevelBadge.text = getString(R.string.home_level_unknown)
                tvStreak.text = getString(R.string.home_streak_placeholder)
                tvXpProgress.text = getString(R.string.home_xp_unknown)
                tvXpToNextLevel.text = getString(R.string.home_xp_to_next_unknown)
                progressXp.progress = 0
            }
        }

        // PLAY NOW -> 1v1 multiplayer
        view.findViewById<TextView>(R.id.btnPlayNow)?.setOnClickListener {
            startActivity(
                Intent(requireContext(), QuizzActivity::class.java).apply {
                    putExtra("QUIZ_MODE", "MULTIPLAYER_MENU")
                }
            )
        }

        // Custom Quiz – only START button navigates (not the whole card)
        view.findViewById<View>(R.id.btnCustomQuiz)?.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_customQuizFragment)
        }

        val examCards = listOfNotNull(
            view.findViewById<CardView>(R.id.cardUpsc),
            view.findViewById<CardView>(R.id.cardSsc),
            view.findViewById<CardView>(R.id.cardBanking),
            view.findViewById<CardView>(R.id.cardRailways),
            view.findViewById<CardView>(R.id.cardStateExams),
            view.findViewById<CardView>(R.id.cardDefence),
            view.findViewById<CardView>(R.id.cardTeaching),
            view.findViewById<CardView>(R.id.cardInsurance),
            view.findViewById<CardView>(R.id.cardEpfo),
            view.findViewById<CardView>(R.id.cardCapf),
            view.findViewById<CardView>(R.id.cardPolice),
            view.findViewById<CardView>(R.id.cardRbiFinance),
            view.findViewById<CardView>(R.id.cardTechnicalJobs)
        )

        val homeExamIds = listOf(
            "upsc",
            "ssc",
            "banking",
            "railways",
            "state_exams",
            "defence_exams",
            "teaching_exams",
            "insurance_exams",
            "epfo",
            "capf",
            "police_exams",
            "rbi_finance",
            "technical_jobs"
        )

        viewLifecycleOwner.lifecycleScope.launch {
            val catalog = runCatching { GovtExamCatalogRepository.loadSuspend(requireContext()) }.getOrNull()
            if (!isAdded) return@launch
            examCards.forEachIndexed { index, card ->
                val examId = homeExamIds.getOrNull(index) ?: return@forEachIndexed
                val examCard = catalog?.examCards?.firstOrNull { it.id == examId }
                val title = examCard?.title ?: "Government Exam"
                val subtitle = examCard?.subtitle ?: "MCQ prep"
                setCardContent(card, examId, title, subtitle)
                card.setOnClickListener {
                    findNavController().navigate(
                        R.id.action_homeFragment_to_examFieldsFragment,
                        bundleOf(
                            ExamFieldsFragment.ARG_EXAM_ID to examId,
                            ExamFieldsFragment.ARG_EXAM_TITLE to title
                        )
                    )
                }
            }
            playEntryAnimations(view)
        }
        startFloatingAnimations(view)
    }

    private fun startFloatingAnimations(view: View) {
        val blob1 = view.findViewById<View>(R.id.floatBlob1)
        val blob2 = view.findViewById<View>(R.id.floatBlob2)
        val blob3 = view.findViewById<View>(R.id.floatBlob3)
        startCircularFloat(blob1, radiusPx = 42f, durationMs = 13_000L, phaseDeg = 0f)
        startCircularFloat(blob2, radiusPx = 34f, durationMs = 15_000L, phaseDeg = 120f)
        startCircularFloat(blob3, radiusPx = 28f, durationMs = 11_000L, phaseDeg = 240f)
    }

    private fun startCircularFloat(
        view: View,
        radiusPx: Float,
        durationMs: Long,
        phaseDeg: Float
    ) {
        val phaseRad = Math.toRadians(phaseDeg.toDouble()).toFloat()
        ValueAnimator.ofFloat(0f, 360f).apply {
            duration = durationMs
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                val deg = (anim.animatedValue as Float) * (Math.PI / 180).toFloat()
                view.translationX = radiusPx * cos(deg + phaseRad)
                view.translationY = radiusPx * sin(deg + phaseRad)
            }
            floatAnimators.add(this)
            start()
        }
    }

    override fun onDestroyView() {
        dailyChallengeCountDown?.cancel()
        dailyChallengeCountDown = null
        quizConfigDialog?.dismiss()
        quizConfigDialog = null
        floatAnimators.forEach { it.cancel() }
        floatAnimators.clear()
        super.onDestroyView()
    }

    private fun playEntryAnimations(view: View) {
        val promoCard = view.findViewById<View>(R.id.promoCard)
        val cards = listOfNotNull(
            promoCard,
            view.findViewById<CardView>(R.id.cardUpsc),
            view.findViewById<CardView>(R.id.cardSsc),
            view.findViewById<CardView>(R.id.cardBanking),
            view.findViewById<CardView>(R.id.cardRailways),
            view.findViewById<CardView>(R.id.cardStateExams),
            view.findViewById<CardView>(R.id.cardDefence),
            view.findViewById<CardView>(R.id.cardTeaching),
            view.findViewById<CardView>(R.id.cardInsurance),
            view.findViewById<CardView>(R.id.cardEpfo),
            view.findViewById<CardView>(R.id.cardCapf),
            view.findViewById<CardView>(R.id.cardPolice),
            view.findViewById<CardView>(R.id.cardRbiFinance),
            view.findViewById<CardView>(R.id.cardTechnicalJobs)
        )
        cards.forEachIndexed { index, card ->
            card.alpha = 0f
            card.translationY = 20f
            ObjectAnimator.ofFloat(card, "alpha", 0f, 1f).apply {
                duration = 280
                startDelay = 80L * index
                interpolator = DecelerateInterpolator()
                start()
            }
            ObjectAnimator.ofFloat(card, "translationY", 20f, 0f).apply {
                duration = 280
                startDelay = 80L * index
                interpolator = DecelerateInterpolator()
                start()
            }
        }
    }

    private fun setCardContent(
        card: CardView,
        examId: String,
        title: String,
        subtitle: String
    ) {
        val container = card.getChildAt(0) as? LinearLayout ?: return
        val imageView = container.getChildAt(0) as? ImageView
        val titleView = container.getChildAt(1) as? TextView ?: return
        val subtitleView = container.getChildAt(2) as? TextView ?: return
        imageView?.setImageResource(iconResForExamId(examId))
        titleView.text = title
        subtitleView.text = subtitle
    }

    private fun iconResForExamId(examId: String): Int {
        return when (examId) {
            "upsc" -> R.drawable.ic_exam_upsc
            "ssc" -> R.drawable.ic_exam_ssc
            "banking" -> R.drawable.ic_exam_banking
            "railways" -> R.drawable.ic_exam_railways
            "state_exams" -> R.drawable.ic_exam_state
            "defence_exams" -> R.drawable.ic_exam_defence
            "teaching_exams" -> R.drawable.ic_exam_teaching
            "insurance_exams" -> R.drawable.ic_exam_insurance
            "epfo" -> R.drawable.ic_exam_epfo
            "capf" -> R.drawable.ic_exam_capf
            "police_exams" -> R.drawable.ic_exam_police
            "rbi_finance" -> R.drawable.ic_exam_rbi
            "technical_jobs" -> R.drawable.ic_exam_technical
            else -> R.drawable.ic_dialog_exam
        }
    }

    private fun showQuizConfigDialog(category: String) {
        postForDialogWindow {
            if (!isAdded) return@postForDialogWindow

            val dialogView = layoutInflater.inflate(R.layout.dialog_quiz_config, null)
            val chipGroupTimer = dialogView.findViewById<ChipGroup>(R.id.chipGroupTimer)
            val chipGroupQuestions = dialogView.findViewById<ChipGroup>(R.id.chipGroupQuestions)
            val chipGroupDifficulty = dialogView.findViewById<ChipGroup>(R.id.chipGroupDifficulty)

            quizConfigDialog?.dismiss()
            val dialog = quizMaterialDialogBuilder()
                .setTitle(R.string.dialog_title_start_quiz)
                .setView(dialogView)
                .setNegativeButton(R.string.dialog_action_cancel) { d, _ -> d.dismiss() }
                .setPositiveButton(R.string.dialog_action_start) { _, _ ->
                    val timerSeconds = when (chipGroupTimer.checkedChipId) {
                        R.id.chip15s -> 15
                        R.id.chip30s -> 30
                        R.id.chip45s -> 45
                        R.id.chip60s -> 60
                        else -> 30
                    }
                    val questionCount = when (chipGroupQuestions.checkedChipId) {
                        R.id.chip10q -> 10
                        R.id.chip20q -> 20
                        R.id.chip30q -> 30
                        R.id.chip40q -> 40
                        else -> 10
                    }
                    val difficulty = when (chipGroupDifficulty.checkedChipId) {
                        R.id.chipEasy -> "easy"
                        R.id.chipMedium -> "medium"
                        R.id.chipHard -> "hard"
                        else -> "medium"
                    }
                    startQuiz(category, timerSeconds, questionCount, difficulty)
                }
                .create()
            quizConfigDialog = dialog
            dialog.setOnDismissListener { if (quizConfigDialog === dialog) quizConfigDialog = null }
            dialog.show()
        }
    }

    private fun startQuiz(category: String, timerSeconds: Int, questionCount: Int, difficulty: String) {
        startActivity(
            Intent(requireContext(), QuizzActivity::class.java).apply {
                putExtra("QUIZ_MODE", "SINGLE_PLAYER")
                putExtra("category", category)
                putExtra("timerSeconds", timerSeconds)
                putExtra("questionCount", questionCount)
                putExtra("difficulty", difficulty)
                putExtra("quizTone", "exam")
            }
        )
    }

}
