package com.example.quizz_app.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.QuizzActivity
import com.example.quizz_app.R
import androidx.appcompat.app.AlertDialog
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.chip.ChipGroup
import com.example.quizz_app.utils.postForDialogWindow
import com.example.quizz_app.utils.quizMaterialDialogBuilder
import kotlinx.coroutines.launch

class ExamTopicsFragment : Fragment(R.layout.fragment_exam_topics) {

    private var quizConfigDialog: AlertDialog? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val examId = requireArguments().getString(ExamFieldsFragment.ARG_EXAM_ID).orEmpty()
        val fieldId = requireArguments().getString(ExamFieldsFragment.ARG_FIELD_ID).orEmpty()
        val fieldTitle = requireArguments().getString(ExamFieldsFragment.ARG_FIELD_TITLE).orEmpty()

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbarExamTopics)
        val subtitle = view.findViewById<TextView>(R.id.tvExamTopicsSubtitle)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerExamTopics)

        toolbar.title = fieldTitle
        toolbar.setNavigationOnClickListener { findNavController().popBackStack() }

        viewLifecycleOwner.lifecycleScope.launch {
            val catalog = runCatching { GovtExamCatalogRepository.loadSuspend(requireContext()) }.getOrNull()
            if (!isAdded) return@launch
            val exam = catalog?.examCards?.firstOrNull { it.id == examId }
            val field = exam?.fields?.firstOrNull { it.id == fieldId }
            if (exam == null || field == null) {
                findNavController().popBackStack()
                return@launch
            }

            subtitle.text = "Pick a topic from ${exam.title} > ${field.title}"

            val adapter = ExamItemAdapter { selectedTopic ->
                val topic = field.topics.firstOrNull { it.id == selectedTopic.id } ?: return@ExamItemAdapter
                showStaticExamConfigDialog(topic.categoryPrompt)
            }

            recycler.layoutManager = LinearLayoutManager(requireContext())
            recycler.adapter = adapter
            adapter.submitList(
                field.topics.map { topic ->
                    ExamListItem(
                        id = topic.id,
                        title = topic.title,
                        subtitle = "Tap to configure and start quiz"
                    )
                }
            )
        }
    }

    override fun onDestroyView() {
        quizConfigDialog?.dismiss()
        quizConfigDialog = null
        super.onDestroyView()
    }

    private fun showStaticExamConfigDialog(category: String) {
        postForDialogWindow {
            if (!isAdded) return@postForDialogWindow

            val dialogView = layoutInflater.inflate(R.layout.dialog_static_exam_config, null)
        val chipGroupTpq = dialogView.findViewById<ChipGroup>(R.id.chipGroupTimePerQuestion)
        val chipGroupQuestions = dialogView.findViewById<ChipGroup>(R.id.chipGroupQuestions)
        val chipGroupDifficulty = dialogView.findViewById<ChipGroup>(R.id.chipGroupDifficulty)
        val switchExamMode = dialogView.findViewById<SwitchCompat>(R.id.switchExamMode)
        val switchNegative = dialogView.findViewById<SwitchCompat>(R.id.switchNegativeMarking)
        val tvNegativeNote = dialogView.findViewById<TextView>(R.id.tvNegativeMarkingNote)

        fun updateNegativeUi() {
            val enabled = switchExamMode.isChecked
            switchNegative.isEnabled = enabled
            tvNegativeNote.isEnabled = enabled
            if (!enabled) {
                switchNegative.isChecked = false
            }
        }
        switchExamMode.setOnCheckedChangeListener { _, _ -> updateNegativeUi() }
        updateNegativeUi()

        quizConfigDialog?.dismiss()
        val dialog = quizMaterialDialogBuilder()
            .setTitle(R.string.dialog_title_static_exam)
            .setView(dialogView)
            .setNegativeButton(R.string.dialog_action_cancel) { d, _ -> d.dismiss() }
            .setPositiveButton(R.string.dialog_action_start) { _, _ ->
                val timePerQuestionSeconds = when (chipGroupTpq.checkedChipId) {
                    R.id.chipTpq15s -> 15
                    R.id.chipTpq20s -> 20
                    R.id.chipTpq30s -> 30
                    R.id.chipTpq45s -> 45
                    R.id.chipTpq60s -> 60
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

                // Total time option is captured for future use; engine currently runs per-question.
                // We still pass per-question timer as timerSeconds.
                val examMode = switchExamMode.isChecked
                val negativeRequested = examMode && switchNegative.isChecked

                startQuiz(
                    category = category,
                    timerSeconds = timePerQuestionSeconds,
                    questionCount = questionCount,
                    difficulty = difficulty,
                    examMode = examMode,
                    negativeMarkingRequested = negativeRequested
                )
            }
            .create()
        quizConfigDialog = dialog
        dialog.setOnDismissListener { if (quizConfigDialog === dialog) quizConfigDialog = null }
        dialog.show()
        }
    }

    private fun startQuiz(
        category: String,
        timerSeconds: Int,
        questionCount: Int,
        difficulty: String,
        examMode: Boolean,
        negativeMarkingRequested: Boolean
    ) {
        startActivity(
            Intent(requireContext(), QuizzActivity::class.java).apply {
                putExtra("QUIZ_MODE", "SINGLE_PLAYER")
                putExtra("category", category)
                putExtra("timerSeconds", timerSeconds)
                putExtra("questionCount", questionCount)
                putExtra("difficulty", difficulty)
                putExtra("examMode", examMode)
                putExtra("negativeMarkingRequested", negativeMarkingRequested)
                putExtra("quizTone", "exam")
            }
        )
    }

}
