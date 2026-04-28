package com.example.quizz_app.utils

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentManager
import androidx.navigation.fragment.NavHostFragment
import com.example.quizz_app.R

/**
 * Activity content root: **bottom + left + right** insets only (system bars + cutout on sides).
 * **No top padding** here — avoids a visible band of [android:windowBackground] above fragments
 * (often wrong color vs screen). Each fragment’s own background can draw behind the status bar.
 *
 * Call after [Activity.setContentView].
 */
fun Activity.applyEdgeToEdgeSafeInsetsForNavHost() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val root = findViewById<ViewGroup>(android.R.id.content).getChildAt(0) ?: return
    val initial = intArrayOf(
        root.paddingLeft,
        root.paddingTop,
        root.paddingRight,
        root.paddingBottom
    )

    ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
        val left = maxOf(bars.left, cutout.left)
        val right = maxOf(bars.right, cutout.right)
        val bottom = maxOf(bars.bottom, cutout.bottom)
        v.setPadding(
            initial[0] + left,
            initial[1],
            initial[2] + right,
            initial[3] + bottom
        )
        insets
    }
    ViewCompat.requestApplyInsets(root)
}

/**
 * Full safe padding on the activity root (e.g. splash / single layout with no nav fragments).
 */
fun Activity.applyEdgeToEdgeSafeInsetsFullScreenRoot() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    val root = findViewById<ViewGroup>(android.R.id.content).getChildAt(0) ?: return
    val initial = intArrayOf(
        root.paddingLeft,
        root.paddingTop,
        root.paddingRight,
        root.paddingBottom
    )
    val extraTop = resources.getDimensionPixelSize(R.dimen.safe_area_extra_top)

    ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
        val left = maxOf(bars.left, cutout.left)
        val top = maxOf(bars.top, cutout.top) + extraTop
        val right = maxOf(bars.right, cutout.right)
        val bottom = maxOf(bars.bottom, cutout.bottom)
        v.setPadding(
            initial[0] + left,
            initial[1] + top,
            initial[2] + right,
            initial[3] + bottom
        )
        insets
    }
    ViewCompat.requestApplyInsets(root)
}

/**
 * Top safe inset for a **fragment’s** root view only. Background on that root still draws in the
 * full view bounds, so color continues under the status bar / beside punch-hole (Blinkit-style).
 */
fun View.applyFragmentTopSafeInsets() {
    val initial = intArrayOf(paddingLeft, paddingTop, paddingRight, paddingBottom)
    val extraTop = context.resources.getDimensionPixelSize(R.dimen.safe_area_extra_top)

    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())
        val top = maxOf(bars.top, cutout.top) + extraTop
        v.setPadding(
            initial[0],
            initial[1] + top,
            initial[2],
            initial[3]
        )
        insets
    }
    ViewCompat.requestApplyInsets(this)
}

/**
 * Applies [applyFragmentTopSafeInsets] to every **destination** fragment (skips [NavHostFragment]
 * and [DialogFragment] so padding is not doubled).
 */
fun FragmentActivity.registerFragmentTopWindowInsets() {
    supportFragmentManager.registerFragmentLifecycleCallbacks(
        object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentViewCreated(
                fm: FragmentManager,
                f: Fragment,
                v: View,
                savedInstanceState: Bundle?
            ) {
                if (f is DialogFragment) return
                if (f is NavHostFragment) return
                v.applyFragmentTopSafeInsets()
            }
        },
        true
    )
}
