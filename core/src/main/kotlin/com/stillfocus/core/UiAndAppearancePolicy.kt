package com.stillfocus.core

enum class AppearanceMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorageKey(raw: String?): AppearanceMode? =
            entries.firstOrNull { it.storageKey.equals(raw?.trim(), ignoreCase = true) }

        /**
         * Resolves initial appearance on startup or after upgrading from legacy boolean `"dark"`:
         * - Brand-new installations default to [SYSTEM].
         * - Upgraded users with an explicit `"dark"` preference keep [LIGHT] or [DARK].
         */
        fun resolveInitial(
            persistedMode: String?,
            hasLegacyDarkKey: Boolean,
            legacyDarkValue: Boolean
        ): AppearanceMode {
            fromStorageKey(persistedMode)?.let { return it }
            return if (hasLegacyDarkKey) {
                if (legacyDarkValue) DARK else LIGHT
            } else {
                SYSTEM
            }
        }

        fun resolveEffectiveDark(mode: AppearanceMode, systemInDarkMode: Boolean): Boolean = when (mode) {
            SYSTEM -> systemInDarkMode
            LIGHT -> false
            DARK -> true
        }
    }
}

data class AdaptiveLayoutSpec(
    val stackedTimerKinds: Boolean,
    val presetColumns: Int,
    val favouriteColumns: Int,
    val useAdaptiveNavMenu: Boolean,
    val useNavigationRail: Boolean,
    val stackedHeroMetrics: Boolean,
    val compactDayLabels: Boolean,
    val ringDiameterDp: Int,
    val showMetadataOutsideRing: Boolean
)

/**
 * Pure width- and fontScale-aware layout policy across compact (320dp) through tablet (>=600dp)
 * viewports and 1.0x through 2.0x accessibility font scaling, without shrinking text sizes.
 */
object ResponsiveLayoutPolicy {
    fun evaluate(widthDp: Int, fontScale: Float): AdaptiveLayoutSpec {
        val safeW = widthDp.coerceAtLeast(240)
        val safeScale = fontScale.coerceAtLeast(0.85f)
        val wide = safeW >= 600
        val portrait = !wide
        val narrow = safeW < 350

        val stackedTimerKinds = safeScale >= 1.45f || narrow
        val presetColumns = when {
            safeScale >= 1.45f || narrow -> 2
            else -> 3
        }
        val favouriteColumns = when {
            safeScale >= 1.85f && narrow -> 1
            safeScale >= 1.35f || safeW < 360 -> 2
            else -> 3
        }
        val useAdaptiveNavMenu = portrait && (safeScale >= 1.45f || narrow)
        val stackedHeroMetrics = safeScale >= 1.60f || safeW < 340
        val compactDayLabels = safeScale >= 1.35f || safeW < 360
        val showMetadataOutsideRing = safeScale >= 1.50f || safeW < 330
        val ringDiameterDp = when {
            safeW < 340 -> 196
            safeScale >= 1.50f -> minOf(safeW - 64, 248)
            else -> 236
        }

        return AdaptiveLayoutSpec(
            stackedTimerKinds = stackedTimerKinds,
            presetColumns = presetColumns,
            favouriteColumns = favouriteColumns,
            useAdaptiveNavMenu = useAdaptiveNavMenu,
            useNavigationRail = wide,
            stackedHeroMetrics = stackedHeroMetrics,
            compactDayLabels = compactDayLabels,
            ringDiameterDp = ringDiameterDp,
            showMetadataOutsideRing = showMetadataOutsideRing
        )
    }
}
