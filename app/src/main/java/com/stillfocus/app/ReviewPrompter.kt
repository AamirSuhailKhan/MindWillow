package com.stillfocus.app

import android.app.Activity
import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.android.gms.tasks.Task
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Throttled Google Play In-App Review helper gated by healthy session history.
 */
object ReviewPrompter {
    private const val KEY_LAST_REVIEW_PROMPT_AT = "review_prompt_at"
    private const val KEY_REVIEW_PROMPT_COUNT = "review_prompt_count"
    internal const val SIXTY_DAYS_MS = 60L * 24L * 60L * 60L * 1000L
    internal const val MAX_LIFETIME_PROMPTS = 3

    internal fun shouldPromptForReview(
        completedFocusSessions: Int,
        minimumCompletedSessions: Int = 5,
        lastPromptAtMs: Long,
        promptCount: Int,
        nowMs: Long
    ): Boolean {
        if (completedFocusSessions < minimumCompletedSessions) return false
        if (promptCount >= MAX_LIFETIME_PROMPTS) return false
        if (lastPromptAtMs > 0L && nowMs - lastPromptAtMs < SIXTY_DAYS_MS) return false
        return true
    }

    suspend fun maybeAskForReview(
        activity: Activity,
        prefs: SharedPreferences,
        completedFocusSessions: Int,
        minimumCompletedSessions: Int = 5
    ) {
        val now = System.currentTimeMillis()
        val last = prefs.getLong(KEY_LAST_REVIEW_PROMPT_AT, 0L)
        val promptCount = prefs.getInt(KEY_REVIEW_PROMPT_COUNT, 0)
        if (!shouldPromptForReview(completedFocusSessions, minimumCompletedSessions, last, promptCount, now)) {
            return
        }

        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            val info = manager.requestReviewFlow().awaitTask()
            manager.launchReviewFlow(activity, info).awaitTask()
            prefs.edit {
                putLong(KEY_LAST_REVIEW_PROMPT_AT, now)
                putInt(KEY_REVIEW_PROMPT_COUNT, promptCount + 1)
            }
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T =
        suspendCancellableCoroutine { cont ->
            addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result)
            }
            addOnFailureListener { error ->
                if (cont.isActive) cont.resumeWithException(error)
            }
            addOnCanceledListener {
                if (cont.isActive) cont.cancel()
            }
        }
}
