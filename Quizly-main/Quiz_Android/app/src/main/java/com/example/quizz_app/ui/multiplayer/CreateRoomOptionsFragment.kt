package com.example.quizz_app.ui.multiplayer

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.quizz_app.R
import com.example.quizz_app.model.QuizSourceType
import com.google.android.material.button.MaterialButton
import androidx.cardview.widget.CardView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

/** Subject item for spinner (id sent as topic, displayName shown) */
data class SubjectItem(val id: String, val displayName: String)

/**
 * Create room options: subject/topic, per-question timer, or Upload PDF/Word for document-based quiz.
 */
class CreateRoomOptionsFragment : Fragment(R.layout.fragment_create_room_options) {

    private val viewModel: MultiplayerViewModel by activityViewModels()

    private lateinit var spinnerSubject: Spinner
    private lateinit var chipGroupTimer: ChipGroup
    private lateinit var btnCreateRoom: MaterialButton
    private lateinit var progressBar: ProgressBar
    private lateinit var cardUploadDocument: CardView
    private lateinit var textUploadDocument: TextView

    private val documentPicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.uploadDocumentForRoom(uri)
        }
    }

    private val subjects = listOf(
        // ── Engineering Entrance ────────────────────────────────────────────
        SubjectItem(
            "NEET UG medical entrance exam preparation | Exam: NEET UG | Subjects: Botany (Cell biology, Genetics, Plant physiology, Ecology, Reproduction), Zoology (Human physiology, Animal diversity, Reproductive biology, Evolution, Biotechnology), Physics (Mechanics, Thermodynamics, Optics, Modern Physics, Electricity), Chemistry (Physical chemistry, Organic chemistry, Inorganic chemistry) | Exam style: MCQ with 4 options, negative marking, 180 questions",
            "NEET UG"
        ),
        SubjectItem(
            "JEE Main engineering entrance exam preparation | Exam: JEE Main | Subjects: Physics (Mechanics, Laws of motion, Thermodynamics, Electricity, Magnetism, Optics, Modern Physics), Chemistry (Physical chemistry — equilibrium, thermodynamics, kinetics; Organic chemistry — reactions, isomerism; Inorganic chemistry — periodic properties, coordination), Mathematics (Algebra, Trigonometry, Calculus, Coordinate Geometry, Vectors) | Exam style: MCQ single correct and numerical value questions",
            "JEE Main"
        ),
        SubjectItem(
            "JEE Advanced engineering entrance exam preparation | Exam: JEE Advanced (IIT entrance) | Subjects: Physics (advanced Mechanics, Electrodynamics, Optics, Thermodynamics, Modern Physics — very high difficulty), Chemistry (advanced Organic reactions, Reaction mechanisms, Coordination chemistry, Thermodynamics), Mathematics (advanced Algebra, Calculus, Probability, Complex numbers, Matrices) | Exam style: single correct, multi-correct, integer type, paragraph based, very high difficulty",
            "JEE Advanced"
        ),
        // ── Academic Subjects ───────────────────────────────────────────────
        SubjectItem(
            "Physics subject quiz | Level: undergraduate / competitive exam | Topics: Mechanics (kinematics, Newton's laws, work–energy, rotation, gravitation), Thermodynamics (laws, heat engines, kinetic theory), Waves and oscillations, Electrostatics (Coulomb's law, capacitors, electric field), Current electricity, Magnetism and electromagnetic induction, Optics (reflection, refraction, wave optics), Modern Physics (photoelectric effect, atomic models, nuclear physics) | Exam style: MCQ",
            "Physics"
        ),
        SubjectItem(
            "Chemistry subject quiz | Level: undergraduate / competitive exam | Topics: Physical chemistry (Atomic structure, Chemical bonding — VSEPR/MO theory, Thermodynamics, Chemical equilibrium, Electrochemistry, Chemical kinetics, Solutions, Surface chemistry), Organic chemistry (Hydrocarbons, Functional groups — alcohols/aldehydes/ketones/acids/amines, Named reactions, Polymers, Biomolecules), Inorganic chemistry (Periodic table trends, s/p/d/f block elements, Coordination compounds, Metallurgy) | Exam style: MCQ",
            "Chemistry"
        ),
        SubjectItem(
            "Mathematics subject quiz | Level: undergraduate / competitive exam | Topics: Algebra (Sets, Relations, Functions, Complex numbers, Matrices, Determinants, Quadratic equations, Progressions, Binomial theorem, Permutations), Calculus (Limits, Continuity, Derivatives, Applications of derivatives, Integrals — definite and indefinite, Differential equations), Coordinate Geometry (Straight lines, Circles, Parabola, Ellipse, Hyperbola), Trigonometry (Identities, Equations, Inverse functions), Vectors and 3D Geometry, Probability and Statistics | Exam style: MCQ",
            "Mathematics"
        ),
        SubjectItem(
            "Biology subject quiz | Level: undergraduate / competitive exam | Topics: Cell biology (Cell structure, Cell division — mitosis/meiosis, Transport mechanisms, Biomolecules), Genetics and Evolution (Mendelian genetics, Chromosomal basis, Molecular basis of inheritance — DNA replication/transcription/translation, Evolution and natural selection), Plant biology (Photosynthesis, Respiration, Plant growth hormones, Sexual reproduction in flowering plants), Animal physiology (Digestion, Blood circulation, Excretion, Nervous system, Endocrine system, Reproductive system), Ecology (Ecosystems, Food chains, Biodiversity, Environmental issues) | Exam style: MCQ",
            "Biology"
        ),
        // ── GATE Streams ────────────────────────────────────────────────────
        SubjectItem(
            "GATE Computer Science and Information Technology exam preparation | Exam: GATE CS/IT | Subjects: Data Structures (arrays, linked lists, trees, graphs, heaps), Algorithms (sorting, searching, dynamic programming, greedy, graph algorithms, time/space complexity), Operating Systems (process management, scheduling, memory management, file systems, synchronisation, deadlock), Database Management Systems (ER model, relational algebra, SQL, normalisation, transactions, indexing, B+ trees), Computer Networks (OSI/TCP-IP model, routing, transport layer, network security, congestion control), Computer Organisation and Architecture (ALU, pipelining, cache, I/O, RISC vs CISC), Theory of Computation (DFA/NFA, regular expressions, CFG, pushdown automata, Turing machines, decidability), Compiler Design (lexical analysis, parsing — LL/LR, semantic analysis, intermediate code generation), Digital Logic Design (Boolean algebra, combinational/sequential circuits, Karnaugh map), Programming and Data Structures in C | Exam style: MCQ and numerical type, GATE pattern",
            "GATE – Computer Science (CS)"
        ),
        SubjectItem(
            "GATE Electronics and Communication Engineering exam preparation | Exam: GATE ECE | Subjects: Network Analysis (KVL, KCL, Thevenin, Norton, resonance), Electronic Devices (diodes, BJT, MOSFET, biasing), Analog Circuits (op-amps, amplifiers, oscillators, filters), Digital Electronics (logic gates, combinational and sequential circuits, ADC/DAC), Signals and Systems (Fourier transform, Laplace transform, Z-transform, LTI systems), Control Systems (transfer function, Bode plot, Nyquist, root locus, PID), Communications (AM/FM modulation, sampling theorem, digital modulation — PSK/QAM/FSK, noise), Electromagnetic Theory (Maxwell's equations, waveguides, antennas, transmission lines), Microprocessors and Microcontrollers | Exam style: MCQ and numerical, GATE pattern",
            "GATE – Electronics & Communication (ECE)"
        ),
        SubjectItem(
            "GATE Electrical Engineering exam preparation | Exam: GATE EE | Subjects: Circuit Analysis (mesh, node, Thevenin, Norton, transient analysis), Electromagnetic Fields, Power Systems (transmission lines, load flow, fault analysis, protection), Power Electronics (rectifiers, inverters, choppers, PWM), Electrical Machines (DC machines, transformers, induction motors, synchronous machines), Control Systems (transfer function, stability, Bode, root locus), Signals and Systems, Analog Electronics, Digital Electronics, Measurement and Instrumentation | Exam style: MCQ and numerical, GATE pattern",
            "GATE – Electrical Engineering (EE)"
        ),
        SubjectItem(
            "GATE Mechanical Engineering exam preparation | Exam: GATE ME | Subjects: Engineering Mechanics (statics, dynamics, friction), Strength of Materials (stress, strain, torsion, bending, deflection), Theory of Machines (kinematics, dynamics, gears, governors), Manufacturing Engineering (casting, welding, forming, machining, metrology), Thermodynamics (laws, ideal gas, cycles — Carnot/Rankine/Brayton), Heat Transfer (conduction, convection, radiation), Fluid Mechanics (Bernoulli, viscous flow, turbomachinery), Industrial Engineering (PERT/CPM, inventory, queuing), Engineering Mathematics | Exam style: MCQ and numerical, GATE pattern",
            "GATE – Mechanical Engineering (ME)"
        ),
        SubjectItem(
            "GATE Civil Engineering exam preparation | Exam: GATE CE | Subjects: Engineering Mathematics, Structural Engineering (solid mechanics, structural analysis, concrete and steel structures, IS codes), Geotechnical Engineering (soil mechanics, foundations, slopes, retaining walls), Environmental Engineering (water and wastewater treatment), Transportation Engineering (highway geometric design, traffic engineering), Fluid Mechanics and Hydraulics (open channel, pipe flow), Surveying | Exam style: MCQ and numerical, GATE pattern",
            "GATE – Civil Engineering (CE)"
        ),
        SubjectItem(
            "B.Tech Computer Science and Engineering undergraduate curriculum | Subjects: Data Structures (arrays, linked lists, trees, graphs), Algorithms (complexity, sorting, searching, DP, greedy), Object-Oriented Programming (C++/Java — classes, inheritance, polymorphism), Operating Systems (processes, threads, scheduling, memory management), Computer Networks (layers, protocols, TCP/IP, HTTP, routing), Database Management Systems (SQL, normalisation, transactions), Software Engineering (SDLC, design patterns, testing), Theory of Computation, Compiler Design, Computer Architecture, Web Development basics, Discrete Mathematics | Level: B.Tech undergraduate, mixed difficulty",
            "Computer Science (B.Tech)"
        ),
        // ── Government & Competitive Exams ──────────────────────────────────
        SubjectItem(
            "Indian government exam preparation | Exam: UPSC Civil Services Prelims (GS Paper-I) | Topics: Indian Polity and Constitution (Fundamental Rights, Parliament, Judiciary, Federalism, Elections), Indian History (Ancient, Medieval, Modern — Freedom struggle), Indian and World Geography (Physical, Economic, Environmental), Indian Economy (GDP, inflation, banking, fiscal policy, schemes), Science and Technology (ISRO, defence, biotech, IT), Environment and Ecology (biodiversity, climate change, conservation), Current Affairs (national, international, government schemes, awards) | Exam style: objective MCQ with negative marking",
            "UPSC – GS Prelims"
        ),
        SubjectItem(
            "Indian government exam preparation | Exam: SSC Combined Graduate Level (CGL) Tier-I | Subjects: General Intelligence and Reasoning (analogies, series, coding-decoding, blood relations, directions, syllogisms), General Awareness (history, polity, geography, economy, science, current affairs), Quantitative Aptitude (number system, percentage, profit-loss, SI/CI, time-work, time-distance, mensuration, trigonometry, statistics), English Language (reading comprehension, error detection, fill in the blanks, cloze test, idioms) | Exam style: objective MCQ",
            "SSC CGL"
        ),
        SubjectItem(
            "Indian government exam preparation | Exam: IBPS PO / SBI PO Banking | Subjects: Reasoning Ability (puzzles, seating arrangement, coding-decoding, blood relations, syllogisms, input-output, directions), Quantitative Aptitude (data interpretation — bar/pie/table, number series, percentage, profit-loss, SI/CI, time-work, probability, quadratic equations), English Language (reading comprehension, cloze test, error spotting, para-jumbles, sentence improvement), General/Financial Awareness (banking terminology, RBI functions, monetary policy, financial markets, current events, government schemes) | Exam style: objective MCQ",
            "Banking – IBPS/SBI PO"
        ),
        SubjectItem(
            "Indian government exam preparation | Exam: RRB NTPC (Railway Non-Technical Popular Categories) | Subjects: General Awareness (history, polity, geography, economy, science, railways, current affairs), Mathematics (number system, fractions, percentages, profit-loss, ratio, time-work, time-distance, simple and compound interest, mensuration, data interpretation), General Intelligence and Reasoning (analogies, number series, coding-decoding, blood relations, directions, Venn diagrams, statements and conclusions) | Exam style: objective MCQ",
            "Railways – RRB NTPC"
        ),
        SubjectItem(
            "Indian government exam preparation | Exam: CTET / KVS / NVS Teacher Eligibility Test | Subjects: Child Development and Pedagogy (child psychology, learning theories, inclusive education, assessment), Language-I English (comprehension, grammar, pedagogy of language teaching), Language-II Hindi / regional (comprehension, grammar, language acquisition pedagogy), Mathematics (numbers, shapes, measurement, data handling, pedagogy), Environmental Studies / Social Studies (family, food, shelter, water, environment, science pedagogy) | Exam style: MCQ",
            "Teaching – CTET/KVS"
        ),
        // ── General Topics ───────────────────────────────────────────────────
        SubjectItem(
            "General Knowledge quiz | Topics: Indian History (ancient civilisations to independence), Indian Polity (constitution, parliament, judiciary), Indian Geography (rivers, mountains, climate, states), Indian Economy (GDP, budget, RBI, five-year plans), Science and Technology (inventions, space, IT, biology basics), World Geography (continents, countries, capitals, oceans), World History (World Wars, revolutions, international organisations), Sports (Olympics, cricket, football, major events), Awards and Honours, Culture and Art | Exam style: objective MCQ",
            "General Knowledge"
        ),
        SubjectItem(
            "History quiz | Topics: Ancient Indian History (Indus Valley Civilisation, Vedic age, Mauryan and Gupta empires, trade routes), Medieval Indian History (Rajput kingdoms, Delhi Sultanate, Mughal Empire, Bhakti and Sufi movements, Maratha Empire), Modern Indian History (British colonialism, social reform movements, 1857 revolt, freedom struggle — INC, Gandhi, Non-cooperation, Civil Disobedience, Quit India, Partition 1947), World History (Ancient Greece and Rome, Feudalism, Renaissance, Industrial Revolution, World War I and II, Cold War, decolonisation, United Nations) | Exam style: MCQ",
            "History"
        ),
        SubjectItem(
            "Geography quiz | Topics: Physical Geography (interior of Earth, landforms, volcanoes and earthquakes, climate and climate zones, ocean currents, natural vegetation and biomes, soils), Indian Geography (Himalayan and peninsular drainage, monsoon, agriculture, minerals, industries, population and urbanisation, states and UTs), World Geography (major rivers, deserts, mountain ranges, climate belts, economic geography — OPEC, trade routes, major crops, countries and capitals) | Exam style: MCQ",
            "Geography"
        ),
        SubjectItem(
            "Current Affairs quiz | Topics: Recent national events (government schemes, policies, elections, appointments), International affairs (bilateral relations, international organisations — UN/WTO/IMF/World Bank, treaties and summits), Economy (RBI monetary policy, Union Budget highlights, GDP and inflation data, banking sector news), Science and Technology (ISRO missions, AI developments, health and medicine breakthroughs, climate and environment news), Sports (ICC cricket, Olympics, FIFA, major tournaments), Awards (Nobel prizes, Padma awards, Booker, Oscar) | Focus: recent 6–12 months | Exam style: MCQ",
            "Current Affairs"
        )
    )

    private var selectedTopicId: String = subjects[0].id
    private var uploadedDocumentId: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        spinnerSubject = view.findViewById(R.id.spinnerSubject)
        chipGroupTimer = view.findViewById(R.id.chipGroupTimer)
        btnCreateRoom = view.findViewById(R.id.btnCreateRoom)
        progressBar = view.findViewById(R.id.progressBar)
        cardUploadDocument = view.findViewById(R.id.cardUploadDocument)
        textUploadDocument = view.findViewById(R.id.textUploadDocument)

        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            subjects.map { it.displayName }
        )
        spinnerSubject.adapter = adapter
        // Initialise immediately to position-0 so it's always in sync with what's shown
        selectedTopicId = subjects[0].id
        spinnerSubject.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                selectedTopicId = subjects[position].id
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        chipGroupTimer.check(R.id.chipTimer30)

        cardUploadDocument.setOnClickListener {
            documentPicker.launch(
                arrayOf(
                    "application/pdf",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                )
            )
        }

        btnCreateRoom.setOnClickListener {
            val timerSeconds = getSelectedTimerSeconds()
            if (uploadedDocumentId != null) {
                viewModel.createRoom(
                    documentUrl = uploadedDocumentId,
                    difficulty = "Medium",
                    timerPerQuestion = timerSeconds
                )
                viewModel.clearUploadedDocumentId()
            } else {
                viewModel.createRoom(
                    quizSourceType = QuizSourceType.TOPIC,
                    topic = selectedTopicId,
                    difficulty = "Medium",
                    timerPerQuestion = timerSeconds
                )
            }
        }

        observeViewModel()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        viewModel.clearUploadedDocumentId()
    }

    private fun getSelectedTimerSeconds(): Int {
        val id = chipGroupTimer.checkedChipId
        if (id == View.NO_ID) return 30
        val chip = chipGroupTimer.findViewById<Chip>(id) ?: return 30
        return chip.tag?.toString()?.toIntOrNull() ?: 30
    }

    private var hasNavigated = false

    private fun observeViewModel() {
        viewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            btnCreateRoom.isEnabled = !loading
            btnCreateRoom.alpha = if (loading) 0.5f else 1f
            progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        }
        viewModel.uploadedDocumentId.observe(viewLifecycleOwner) { docId ->
            uploadedDocumentId = docId
            textUploadDocument.text = if (docId != null) "PDF / Word ready – tap Create Room" else "Upload PDF / Word"
        }
        viewModel.roomCode.observe(viewLifecycleOwner) { roomCode ->
            if (roomCode != null && !hasNavigated) {
                hasNavigated = true
                findNavController().navigate(R.id.action_createRoomOptionsFragment_to_waitingRoomFragment)
            }
        }
        viewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
        }
    }
}
