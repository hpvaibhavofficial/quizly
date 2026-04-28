package com.example.quizz_app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import androidx.navigation.ui.setupWithNavController
import com.example.quizz_app.push.FcmRegistrar
import com.example.quizz_app.push.QuizFirebaseMessagingService
import com.example.quizz_app.utils.SessionManager
import com.example.quizz_app.utils.applyEdgeToEdgeSafeInsetsForNavHost
import com.example.quizz_app.utils.registerFragmentTopWindowInsets
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity2 : AppCompatActivity() {

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        FcmRegistrar.registerIfLoggedIn(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        applyThemePreference()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main2)
        applyEdgeToEdgeSafeInsetsForNavHost()
        registerFragmentTopWindowInsets()

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment

        val navController = navHostFragment.navController

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)

        // Let setupWithNavController register the OnDestinationChangedListener so the
        // correct tab stays highlighted as the back stack changes.
        bottomNav.setupWithNavController(navController)

        // Override the click listener so that tapping Home always pops back to
        // homeFragment (the start destination) instead of pushing a new instance.
        bottomNav.setOnItemSelectedListener { item ->
            if (item.itemId == R.id.homeFragment) {
                if (navController.currentDestination?.id != R.id.homeFragment) {
                    navController.popBackStack(R.id.homeFragment, false)
                }
                true
            } else {
                NavigationUI.onNavDestinationSelected(item, navController)
            }
        }

        requestNotificationsThenRegister()

        if (intent.getBooleanExtra(QuizFirebaseMessagingService.EXTRA_OPEN_INBOX, false)) {
            intent.removeExtra(QuizFirebaseMessagingService.EXTRA_OPEN_INBOX)
            navHostFragment.view?.post {
                if (navController.currentDestination?.id != R.id.messagesFragment) {
                    navController.navigate(R.id.messagesFragment)
                }
            }
        }
    }

    private fun requestNotificationsThenRegister() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        FcmRegistrar.registerIfLoggedIn(this)
    }

    private fun applyThemePreference() {
        AppCompatDelegate.setDefaultNightMode(
            when (SessionManager(this).getThemeMode()) {
                "dark"  -> AppCompatDelegate.MODE_NIGHT_YES
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                else    -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }
}
