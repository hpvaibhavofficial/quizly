package com.example.quizz_app.ui.customquiz

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.quizz_app.QuizzActivity
import com.example.quizz_app.R
import com.example.quizz_app.utils.PendingQuizHolder
import com.example.quizz_app.utils.postForDialogWindow
import com.example.quizz_app.utils.quizMaterialDialogBuilder
import android.widget.TextView
import com.google.android.material.chip.ChipGroup

/**
 * Custom Quiz (solo): by topic or from PDF.
 * Reuses quiz config dialog and QuizzActivity single-player flow.
 */
class CustomQuizFragment : Fragment(R.layout.fragment_custom_quiz) {

    private var topicConfigDialog: AlertDialog? = null

    private val pdfPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            uploadPdfAndStartQuiz(uri)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.btnByTopic).setOnClickListener {
            showTopicConfigDialog()
        }

        view.findViewById<TextView>(R.id.btnFromPdf).setOnClickListener {
            pdfPicker.launch(arrayOf("application/pdf"))
        }
    }

    override fun onDestroyView() {
        topicConfigDialog?.dismiss()
        topicConfigDialog = null
        super.onDestroyView()
    }

    private fun showTopicConfigDialog() {
        postForDialogWindow {
            if (!isAdded) return@postForDialogWindow

            val dialogView = layoutInflater.inflate(R.layout.dialog_custom_quiz_config, null)
        val chipGroupTopic = dialogView.findViewById<ChipGroup>(R.id.chipGroupTopic)
        val chipGroupTimer = dialogView.findViewById<ChipGroup>(R.id.chipGroupTimer)
        val chipGroupQuestions = dialogView.findViewById<ChipGroup>(R.id.chipGroupQuestions)
        val chipGroupDifficulty = dialogView.findViewById<ChipGroup>(R.id.chipGroupDifficulty)

        topicConfigDialog?.dismiss()
        val dialog = quizMaterialDialogBuilder()
            .setTitle(R.string.dialog_title_custom_quiz)
            .setView(dialogView)
            .setNegativeButton(R.string.dialog_action_cancel) { d, _ -> d.dismiss() }
            .setPositiveButton(R.string.dialog_action_start) { _, _ ->
                val category = when (chipGroupTopic.checkedChipId) {
                    R.id.chipCatPhysics ->
                        "Physics subject quiz | Level: undergraduate / competitive exam | Topics: Mechanics (kinematics, Newton's laws, work–energy, rotation, gravitation), Thermodynamics (laws, heat engines, kinetic theory), Waves and oscillations, Electrostatics and current electricity, Magnetism and electromagnetic induction, Optics (reflection, refraction, wave optics, lenses and mirrors), Modern Physics (photoelectric effect, atomic models, radioactivity, nuclear physics) | Exam style: MCQ"
                    R.id.chipCatChemistry ->
                        "Chemistry subject quiz | Level: undergraduate / competitive exam | Topics: Physical chemistry (Atomic structure, Chemical bonding, Thermodynamics, Chemical equilibrium, Electrochemistry, Kinetics, Solutions), Organic chemistry (Hydrocarbons, Functional groups — alcohols, aldehydes, ketones, carboxylic acids, amines, Named reactions, Polymers, Biomolecules), Inorganic chemistry (Periodic table trends, s/p/d/f block elements, Coordination compounds, Metallurgy) | Exam style: MCQ"
                    R.id.chipCatMath ->
                        "Mathematics subject quiz | Level: undergraduate / competitive exam | Topics: Algebra (Sets, Relations, Functions, Complex numbers, Matrices, Determinants, Quadratic equations, Progressions, Binomial theorem, Permutations), Calculus (Limits, Continuity, Derivatives, Applications of derivatives, Integration, Differential equations), Coordinate Geometry (Straight lines, Circles, Parabola, Ellipse, Hyperbola), Trigonometry, Vectors and 3D Geometry, Probability and Statistics | Exam style: MCQ"
                    R.id.chipCatHistory ->
                        "History quiz | Topics: Ancient Indian History (Indus Valley Civilisation, Vedic age, Mauryas, Guptas), Medieval Indian History (Delhi Sultanate, Mughal Empire, Bhakti movement), Modern Indian History (British colonialism, 1857 revolt, Freedom struggle — INC, Gandhi, Partition 1947), World History (Ancient Greece and Rome, Renaissance, Industrial Revolution, World War I and II, Cold War, UN formation) | Exam style: objective MCQ"
                    R.id.chipCatNeet ->
                        "NEET UG medical entrance exam preparation | Exam: NEET UG | Subjects: Botany (Cell biology, Genetics, Plant physiology, Ecology, Reproduction in plants), Zoology (Human physiology, Animal diversity, Reproductive biology, Evolution, Biotechnology), Physics (Mechanics, Thermodynamics, Optics, Modern Physics, Electricity and Magnetism), Chemistry (Physical chemistry, Organic chemistry reactions, Inorganic chemistry) | Exam style: MCQ with 4 options, negative marking"
                    R.id.chipCatGateCs ->
                        "GATE Computer Science and Information Technology exam preparation | Exam: GATE CS/IT | Subjects: Data Structures (arrays, linked lists, trees, graphs, heaps), Algorithms (sorting, searching, dynamic programming, greedy, graph algorithms, time/space complexity), Operating Systems (process management, scheduling, memory management, file systems, synchronisation, deadlock), Database Management Systems (ER model, relational algebra, SQL, normalisation, transactions, indexing, B+ trees), Computer Networks (OSI/TCP-IP model, routing, transport layer, network security, congestion control), Computer Organisation and Architecture (ALU, pipelining, cache, I/O, RISC vs CISC), Theory of Computation (DFA/NFA, regular expressions, CFG, pushdown automata, Turing machines, decidability), Compiler Design (lexical analysis, parsing — LL/LR, semantic analysis, intermediate code generation), Digital Logic Design (Boolean algebra, combinational/sequential circuits, Karnaugh map), Programming and Data Structures in C | Exam style: MCQ and numerical type, GATE pattern"
                    R.id.chipCatGateEce ->
                        "GATE Electronics and Communication Engineering exam preparation | Exam: GATE ECE | Subjects: Network Analysis (KVL, KCL, Thevenin, Norton, resonance), Electronic Devices (diodes, BJT, MOSFET, biasing), Analog Circuits (op-amps, amplifiers, oscillators, filters), Digital Electronics (logic gates, combinational and sequential circuits, ADC/DAC), Signals and Systems (Fourier transform, Laplace transform, Z-transform, LTI systems), Control Systems (transfer function, Bode plot, Nyquist, root locus, PID), Communications (AM/FM modulation, sampling theorem, digital modulation — PSK/QAM/FSK, noise), Electromagnetic Theory (Maxwell's equations, waveguides, antennas, transmission lines), Microprocessors and Microcontrollers | Exam style: MCQ and numerical, GATE pattern"
                    R.id.chipCatGateEe ->
                        "GATE Electrical Engineering exam preparation | Exam: GATE EE | Subjects: Circuit Analysis (mesh, node, Thevenin, Norton, transient analysis), Electromagnetic Fields, Power Systems (transmission lines, load flow, fault analysis, protection), Power Electronics (rectifiers, inverters, choppers, PWM), Electrical Machines (DC machines, transformers, induction motors, synchronous machines), Control Systems (transfer function, stability, Bode, root locus), Signals and Systems, Analog Electronics, Digital Electronics, Measurement and Instrumentation | Exam style: MCQ and numerical, GATE pattern"
                    R.id.chipCatGateMe ->
                        "GATE Mechanical Engineering exam preparation | Exam: GATE ME | Subjects: Engineering Mechanics (statics, dynamics, friction), Strength of Materials (stress, strain, torsion, bending, deflection), Theory of Machines (kinematics, dynamics, gears, governors), Manufacturing Engineering (casting, welding, forming, machining, metrology), Thermodynamics (laws, ideal gas, cycles — Carnot/Rankine/Brayton), Heat Transfer (conduction, convection, radiation), Fluid Mechanics (Bernoulli, viscous flow, turbomachinery), Industrial Engineering (PERT/CPM, inventory, queuing), Engineering Mathematics | Exam style: MCQ and numerical, GATE pattern"
                    R.id.chipCatGateCe ->
                        "GATE Civil Engineering exam preparation | Exam: GATE CE | Subjects: Engineering Mathematics, Structural Engineering (solid mechanics, structural analysis, concrete and steel structures, IS codes), Geotechnical Engineering (soil mechanics, foundations, slopes, retaining walls), Environmental Engineering (water and wastewater treatment), Transportation Engineering (highway geometric design, traffic engineering), Fluid Mechanics and Hydraulics (open channel, pipe flow), Surveying | Exam style: MCQ and numerical, GATE pattern"
                    R.id.chipCatReasoning ->
                        "Reasoning and Logical Aptitude quiz | Topics: Verbal reasoning (Analogies, Classification, Series completion, Coding-decoding, Blood relations, Directions and distances, Syllogisms, Statements and conclusions, Assumptions, Arguments), Non-verbal reasoning (Patterns, Mirror images, Paper folding, Embedded figures, Matrix reasoning), Logical puzzles (Seating arrangements, Scheduling, Input-output, Floor/building puzzles), Mathematical reasoning (Number series, Data sufficiency, Quantitative comparisons) | Level: competitive exam aptitude"
                    R.id.chipCatCurrentAffairs ->
                        "Current Affairs quiz | Topics: Recent national events (government schemes, policies, political appointments, constitutional changes), International affairs (bilateral relations, UN resolutions, international organisations — WHO/WTO/IMF/World Bank, global summits and treaties), Economy news (RBI monetary policy decisions, Union Budget highlights, inflation, banking sector updates, stock markets), Science and Technology (ISRO space missions, AI and tech breakthroughs, health and medicine news, environmental reports), Sports news (ICC cricket, Olympics, FIFA, IPL, major tournaments and records), Awards (Nobel prizes, Padma awards, Booker Prize, Academy Awards) | Time frame: recent 6–12 months"
                    R.id.chipCatTechnology ->
                        "Technology and Computer Science quiz | Topics: Computing fundamentals (Hardware components, Operating systems, Memory and storage, Networking basics — LAN/WAN/Internet/protocols), Programming and software (Popular languages — Python, Java, C++; Object-oriented programming concepts, Web development basics — HTML/CSS/JavaScript/APIs), Internet and cybersecurity (Encryption, Firewalls, Types of malware/attacks, HTTPS, VPN, Cloud computing concepts), Emerging technologies (Artificial Intelligence and Machine Learning concepts, Blockchain basics, Internet of Things, 5G, Quantum computing overview, Robotics), Famous technology companies, inventors and milestones | Level: general to intermediate"
                    R.id.chipCatGeography ->
                        "Geography quiz | Topics: Physical Geography (Interior of Earth, Earthquakes and volcanoes, Landforms, Climate and climate zones, Ocean currents and tides, Natural vegetation and biomes, Soil types), Indian Geography (Himalayan and Peninsular drainage systems, Indian monsoon, Agriculture and crop distribution, Mineral resources, States and Union Territories, Population and urbanisation), World Geography (Major rivers — Nile, Amazon, Ganges; Deserts — Sahara, Gobi; Mountain ranges, Climate belts, Countries and their capitals, Major economic regions) | Exam style: MCQ"
                    R.id.chipCatMoviesTv ->
                        "Entertainment quiz — Movies and Television | Topics: Bollywood (Hit films, Famous actors and directors, Awards — Filmfare, National Awards; Iconic dialogues and songs, Film music composers), Hollywood (Oscar-winning films and actors, Marvel and DC cinematic universes, Famous directors — Spielberg, Nolan, Tarantino; Blockbuster franchises — Star Wars, Harry Potter, The Lord of the Rings), International cinema (Cannes, BAFTA, Golden Globe winners), Popular TV shows and streaming series (Game of Thrones, Breaking Bad, Friends, K-dramas, Indian OTT shows), Animated films and shows | Style: fun MCQ quiz, general audience, mixed difficulty"
                    R.id.chipCatSports ->
                        "Sports quiz | Topics: Cricket (ICC tournaments — World Cup, T20 WC, Champions Trophy; Famous players — Sachin Tendulkar, Virat Kohli, AB de Villiers; Records — highest scores, most wickets; IPL facts, Ashes series, Test cricket legends), Football (FIFA World Cup history, UEFA Champions League, Famous clubs — Real Madrid, Barcelona, Manchester United; Legends — Messi, Ronaldo, Pele, Maradona; Major leagues), Olympics (Summer and Winter Games, Gold medal records, India's Olympic history, Athletics world records), Other sports (Badminton — Sindhu, Saina; Tennis — Grand Slams, Federer, Nadal, Djokovic; Chess, Boxing, Hockey, Kabaddi — Pro Kabaddi League) | Style: fun MCQ quiz, varied difficulty"
                    else ->
                        "General Knowledge quiz | Topics: Indian History (ancient civilisations to independence), Indian Polity (constitution, parliament, judiciary), Indian Geography (rivers, mountains, climate), Indian Economy (GDP, budget, RBI, key schemes), Science and Technology (inventions, space exploration, IT, biology basics), World Geography (continents, countries, capitals, oceans), World History (World Wars, revolutions, international organisations), Sports (Olympics, cricket, football, major tournaments), Awards and Honours, Culture and Art | Exam style: objective MCQ, mixed difficulty"
                }
                val reasoningOnly = chipGroupTopic.checkedChipId == R.id.chipCatReasoning
                val tone = when (chipGroupTopic.checkedChipId) {
                    R.id.chipCatMoviesTv, R.id.chipCatSports -> "fun"
                    else -> "exam"
                }
                val timerSeconds = when (chipGroupTimer.checkedChipId) {
                    R.id.chip15s -> 15
                    R.id.chip30s -> 30
                    R.id.chip45s -> 45
                    R.id.chip60s -> 60
                    else -> 30
                }
                val questionCount = when (chipGroupQuestions.checkedChipId) {
                    R.id.chip10q -> 10
                    R.id.chip20q -> 20
                    R.id.chip30q -> 30
                    R.id.chip40q -> 40
                    else -> 10
                }
                val difficulty = when (chipGroupDifficulty.checkedChipId) {
                    R.id.chipEasy -> "easy"
                    R.id.chipMedium -> "medium"
                    R.id.chipHard -> "hard"
                    else -> "medium"
                }
                startSoloQuiz(category, timerSeconds, questionCount, difficulty, reasoningOnly, tone)
            }
            .create()
        topicConfigDialog = dialog
        dialog.setOnDismissListener { if (topicConfigDialog === dialog) topicConfigDialog = null }
        dialog.show()
        }
    }

    private fun startSoloQuiz(
        category: String,
        timerSeconds: Int,
        questionCount: Int,
        difficulty: String,
        reasoningOnly: Boolean = false,
        quizTone: String = "exam"
    ) {
        startActivity(
            Intent(requireContext(), QuizzActivity::class.java).apply {
                putExtra("QUIZ_MODE", "SINGLE_PLAYER")
                putExtra("category", category)
                putExtra("timerSeconds", timerSeconds)
                putExtra("questionCount", questionCount)
                putExtra("difficulty", difficulty)
                putExtra("quizMode", "CUSTOM")
                putExtra("reasoningOnly", reasoningOnly)
                putExtra("quizTone", quizTone)
            }
        )
    }

    private fun uploadPdfAndStartQuiz(uri: Uri) {
        val btnFromPdf = view?.findViewById<TextView>(R.id.btnFromPdf)
        val progress = view?.findViewById<View>(R.id.pdfProgress)
        btnFromPdf?.isEnabled = false
        progress?.visibility = View.VISIBLE

        val vm = androidx.lifecycle.ViewModelProvider(this)[CustomQuizViewModel::class.java]
        vm.uploadPdfAndGetQuiz(requireContext(), uri) { result ->
            btnFromPdf?.isEnabled = true
            progress?.visibility = View.GONE
            result.fold(
                onSuccess = { (quizResponse, timerSeconds) ->
                    PendingQuizHolder.set(quizResponse, timerSeconds)
                    startActivity(
                        Intent(requireContext(), QuizzActivity::class.java).apply {
                            putExtra("QUIZ_MODE", "SINGLE_PLAYER")
                            putExtra("USE_PENDING_QUIZ", true)
                            putExtra("timerSeconds", timerSeconds)
                            putExtra("quizMode", "CUSTOM")
                        }
                    )
                },
                onFailure = {
                    Toast.makeText(requireContext(), it.message ?: "Upload failed", Toast.LENGTH_LONG).show()
                }
            )
        }
    }
}
