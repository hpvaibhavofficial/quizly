package com.example.quizz_app.ui.result

import android.animation.ObjectAnimator
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.quizz_app.R
import com.example.quizz_app.dto.QuizSubmitRequest
import com.example.quizz_app.dto.QuizSubmitResponse
import com.example.quizz_app.remote.FirebaseIdTokenProvider
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.utils.ApiErrorMessages
import com.example.quizz_app.utils.PendingQuizSubmitHolder
import com.example.quizz_app.utils.QuizServerSync
import com.example.quizz_app.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ResultFragment : Fragment(R.layout.fragment_result_tabs) {

    private val vm: ResultFlowViewModel by viewModels()

    companion object {
        private const val TAG = "ResultFragment"
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val score = arguments?.getInt("score") ?: 0
        val total = arguments?.getInt("total") ?: 0
        val wrongCount = arguments?.getInt("wrongCount") ?: 0
        val unansweredCount = arguments?.getInt("unansweredCount") ?: 0
        val examMode = arguments?.getBoolean("examMode") ?: false
        val negativeMarkingRequested = arguments?.getBoolean("negativeMarkingRequested") ?: false

        val pending = PendingQuizSubmitHolder.consume()
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        vm.initFrom(
            score = score,
            total = total,
            wrongCount = wrongCount,
            unansweredCount = unansweredCount,
            examMode = examMode,
            negativeMarkingRequested = negativeMarkingRequested,
            pending = pending,
            signedIn = uid != null
        )

        val title = view.findViewById<TextView>(R.id.tvResultTopicTitle)
        val topicLine = pending?.category?.takeIf { it.isNotBlank() } ?: ""
        title.text = topicLine
        title.visibility = if (topicLine.isEmpty()) View.GONE else View.VISIBLE

        val tabLayout = view.findViewById<TabLayout>(R.id.resultTabLayout)
        val pager = view.findViewById<ViewPager2>(R.id.resultViewPager)
        pager.adapter = ResultPagerAdapter(this, vm.showTopicLeaderboard)

        val tabTitles = mutableListOf(
            getString(R.string.result_tab_analysis),
            getString(R.string.result_tab_solutions)
        )
        if (vm.showTopicLeaderboard) {
            tabTitles.add(getString(R.string.result_tab_leaderboard))
        }
        TabLayoutMediator(tabLayout, pager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()

        view.findViewById<MaterialButton>(R.id.btnContinue).setOnClickListener {
            requireActivity().finish()
        }

        val confettiView = view.findViewById<ImageView>(R.id.confettiView)
        loadConfettiAndAnimateFromBottom(confettiView)

        if (pending != null && uid != null) {
            vm.postSyncInProgress(true)
            vm.postSyncFailed(false)
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val body = QuizSubmitRequest(
                        category = pending.category,
                        questions = pending.answers,
                        timerSecondsPerQuestion = pending.timerSeconds,
                        quizMode = pending.quizMode
                    )
                    val res = submitQuizWithRetry(body)
                    if (res != null) {
                        vm.postSyncFailed(false)
                        if (pending.examMode) {
                            val exam = QuizServerSync.fetchExamScore(
                                requireContext().applicationContext,
                                pending.questionsForExam,
                                pending.answers,
                                examMode = true,
                                negativeMarkingRequested = pending.negativeMarkingRequested
                            )
                            vm.postExamScoreResponse(exam)
                        }
                        vm.postSubmitResponse(res)
                    } else {
                        vm.postSubmitResponse(null)
                        vm.postSyncFailed(true)
                    }
                } finally {
                    vm.postSyncInProgress(false)
                }
            }
        } else {
            vm.postSyncInProgress(false)
            if (pending != null && uid == null) {
                vm.postSyncFailed(false)
                vm.postSubmitResponse(null)
            } else {
                vm.postSyncFailed(false)
            }
        }
    }

    /**
     * Fresh Firebase token + retries — same failure modes as PATCH /me after sign-in (401 / 500 / transient).
     */
    private suspend fun submitQuizWithRetry(body: QuizSubmitRequest): QuizSubmitResponse? {
        val ctx = requireContext()
        val sm = SessionManager(ctx)
        var lastError: Exception? = null
        repeat(4) { attempt ->
            withContext(Dispatchers.IO) {
                FirebaseIdTokenProvider.suspendGetFreshToken(sm)
            }
            try {
                return withContext(Dispatchers.IO) {
                    RetrofitClient.create(ctx).submitQuiz(body)
                }
            } catch (e: Exception) {
                lastError = e
                val detail = ApiErrorMessages.springErrorDetail(e)
                Log.w(
                    TAG,
                    "submitQuiz attempt $attempt failed: ${e.message}" +
                        if (detail != null) " — $detail" else ""
                )
                if (attempt < 3) delay(listOf(400L, 800L, 1500L)[attempt])
            }
        }
        Log.e(TAG, "submitQuiz failed after retries", lastError)
        return null
    }

    private fun loadConfettiAndAnimateFromBottom(confettiView: ImageView) {
        Glide.with(requireContext())
            .asGif()
            .load(R.drawable.confetti)
            .into(object : CustomTarget<GifDrawable>() {
                override fun onResourceReady(
                    resource: GifDrawable,
                    transition: Transition<in GifDrawable>?
                ) {
                    resource.setLoopCount(GifDrawable.LOOP_FOREVER)
                    confettiView.setImageDrawable(resource)
                    resource.start()
                    confettiView.visibility = View.VISIBLE
                    confettiView.post {
                        val fromY = requireView().height.toFloat()
                        confettiView.translationY = fromY
                        ObjectAnimator.ofFloat(confettiView, View.TRANSLATION_Y, fromY, 0f).apply {
                            duration = 2200
                            start()
                        }
                    }
                }

                override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {}
            })
    }
}
