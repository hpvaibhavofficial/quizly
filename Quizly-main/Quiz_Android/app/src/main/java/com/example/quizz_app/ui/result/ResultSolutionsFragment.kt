package com.example.quizz_app.ui.result

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.R

class ResultSolutionsFragment : Fragment(R.layout.fragment_result_solutions) {

    private val vm: ResultFlowViewModel by viewModels({ requireParentFragment() })

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val rv = view.findViewById<RecyclerView>(R.id.rvSolutions)
        val empty = view.findViewById<TextView>(R.id.tvSolutionsEmpty)
        val questions = vm.questions
        val answers = vm.answers
        if (questions.isEmpty() || answers.isEmpty() || questions.size != answers.size) {
            rv.visibility = View.GONE
            empty.visibility = View.VISIBLE
            return
        }
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = ResultSolutionsListAdapter(questions, answers)
        rv.visibility = View.VISIBLE
        empty.visibility = View.GONE
    }
}
