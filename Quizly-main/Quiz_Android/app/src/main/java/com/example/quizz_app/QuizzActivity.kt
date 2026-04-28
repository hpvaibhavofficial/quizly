package com.example.quizz_app

import android.app.Dialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import com.example.quizz_app.ui.multiplayer.MultiplayerViewModel
import com.example.quizz_app.R
import com.example.quizz_app.utils.applyEdgeToEdgeSafeInsetsForNavHost
import com.example.quizz_app.utils.registerFragmentTopWindowInsets
import com.google.android.material.button.MaterialButton

class QuizzActivity : AppCompatActivity() {

    private lateinit var multiplayerViewModel: MultiplayerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quizz)
        applyEdgeToEdgeSafeInsetsForNavHost()
        registerFragmentTopWindowInsets()

        val navHostFragment =
                supportFragmentManager.findFragmentById(R.id.quiz_nav_host) as NavHostFragment
        val navController = navHostFragment.navController

        // Back press handling
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val currentId = navController.currentDestination?.id
                when (currentId) {
                    R.id.multiplayerQuizFragment -> {
                        showExitGameDialog()
                    }
                    R.id.multiplayerMenuFragment -> {
                        // From multiplayer menu, go back to home (finish activity)
                        finish()
                    }
                    R.id.resultFragment -> {
                        // After solo quiz, back should leave the quiz flow (not return to QuizFragment)
                        finish()
                    }
                    R.id.multiplayerResultFragment -> {
                        finish()
                    }
                    R.id.quizFragment -> {
                        showExitSoloDialog()
                    }
                    R.id.quizLoadingFragment -> {
                        finish()
                    }
                    else -> {
                        if (!navController.navigateUp()) {
                            finish()
                        }
                    }
                }
            }
        })

        // Get quiz mode from intent
        val quizMode = intent.getStringExtra("QUIZ_MODE") ?: "SINGLE_PLAYER"

        // Navigate to appropriate start destination based on mode
        when (quizMode) {
            "SINGLE_PLAYER" -> {
                // Already starts at quizLoadingFragment (default)
                // Fragment will read intent extras for topic, difficulty, etc.
            }
            "MULTIPLAYER_MENU" -> {
                // Multiplayer flow: menu -> waiting room -> quiz -> result (all in this activity)
                val navOptions = androidx.navigation.NavOptions.Builder()
                    .setPopUpTo(com.example.quizz_app.R.id.quizLoadingFragment, true)
                    .build()
                navController.navigate(com.example.quizz_app.R.id.multiplayerMenuFragment, null, navOptions)
            }
            "MULTIPLAYER" -> {
                // Get room info from intent
                val roomCode = intent.getStringExtra("ROOM_CODE")
                val roomId = intent.getLongExtra("ROOM_ID", -1L)
                val userId = intent.getStringExtra("USER_ID")
                
                // Get question data from intent (backup in case WebSocket hasn't delivered yet)
                val questionIndex = intent.getIntExtra("QUESTION_INDEX", -1)
                val questionText = intent.getStringExtra("QUESTION_TEXT")
                val questionOptions = intent.getStringArrayExtra("QUESTION_OPTIONS")
                
                Log.d("QuizzActivity", "Multiplayer mode - RoomCode: $roomCode, RoomId: $roomId, UserId: $userId")
                
                // Initialize ViewModel and reconnect WebSocket
                multiplayerViewModel = ViewModelProvider(this)[MultiplayerViewModel::class.java]
                
                // Set room info in ViewModel
                if (roomCode != null && roomId != -1L) {
                    multiplayerViewModel.setRoomInfo(roomCode, roomId, userId)
                    
                    // If question data was passed, set it immediately
                    if (questionIndex != -1 && questionText != null && questionOptions != null) {
                        Log.d("QuizzActivity", "Setting question from Intent - Index: $questionIndex")
                        multiplayerViewModel.setQuestionFromIntent(
                            questionIndex,
                            questionText,
                            questionOptions.toList()
                        )
                    }
                    
                    // Reconnect WebSocket and re-subscribe to room (for future questions)
                    multiplayerViewModel.reconnectWebSocket(roomCode)
                }
                
                // Navigate directly to multiplayer quiz fragment
                navController.navigate(R.id.multiplayerQuizFragment)
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        // Handle up navigation - finish activity to return to home
        finish()
        return true
    }
    
    override fun onDestroy() {
        super.onDestroy()
        if (::multiplayerViewModel.isInitialized) {
            // ViewModel will handle cleanup in onCleared()
        }
    }

    private fun showExitSoloDialog() {
        showExitQuizDialog(isMultiplayer = false) {
            finish()
        }
    }

    private fun showExitGameDialog() {
        showExitQuizDialog(isMultiplayer = true) {
            try {
                val vm = ViewModelProvider(this)[MultiplayerViewModel::class.java]
                vm.leaveGame()
            } catch (_: Exception) { }
            finish()
        }
    }

    private fun showExitQuizDialog(isMultiplayer: Boolean, onConfirm: () -> Unit) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val view = layoutInflater.inflate(R.layout.dialog_exit_quiz, null)
        dialog.setContentView(view)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setDimAmount(0.6f)
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        val width = (resources.displayMetrics.widthPixels * 0.88).toInt()
        dialog.window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)

        val tvTitle = view.findViewById<TextView>(R.id.tvExitTitle)
        val tvMessage = view.findViewById<TextView>(R.id.tvExitMessage)
        val warningLayout = view.findViewById<View>(R.id.layoutOpponentWarning)
        val btnStay = view.findViewById<MaterialButton>(R.id.btnStay)
        val btnQuit = view.findViewById<MaterialButton>(R.id.btnQuit)

        if (isMultiplayer) {
            tvTitle.text = getString(R.string.dialog_title_exit_multiplayer)
            tvMessage.text = getString(R.string.dialog_message_exit_multiplayer)
            warningLayout.visibility = View.VISIBLE
        } else {
            tvTitle.text = getString(R.string.dialog_title_exit_solo)
            tvMessage.text = getString(R.string.dialog_message_exit_solo)
            warningLayout.visibility = View.GONE
        }

        btnStay.setOnClickListener { dialog.dismiss() }
        btnQuit.setOnClickListener {
            dialog.dismiss()
            onConfirm()
        }

        dialog.setCancelable(true)
        dialog.show()
    }
}
