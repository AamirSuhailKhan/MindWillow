package com.stillfocus.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CompletionFeatureTest {
    @Test
    fun allTenBotanicalSpeciesResolveCleanlyAndRoundTripIntentions() {
        assertEquals(10, PlantSpecies.entries.size)
        val expectedKeys = setOf(
            "sunflower",
            "daisy",
            "lavender",
            "tulip",
            "fern",
            "bonsai",
            "succulent",
            "cherry_blossom",
            "small_oak",
            "peace_lily"
        )
        assertEquals(expectedKeys, PlantSpecies.entries.map { it.key }.toSet())
        PlantSpecies.entries.forEach { sp ->
            assertTrue(sp.displayNameEn.isNotBlank())
            assertTrue(sp.displayNameHi.isNotBlank())
            assertEquals(sp, PlantSpecies.fromKey(sp.key))
            val tagged = LivingPlantGrowth.attachPlantTag("Organic Chemistry Ch 3", sp)
            assertEquals(sp, LivingPlantGrowth.speciesForSession(99L, "Chemistry", tagged))
            assertEquals("Organic Chemistry Ch 3", LivingPlantGrowth.stripPlantTag(tagged))
        }
    }

    @Test
    fun shoppingAppsClassifySeparatelyWithoutMisclassifyingKindleStudyApp() {
        assertEquals(AppPickCategory.SHOPPING, ModeCatalog.classifyAppCategory("in.amazon.mShop.android.shopping"))
        assertEquals(AppPickCategory.SHOPPING, ModeCatalog.classifyAppCategory("com.flipkart.android"))
        assertEquals(AppPickCategory.SHOPPING, ModeCatalog.classifyAppCategory("com.meesho.supply"))
        assertEquals(AppPickCategory.STUDY_READ, ModeCatalog.classifyAppCategory("com.amazon.kindle"))
    }

    @Test
    fun notificationFilterPolicySilencesRestrictedAlertsWithoutTouchingCallsAlarmsOrOngoing() {
        val restricted = setOf("com.instagram.android", "com.JindoBlu.FourPlayers")

        // Opt-in or permission missing -> never dismisses
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "social",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = false,
                restrictedPackagesNow = restricted
            )
        )

        // Restricted non-ongoing alert with permission + user opt-in -> dismisses
        assertTrue(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "social",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )

        // Ongoing notifications, calls, alarms, own package, and unrelated apps stay untouched
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "call",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.instagram.android",
                ownPkg = "com.stillfocus.app",
                category = "msg",
                isOngoing = true,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.android.deskclock",
                ownPkg = "com.stillfocus.app",
                category = "alarm",
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
        assertFalse(
            NotificationFilterPolicy.shouldDismiss(
                pkg = "com.stillfocus.app",
                ownPkg = "com.stillfocus.app",
                category = null,
                isOngoing = false,
                protectedPackages = emptySet(),
                listenerEnabled = true,
                userOptedIn = true,
                restrictedPackagesNow = restricted
            )
        )
    }
}
