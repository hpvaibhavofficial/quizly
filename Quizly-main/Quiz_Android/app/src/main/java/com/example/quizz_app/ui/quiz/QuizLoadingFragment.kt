package com.example.quizz_app.ui.quiz

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import com.example.quizz_app.R
import com.example.quizz_app.dto.QuizResponse
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.utils.ApiErrorMessages
import com.example.quizz_app.utils.PendingQuizHolder
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class QuizLoadingFragment : Fragment(R.layout.fragment_quiz_loading) {

    private lateinit var loadingIdleContent: LinearLayout
    private lateinit var loadingErrorContent: LinearLayout
    private lateinit var progressBar: CircularProgressIndicator
    private lateinit var statusText: TextView
    private lateinit var retryButton: MaterialButton

    private lateinit var category: String
    private var timerSeconds: Int = 30
    private var questionCount: Int = 10
    private var difficulty: String = "medium"
    private var examMode: Boolean = false
    private var negativeMarkingRequested: Boolean = false
    private var quizMode: String = "SOLO"
    private var reasoningOnly: Boolean = false
    private var quizTone: String = "exam"

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadingIdleContent = view.findViewById(R.id.loadingIdleContent)
        loadingErrorContent = view.findViewById(R.id.loadingErrorContent)
        progressBar = view.findViewById(R.id.progressBar)
        statusText = view.findViewById(R.id.tvStatus)
        retryButton = view.findViewById(R.id.btnRetry)

        category = requireActivity().intent.getStringExtra("category") ?: "General Knowledge"
        timerSeconds = requireActivity().intent.getIntExtra("timerSeconds", 30)
        questionCount = requireActivity().intent.getIntExtra("questionCount", 10)
        difficulty = requireActivity().intent.getStringExtra("difficulty") ?: "medium"
        examMode = requireActivity().intent.getBooleanExtra("examMode", false)
        negativeMarkingRequested = requireActivity().intent.getBooleanExtra("negativeMarkingRequested", false)
        quizMode = requireActivity().intent.getStringExtra("quizMode") ?: "SOLO"
        reasoningOnly = requireActivity().intent.getBooleanExtra("reasoningOnly", false)
        quizTone = requireActivity().intent.getStringExtra("quizTone")?.trim()?.lowercase()
            ?.takeIf { it in setOf("exam", "practice", "fun") } ?: "exam"

        retryButton.setOnClickListener { startLoadingQuiz() }

        if (requireActivity().intent.getBooleanExtra("USE_PENDING_QUIZ", false)) {
            val pending = PendingQuizHolder.consume()
            if (pending != null) {
                val (quizResponse, timerSec) = pending
                openQuizScreen(quizResponse, timerSec)
                return
            }
        }

        startLoadingQuiz()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        dismissLoadingQuizDialog()
    }

    private fun showLoadingQuizDialog() {
        if (!isAdded) return
        LoadingQuizDialogFragment.newInstance(
            isCustomQuiz = requireActivity().intent.getBooleanExtra("USE_PENDING_QUIZ", false),
            category = category
        ).show(childFragmentManager, LoadingQuizDialogFragment.LOADING_QUIZ_DIALOG_TAG)
    }

    private fun dismissLoadingQuizDialog() {
        if (!isAdded) return
        (childFragmentManager.findFragmentByTag(LoadingQuizDialogFragment.LOADING_QUIZ_DIALOG_TAG) as? DialogFragment)?.dismiss()
    }

    private fun startLoadingQuiz() {
        showLoadingState()
        showLoadingQuizDialog()

        viewLifecycleOwner.lifecycleScope.launch {
            if (FirebaseAuth.getInstance().currentUser == null) {
                dismissLoadingQuizDialog()
                val ctx = context ?: return@launch
                showErrorState(ctx.getString(R.string.loading_error_auth))
                return@launch
            }
            try {
                val response = RetrofitClient.create(requireContext())
                    .startQuiz(
                        category = category,
                        questionCount = questionCount,
                        difficulty = difficulty,
                        useAI = true,
                        examMode = examMode,
                        negativeMarkingRequested = negativeMarkingRequested,
                        reasoningOnly = reasoningOnly,
                        tone = quizTone
                    )

                val ctx = context
                if (ctx == null || view == null) return@launch
                dismissLoadingQuizDialog()
                if (response.questions.isEmpty()) {
                    showErrorState(ctx.getString(R.string.loading_error_no_questions))
                    return@launch
                }

                openQuizScreen(response)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val ctx = context
                if (ctx == null || view == null) return@launch
                dismissLoadingQuizDialog()
                showErrorState(ApiErrorMessages.quizLoadFailed(ctx, e))
            }
        }
    }

    private fun showLoadingState() {
        val v = view ?: return
        v.setBackgroundResource(R.drawable.bg_quiz_loading_backdrop)
        loadingIdleContent.visibility = View.VISIBLE
        loadingErrorContent.visibility = View.GONE
        progressBar.visibility = View.GONE
    }

    private fun showErrorState(message: String) {
        val v = view ?: return
        v.setBackgroundResource(R.drawable.bg_quiz_loading_backdrop)
        loadingIdleContent.visibility = View.GONE
        loadingErrorContent.visibility = View.VISIBLE
        statusText.text = message
        retryButton.visibility = View.VISIBLE
    }

    private fun openQuizScreen(quizResponse: QuizResponse, timerSec: Int = timerSeconds) {
        if (!isAdded) return
        val bundle = Bundle().apply {
            putParcelable("quizData", quizResponse)
            putInt("timerSeconds", timerSec)
            putBoolean("examMode", examMode)
            putBoolean("negativeMarkingRequested", negativeMarkingRequested)
            putString("quizMode", quizMode)
        }

        NavHostFragment.findNavController(this)
            .navigate(R.id.action_quizLoadingFragment_to_quizFragment, bundle)
    }
}
