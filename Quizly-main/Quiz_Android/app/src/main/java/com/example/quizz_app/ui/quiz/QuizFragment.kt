package com.example.quizz_app.ui.quiz

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.NavHostFragment
import com.example.quizz_app.R
import com.example.quizz_app.dto.Question
import com.example.quizz_app.dto.QuizResponse
import com.example.quizz_app.utils.QuizFeedbackHelper
import com.example.quizz_app.dto.QuestionAnswerDto
import com.example.quizz_app.utils.PendingQuizSubmit
import com.example.quizz_app.utils.PendingQuizSubmitHolder
import com.example.quizz_app.utils.applyQuestionStemTextSize
import com.example.quizz_app.utils.formatPyqSourceLine
import com.google.android.material.button.MaterialButton
import androidx.cardview.widget.CardView
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.progressindicator.CircularProgressIndicator

class QuizFragment : Fragment(R.layout.fragment_quiz) {

    private lateinit var quizResponse: QuizResponse
    private lateinit var questions: List<Question>

    private var currentIndex = 0
    /** Per-question selection; key present = answered (including empty set for multi wrong). */
    private val selectedAnswers = mutableMapOf<Int, Set<Int>>()
    private var timerSeconds = 30
    private var countDownTimer: CountDownTimer? = null
    private var hasAnsweredCurrent = false
    private var examMode: Boolean = false
    private var negativeMarkingRequested: Boolean = false
    private var quizMode: String = "SOLO"

    private lateinit var tvProgress: TextView
    private lateinit var tvQuestion: TextView
    private lateinit var tvQuestionSource: TextView
    private var tvMultiSelectHint: TextView? = null
    private lateinit var questionCard: View
    private lateinit var optionsContainer: LinearLayout
    private lateinit var timerCircular: CircularProgressIndicator
    private lateinit var tvTimerCount: TextView
    private lateinit var btnSubmitAnswer: MaterialButton

    private var multiSelectBuffer = mutableSetOf<Int>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        quizResponse = requireArguments().getParcelable("quizData")!!
        questions = quizResponse.questions
        timerSeconds = arguments?.getInt("timerSeconds", 30) ?: 30
        examMode = arguments?.getBoolean("examMode", false) ?: false
        negativeMarkingRequested = arguments?.getBoolean("negativeMarkingRequested", false) ?: false
        quizMode = arguments?.getString("quizMode") ?: "SOLO"

        Log.d(
            "QuizFragment",
            "Received quiz with ${questions.size} questions, timer: ${timerSeconds}s, examMode=$examMode, negative=$negativeMarkingRequested"
        )

        tvProgress = view.findViewById(R.id.tvProgress)
        tvQuestion = view.findViewById(R.id.tvQuestion)
        tvQuestionSource = view.findViewById(R.id.tvQuestionSource)
        tvMultiSelectHint = view.findViewById(R.id.tvMultiSelectHint)
        questionCard = view.findViewById(R.id.questionCard)
        optionsContainer = view.findViewById(R.id.optionsContainer)
        timerCircular = view.findViewById(R.id.timerCircular)
        tvTimerCount = view.findViewById(R.id.tvTimerCount)
        btnSubmitAnswer = view.findViewById(R.id.btnSubmitAnswer)

