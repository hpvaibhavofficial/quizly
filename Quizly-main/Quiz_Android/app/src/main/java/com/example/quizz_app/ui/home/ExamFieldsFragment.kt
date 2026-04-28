package com.example.quizz_app.ui.home

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.R
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

class ExamFieldsFragment : Fragment(R.layout.fragment_exam_fields) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val examId = requireArguments().getString(ARG_EXAM_ID).orEmpty()
        val examTitle = requireArguments().getString(ARG_EXAM_TITLE).orEmpty()

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbarExamFields)
        val subtitle = view.findViewById<TextView>(R.id.tvExamFieldsSubtitle)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerExamFields)

        toolbar.title = examTitle
        toolbar.setNavigationOnClickListener { findNavController().popBackStack() }
        subtitle.text = "Choose a field under $examTitle"

        viewLifecycleOwner.lifecycleScope.launch {
            val catalog = runCatching { GovtExamCatalogRepository.loadSuspend(requireContext()) }.getOrNull()
            if (!isAdded) return@launch
            val examCard = catalog?.examCards?.firstOrNull { it.id == examId }
            if (examCard == null) {
                findNavController().popBackStack()
                return@launch
            }

            subtitle.text = "Choose a field under ${examCard.title}"

            val adapter = ExamItemAdapter { selectedField ->
                findNavController().navigate(
                    R.id.action_examFieldsFragment_to_examTopicsFragment,
                    bundleOf(
                        ARG_EXAM_ID to examCard.id,
                        ARG_EXAM_TITLE to examCard.title,
                        ARG_FIELD_ID to selectedField.id,
                        ARG_FIELD_TITLE to selectedField.title
                    )
                )
            }

            recycler.layoutManager = LinearLayoutManager(requireContext())
            recycler.adapter = adapter
            adapter.submitList(
                examCard.fields.map { field ->
                    ExamListItem(
                        id = field.id,
                        title = field.title,
                        subtitle = field.subtitle ?: "Tap to view topics"
                    )
                }
            )
        }
    }

    companion object {
        const val ARG_EXAM_ID = "examId"
        const val ARG_EXAM_TITLE = "examTitle"
        const val ARG_FIELD_ID = "fieldId"
        const val ARG_FIELD_TITLE = "fieldTitle"
    }
}
