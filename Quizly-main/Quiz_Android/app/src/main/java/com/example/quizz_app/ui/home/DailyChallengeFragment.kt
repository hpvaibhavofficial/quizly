package com.example.quizz_app.ui.home

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.quizz_app.QuizzActivity
import com.example.quizz_app.R
import com.google.android.material.button.MaterialButton
import java.util.Calendar

class DailyChallengeFragment : Fragment(R.layout.fragment_daily_challenge) {

    private var countDownTimer: CountDownTimer? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val btnBack = view.findViewById<ImageView>(R.id.btnBack)
        val tvTimeRemaining = view.findViewById<TextView>(R.id.tvTimeRemaining)
        val btnStartChallenge = view.findViewById<MaterialButton>(R.id.btnStartChallenge)

        btnBack.setOnClickListener {
            findNavController().navigateUp()
        }

        btnStartChallenge.setOnClickListener {
            startDailyChallenge()
        }

        countDownTimer = DailyChallengeCountdown.start(tvTimeRemaining, homeBannerStyle = false)
        loadDailyChallengeData(view)
    }

    private fun loadDailyChallengeData(view: View) {
        val challenge = todayChallenge()
        view.findViewById<TextView>(R.id.tvChallengeTitle).text = "${challenge.displayName} Quiz"
        view.findViewById<TextView>(R.id.tvChallengeDescription).text =
            "Test your knowledge in ${challenge.description}"
    }

    private fun startDailyChallenge() {
        val challenge = todayChallenge()
        startActivity(
            Intent(requireContext(), QuizzActivity::class.java).apply {
                putExtra("QUIZ_MODE", "SINGLE_PLAYER")
                putExtra("category", challenge.apiKey)
                putExtra("timerSeconds", 30)
                putExtra("questionCount", 10)
                putExtra("difficulty", "medium")
                putExtra("isDailyChallenge", true)
                putExtra("quizTone", "practice")
            }
        )
    }

    companion object {
        // Single source of truth: display name shown on cards/screens,
        // apiKey sent to the server, and description subtitle.
        data class Challenge(val displayName: String, val apiKey: String, val description: String)

        private val CHALLENGES = listOf(
            Challenge(
                "GATE CS / IT",
                "GATE Computer Science and Information Technology exam preparation | Exam: GATE CS/IT | Subjects: Data Structures (arrays, linked lists, trees, graphs, heaps), Algorithms (sorting, searching, dynamic programming, greedy, graph algorithms, time/space complexity), Operating Systems (process management, scheduling, memory management, file systems, synchronisation, deadlock), Database Management Systems (ER model, relational algebra, SQL, normalisation, transactions, indexing, B+ trees), Computer Networks (OSI/TCP-IP model, routing, transport layer, network security, congestion control), Computer Organisation and Architecture (ALU, pipelining, cache, I/O, RISC vs CISC), Theory of Computation (DFA/NFA, regular expressions, CFG, pushdown automata, Turing machines, decidability), Compiler Design (lexical analysis, parsing — LL/LR, semantic analysis, intermediate code generation), Digital Logic Design (Boolean algebra, combinational/sequential circuits, Karnaugh map), Programming and Data Structures in C | Exam style: MCQ and numerical type, GATE pattern",
                "Computer Science paper style"
            ),
            Challenge(
                "General Knowledge",
                "General Knowledge quiz | Topics: Indian History, Indian Polity (constitution, parliament), Indian and World Geography, Indian Economy (GDP, budget, RBI), Science and Technology (inventions, space, IT, biology basics), World History (World Wars, revolutions, international organisations), Sports (Olympics, cricket, football), Awards and Honours, Culture and Art | Exam style: objective MCQ, mixed difficulty",
                "Science, Tech, History and more"
            ),
            Challenge(
                "History",
                "History quiz | Topics: Ancient Indian History (Indus Valley Civilisation, Vedic age, Mauryas, Guptas), Medieval Indian History (Delhi Sultanate, Mughal Empire, Bhakti movement), Modern Indian History (British colonialism, 1857 revolt, Freedom struggle — INC, Gandhi, Partition 1947), World History (Ancient Greece and Rome, Renaissance, Industrial Revolution, World War I and II, Cold War, United Nations formation) | Exam style: objective MCQ",
                "World History and Events"
            ),
            Challenge(
                "Geography",
                "Geography quiz | Topics: Physical Geography (landforms, climate zones, ocean currents, natural vegetation, soil types), Indian Geography (Himalayan and peninsular drainage, monsoon, agriculture, minerals, states and UTs, population), World Geography (major rivers, deserts, mountain ranges, countries and capitals, climate belts, economic geography) | Exam style: objective MCQ",
                "Countries, Capitals and Landmarks"
            ),
            Challenge(
                "Technology",
                "Technology and Computer Science quiz | Topics: Computing fundamentals (Hardware, Operating systems, Networking basics — LAN/WAN/Internet/protocols), Programming and software (Python, Java, C++, OOP concepts, Web development basics), Internet and cybersecurity (Encryption, Cloud computing, Types of cyber attacks), Emerging technologies (Artificial Intelligence and Machine Learning, Blockchain, Internet of Things, 5G, Quantum computing overview), Famous technology companies, inventors and milestones | Level: general to intermediate",
                "Computers, Internet and Gadgets"
            ),
            Challenge(
                "Mathematics",
                "Mathematics subject quiz | Level: undergraduate / competitive exam | Topics: Algebra (Sets, Functions, Complex numbers, Matrices, Quadratic equations, Progressions, Binomial theorem, Permutations), Calculus (Limits, Continuity, Derivatives, Applications of derivatives, Integrals, Differential equations), Coordinate Geometry (Lines, Circles, Conics), Trigonometry (Identities, Equations, Inverse functions), Vectors and 3D Geometry, Probability and Statistics | Exam style: MCQ",
                "Numbers, Logic and Puzzles"
            ),
            Challenge(
                "Current Affairs",
                "Current Affairs quiz | Topics: Recent national events (government schemes, policies, appointments), International affairs (bilateral relations, UN, WHO, WTO, IMF, World Bank, international summits and treaties), Economy (RBI monetary policy, Union Budget highlights, inflation, banking updates), Science and Technology (ISRO missions, AI developments, health news, environmental reports), Sports (ICC cricket, Olympics, FIFA, IPL, major tournaments), Awards (Nobel prizes, Padma awards, Booker Prize, Academy Awards) | Time frame: recent 6–12 months",
                "Recent News and Events"
            )
        )

        fun todayChallenge(): Challenge {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            return CHALLENGES[dayOfYear % CHALLENGES.size]
        }
    }

    override fun onDestroyView() {
        countDownTimer?.cancel()
        super.onDestroyView()
    }
}
