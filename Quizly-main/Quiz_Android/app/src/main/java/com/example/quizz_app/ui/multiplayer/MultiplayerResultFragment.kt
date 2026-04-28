package com.example.quizz_app.ui.multiplayer

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.quizz_app.R
import com.example.quizz_app.ui.result.ResultSolutionsListAdapter

/** Multiplayer result fragment - Show winner and final scores with enhanced UI */
class MultiplayerResultFragment : Fragment(R.layout.fragment_multiplayer_result) {

    private val viewModel: MultiplayerViewModel by activityViewModels()

    private lateinit var resultBackground: ConstraintLayout
    private lateinit var tvResultTitle: TextView
    private lateinit var tvMyName: TextView
    private lateinit var tvOpponentName: TextView
    private lateinit var tvMyFinalScore: TextView
    private lateinit var tvOpponentFinalScore: TextView
    private lateinit var tvMpXp: TextView
    private lateinit var tvMpAccuracy: TextView
    private lateinit var btnPlayAgain: Button
    private lateinit var btnExit: Button
    private lateinit var ivTrophy: ImageView
    private lateinit var ivYouLose: ImageView
    private lateinit var confettiView: ImageView
    private var tvMyInitial: TextView? = null
    private var tvOpponentInitial: TextView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        resultBackground = view.findViewById(R.id.resultBackground)
        tvResultTitle = view.findViewById(R.id.tvResultTitle)
        tvMyName = view.findViewById(R.id.tvMyName)
        tvOpponentName = view.findViewById(R.id.tvOpponentName)
        tvMyFinalScore = view.findViewById(R.id.tvMyFinalScore)
        tvOpponentFinalScore = view.findViewById(R.id.tvOpponentFinalScore)
        tvMpXp = view.findViewById(R.id.tvMpXp)
        tvMpAccuracy = view.findViewById(R.id.tvMpAccuracy)
        btnPlayAgain = view.findViewById(R.id.btnPlayAgain)
        btnExit = view.findViewById(R.id.btnExit)
        ivTrophy = view.findViewById(R.id.ivTrophy)
        ivYouLose = view.findViewById(R.id.ivYouLose)
        confettiView = view.findViewById(R.id.confettiView)
        tvMyInitial = view.findViewById(R.id.tvMyInitial)
        tvOpponentInitial = view.findViewById(R.id.tvOpponentInitial)

