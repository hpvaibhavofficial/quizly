package com.example.quizz_app.dto

import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import kotlinx.android.parcel.Parcelize

@Parcelize
data class Question(
    @SerializedName("correctAnswer") val correct: Int = 0,
    /** When more than one index, user must select all correct options (checkbox + Submit). */
    @SerializedName("correctAnswers") val correctAnswers: List<Int>? = null,
    val question: String,
    val options: List<String>,
    /** From server for exam-style scoring; defaults keep older parcels working */
    val marks: Double = 1.0,
    val negativeMarks: Double = 0.0,
    /** Optional verified PYQ / pack label from server (LLM should only set when grounded). */
    val sourceLabel: String? = null,
    val sourceYear: Int? = null
): Parcelable {

    fun correctOptionSet(): Set<Int> =
        if (!correctAnswers.isNullOrEmpty()) correctAnswers.toSet() else setOf(correct)

    fun isMultiSelect(): Boolean = correctOptionSet().size > 1
}
