package com.example.quizz_app.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import android.graphics.Color
import androidx.appcompat.R as AppCompatR
import androidx.core.view.isVisible
import com.google.android.material.color.MaterialColors
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.quizz_app.R
import com.example.quizz_app.remote.OnboardingCompleteRequest
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.utils.AppLocaleHelper
import com.example.quizz_app.utils.SessionManager
import com.google.android.material.button.MaterialButton
import androidx.cardview.widget.CardView
import com.google.android.material.progressindicator.LinearProgressIndicator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LanguageOnboardingFragment : Fragment(R.layout.fragment_language_onboarding) {

    private var selectedTag: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val btnBack = view.findViewById<ImageButton>(R.id.btnLanguageOnboardingBack)
        val progress = view.findViewById<LinearProgressIndicator>(R.id.onboardingProgress)
        val cardEn = view.findViewById<CardView>(R.id.cardLanguageEn)
        val cardHi = view.findViewById<CardView>(R.id.cardLanguageHi)
        val radioEn = view.findViewById<android.widget.RadioButton>(R.id.radioLanguageEn)
        val radioHi = view.findViewById<android.widget.RadioButton>(R.id.radioLanguageHi)
        val btnContinue = view.findViewById<MaterialButton>(R.id.btnLanguageContinue)
        val loading = view.findViewById<View>(R.id.languageOnboardingLoading)

        progress.max = 100
        progress.progress = 100

        val selectedColor = MaterialColors.getColor(cardEn, AppCompatR.attr.colorPrimary)
        val defaultBg = cardEn.cardBackgroundColor.defaultColor

        btnBack.setOnClickListener {
            AuthFlow.showProfileSetup(this@LanguageOnboardingFragment, forceLanguageAfterProfile = true)
        }

        fun applySelection(tag: String) {
            selectedTag = tag
            val isEn = tag == "en"
            cardEn.setCardBackgroundColor(if (isEn) Color.argb(25, Color.red(selectedColor), Color.green(selectedColor), Color.blue(selectedColor)) else defaultBg)
            cardHi.setCardBackgroundColor(if (!isEn) Color.argb(25, Color.red(selectedColor), Color.green(selectedColor), Color.blue(selectedColor)) else defaultBg)
            cardEn.cardElevation = if (isEn) 6f * resources.displayMetrics.density else 0f
            cardHi.cardElevation = if (!isEn) 6f * resources.displayMetrics.density else 0f
            radioEn.isChecked = isEn
            radioHi.isChecked = !isEn
            btnContinue.isEnabled = true
        }

        cardEn.setOnClickListener { applySelection("en") }
        cardHi.setOnClickListener { applySelection("hi") }

        btnContinue.setOnClickListener {
            val tag = selectedTag ?: return@setOnClickListener
            loading.isVisible = true
            btnContinue.isEnabled = false
            lifecycleScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        RetrofitClient.create(requireContext())
                            .completeOnboarding(OnboardingCompleteRequest(tag))
                    }
                    AppLocaleHelper.setLocale(requireContext(), tag)
                    val sm = SessionManager(requireContext())
                    sm.setProfileSetupComplete(true)
                    sm.clearProfileSetupForceLanguageAfter()
                    if (isAdded) {
                        AuthFlow.startMainAndFinish(this@LanguageOnboardingFragment)
                    }
                } catch (_: Exception) {
                    if (isAdded) {
                        loading.isVisible = false
                        btnContinue.isEnabled = true
                        Toast.makeText(
                            requireContext(),
                            R.string.language_onboarding_save_failed,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }
}
