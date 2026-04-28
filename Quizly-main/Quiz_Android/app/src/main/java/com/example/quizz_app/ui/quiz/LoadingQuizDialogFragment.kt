package com.example.quizz_app.ui.quiz

import android.app.Dialog
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.WindowCompat
import androidx.fragment.app.DialogFragment
import com.airbnb.lottie.LottieAnimationView
import com.google.android.material.chip.Chip
import com.example.quizz_app.R

/**
 * Polished loading dialog (Material-style) while a quiz is generated—distinct copy for
 * static (AI topic) vs custom (PDF) flows.
 */
class LoadingQuizDialogFragment : DialogFragment() {

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        return super.onCreateDialog(savedInstanceState).apply {
            setCancelable(false)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_loading_quiz, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val isCustom = arguments?.getBoolean(ARG_CUSTOM) == true
        val category = arguments?.getString(ARG_CATEGORY).orEmpty()

        val surface = view.findViewById<View>(R.id.loading_dialog_surface)
        // Dialog window context can resolve @drawable-night incorrectly; activity follows DayNight.
        val surfaceBgRes = if (isCustom) {
            R.drawable.bg_loading_dialog_gradient_custom
        } else {
            R.drawable.bg_loading_dialog_gradient
        }
        surface.background = AppCompatResources.getDrawable(requireActivity(), surfaceBgRes)

        view.findViewById<View>(R.id.loadingQuizGlowRing)?.background =
            AppCompatResources.getDrawable(requireActivity(), R.drawable.bg_circle_glow)

        val eyebrow = view.findViewById<TextView>(R.id.loadingQuizEyebrow)
        val title = view.findViewById<TextView>(R.id.loadingQuizMessage)
        val subtitle = view.findViewById<TextView>(R.id.loadingQuizSubtitle)
        val chip = view.findViewById<Chip>(R.id.loadingQuizTopicChip)

        if (isCustom) {
            eyebrow.setText(R.string.loading_dialog_eyebrow_custom)
            title.setText(R.string.loading_dialog_custom_title)
            subtitle.setText(R.string.loading_dialog_custom_subtitle)
        } else {
            eyebrow.setText(R.string.loading_dialog_eyebrow)
            title.setText(R.string.loading_dialog_static_title)
            subtitle.setText(R.string.loading_dialog_static_subtitle)
        }

        if (category.isNotBlank()) {
            chip.visibility = View.VISIBLE
            chip.text = getString(R.string.loading_dialog_topic_chip, category.trim())
        } else {
            chip.visibility = View.GONE
        }

        view.findViewById<LottieAnimationView>(R.id.loadingQuizLottie).apply {
            playAnimation()
        }

        val card = view.findViewById<View>(R.id.loading_quiz_card)
        card.alpha = 0f
        card.translationY = 24f
        card.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(280)
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .start()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            setBackgroundDrawable(ColorDrawable(Color.parseColor("#73000000")))
            val cfg = requireContext().resources.configuration
            val night = cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                Configuration.UI_MODE_NIGHT_YES
            WindowCompat.getInsetsController(this, decorView).apply {
                isAppearanceLightStatusBars = !night
            }
        }
    }

    companion object {
        const val LOADING_QUIZ_DIALOG_TAG = "LoadingQuizDialog"

        private const val ARG_CUSTOM = "arg_custom_quiz"
        private const val ARG_CATEGORY = "arg_category"

        fun newInstance(isCustomQuiz: Boolean, category: String): LoadingQuizDialogFragment {
            return LoadingQuizDialogFragment().apply {
                arguments = Bundle().apply {
                    putBoolean(ARG_CUSTOM, isCustomQuiz)
                    putString(ARG_CATEGORY, category)
                }
            }
        }
    }
}
