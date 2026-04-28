package com.example.quizz_app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import com.example.quizz_app.remote.RetrofitClient
import com.example.quizz_app.ui.home.GovtExamCatalogRepository
import com.example.quizz_app.ui.home.HomePrefetch
import com.example.quizz_app.utils.SessionManager
import com.example.quizz_app.utils.applyEdgeToEdgeSafeInsetsFullScreenRoot
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    /** Full splash duration for everyone — do not shorten; work runs in parallel on a background thread. */
    private val splashDurationMs = 2500L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        applyEdgeToEdgeSafeInsetsFullScreenRoot()

        val logoImageView = findViewById<ImageView>(R.id.ivQuizlyLogo)
        val breatheAnimation = AnimationUtils.loadAnimation(this, R.anim.breathe)
        logoImageView.startAnimation(breatheAnimation)

        startHomeDataPrefetch()

        Handler(Looper.getMainLooper()).postDelayed({
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
        }, splashDurationMs)
    }

    /**
     * While the splash is visible, warm caches used by the home screen (exam catalog JSON + leaderboard when signed in).
     */
    private fun startHomeDataPrefetch() {
        val app = applicationContext
        val session = SessionManager(app)
        val user = FirebaseAuth.getInstance().currentUser
        (application as QuizApplication).applicationScope.launch(Dispatchers.IO) {
            runCatching { GovtExamCatalogRepository.load(app) }
            if (user != null && session.isLoggedIn()) {
                runCatching {
                    val response = RetrofitClient.create(app).getLeaderboard(user.uid)
                    HomePrefetch.putLeaderboard(user.uid, response)
                }
            }
        }
    }
}