        QuizFeedbackHelper.init(requireContext())
        showQuestion()
    }

    override fun onDestroyView() {
        countDownTimer?.cancel()
        countDownTimer = null
        QuizFeedbackHelper.release()
        super.onDestroyView()
    }

    private fun showQuestion() {
        hasAnsweredCurrent = false
        val question = questions[currentIndex]
        val multi = question.isMultiSelect()

        tvProgress.text = "Question ${currentIndex + 1} / ${questions.size}"
        val sourceLine = formatPyqSourceLine(requireContext(), question.sourceLabel, question.sourceYear)
        val d = resources.displayMetrics.density
        val padH = (32 * d).toInt()
        val padBottom = (32 * d).toInt()
        if (sourceLine != null) {
            tvQuestionSource.text = sourceLine
            tvQuestionSource.visibility = View.VISIBLE
            tvQuestion.setPadding(padH, (8 * d).toInt(), padH, padBottom)
        } else {
            tvQuestionSource.visibility = View.GONE
            tvQuestion.setPadding(padH, padBottom, padH, padBottom)
        }
        tvQuestion.text = question.question
        tvQuestion.applyQuestionStemTextSize(question.question)
        tvMultiSelectHint?.visibility = if (multi) View.VISIBLE else View.GONE

        optionsContainer.removeAllViews()

        if (multi) {
            btnSubmitAnswer.visibility = View.VISIBLE
            btnSubmitAnswer.isEnabled = true
            multiSelectBuffer.clear()
            question.options.forEachIndexed { index, option ->
                val row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_quiz_option_multi, optionsContainer, false) as CardView
                val cb = row.findViewById<MaterialCheckBox>(R.id.cbOption)
                val tvLetter = row.findViewById<TextView>(R.id.tvOptionLetter)
                val tvOpt = row.findViewById<TextView>(R.id.tvOption)
                val letters = listOf("A", "B", "C", "D", "E", "F", "G", "H")
                tvLetter.text = letters.getOrElse(index) { "" }
                tvOpt.text = option
                cb.isChecked = false
                cb.setOnCheckedChangeListener { _, isChecked ->
                    if (!hasAnsweredCurrent) {
                        if (isChecked) multiSelectBuffer.add(index) else multiSelectBuffer.remove(index)
                    }
                }
                row.setOnClickListener {
                    if (!hasAnsweredCurrent) {
                        cb.isChecked = !cb.isChecked
                    }
                }
                optionsContainer.addView(row)
            }
            btnSubmitAnswer.setOnClickListener {
                if (!hasAnsweredCurrent) {
                    submitMultiAnswer(question)
                }
            }
        } else {
            btnSubmitAnswer.visibility = View.GONE
            val optionLetters = listOf("A", "B", "C", "D")
            question.options.forEachIndexed { index, option ->
                val optionView = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_quiz_option, optionsContainer, false) as CardView

                optionView.findViewById<TextView>(R.id.tvOptionLetter)?.text =
                    optionLetters.getOrElse(index) { "" }
                optionView.findViewById<TextView>(R.id.tvOption)?.text = option

                optionView.setOnClickListener {
                    if (!hasAnsweredCurrent) {
                        QuizFeedbackHelper.tapHaptic(optionView)
                        hasAnsweredCurrent = true
                        countDownTimer?.cancel()
                        selectedAnswers[currentIndex] = setOf(index)
                        highlightSelectedOption(optionView, index == question.correct)
                        optionView.postDelayed({ moveToNextQuestion() }, 600)
                    }
                }

                optionsContainer.addView(optionView)
            }
        }

        startTimer()
    }

    private fun submitMultiAnswer(question: Question) {
        hasAnsweredCurrent = true
        countDownTimer?.cancel()
        selectedAnswers[currentIndex] = multiSelectBuffer.toSet()
        val correctSet = question.correctOptionSet()
        highlightMultiOptions(question, correctSet)
        btnSubmitAnswer.isEnabled = false
        disableMultiOptions()
        view?.postDelayed({ moveToNextQuestion() }, 800)
    }

    private fun highlightMultiOptions(question: Question, correctSet: Set<Int>) {
        val selected = multiSelectBuffer
        for (i in 0 until optionsContainer.childCount) {
            val row = optionsContainer.getChildAt(i) as CardView
            val idx = i
            val isCorrect = correctSet.contains(idx)
            val wronglySelected = selected.contains(idx) && !isCorrect
            val color = when {
                isCorrect -> requireContext().getColor(R.color.correctOption)
                wronglySelected -> requireContext().getColor(R.color.wrongOption)
                else -> requireContext().getColor(R.color.cardStroke)
            }
            row.setCardBackgroundColor(if (isCorrect || wronglySelected) color.let { android.graphics.Color.argb(40, android.graphics.Color.red(it), android.graphics.Color.green(it), android.graphics.Color.blue(it)) } else requireContext().getColor(R.color.mp_bg_card))
            if (isCorrect) animateCorrectPulse(row) else if (wronglySelected) animateWrongShake(row)
        }
        val allRight = selected == correctSet
        if (allRight) {
            QuizFeedbackHelper.playCorrect(optionsContainer.getChildAt(0))
        } else {
            QuizFeedbackHelper.playWrong(optionsContainer.getChildAt(0))
        }
    }

    private fun disableMultiOptions() {
        for (i in 0 until optionsContainer.childCount) {
            val row = optionsContainer.getChildAt(i)
            row.findViewById<MaterialCheckBox>(R.id.cbOption)?.isEnabled = false
            row.isClickable = false
        }
    }

    private fun highlightSelectedOption(card: CardView, isCorrect: Boolean) {
        if (isCorrect) QuizFeedbackHelper.playCorrect(card) else QuizFeedbackHelper.playWrong(card)
        val color = if (isCorrect) {
            requireContext().getColor(R.color.correctOption)
        } else {
            requireContext().getColor(R.color.wrongOption)
        }
        card.setCardBackgroundColor(android.graphics.Color.argb(40, android.graphics.Color.red(color), android.graphics.Color.green(color), android.graphics.Color.blue(color)))
        if (isCorrect) animateCorrectPulse(card) else animateWrongShake(card)
    }

    private fun animateCorrectPulse(view: View) {
        val scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.08f, 1f)
        val scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.08f, 1f)
        ObjectAnimator.ofPropertyValuesHolder(view, scaleX, scaleY).apply {
            duration = 250
            start()
        }
    }

    private fun animateWrongShake(view: View) {
        ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0f, -14f, 14f, -10f, 10f, 0f).apply {
            duration = 380
            start()
        }
    }

    private fun startTimer() {
        countDownTimer?.cancel()

        val totalMs = timerSeconds * 1000L
        tvTimerCount.text = timerSeconds.toString()
        timerCircular.progress = 100

        countDownTimer = object : CountDownTimer(totalMs, 100) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = (millisUntilFinished / 1000).toInt() + 1
                tvTimerCount.text = secondsLeft.toString()
                val progress = ((millisUntilFinished.toFloat() / totalMs) * 100).toInt()
                timerCircular.progress = progress
            }

            override fun onFinish() {
                tvTimerCount.text = "0"
                timerCircular.progress = 0
                onTimerExpired()
            }
        }.start()
    }

    private fun onTimerExpired() {
        if (!hasAnsweredCurrent) {
            hasAnsweredCurrent = true
            countDownTimer?.cancel()
            val q = questions[currentIndex]
            if (q.isMultiSelect()) {
                // Unanswered multi: no entry in selectedAnswers
                disableMultiOptions()
                btnSubmitAnswer.isEnabled = false
            } else {
                disableOptions()
            }
            view?.postDelayed({ moveToNextQuestion() }, 800)
        }
    }

    private fun disableOptions() {
        for (i in 0 until optionsContainer.childCount) {
            val child = optionsContainer.getChildAt(i)
            child.isEnabled = false
            child.alpha = 0.5f
        }
    }

    private fun moveToNextQuestion() {
        if (currentIndex < questions.size - 1) {
            runQuestionTransition {
                currentIndex++
                showQuestion()
            }
        } else {
            openResultScreen()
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

    private fun openResultScreen() {
        val score = calculateScore()
        val answeredCount = selectedAnswers.size
        val wrongCount = (answeredCount - score).coerceAtLeast(0)
        val unansweredCount = (questions.size - answeredCount).coerceAtLeast(0)

        val bundle = Bundle().apply {
            putInt("score", score)
            putInt("total", questions.size)
            putInt("wrongCount", wrongCount)
            putInt("unansweredCount", unansweredCount)
            putBoolean("examMode", examMode)
            putBoolean("negativeMarkingRequested", negativeMarkingRequested)
        }

        val answers = questions.indices.map { i ->
            val q = questions[i]
            val sel = selectedAnswers[i]
            if (q.isMultiSelect()) {
                QuestionAnswerDto(
                    selectedOption = -1,
                    selectedOptions = sel?.sorted(),
                    correctOption = q.correct,
                    correctOptions = q.correctAnswers?.sorted() ?: listOf(q.correct).sorted()
                )
            } else {
                QuestionAnswerDto(
                    selectedOption = sel?.firstOrNull() ?: -1,
                    selectedOptions = null,
                    correctOption = q.correct,
                    correctOptions = q.correctAnswers?.takeIf { it.size > 1 }?.sorted()
                )
            }
        }
        PendingQuizSubmitHolder.set(
            PendingQuizSubmit(
                category = quizResponse.category,
                timerSeconds = timerSeconds,
                quizMode = quizMode,
                examMode = examMode,
                negativeMarkingRequested = negativeMarkingRequested,
                answers = answers,
                questionsForExam = questions
            )
        )

        NavHostFragment.findNavController(this)
            .navigate(R.id.action_quizFragment_to_resultFragment, bundle)
    }

    private fun calculateScore(): Int {
        var score = 0
        for (i in questions.indices) {
            val sel = selectedAnswers[i] ?: continue
            if (sel == questions[i].correctOptionSet()) score++
        }
        return score
    }
}
