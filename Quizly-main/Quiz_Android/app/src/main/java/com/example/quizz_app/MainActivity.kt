package com.example.quizz_app

import android.os.Bundle
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.app.AppCompatActivity
import com.example.quizz_app.ui.auth.AuthFlow
import com.example.quizz_app.ui.auth.WelcomeFragment
import com.example.quizz_app.utils.SessionManager
import com.example.quizz_app.utils.applyEdgeToEdgeSafeInsetsForNavHost
import com.example.quizz_app.utils.registerFragmentTopWindowInsets
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(
            when (SessionManager(this).getThemeMode()) {
                "dark"  -> AppCompatDelegate.MODE_NIGHT_YES
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                else    -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        applyEdgeToEdgeSafeInsetsForNavHost()
        registerFragmentTopWindowInsets()

        if (savedInstanceState == null) {
            val currentUser = FirebaseAuth.getInstance().currentUser
            val session = SessionManager(this)
            if (currentUser != null && session.isLoggedIn()) {
                session.saveUserId(currentUser.uid)
                AuthFlow.handleLoggedInColdStart(this, session)
                return
            }
            supportFragmentManager.beginTransaction()
                .replace(R.id.container, WelcomeFragment())
                .commit()
        }
    }
}
