package com.example.quizz_app.utils

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import com.example.quizz_app.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Use activity context + explicit dialog overlay so quiz config dialogs stay visible
 * (custom views inflated with ?attr colors can otherwise match the panel and look "empty").
 */
fun Fragment.quizMaterialDialogBuilder(): MaterialAlertDialogBuilder {
    return MaterialAlertDialogBuilder(requireActivity(), R.style.ThemeOverlay_Quizz_MaterialAlertDialog)
}

/** Settings and other fragments that need [requireContext] (not necessarily the activity theme). */
fun Fragment.settingsMaterialDialogBuilder(): MaterialAlertDialogBuilder {
    return MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_Quizz_MaterialAlertDialog)
}

/** [AppCompatActivity] / [FragmentActivity] dialogs (e.g. back-press confirm). */
fun FragmentActivity.materialDialogBuilder(): MaterialAlertDialogBuilder {
    return MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Quizz_MaterialAlertDialog)
}

/**
 * Defer dialog work to the next frame after the touch event. Helps avoid
 * "Input dispatching timed out / no focused window" ANRs when dialogs fight with window focus.
 */
fun Fragment.postForDialogWindow(block: () -> Unit) {
    val v = view ?: return
    v.post {
        if (!isAdded || view == null) return@post
        block()
    }
}
