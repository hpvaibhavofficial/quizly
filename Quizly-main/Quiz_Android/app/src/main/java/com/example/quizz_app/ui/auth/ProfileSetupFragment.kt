package com.example.quizz_app.ui.auth

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.quizz_app.R
import com.example.quizz_app.remote.FirebaseIdTokenProvider
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.remote.UpdateProfileRequest
import com.example.quizz_app.utils.ApiErrorMessages
import com.example.quizz_app.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileSetupFragment : Fragment(R.layout.fragment_profile_setup) {

    companion object {
        private const val TAG = "ProfileSetup"
        const val ARG_FORCE_LANGUAGE_AFTER = "force_language_after"
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val nameLayout = view.findViewById<TextInputLayout>(R.id.nameInputLayout)
        val editName = view.findViewById<TextInputEditText>(R.id.editName)
        val btnContinue = view.findViewById<MaterialButton>(R.id.btnContinue)
        val loading = view.findViewById<ProgressBar>(R.id.loadingIndicator)

        // Read forceLanguage from both arg and session (survives app restart)
        val session = SessionManager(requireContext())
        val forceLanguageAfter =
            arguments?.getBoolean(ARG_FORCE_LANGUAGE_AFTER) == true ||
                session.getProfileSetupForceLanguageAfter()

        // Pre-fill from Firebase if the user already has a name (e.g. email/password registration)
        FirebaseAuth.getInstance().currentUser?.displayName?.takeIf { it.isNotBlank() }?.let {
            editName.setText(it)
        }

        btnContinue.setOnClickListener {
            val name = editName.text.toString().trim()
            when {
                name.isEmpty() -> { nameLayout.error = getString(R.string.profile_setup_name_error_empty); return@setOnClickListener }
                name.length > 50 -> { nameLayout.error = getString(R.string.profile_setup_name_error_long); return@setOnClickListener }
            }
            nameLayout.error = null

            val firebaseUser = FirebaseAuth.getInstance().currentUser
            if (firebaseUser == null) {
                Toast.makeText(requireContext(), R.string.toast_no_user_logged_in, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            loading.isVisible = true
            btnContinue.isEnabled = false

            // Step 1: set display name in Firebase (local, quick)
            firebaseUser.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(name).build()
            ).addOnSuccessListener {
                lifecycleScope.launch {
                    try {
                        // Step 2: save to backend with retries
                        withContext(Dispatchers.IO) {
                            val sm = SessionManager(requireContext())
                            var lastError: Exception? = null
                            for (attempt in 0 until 3) {
                                FirebaseIdTokenProvider.suspendGetFreshToken(sm)
                                try {
                                    RetrofitClient.create(requireContext())
                                        .updateProfile(UpdateProfileRequest(name))
                                    lastError = null
                                    break
                                } catch (e: Exception) {
                                    lastError = e
                                    Log.w(TAG, "PATCH /me attempt $attempt failed: ${e.message}")
                                    if (attempt < 2) delay(500L * (attempt + 1))
                                }
                            }
                            if (lastError != null) throw lastError!!
                        }

                        Log.d(TAG, "PATCH /me succeeded, fetching /me to decide next step")

                        // Step 3: re-fetch /me to decide next step via same logic as post-login
                        val me = AuthFlow.fetchMeWithRetry(this@ProfileSetupFragment)
                        if (!isAdded) return@launch

                        loading.isVisible = false
                        btnContinue.isEnabled = true

                        val sm = SessionManager(requireContext())
                        when {
                            // Server says language still needed
                            me != null && me.needsOnboarding == true -> {
                                Log.d(TAG, "after name save: needsOnboarding=true → language screen")
                                parentFragmentManager.beginTransaction()
                                    .replace(R.id.container, LanguageOnboardingFragment())
                                    .commit()
                            }
                            // /me failed but we were told to force language (e.g. new Google user)
                            me == null && forceLanguageAfter -> {
                                Log.d(TAG, "after name save: /me null but forceLang=true → language screen")
                                parentFragmentManager.beginTransaction()
                                    .replace(R.id.container, LanguageOnboardingFragment())
                                    .commit()
                            }
                            // Onboarding done (legacy user or /me says complete)
                            else -> {
                                Log.d(TAG, "after name save: onboarding done → home")
                                sm.setProfileSetupComplete(true)
                                sm.clearProfileSetupForceLanguageAfter()
                                AuthFlow.startMainAndFinish(this@ProfileSetupFragment)
                            }
                        }

                    } catch (e: Exception) {
                        if (isAdded) {
                            Log.e(TAG, "PATCH /me (display name) failed after retries", e)
                            loading.isVisible = false
                            btnContinue.isEnabled = true
                            Toast.makeText(
                                requireContext(),
                                ApiErrorMessages.profileSaveFailed(requireContext(), e),
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }.addOnFailureListener { e ->
                loading.isVisible = false
                btnContinue.isEnabled = true
                Toast.makeText(
                    requireContext(),
                    getString(R.string.toast_failed_generic, e.message ?: ""),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
