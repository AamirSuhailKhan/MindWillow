package com.stillfocus.core

/** Evidence for a genuine system interruption. A large but inactive window is not a shade. */
object WindowEvidencePolicy {
    fun suspendsOverlay(isSystemWindow: Boolean, isFocused: Boolean, isActive: Boolean,
        isActiveRootWindow: Boolean, systemIdentity: Boolean, heightFraction: Float): Boolean =
        isSystemWindow && systemIdentity && heightFraction >= 0.35f &&
            (isFocused || (isActive && isActiveRootWindow))
}
