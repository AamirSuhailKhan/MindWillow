package com.stillfocus.app

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.stillfocus.core.ParentSensitiveAction
import com.stillfocus.core.ParentSessionPolicy

/**
 * Process-scoped caregiver authorization state holder owned by MainActivity.
 * Never persisted across process restarts; enforces automatic expiry, immediate Kids Mode
 * revocation, and fresh PIN re-authentication for destructive or PIN-changing actions.
 */
class ParentAuthController {
    private var unlockedSinceElapsedMs by mutableStateOf<Long?>(null)

    fun isUnlocked(
        pinSet: Boolean,
        kidsModeActive: Boolean,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): Boolean {
        val valid = ParentSessionPolicy.hasValidUnlock(
            pinSet = pinSet,
            unlockedAtElapsedMs = unlockedSinceElapsedMs,
            nowElapsedMs = nowElapsedMs,
            kidsModeActive = kidsModeActive
        )
        if (!valid && unlockedSinceElapsedMs != null && pinSet) {
            unlockedSinceElapsedMs = null
        }
        return valid
    }

    fun requiresFreshReauth(pinSet: Boolean, action: ParentSensitiveAction): Boolean =
        ParentSessionPolicy.requiresFreshReauth(pinSet, action)

    fun markUnlocked(nowElapsedMs: Long = SystemClock.elapsedRealtime()) {
        unlockedSinceElapsedMs = nowElapsedMs
    }

    fun touch(pinSet: Boolean, kidsModeActive: Boolean, nowElapsedMs: Long = SystemClock.elapsedRealtime()) {
        if (isUnlocked(pinSet = pinSet, kidsModeActive = kidsModeActive, nowElapsedMs = nowElapsedMs) && pinSet) {
            unlockedSinceElapsedMs = nowElapsedMs
        }
    }

    fun lock() {
        unlockedSinceElapsedMs = null
    }
}