        setupClickListeners()
        displayResults()
        setupSolutionsReview(view)
    }

    private fun setupSolutionsReview(view: View) {
        val questions = viewModel.getMultiplayerSolutionsQuestions()
        val answers = viewModel.getMultiplayerSolutionsAnswers()
        val rv = view.findViewById<RecyclerView>(R.id.rvMultiplayerSolutions)
        val empty = view.findViewById<TextView>(R.id.tvMultiplayerSolutionsEmpty)
        if (questions.isEmpty() || answers.isEmpty() || questions.size != answers.size) {
            rv.visibility = View.GONE
            empty.visibility = View.VISIBLE
        } else {
            empty.visibility = View.GONE
            rv.visibility = View.VISIBLE
            rv.layoutManager = LinearLayoutManager(requireContext())
            rv.adapter = ResultSolutionsListAdapter(questions, answers)
            rv.isNestedScrollingEnabled = false
        }
    }

    private fun setupClickListeners() {
        btnPlayAgain.setOnClickListener {
            viewModel.reset()
            // Finish QuizActivity and return to MainActivity2 multiplayer menu
            requireActivity().finish()
        }

        btnExit.setOnClickListener {
            viewModel.reset()
            // Finish QuizActivity and return to MainActivity2 home
            requireActivity().finish()
        }
    }

    private fun displayResults() {
        val gameOverData = viewModel.getGameOver() ?: return
        val myUserId = viewModel.getUserId()

        val myScore = if (myUserId != null) gameOverData.finalScores[myUserId] ?: 0.0
                      else 0.0
        val opponentScore =
                if (myUserId != null) gameOverData.finalScores.filterKeys { it != myUserId }.values.firstOrNull() ?: 0.0
                else gameOverData.finalScores.values.firstOrNull() ?: 0.0

        tvMyFinalScore.text = formatScore(myScore)
        tvOpponentFinalScore.text = formatScore(opponentScore)
        val myName = viewModel.getMyDisplayName()
        val opponentName = viewModel.getOpponentDisplayName()
        tvMyName.text = myName
        tvOpponentName.text = opponentName
        tvMyInitial?.text = myName.firstOrNull()?.uppercaseChar()?.toString() ?: "Y"
        tvOpponentInitial?.text = opponentName.firstOrNull()?.uppercaseChar()?.toString() ?: "O"

        // Determine result: use winnerId if available, fall back to score comparison
        val iAmWinner = when {
            myUserId != null && gameOverData.winnerId != null -> gameOverData.winnerId == myUserId
            else -> myScore > opponentScore
        }
        val isDraw = gameOverData.isDraw || (gameOverData.winnerId == null && !gameOverData.opponentLeft && myScore == opponentScore)

        // Populate XP + accuracy — prefer server values; fall back to local estimate
        val myUserId2 = myUserId  // local val for smart-cast in lambdas
        val serverAccuracy = if (myUserId2 != null) gameOverData.accuracyPercent?.get(myUserId2) else null
        val fallbackTotal = viewModel.getTotalQuestions().coerceAtLeast(1)
        val accuracyPct = serverAccuracy ?: (myScore / fallbackTotal * 100.0).coerceIn(0.0, 100.0)
        tvMpAccuracy.text = "%.0f%%".format(accuracyPct)

        // Server XP for my player; fall back to local estimate when not yet available
        val serverXp = if (myUserId2 != null) gameOverData.xpEarned?.get(myUserId2) else null

        when {
            isDraw -> {
                tvResultTitle.text = "🤝 It's a Draw!"
                resultBackground.setBackgroundResource(R.drawable.bg_gradient_purple)
                ivTrophy.visibility = View.GONE
                ivYouLose.visibility = View.GONE
                confettiView.visibility = View.GONE
                tvMpXp.text = "+${serverXp ?: calcXp(myScore, isWin = false, isDraw = true)} XP"
            }
            gameOverData.opponentLeft && iAmWinner -> {
                tvResultTitle.text = "🏆 You Win!\nOpponent left the game."
                resultBackground.setBackgroundResource(R.drawable.bg_gradient_gold)
                ivTrophy.visibility = View.VISIBLE
                ivYouLose.visibility = View.GONE
                Glide.with(requireContext()).asGif().load(R.drawable.trophy).into(ivTrophy)
                loadConfettiAndAnimateFromBottom(confettiView)
                tvMpXp.text = "+${serverXp ?: calcXp(myScore, isWin = true, isDraw = false)} XP"
            }
            iAmWinner -> {
                tvResultTitle.text = "🏆 Victory!"
                resultBackground.setBackgroundResource(R.drawable.bg_gradient_gold)
                ivTrophy.visibility = View.VISIBLE
                ivYouLose.visibility = View.GONE
                Glide.with(requireContext()).asGif().load(R.drawable.trophy).into(ivTrophy)
                loadConfettiAndAnimateFromBottom(confettiView)
                tvMpXp.text = "+${serverXp ?: calcXp(myScore, isWin = true, isDraw = false)} XP"
            }
            else -> {
                tvResultTitle.text = "😔 You Lost"
                resultBackground.setBackgroundResource(R.drawable.bg_gradient_orange)
                ivTrophy.visibility = View.GONE
                ivYouLose.visibility = View.VISIBLE
                confettiView.visibility = View.GONE
                Glide.with(requireContext()).asGif().load(R.drawable.youlose).into(ivYouLose)
                tvMpXp.text = "+${serverXp ?: calcXp(myScore, isWin = false, isDraw = false)} XP"
            }
        }
    }

    private fun formatScore(score: Double): String =
        if (score == kotlin.math.floor(score)) score.toInt().toString()
        else "%.1f".format(score)

    /**
     * Estimate XP earned for this match.
     * 10 XP per correct answer (score unit), +25 for win, +10 for draw, +5 participation floor.
     */
    private fun calcXp(score: Double, isWin: Boolean, isDraw: Boolean): Int {
        val base = (score * 10).toInt()
        val bonus = when {
            isWin  -> 25
            isDraw -> 10
            else   -> 0
        }
        return (base + bonus + 5).coerceAtLeast(5)
    }

    private fun loadConfettiAndAnimateFromBottom(confettiView: ImageView) {
        // Pre-position off screen at the bottom before making visible
        confettiView.post {
            confettiView.translationY = requireView().height.toFloat()
        }
        confettiView.visibility = View.VISIBLE

        Glide.with(requireContext())
            .asGif()
            .load(R.drawable.confetti)
            .listener(object : RequestListener<GifDrawable> {
                override fun onResourceReady(
                    resource: GifDrawable,
                    model: Any,
                    target: Target<GifDrawable>,
                    dataSource: DataSource,
                    isFirstResource: Boolean
                ): Boolean {
                    // Animate from bottom to natural position once GIF is loaded
                    confettiView.post {
                        val fromY = requireView().height.toFloat()
                        confettiView.translationY = fromY
                        ObjectAnimator.ofFloat(confettiView, View.TRANSLATION_Y, fromY, 0f).apply {
                            duration = 1800
                            start()
                        }
                    }
                    return false // let Glide handle the actual display
                }

                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<GifDrawable>,
                    isFirstResource: Boolean
                ): Boolean = false
            })
            .into(confettiView)
    }
}
