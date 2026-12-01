package com.stillfocus.core

/**
 * Pure policies governing Parent PIN lockout bounding (preventing wall-clock bypasses AND
 * preventing indefinite lockouts after clock rollback / reboot / unavailable boot_count) and
 * shared Keystore alias protection when existing encrypted secrets remain stored.
 */
data class PinLockoutState(
    val fails: Int = 0,
    val issuedWallMs: Long = 0L,
    val lockUntilWallMs: Long = 0L,
    val lockUntilElapsedMs: Long = 0L,
    val lockBootCount: Int = -1,
    val lockDurationMs: Long = 0L
)

data class PinLockoutEval(
    val remainingMs: Long,
    val remainingSeconds: Long,
    val updatedState: PinLockoutState? = null
)

object PinLockoutPolicy {
    const val MAX_LOCKOUT_DURATION_MS = 10 * MINUTE_MS

    fun durationForFailures(fails: Int): Long = when {
        fails >= 9 -> MAX_LOCKOUT_DURATION_MS
        fails >= 7 -> 2 * MINUTE_MS
        fails >= 5 -> 30_000L
        else -> 0L
    }

    fun onFailure(
        currentFails: Int,
        nowWallMs: Long,
        nowElapsedMs: Long,
        currentBootCount: Int
    ): PinLockoutState {
        val nextFails = currentFails + 1
        val lockMs = durationForFailures(nextFails).coerceIn(0L, MAX_LOCKOUT_DURATION_MS)
        return PinLockoutState(
            fails = nextFails,
            issuedWallMs = if (lockMs > 0L) nowWallMs else 0L,
            lockUntilWallMs = if (lockMs > 0L) nowWallMs + lockMs else 0L,
            lockUntilElapsedMs = if (lockMs > 0L && nowElapsedMs >= 0L) nowElapsedMs + lockMs else 0L,
            lockBootCount = if (lockMs > 0L) currentBootCount else -1,
            lockDurationMs = lockMs
        )
    }

    fun evaluateRemaining(
        state: PinLockoutState,
        nowWallMs: Long,
        nowElapsedMs: Long,
        currentBootCount: Int
    ): PinLockoutEval {
        val cappedDuration = state.lockDurationMs.coerceIn(0L, MAX_LOCKOUT_DURATION_MS)
            .let { if (it > 0L) it else (state.lockUntilWallMs - state.issuedWallMs).coerceIn(0L, MAX_LOCKOUT_DURATION_MS) }

        val monotonicSameBoot = state.lockBootCount >= 0 &&
            state.lockBootCount == currentBootCount &&
            state.lockUntilElapsedMs > 0L &&
            nowElapsedMs >= 0L

        if (monotonicSameBoot) {
            val rawRem = (state.lockUntilElapsedMs - nowElapsedMs).coerceIn(0L, cappedDuration.coerceAtLeast(30_000L))
            return PinLockoutEval(
                remainingMs = rawRem,
                remainingSeconds = if (rawRem > 0L) (rawRem + 999L) / 1000L else 0L
            )
        }

        // Rebooted, boot_count unavailable (-1), or monotonic reset: derive strictly bounded remaining time.
        val effectiveCap = cappedDuration.coerceAtLeast(0L)
        if (effectiveCap == 0L || (state.lockUntilWallMs <= 0L && state.lockUntilElapsedMs <= 0L)) {
            return PinLockoutEval(0L, 0L)
        }

        val wallDelta = if (state.issuedWallMs > 0L) {
            nowWallMs - state.issuedWallMs
        } else {
            effectiveCap - (state.lockUntilWallMs - nowWallMs)
        }

        // Never allow backwards clock jumps / NTP shifts to extend a lockout indefinitely or past effectiveCap.
        val rawRem = when {
            wallDelta < 0L -> effectiveCap
            wallDelta >= effectiveCap -> 0L
            else -> effectiveCap - wallDelta
        }.coerceIn(0L, MAX_LOCKOUT_DURATION_MS)

        // Re-anchor onto current boot monotonic uptime so subsequent ticks always count down cleanly to 0.
        val reanchored = if (rawRem > 0L && currentBootCount >= 0 && nowElapsedMs >= 0L) {
            state.copy(
                issuedWallMs = nowWallMs,
                lockUntilWallMs = nowWallMs + rawRem,
                lockUntilElapsedMs = nowElapsedMs + rawRem,
                lockBootCount = currentBootCount,
                lockDurationMs = rawRem
            )
        } else null

        return PinLockoutEval(
            remainingMs = rawRem,
            remainingSeconds = if (rawRem > 0L) (rawRem + 999L) / 1000L else 0L,
            updatedState = reanchored
        )
    }
}

object KeystoreMutationGuard {
    /**
     * Deleting a shared AES key resets decryption for EVERY encrypted entry under that alias.
     * Only permit key deletion when no other encrypted entries remain stored.
     */
    fun canDeleteAndRegenerateAlias(storedEncryptedKeys: Set<String>, targetKey: String): Boolean {
        val otherKeys = storedEncryptedKeys - targetKey
        return otherKeys.isEmpty()
    }
}
