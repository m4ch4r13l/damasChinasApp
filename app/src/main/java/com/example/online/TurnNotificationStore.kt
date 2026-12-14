package com.example.online

import android.content.Context

/**
 * Lightweight SharedPreferences store that deduplicates turn and waiting-room alerts
 * between the live Firestore listener and background WorkManager checks.
 */
object TurnNotificationStore {

    private const val PREFS_NAME = "damas_online_notif_state"
    private const val KEY_TURN_PREFIX = "turn_move_"
    private const val KEY_WAIT_MEMBERS_PREFIX = "wait_members_"
    private const val KEY_WAIT_READY_PREFIX = "wait_ready_"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasNotifiedOrSeenTurn(context: Context, roomCode: String, moveCount: Long): Boolean {
        val last = prefs(context).getLong("$KEY_TURN_PREFIX$roomCode", -1L)
        return last >= moveCount
    }

    fun markTurnNotifiedOrSeen(context: Context, roomCode: String, moveCount: Long) {
        val p = prefs(context)
        val key = "$KEY_TURN_PREFIX$roomCode"
        val current = p.getLong(key, -1L)
        if (moveCount > current) {
            p.edit().putLong(key, moveCount).apply()
        }
    }

    fun getLastSeenWaitingMembers(context: Context, roomCode: String): Int =
        prefs(context).getInt("$KEY_WAIT_MEMBERS_PREFIX$roomCode", -1)

    fun setLastSeenWaitingMembers(context: Context, roomCode: String, count: Int) {
        prefs(context).edit().putInt("$KEY_WAIT_MEMBERS_PREFIX$roomCode", count).apply()
    }

    fun wasWaitingReadyNotified(context: Context, roomCode: String): Boolean =
        prefs(context).getBoolean("$KEY_WAIT_READY_PREFIX$roomCode", false)

    fun setWaitingReadyNotified(context: Context, roomCode: String, notified: Boolean) {
        prefs(context).edit().putBoolean("$KEY_WAIT_READY_PREFIX$roomCode", notified).apply()
    }

    fun clearAll(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
