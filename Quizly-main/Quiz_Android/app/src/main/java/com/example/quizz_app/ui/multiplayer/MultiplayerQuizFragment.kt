package com.example.quizz_app.ui.multiplayer

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.animation.DecelerateInterpolator 
import android.view.animation.LinearInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.quizz_app.R
import com.example.quizz_app.utils.QuizFeedbackHelper
import com.example.quizz_app.utils.applyQuestionStemTextSize
import com.example.quizz_app.utils.formatPyqSourceLine
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.firebase.auth.FirebaseAuth

/**
 * Multiplayer quiz fragment — supports both single-select (tap) and
 * multi-select (checkboxes + Submit) questions.
 */
class MultiplayerQuizFragment : Fragment(R.layout.fragment_multiplayer_quiz) {

    private val viewModel: MultiplayerViewModel by activityViewModels()

    private lateinit var tvMyScore: TextView
    private lateinit var tvOpponentScore: TextView
    private lateinit var tvProgress: TextView
    private lateinit var tvQuestion: TextView
    private lateinit var tvQuestionSource: TextView
    private lateinit var tvMultiSelectHint: TextView
    private lateinit var questionCard: View
    private lateinit var optionsContainer: LinearLayout
    private lateinit var btnSubmitAnswer: MaterialButton
    private lateinit var waitingOverlay: View
    private lateinit var tvWaitingStatus: TextView
    private lateinit var progressBar: View
    private lateinit var timerCircular: CircularProgressIndicator
    private lateinit var tvTimerSec: TextView

    private var countDownTimer: CountDownTimer? = null
    private var currentQuestionIndex = 0
    private var hasAnswered = false
    private val optionViews = mutableListOf<CardView>()
    private var mySelectedOption = -1
    private var correctAnswerIndex = -1

    // Multi-select state
    private var isMultiSelect = false
    private val multiSelectBuffer = mutableSetOf<Int>()

    private var scoreAnimatorMy: ValueAnimator? = null
    private var scoreAnimatorOpponent: ValueAnimator? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        android.util.Log.d("MultiplayerQuiz", "onViewCreated called")

        tvMyScore = view.findViewById(R.id.tvMyScore)
        tvOpponentScore = view.findViewById(R.id.tvOpponentScore)
        view.findViewById<TextView>(R.id.tvMyName).text =
            FirebaseAuth.getInstance().currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "You"
        view.findViewById<TextView>(R.id.tvOpponentName).text = "Opponent"
        tvProgress = view.findViewById(R.id.tvProgress)
        tvQuestion = view.findViewById(R.id.tvQuestion)
        tvQuestionSource = view.findViewById(R.id.tvQuestionSource)
        tvMultiSelectHint = view.findViewById(R.id.tvMultiSelectHint)
        questionCard = view.findViewById(R.id.questionCard)
        optionsContainer = view.findViewById(R.id.optionsContainer)
        btnSubmitAnswer = view.findViewById(R.id.btnSubmitAnswer)
        waitingOverlay = view.findViewById(R.id.waitingOverlay)
        tvWaitingStatus = view.findViewById(R.id.tvWaitingStatus)
        progressBar = view.findViewById(R.id.progressBar)
        timerCircular = view.findViewById(R.id.timerCircular)
        tvTimerSec = view.findViewById(R.id.tvTimerSec)

        QuizFeedbackHelper.init(requireContext())

        // Initialize score display to 0 immediately (before LiveData fires)
        tvMyScore.text = "0"
        tvOpponentScore.text = "0"

        optionsContainer.visibility = View.VISIBLE

        android.util.Log.d("MultiplayerQuiz", "Setting up observers...")
        observeViewModel()

