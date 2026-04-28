package com.example.quizz_app.ui.home

import android.os.CountDownTimer
import android.widget.TextView
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Shared midnight countdown for home banner and daily challenge detail. */
object DailyChallengeCountdown {

    fun millisUntilLocalMidnight(): Long {
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (midnight.timeInMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    /** Full label used on the daily challenge screen (inside the pill). */
    fun formatDetail(millis: Long): String {
        val h = TimeUnit.MILLISECONDS.toHours(millis)
        val m = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
        val s = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
        return "Resets in %02dh %02dm %02ds".format(h, m, s)
    }

    /** Compact line for the home banner (own row — still shows h/m/s). */
    fun formatHomeBanner(millis: Long): String {
        val h = TimeUnit.MILLISECONDS.toHours(millis)
        val m = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
        val s = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
        return "⏱ Resets in %02dh %02dm %02ds".format(h, m, s)
    }

    /**
     * Starts a timer updating [textView]. Call [CountDownTimer.cancel] when the view is destroyed.
     */
    fun start(textView: TextView, homeBannerStyle: Boolean): CountDownTimer {
        val millis = millisUntilLocalMidnight()
        val format: (Long) -> String = { ms ->
            if (homeBannerStyle) formatHomeBanner(ms) else formatDetail(ms)
        }
        textView.text = format(millis)
        return object : CountDownTimer(millis, 1000L) {
            override fun onTick(ms: Long) {
                textView.text = format(ms)
            }

            override fun onFinish() {
                textView.text =
                    if (homeBannerStyle) "⏱ New challenge available!"
                    else "New challenge available!"
            }
        }.also { it.start() }
    }
}
