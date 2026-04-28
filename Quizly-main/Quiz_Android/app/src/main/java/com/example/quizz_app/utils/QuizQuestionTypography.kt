package com.example.quizz_app.utils

import android.content.Context
import android.util.TypedValue
import android.widget.TextView
import com.example.quizz_app.R

/**
 * Scales question stem text down for long AI-generated questions so options stay visible
 * without changing the wording. Default [fragment_quiz] / multiplayer question is 22sp.
 */
fun TextView.applyQuestionStemTextSize(text: String) {
    val sp = when {
        text.length > 800 -> 14f
        text.length > 500 -> 16f
        text.length > 300 -> 18f
        text.length > 150 -> 20f
        else -> 22f
    }
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
}

/** One-line PYQ / source chip for stems; null if nothing to show. */
fun formatPyqSourceLine(context: Context, label: String?, year: Int?): String? {
    val l = label?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val y = year?.takeIf { it in 1900..2100 }
    return if (y != null) context.getString(R.string.question_source_pyq_format, l, y)
    else context.getString(R.string.question_source_pyq_label_only, l)
}