        viewModel.currentQuestion.value?.let { question ->
            android.util.Log.d("MultiplayerQuiz", "Question already exists, displaying immediately")
            currentQuestionIndex = question.questionIndex
            hasAnswered = false
            mySelectedOption = -1
            correctAnswerIndex = -1
            displayQuestion(
                question.question,
                question.options,
                question.timerSeconds,
                question.correctAnswerCount,
                question.sourceLabel,
                question.sourceYear
            )
        }
    }

    override fun onDestroyView() {
        scoreAnimatorMy?.cancel()
        scoreAnimatorOpponent?.cancel()
        scoreAnimatorMy = null
        scoreAnimatorOpponent = null
        countDownTimer?.cancel()
        countDownTimer = null
        QuizFeedbackHelper.release()
        super.onDestroyView()
    }

    private fun observeViewModel() {
        android.util.Log.d("MultiplayerQuiz", "Setting up currentQuestion observer")
        viewModel.currentQuestion.observe(viewLifecycleOwner) { question ->
            android.util.Log.d("MultiplayerQuiz", "currentQuestion observer triggered. Question: ${question?.question}")
            question?.let {
                currentQuestionIndex = it.questionIndex
                hasAnswered = false
                mySelectedOption = -1
                correctAnswerIndex = -1
                viewModel.hasAnsweredCurrentQuestion.value?.let { answered -> hasAnswered = answered }
                val isFirstQuestion = optionViews.isEmpty()
                if (isFirstQuestion) {
                    displayQuestion(
                        it.question,
                        it.options,
                        it.timerSeconds,
                        it.correctAnswerCount,
                        it.sourceLabel,
                        it.sourceYear
                    )
                } else {
                    runQuestionTransition {
                        displayQuestion(
                            it.question,
                            it.options,
                            it.timerSeconds,
                            it.correctAnswerCount,
                            it.sourceLabel,
                            it.sourceYear
                        )
                    }
                }
            } ?: android.util.Log.d("MultiplayerQuiz", "Question is null in observer")
        }

        viewModel.myScore.observe(viewLifecycleOwner) { score ->
            animateScore(tvMyScore, score)
        }

        viewModel.opponentScore.observe(viewLifecycleOwner) { score ->
            animateScore(tvOpponentScore, score)
        }

        viewModel.waitingForOpponent.observe(viewLifecycleOwner) { waiting ->
            if (waiting && hasAnswered) {
                waitingOverlay.visibility = View.VISIBLE
                tvWaitingStatus.text = "Waiting for opponent to answer..."
                progressBar.visibility = View.VISIBLE
            } else if (hasAnswered && viewModel.opponentAnswered.value == true) {
                waitingOverlay.visibility = View.VISIBLE
                tvWaitingStatus.text = "Both players answered! Moving to next question..."
                progressBar.visibility = View.VISIBLE
            } else {
                waitingOverlay.visibility = View.GONE
                progressBar.visibility = View.GONE
            }
            optionsContainer.isEnabled = !hasAnswered
        }

        viewModel.hasAnsweredCurrentQuestion.observe(viewLifecycleOwner) { answered ->
            hasAnswered = answered
            if (answered) {
                optionViews.forEach {
                    it.isEnabled = false
                    it.isClickable = false
                }
                optionsContainer.isEnabled = false
                btnSubmitAnswer.isEnabled = false
            } else {
                optionViews.forEach {
                    it.isEnabled = true
                    it.isClickable = true
                }
                optionsContainer.isEnabled = true
            }
        }

        viewModel.myAnswerResult.observe(viewLifecycleOwner) { result ->
            result?.let {
                if (isMultiSelect) {
                    showMultiAnswerFeedback(it.correct)
                } else {
                    showAnswerFeedback(it.selectedOption, it.correct, isMyAnswer = true)
                }
            }
        }

        viewModel.opponentAnswerResult.observe(viewLifecycleOwner) { result ->
            result?.let {
                if (hasAnswered) {
                    tvWaitingStatus.text = "Both players answered! Moving to next question..."
                }
            }
        }

        viewModel.gameOver.observe(viewLifecycleOwner) { gameOverData ->
            gameOverData?.let {
                android.util.Log.d("MultiplayerQuiz", "Game over observed!")
                view?.post {
                    try {
                        if (view == null || !isAdded) return@post
                        findNavController().navigate(R.id.action_multiplayerQuizFragment_to_multiplayerResultFragment)
                    } catch (e: Exception) {
                        android.util.Log.e("MultiplayerQuiz", "Failed to navigate to result fragment", e)
                    }
                }
            }
        }
    }

    private fun runQuestionTransition(onTransitionEnd: () -> Unit) {
        val fadeOutCard = ObjectAnimator.ofFloat(questionCard, View.ALPHA, 1f, 0f).apply { duration = 180 }
        val fadeOutOptions = ObjectAnimator.ofFloat(optionsContainer, View.ALPHA, 1f, 0f).apply { duration = 180 }
        AnimatorSet().apply {
            playTogether(fadeOutCard, fadeOutOptions)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    questionCard.alpha = 0f
                    optionsContainer.alpha = 0f
                    onTransitionEnd()
                    questionCard.animate().alpha(1f).setDuration(220).start()
                    optionsContainer.animate().alpha(1f).setDuration(220).start()
                }
            })
            start()
        }
    }

    private fun displayQuestion(
        question: String,
        options: List<String>,
        timerSeconds: Int = 30,
        correctAnswerCount: Int = 1,
        sourceLabel: String? = null,
        sourceYear: Int? = null
    ) {
        val secs = if (timerSeconds > 0) timerSeconds else 30
        isMultiSelect = correctAnswerCount > 1
        multiSelectBuffer.clear()
        android.util.Log.d("MultiplayerQuiz", "Displaying question: $question, timer: ${secs}s, multiSelect: $isMultiSelect")

        countDownTimer?.cancel()
        countDownTimer = null

        tvProgress.text = "Question ${currentQuestionIndex + 1}"
        val sourceLine = formatPyqSourceLine(requireContext(), sourceLabel, sourceYear)
        val d = resources.displayMetrics.density
        val padH = (28 * d).toInt()
        val padBottom = (30 * d).toInt()
        if (sourceLine != null) {
            tvQuestionSource.text = sourceLine
            tvQuestionSource.visibility = View.VISIBLE
            tvQuestion.setPadding(padH, (10 * d).toInt(), padH, padBottom)
        } else {
            tvQuestionSource.visibility = View.GONE
            tvQuestion.setPadding(padH, (26 * d).toInt(), padH, padBottom)
        }
        tvQuestion.text = question
        tvQuestion.applyQuestionStemTextSize(question)

        // Multi-select hint
        tvMultiSelectHint.visibility = if (isMultiSelect) View.VISIBLE else View.GONE

        // Submit button — only shown for multi-select
        btnSubmitAnswer.visibility = if (isMultiSelect) View.VISIBLE else View.GONE
        btnSubmitAnswer.isEnabled = true

        val totalMs = secs * 1000L
        timerCircular.max = 100
        timerCircular.progress = 100
        timerCircular.visibility = View.VISIBLE
        tvTimerSec.visibility = View.VISIBLE
        tvTimerSec.text = secs.toString()

        countDownTimer = object : CountDownTimer(totalMs, 100) {
            override fun onTick(millisUntilFinished: Long) {
                if (!isAdded) return
                val secondsLeft = (millisUntilFinished / 1000).toInt().coerceAtLeast(0)
                tvTimerSec.text = secondsLeft.toString()
                val progress = ((millisUntilFinished.toFloat() / totalMs) * 100).toInt().coerceIn(0, 100)
                timerCircular.progress = progress
            }
            override fun onFinish() {
                if (!isAdded) return
                tvTimerSec.text = "0"
                timerCircular.progress = 0
                onTimerExpired()
            }
        }.start()

        optionsContainer.removeAllViews()
        optionViews.clear()
        mySelectedOption = -1
        correctAnswerIndex = -1
        optionsContainer.visibility = View.VISIBLE
        optionsContainer.isEnabled = !hasAnswered

        if (options.isEmpty()) {
            android.util.Log.e("MultiplayerQuiz", "ERROR: Options list is empty!")
            return
        }

        if (isMultiSelect) {
            buildMultiSelectOptions(options)
            btnSubmitAnswer.setOnClickListener {
                if (!hasAnswered && multiSelectBuffer.isNotEmpty()) {
                    submitMultiSelectAnswer()
                }
            }
        } else {
            buildSingleSelectOptions(options)
        }
    }

    private fun buildSingleSelectOptions(options: List<String>) {
        options.forEachIndexed { index, option ->
            val optionCard = layoutInflater.inflate(
                R.layout.item_quiz_option,
                optionsContainer,
                false
            ) as CardView

            optionCard.findViewById<TextView>(R.id.tvOption).text = option
            optionCard.findViewById<TextView>(R.id.tvOptionLetter).text = ('A' + index).toString()
            optionCard.setCardBackgroundColor(resources.getColor(R.color.mp_bg_card, null))
            optionCard.alpha = 1.0f
            optionCard.isEnabled = !hasAnswered

            optionCard.setOnClickListener {
                if (!hasAnswered && optionsContainer.isEnabled) {
                    QuizFeedbackHelper.tapHaptic(optionCard)
                    mySelectedOption = index
                    selectOption(optionCard, index)
                    countDownTimer?.cancel()
                    countDownTimer = null
                    viewModel.submitAnswer(currentQuestionIndex, index, null)
                }
            }

            optionsContainer.addView(optionCard)
            optionViews.add(optionCard)
        }
    }

    private fun buildMultiSelectOptions(options: List<String>) {
        val letters = listOf("A", "B", "C", "D", "E", "F", "G", "H")
        options.forEachIndexed { index, option ->
            val row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_quiz_option_multi, optionsContainer, false) as CardView
            val cb = row.findViewById<MaterialCheckBox>(R.id.cbOption)
            row.findViewById<TextView>(R.id.tvOptionLetter).text = letters.getOrElse(index) { "" }
            row.findViewById<TextView>(R.id.tvOption).text = option
            cb.isChecked = false
            cb.setOnCheckedChangeListener { _, isChecked ->
                if (!hasAnswered) {
                    if (isChecked) multiSelectBuffer.add(index) else multiSelectBuffer.remove(index)
                }
            }
            row.setOnClickListener {
                if (!hasAnswered) cb.isChecked = !cb.isChecked
            }
            row.isEnabled = !hasAnswered
            optionsContainer.addView(row)
            optionViews.add(row)
        }
    }

    private fun submitMultiSelectAnswer() {
        hasAnswered = true
        countDownTimer?.cancel()
        countDownTimer = null
        btnSubmitAnswer.isEnabled = false
        optionViews.forEach { it.isEnabled = false; it.isClickable = false }
        viewModel.submitAnswer(currentQuestionIndex, -1, multiSelectBuffer.toList())
        waitingOverlay.visibility = View.VISIBLE
        tvWaitingStatus.text = "Waiting for opponent to answer..."
        progressBar.visibility = View.VISIBLE
    }

    private fun onTimerExpired() {
        countDownTimer = null
        if (hasAnswered) return
        hasAnswered = true
        val selectedList = if (isMultiSelect && multiSelectBuffer.isNotEmpty())
            multiSelectBuffer.toList() else null
        viewModel.submitAnswer(currentQuestionIndex, -1, selectedList)
        optionViews.forEach {
            it.isEnabled = false
            it.isClickable = false
        }
        btnSubmitAnswer.isEnabled = false
        optionsContainer.isEnabled = false
        waitingOverlay.visibility = View.VISIBLE
        tvWaitingStatus.text = "Time's up! Waiting for opponent..."
        progressBar.visibility = View.VISIBLE
    }

    private fun selectOption(selectedCard: CardView, optionIndex: Int) {
        selectedCard.setCardBackgroundColor(resources.getColor(R.color.mp_primary_purple, null))
        selectedCard.findViewById<TextView>(R.id.tvOption)
            .setTextColor(resources.getColor(R.color.mp_text_white, null))
    }

    private fun showAnswerFeedback(optionIndex: Int, isCorrect: Boolean, isMyAnswer: Boolean) {
        if (optionIndex < 0 || optionIndex >= optionViews.size) return

        val optionCard = optionViews[optionIndex]
        val optionText = optionCard.findViewById<TextView>(R.id.tvOption)

        if (isMyAnswer) {
            if (isCorrect) QuizFeedbackHelper.playCorrect(optionCard) else QuizFeedbackHelper.playWrong(optionCard)
            if (isCorrect) {
                optionCard.setCardBackgroundColor(resources.getColor(R.color.mp_correct, null))
                optionText.setTextColor(resources.getColor(R.color.mp_text_white, null))
                animateCorrectPulse(optionCard)
            } else {
                optionCard.setCardBackgroundColor(resources.getColor(R.color.mp_wrong, null))
                optionText.setTextColor(resources.getColor(R.color.mp_text_white, null))
                animateWrongShake(optionCard)
            }
        } else {
            optionCard.alpha = 0.7f
            optionCard.setCardBackgroundColor(
                resources.getColor(if (isCorrect) R.color.mp_correct else R.color.mp_wrong, null)
            )
            optionText.setTextColor(resources.getColor(R.color.mp_text_white, null))
        }

        if (isCorrect) correctAnswerIndex = optionIndex
    }

    /** Highlight multi-select options after the server returns the result. */
    private fun showMultiAnswerFeedback(isFullyCorrect: Boolean) {
        if (isFullyCorrect) {
            QuizFeedbackHelper.playCorrect(optionsContainer)
        } else {
            QuizFeedbackHelper.playWrong(optionsContainer)
        }
        // Highlight selected options: green if in buffer (correct for now), red otherwise
        for (i in optionViews.indices) {
            val card = optionViews[i] as? CardView ?: continue
            val cb = card.findViewById<MaterialCheckBox>(R.id.cbOption)
            if (cb?.isChecked == true) {
                card.setCardBackgroundColor(resources.getColor(
                    if (isFullyCorrect) R.color.mp_correct else R.color.mp_wrong, null
                ))
                card.findViewById<TextView>(R.id.tvOption)
                    .setTextColor(resources.getColor(R.color.mp_text_white, null))
            }
        }
        if (isFullyCorrect) animateCorrectPulse(optionsContainer)
    }

    private fun animateCorrectPulse(card: View) {
        val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.08f, 1f)
        val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.08f, 1f)
        ObjectAnimator.ofPropertyValuesHolder(card, scaleX, scaleY).apply {
            duration = 250
            start()
        }
    }

    private fun animateWrongShake(card: View) {
        ObjectAnimator.ofFloat(card, View.TRANSLATION_X, 0f, -14f, 14f, -10f, 10f, 0f).apply {
            duration = 380
            start()
        }
    }

    /**
     * Counts score from the on-screen value to [newScore], then pulses the label and score card
     * so gains feel like points “landing” in the box.
     */
    private fun animateScore(textView: TextView, newScore: Double) {
        if (textView.id == R.id.tvMyScore) scoreAnimatorMy?.cancel()
        else scoreAnimatorOpponent?.cancel()

        val start = parseDisplayedScore(textView)
        if (kotlin.math.abs(start - newScore) < 0.001) {
            textView.text = formatScore(newScore)
            pulseScoreLabelAndCard(textView)
            return
        }

        val startIsInt = start == kotlin.math.floor(start)
        val endIsInt = newScore == kotlin.math.floor(newScore)

        // Arcade style: discrete ticking for whole-number scores
        val va: ValueAnimator = if (startIsInt && endIsInt) {
            val s = start.toInt()
            val e = newScore.toInt()
            val delta = kotlin.math.abs(e - s).coerceAtLeast(1)
            ValueAnimator.ofInt(s, e).apply {
                // ~55ms per point for small deltas; capped for big jumps
                duration = (delta * 55L).coerceIn(220L, 900L)
                interpolator = LinearInterpolator()
                var last: Int? = null
                addUpdateListener { a ->
                    val v = a.animatedValue as Int
                    if (last != v) {
                        last = v
                        textView.text = v.toString()
                    }
                }
            }
        } else {
            // Fractional: smooth (keeps 0.5 partial scores readable)
            ValueAnimator.ofFloat(start.toFloat(), newScore.toFloat()).apply {
                duration = 420L
                interpolator = DecelerateInterpolator()
                addUpdateListener { a ->
                    val v = (a.animatedValue as Float).toDouble()
                    textView.text = formatScore(v)
                }
            }
        }

        va.apply {
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    textView.text = formatScore(newScore)
                    if (textView.id == R.id.tvMyScore) scoreAnimatorMy = null
                    else scoreAnimatorOpponent = null
                    pulseScoreLabelAndCard(textView)
                }

                override fun onAnimationCancel(animation: Animator) {
                    textView.text = formatScore(newScore)
                    if (textView.id == R.id.tvMyScore) scoreAnimatorMy = null
                    else scoreAnimatorOpponent = null
                }
            })
        }
        if (textView.id == R.id.tvMyScore) scoreAnimatorMy = va
        else scoreAnimatorOpponent = va
        va.start()
    }

    private fun parseDisplayedScore(textView: TextView): Double {
        val raw = textView.text?.toString()?.replace(",", "")?.trim().orEmpty()
        return raw.toDoubleOrNull() ?: 0.0
    }

    private fun pulseScoreLabelAndCard(textView: TextView) {
        textView.animate().cancel()
        textView.scaleX = 1f
        textView.scaleY = 1f
        textView.animate()
            .scaleX(1.22f)
            .scaleY(1.22f)
            .setDuration(90L)
            .withEndAction {
                textView.animate().scaleX(1f).scaleY(1f).setDuration(180L).start()
            }
            .start()

        findScoreCard(textView)?.let { card ->
            card.animate().cancel()
            card.scaleX = 1f
            card.scaleY = 1f
            ObjectAnimator.ofPropertyValuesHolder(
                card,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.05f, 1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.05f, 1f)
            ).apply {
                duration = 320L
                interpolator = DecelerateInterpolator()
                start()
            }
        }
    }

    private fun findScoreCard(textView: TextView): CardView? {
        var v: View? = textView
        repeat(8) {
            v = (v?.parent as? View) ?: return null
            if (v is CardView) return v
        }
        return null
    }

    private fun formatScore(score: Double): String {
        return if (score == kotlin.math.floor(score)) score.toInt().toString()
        else "%.1f".format(score)
    }
}
