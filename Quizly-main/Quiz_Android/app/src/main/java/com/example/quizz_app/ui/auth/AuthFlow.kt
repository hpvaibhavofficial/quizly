package com.example.quizz_app.ui.auth

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.example.quizz_app.MainActivity2
import com.example.quizz_app.R
import com.example.quizz_app.remote.MeResponse
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.utils.AppLocaleHelper
import com.example.quizz_app.utils.SessionManager
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object AuthFlow {

    private const val TAG = "AuthFlow"

    // ─────────────────────────────────────────────────────
    // /me with retry + fresh token on each attempt
    // ─────────────────────────────────────────────────────

    suspend fun fetchMeWithRetry(context: Context): MeResponse? {
        val session = SessionManager(context)
        val delaysMs = listOf(500L, 1000L, 2000L)
        repeat(4) { attempt ->
            // Token is attached in [AuthInterceptor]; no separate refresh here (avoids double fetch).
            try {
                val me = withContext(Dispatchers.IO) { RetrofitClient.create(context).me() }
                Log.d(TAG, "fetchMe ok on attempt $attempt: needsOnboarding=${me.needsOnboarding} name='${me.displayName}'")
                return me
            } catch (e: Exception) {
                Log.w(TAG, "fetchMe attempt $attempt failed: ${e.message}")
            }
            if (attempt < delaysMs.size) delay(delaysMs[attempt])
        }
        return null
    }

    suspend fun fetchMeWithRetry(fragment: Fragment): MeResponse? =
        fetchMeWithRetry(fragment.requireContext())

    // ─────────────────────────────────────────────────────
    // Central routing after any sign-in
    // ─────────────────────────────────────────────────────

    /**
     * Call this after every successful sign-in (Google or email/password).
     *
     * Decision tree:
     *  1. Try /me (up to 4 attempts).
     *  2. If /me fails → use local session as fallback:
     *       - Previously completed setup  → go home (existing user, server temporarily down)
     *       - Never completed setup       → profile setup (new user)
     *  3. If /me succeeds:
     *       - needsOnboarding = true:
     *             no name  → profile setup (language is forced after)
     *             has name → language screen
     *       - needsOnboarding = false (done / legacy):
     *             no name  → profile setup (no forced language — legacy user missing name)
     *             has name → home
     */
    suspend fun routeAfterAuthenticated(fragment: Fragment) {
        val session = SessionManager(fragment.requireContext())
        session.setLoggedIn(true)
        FirebaseAuth.getInstance().currentUser?.uid?.let { session.saveUserId(it) }

        val me = fetchMeWithRetry(fragment)

        // ── /me failed ──────────────────────────────────────────────────────────
        if (me == null) {
            Log.w(TAG, "routeAfterAuthenticated: /me failed after retries, using local fallback")
            withContext(Dispatchers.Main) {
                if (!fragment.isAdded) return@withContext
                if (session.isProfileSetupComplete()) {
                    // Existing user — server temporarily unreachable, let them in
                    Log.d(TAG, "fallback: existing user → home")
                    startMainAndFinish(fragment)
                } else {
                    // New / never-completed — keep forceLanguage flag if it was already set
                    val forceLang = session.getProfileSetupForceLanguageAfter()
                    Log.d(TAG, "fallback: new/incomplete user → profile setup (forceLang=$forceLang)")
                    Toast.makeText(
                        fragment.requireContext(),
                        R.string.auth_me_fetch_fallback_profile,
                        Toast.LENGTH_LONG
                    ).show()
                    showProfileSetup(fragment, forceLanguageAfterProfile = forceLang)
                }
            }
            return
        }

        // ── /me succeeded ───────────────────────────────────────────────────────
        applyLocaleFromMe(fragment, me)

        withContext(Dispatchers.Main) {
            if (!fragment.isAdded) return@withContext
            decideAndNavigate(
                navigateHome = { startMainAndFinish(fragment) },
                navigateProfile = { force -> showProfileSetup(fragment, forceLanguageAfterProfile = force) },
                navigateLanguage = { showLanguageOnboarding(fragment) },
                me = me,
                session = session
            )
        }
    }

    // ─────────────────────────────────────────────────────
    // Shared navigation decision (used by both fragment and activity paths)
    // ─────────────────────────────────────────────────────

    private fun decideAndNavigate(
        navigateHome: () -> Unit,
        navigateProfile: (Boolean) -> Unit,
        navigateLanguage: () -> Unit,
        me: MeResponse,
        session: SessionManager
    ) {
        if (me.needsOnboarding == true) {
            // Server explicitly says onboarding is not done
            if (me.displayName.isNullOrBlank()) {
                Log.d(TAG, "server: needsOnboarding=true, no name → profile setup + force language")
                session.setProfileSetupForceLanguageAfter(true)
                navigateProfile(true)
            } else {
                Log.d(TAG, "server: needsOnboarding=true, has name → language screen")
                navigateLanguage()
            }
            return
        }

        // Onboarding done (or legacy user with null onboarding_complete)
        if (me.displayName.isNullOrBlank()) {
            // Legacy user with no display name — ask for name, but don't force language after
            Log.d(TAG, "server: onboarding done but no name → profile setup (legacy)")
            session.setProfileSetupForceLanguageAfter(false)
            navigateProfile(false)
        } else {
            Log.d(TAG, "server: onboarding done, has name → home")
            session.setProfileSetupComplete(true)
            session.clearProfileSetupForceLanguageAfter()
            navigateHome()
        }
    }

    // ─────────────────────────────────────────────────────
    // Cold start (already logged in from a previous session)
    // ─────────────────────────────────────────────────────

    fun handleLoggedInColdStart(activity: FragmentActivity, session: SessionManager) {
        activity.lifecycleScope.launch {
            val me = fetchMeWithRetry(activity)

            if (me == null) {
                Log.w(TAG, "coldStart: /me failed after retries")
                if (session.isProfileSetupComplete()) {
                    Log.d(TAG, "coldStart fallback: existing user → home")
                    activity.startActivity(Intent(activity, MainActivity2::class.java))
                    activity.finish()
                } else {
                    val forceLang = session.getProfileSetupForceLanguageAfter()
                    Log.d(TAG, "coldStart fallback: new/incomplete → profile setup (forceLang=$forceLang)")
                    openProfileSetupInActivity(activity, session, forceLang)
                }
                return@launch
            }

            applyLocaleFromMeForActivity(activity, me)
            decideAndNavigate(
                navigateHome = {
                    activity.startActivity(Intent(activity, MainActivity2::class.java))
                    activity.finish()
                },
                navigateProfile = { force -> openProfileSetupInActivity(activity, session, force) },
                navigateLanguage = {
                    activity.supportFragmentManager.beginTransaction()
                        .replace(R.id.container, LanguageOnboardingFragment())
                        .commit()
                },
                me = me,
                session = session
            )
        }
    }

    // ─────────────────────────────────────────────────────
    // Navigation helpers
    // ─────────────────────────────────────────────────────

    fun showProfileSetup(fragment: Fragment, forceLanguageAfterProfile: Boolean = false) {
        val session = SessionManager(fragment.requireContext())
        session.setProfileSetupForceLanguageAfter(forceLanguageAfterProfile)
        fragment.parentFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        fragment.parentFragmentManager.beginTransaction()
            .replace(R.id.container, ProfileSetupFragment().withForceLanguage(forceLanguageAfterProfile))
            .commit()
    }

    fun openProfileSetupInActivity(
        activity: FragmentActivity,
        session: SessionManager,
        forceLanguageAfterProfile: Boolean
    ) {
        session.setProfileSetupForceLanguageAfter(forceLanguageAfterProfile)
        activity.supportFragmentManager.beginTransaction()
            .replace(R.id.container, ProfileSetupFragment().withForceLanguage(forceLanguageAfterProfile))
            .commit()
    }

    fun showLanguageOnboarding(fragment: Fragment) {
        fragment.parentFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        fragment.parentFragmentManager.beginTransaction()
            .replace(R.id.container, LanguageOnboardingFragment())
            .commit()
    }

    fun startMainAndFinish(fragment: Fragment) {
        fragment.startActivity(Intent(fragment.requireContext(), MainActivity2::class.java))
        fragment.requireActivity().finish()
    }

    // ─────────────────────────────────────────────────────
    // Internal helpers
    // ─────────────────────────────────────────────────────

    private fun ProfileSetupFragment.withForceLanguage(force: Boolean): ProfileSetupFragment {
        arguments = Bundle().apply { putBoolean(ProfileSetupFragment.ARG_FORCE_LANGUAGE_AFTER, force) }
        return this
    }

    private fun applyLocaleFromMe(fragment: Fragment, me: MeResponse) {
        val tag = me.preferredLanguageTag?.trim()?.takeIf { it.isNotEmpty() } ?: return
        AppLocaleHelper.setLocale(fragment.requireContext(), tag)
    }

    private fun applyLocaleFromMeForActivity(activity: FragmentActivity, me: MeResponse) {
        val tag = me.preferredLanguageTag?.trim()?.takeIf { it.isNotEmpty() } ?: return
        AppLocaleHelper.setLocale(activity, tag)
    }
}
