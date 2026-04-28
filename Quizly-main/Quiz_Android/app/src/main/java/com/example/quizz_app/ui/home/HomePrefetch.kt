package com.example.quizz_app.ui.home

import com.example.quizz_app.remote.LeaderboardResponse

/**
 * Holds data loaded during [com.example.quizz_app.SplashActivity] so [HomeFragment] can paint
 * immediately without waiting on the same network + JSON work again.
 */
object HomePrefetch {

    private val lock = Any()

    @Volatile
    private var leaderboard: LeaderboardResponse? = null

    @Volatile
    private var leaderboardUid: String? = null

    fun putLeaderboard(uid: String?, response: LeaderboardResponse) {
        synchronized(lock) {
            leaderboardUid = uid
            leaderboard = response
        }
    }

    /**
     * Returns prefetched leaderboard if it was loaded for the same [uid], then clears the stash.
     * If [uid] does not match (e.g. account switch), returns null and leaves cache intact.
     */
    fun takeLeaderboardIfMatches(uid: String?): LeaderboardResponse? {
        synchronized(lock) {
            val l = leaderboard ?: return null
            if (leaderboardUid != uid) return null
            leaderboard = null
            leaderboardUid = null
            return l
        }
    }
}
