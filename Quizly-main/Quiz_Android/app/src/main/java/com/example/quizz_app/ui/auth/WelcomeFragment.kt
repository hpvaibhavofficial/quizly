package com.example.quizz_app.ui.auth

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.View
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.gif.GifDrawable
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.quizz_app.R
import com.example.quizz_app.model.AuthState
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

/**
 * Entry auth screen: Google starts sign-in here (no navigation to [LoginFragment]).
 * After sign-in, [AuthFlow.routeAfterAuthenticated] uses `/me` (onboarding + display name) to choose home, profile, or language.
 */
class WelcomeFragment : Fragment(R.layout.fragment_welcome_auth) {

    private val viewModel: AuthViewModel by viewModels()

    private val legacyGoogleSignInLauncher =
        GoogleSignInHelper.registerLegacyLauncher(this) { idToken ->
            viewModel.signInWithGoogle(idToken)
        }

    private var logoFloatAnimator: ObjectAnimator? = null
    private var googleLogoTarget: CustomTarget<GifDrawable>? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val welcomeLoading = view.findViewById<ProgressBar>(R.id.welcomeLoadingIndicator)
        val btnGoogle = view.findViewById<MaterialButton>(R.id.btnContinueGoogle)
        val btnEmail = view.findViewById<MaterialButton>(R.id.btnSignUpEmail)
        val tvLogIn = view.findViewById<TextView>(R.id.tvLogIn)
        val logo = view.findViewById<ImageView>(R.id.imageWelcomeLogoAuth)
        val eyebrow = view.findViewById<TextView>(R.id.tvWelcomeEyebrow)
        val subtitle = view.findViewById<TextView>(R.id.tvWelcomeSubtitle)
        val glassPanel = view.findViewById<View>(R.id.authGlassPanel)

        loadGoogleLogoGif(btnGoogle)

        btnGoogle.setOnClickListener {
            GoogleSignInHelper.startGoogleSignIn(
                this,
                viewModel,
                legacyGoogleSignInLauncher,
                getString(R.string.default_web_client_id)
            )
        }
        btnEmail.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.container, RegisterFragment())
                .addToBackStack(null)
                .commit()
        }
        tvLogIn.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.container, LoginFragment())
                .addToBackStack(null)
                .commit()
        }

        runEntranceAnimation(eyebrow, logo, subtitle, glassPanel)
        startLogoFloat(logo)

        viewModel.authState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is AuthState.Loading -> {
                    welcomeLoading.isVisible = true
                    btnGoogle.isEnabled = false
                    btnEmail.isEnabled = false
                    tvLogIn.isEnabled = false
                }
                is AuthState.Success -> {
                    welcomeLoading.isVisible = false
                    btnGoogle.isEnabled = true
                    btnEmail.isEnabled = true
                    tvLogIn.isEnabled = true
                    viewLifecycleOwner.lifecycleScope.launch {
                        AuthFlow.routeAfterAuthenticated(this@WelcomeFragment)
                    }
                }
                is AuthState.Error -> {
                    welcomeLoading.isVisible = false
                    btnGoogle.isEnabled = true
                    btnEmail.isEnabled = true
                    tvLogIn.isEnabled = true
                    Toast.makeText(requireContext(), state.message, Toast.LENGTH_LONG).show()
                }
                else -> {}
            }
        }

        viewModel.firebaseToken.observe(viewLifecycleOwner) { token ->
            if (!token.isNullOrEmpty()) {
                com.example.quizz_app.utils.SessionManager(requireContext()).saveFirebaseToken(token)
            }
        }
    }

    private fun loadGoogleLogoGif(button: MaterialButton) {
        googleLogoTarget?.let { Glide.with(this).clear(it) }
        googleLogoTarget =
            object : CustomTarget<GifDrawable>() {
                override fun onResourceReady(
                    resource: GifDrawable,
                    transition: Transition<in GifDrawable>?
                ) {
                    resource.setLoopCount(GifDrawable.LOOP_FOREVER)
                    button.icon = resource
                    button.iconSize = (56 * resources.displayMetrics.density).toInt()
                    button.iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
                    button.iconPadding = (12 * resources.displayMetrics.density).toInt()
                    resource.start()
                }

                override fun onLoadCleared(placeholder: android.graphics.drawable.Drawable?) {}
            }

        googleLogoTarget?.let { target ->
            Glide.with(this)
                .asGif()
                .load(R.drawable.googlelogo)
                .into(target)
        }
    }

    private fun runEntranceAnimation(
        eyebrow: View,
        logo: View,
        subtitle: View,
        glassPanel: View
    ) {
        val lift = 36f
        val easeOut = PathInterpolator(0.2f, 0.8f, 0.2f, 1f)
        listOf(eyebrow, logo, subtitle, glassPanel).forEach {
            it.alpha = 0f
            it.translationY = lift
        }
        logo.scaleX = 0.88f
        logo.scaleY = 0.88f

        eyebrow.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(420)
            .setInterpolator(easeOut)
            .setStartDelay(40)
            .start()

        logo.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(560)
            .setInterpolator(OvershootInterpolator(0.9f))
            .setStartDelay(80)
            .start()

        subtitle.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(480)
            .setInterpolator(easeOut)
            .setStartDelay(180)
            .start()

        glassPanel.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(520)
            .setInterpolator(easeOut)
            .setStartDelay(260)
            .start()
    }

    private fun startLogoFloat(logo: ImageView) {
        logoFloatAnimator?.cancel()
        val floatEase = PathInterpolator(0.45f, 0f, 0.55f, 1f)
        logoFloatAnimator =
            ObjectAnimator.ofFloat(logo, View.TRANSLATION_Y, 0f, -7f, 0f).apply {
                duration = 3200
                repeatCount = ValueAnimator.INFINITE
                interpolator = floatEase
                startDelay = 900
                start()
            }
    }

    override fun onDestroyView() {
        googleLogoTarget?.let { Glide.with(this).clear(it) }
        googleLogoTarget = null
        logoFloatAnimator?.cancel()
        logoFloatAnimator = null
        super.onDestroyView()
    }
}
