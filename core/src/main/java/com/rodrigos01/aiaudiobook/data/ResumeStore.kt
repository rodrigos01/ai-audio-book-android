package com.rodrigos01.aiaudiobook.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

private const val PREFS_NAME = "resume_prefs"

/** Where the user left off in a title: the chapter and the position inside it. */
data class ResumePoint(
    val titleId: String,
    val chapterId: String,
    val positionMs: Long,
    val durationMs: Long,
)

/**
 * Remembers, per title, the last chapter the user was listening to and how far in they got, so
 * they can pick up where they left off. Stored client-side in SharedPreferences; one resume point
 * per title.
 */
class ResumeStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun get(titleId: String): ResumePoint? {
        val chapterId = prefs.getString(chapterKey(titleId), null) ?: return null
        return ResumePoint(
            titleId = titleId,
            chapterId = chapterId,
            positionMs = prefs.getLong(positionKey(titleId), 0L),
            durationMs = prefs.getLong(durationKey(titleId), 0L),
        )
    }

    /**
     * Records progress. Positions that are barely started or essentially finished are not worth
     * resuming, so they clear the title's resume point instead.
     */
    fun save(titleId: String, chapterId: String, positionMs: Long, durationMs: Long) {
        if (!shouldResume(positionMs, durationMs)) {
            clear(titleId)
            return
        }
        prefs.edit()
            .putString(chapterKey(titleId), chapterId)
            .putLong(positionKey(titleId), positionMs)
            .putLong(durationKey(titleId), durationMs)
            .apply()
    }

    fun clear(titleId: String) {
        prefs.edit()
            .remove(chapterKey(titleId))
            .remove(positionKey(titleId))
            .remove(durationKey(titleId))
            .apply()
    }

    /** Emits the title's resume point now and whenever it changes (e.g. while playing). */
    fun observe(titleId: String): Flow<ResumePoint?> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(get(titleId))
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        trySend(get(titleId))
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    private fun chapterKey(titleId: String) = "$titleId.chapter_id"
    private fun positionKey(titleId: String) = "$titleId.position_ms"
    private fun durationKey(titleId: String) = "$titleId.duration_ms"

    companion object {
        const val MIN_RESUME_POSITION_MS = 5_000L
        const val END_THRESHOLD_MS = 10_000L

        /** True when [positionMs] is far enough in, and far enough from the end, to offer resuming. */
        fun shouldResume(positionMs: Long, durationMs: Long): Boolean {
            if (positionMs < MIN_RESUME_POSITION_MS) return false
            if (durationMs > 0 && positionMs >= durationMs - END_THRESHOLD_MS) return false
            return true
        }
    }
}
