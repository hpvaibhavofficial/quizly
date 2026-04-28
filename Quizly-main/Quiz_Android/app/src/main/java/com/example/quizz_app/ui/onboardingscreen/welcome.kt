package com.example.quizz_app.ui.onboardingscreen

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.example.quizz_app.MainActivity
import com.example.quizz_app.R
import com.example.quizz_app.utils.SessionManager
import com.google.android.material.button.MaterialButton

class welcome : Fragment() {

    private lateinit var tvOnboardingEyebrow: TextView
    private lateinit var tvWelcomePrefix: TextView
    private lateinit var imageWelcomeLogo: ImageView
    private lateinit var tvTaglinePrimary: TextView
    private lateinit var tvTaglineSecondary: TextView
    private lateinit var rowWelcomeFeatures: HorizontalScrollView
    private lateinit var chipFeatureLearn: TextView
    private lateinit var chipFeatureTopics: TextView
    private lateinit var chipFeatureXp: TextView
    private lateinit var btnGetStarted: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_welcome, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bindViews(view)
        prepareInitialState()
        playEntryAnimations()
        btnGetStarted.setOnClickListener { v ->
            animateButtonPress(v) {
                SessionManager(requireContext()).setOnboardingCompleted(true)
                startActivity(Intent(requireContext(), MainActivity::class.java))
                requireActivity().finish()
            }
        }
    }

    private fun bindViews(view: View) {
        tvOnboardingEyebrow = view.findViewById(R.id.tvOnboardingEyebrow)
        tvWelcomePrefix = view.findViewById(R.id.tvWelcomePrefix)
        imageWelcomeLogo = view.findViewById(R.id.imageWelcomeLogo)
        tvTaglinePrimary = view.findViewById(R.id.tvTaglinePrimary)
        tvTaglineSecondary = view.findViewById(R.id.tvTaglineSecondary)
        rowWelcomeFeatures = view.findViewById(R.id.rowWelcomeFeatures)
        chipFeatureLearn = view.findViewById(R.id.chipFeatureLearn)
        chipFeatureTopics = view.findViewById(R.id.chipFeatureTopics)
        chipFeatureXp = view.findViewById(R.id.chipFeatureXp)
        btnGetStarted = view.findViewById(R.id.btnGetStarted)
    }

    private fun prepareInitialState() {
        listOf(
            tvOnboardingEyebrow,
            tvWelcomePrefix,
            imageWelcomeLogo,
            tvTaglinePrimary,
            tvTaglineSecondary,
            rowWelcomeFeatures,
            btnGetStarted
        ).forEach {
            it.alpha = 0f
            it.translationY = 36f
        }
        imageWelcomeLogo.scaleX = 0.88f
        imageWelcomeLogo.scaleY = 0.88f
        chipFeatureLearn.alpha = 0f
        chipFeatureTopics.alpha = 0f
        chipFeatureXp.alpha = 0f
        chipFeatureLearn.translationY = 20f
        chipFeatureTopics.translationY = 20f
        chipFeatureXp.translationY = 20f
        btnGetStarted.scaleX = 0.92f
        btnGetStarted.scaleY = 0.92f
    }

    private fun playEntryAnimations() {
        val ease = AccelerateDecelerateInterpolator()
        val overshoot = OvershootInterpolator(1.05f)

        animateIn(tvOnboardingEyebrow, delay = 80, duration = 420, interpolator = ease)

        animateIn(tvWelcomePrefix, delay = 160, duration = 480, interpolator = ease)

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(imageWelcomeLogo, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(imageWelcomeLogo, View.TRANSLATION_Y, 40f, 0f),
                ObjectAnimator.ofFloat(imageWelcomeLogo, View.SCALE_X, 0.88f, 1f),
                ObjectAnimator.ofFloat(imageWelcomeLogo, View.SCALE_Y, 0.88f, 1f)
            )
            duration = 560
            startDelay = 220
            interpolator = overshoot
            start()
        }

        animateIn(tvTaglinePrimary, delay = 360, duration = 500, interpolator = ease)
        animateIn(tvTaglineSecondary, delay = 460, duration = 500, interpolator = ease)

        rowWelcomeFeatures.animate().cancel()
        rowWelcomeFeatures.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(520)
            .setDuration(420)
            .setInterpolator(ease)
            .start()

        staggerChip(chipFeatureLearn, 580)
        staggerChip(chipFeatureTopics, 660)
        staggerChip(chipFeatureXp, 740)

        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(btnGetStarted, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(btnGetStarted, View.TRANSLATION_Y, 48f, 0f),
                ObjectAnimator.ofFloat(btnGetStarted, View.SCALE_X, 0.92f, 1f),
                ObjectAnimator.ofFloat(btnGetStarted, View.SCALE_Y, 0.92f, 1f)
            )
            duration = 480
            startDelay = 780
            interpolator = overshoot
            start()
        }
    }

    private fun animateIn(
        target: View,
        delay: Long,
        duration: Long,
        interpolator: android.view.animation.Interpolator
    ) {
        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(target, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, 36f, 0f)
            )
            this.duration = duration
            startDelay = delay
            this.interpolator = interpolator
            start()
        }
    }

    private fun staggerChip(chip: TextView, delay: Long) {
        AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(chip, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(chip, View.TRANSLATION_Y, 20f, 0f)
            )
            duration = 340
            startDelay = delay
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun animateButtonPress(view: View, action: () -> Unit) {
        AnimatorSet().apply {
            playSequentially(
                AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 0.96f),
                        ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 0.96f)
                    )
                    duration = 100
                },
                AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(view, View.SCALE_X, 0.96f, 1f),
                        ObjectAnimator.ofFloat(view, View.SCALE_Y, 0.96f, 1f)
                    )
                    duration = 120
                }
            )
            start()
        }
        view.postDelayed({ action() }, 160)
    }
}
