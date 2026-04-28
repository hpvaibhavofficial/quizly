package com.example.quizz_app.ui.result

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.quizz_app.R
import com.example.quizz_app.dto.Question
import com.example.quizz_app.dto.QuestionAnswerDto
import com.example.quizz_app.utils.formatPyqSourceLine

/**
 * Shared adapter for the post-quiz "Solutions" list (solo results + multiplayer review).
 */
class ResultSolutionsListAdapter(
    private val questions: List<Question>,
    private val answers: List<QuestionAnswerDto>
) : RecyclerView.Adapter<ResultSolutionsListAdapter.VH>() {

    private val letters = listOf("A", "B", "C", "D", "E", "F", "G", "H")

    class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvQIndex: TextView = itemView.findViewById(R.id.tvQIndex)
        val tvSourceLine: TextView = itemView.findViewById(R.id.tvSourceLine)
        val tvStem: TextView = itemView.findViewById(R.id.tvStem)
        val tvYour: TextView = itemView.findViewById(R.id.tvYourPick)
        val tvCorrect: TextView = itemView.findViewById(R.id.tvCorrectPick)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_result_solution_row, parent, false)
        return VH(v)
    }

    override fun getItemCount(): Int = questions.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val q = questions[position]
        val a = answers[position]
        val ctx = holder.itemView.context
        holder.tvQIndex.text = ctx.getString(R.string.result_question_number, position + 1)
        val src = formatPyqSourceLine(ctx, q.sourceLabel, q.sourceYear)
        if (src != null) {
            holder.tvSourceLine.text = src
            holder.tvSourceLine.visibility = View.VISIBLE
        } else {
            holder.tvSourceLine.visibility = View.GONE
        }
        holder.tvStem.text = q.question

        fun formatOptionIndices(indices: Set<Int>): String =
            indices.sorted().joinToString("; ") { idx ->
                val text = q.options.getOrNull(idx) ?: ""
                val letter = letters.getOrNull(idx) ?: (idx + 1).toString()
                "$letter. $text"
            }

        val correctSet = q.correctOptionSet()
        val selectedSet: Set<Int> = when {
            a.selectedOptions != null -> a.selectedOptions.toSet()
            a.selectedOption >= 0 -> setOf(a.selectedOption)
            else -> emptySet()
        }

        val attempted = a.selectedOptions != null || a.selectedOption >= 0

        val yourLine = when {
            !attempted -> ctx.getString(R.string.result_unattempted)
            selectedSet.isEmpty() -> ctx.getString(R.string.result_your_answer_empty)
            else -> ctx.getString(R.string.result_your_answer_prefix, formatOptionIndices(selectedSet))
        }
        holder.tvYour.text = yourLine

        val correctText = formatOptionIndices(correctSet).ifEmpty { "—" }
        holder.tvCorrect.text = ctx.getString(R.string.result_correct_label, correctText)

        val ok = selectedSet == correctSet
        val yourColor = when {
            !attempted -> R.color.onSurfaceDim
            ok -> R.color.correct
            else -> R.color.wrongOption
        }
        holder.tvYour.setTextColor(ContextCompat.getColor(ctx, yourColor))
    }
}
