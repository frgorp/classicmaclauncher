package com.skyatelier.launcher

import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.DefaultLayoutSeeder
import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.model.filterAndRankApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchAndSeederTest {

    private val sampleApps = listOf(
        AppInfo(AppInfo.buildKey("com.google.android.dialer", ".Dialer"), "com.google.android.dialer", ".Dialer", "Phone"),
        AppInfo(AppInfo.buildKey("com.google.android.apps.messaging", ".Main"), "com.google.android.apps.messaging", ".Main", "Messages"),
        AppInfo(AppInfo.buildKey("com.android.chrome", ".Main"), "com.android.chrome", ".Main", "Chrome"),
        AppInfo(AppInfo.buildKey("com.google.android.GoogleCamera", ".Cam"), "com.google.android.GoogleCamera", ".Cam", "Camera"),
        AppInfo(AppInfo.buildKey("com.spotify.music", ".Main"), "com.spotify.music", ".Main", "Spotify"),
        AppInfo(AppInfo.buildKey("com.google.android.apps.maps", ".Maps"), "com.google.android.apps.maps", ".Maps", "Google Maps"),
        AppInfo(AppInfo.buildKey("com.google.android.calendar", ".Cal"), "com.google.android.calendar", ".Cal", "Calendar"),
        AppInfo(AppInfo.buildKey("com.google.android.apps.photos", ".Home"), "com.google.android.apps.photos", ".Home", "Photos"),
        AppInfo(AppInfo.buildKey("com.google.android.keep", ".Notes"), "com.google.android.keep", ".Notes", "Keep Notes"),
        AppInfo(AppInfo.buildKey("com.skyatelier.launcher", ".MainActivity"), "com.skyatelier.launcher", ".MainActivity", "Sky Atelier")
    )

    @Test
    fun searchRanksExactAndPrefixMatchesBeforeWordAndSubstringMatches() {
        val results = filterAndRankApps(sampleApps, "cam")
        assertEquals(listOf("Camera"), results.map { it.label })

        val mapResults = filterAndRankApps(sampleApps, "maps")
        assertEquals("Google Maps", mapResults.first().label)

        val emptySorted = filterAndRankApps(sampleApps, "   ")
        assertEquals("Calendar", emptySorted.first().label)
    }

    @Test
    fun defaultSeederPopulatesBottomTrayAndHomeWithoutSelfOrDuplicates() {
        val seeded = DefaultLayoutSeeder.seedInitialLayout(
            installedApps = sampleApps,
            selfPackageName = "com.skyatelier.launcher"
        )

        assertTrue(seeded.initialized)
        assertEquals(5, seeded.dockAppKeys.size)
        assertEquals(2, seeded.pages.size)

        val homeKeys = seeded.pages[0].items.filterIsInstance<HomeItem.AppShortcut>().map { it.appKey }
        assertEquals(4, homeKeys.size)

        val combined = seeded.dockAppKeys + homeKeys
        assertEquals(combined.size, combined.toSet().size)
        assertFalse(combined.any { it.contains("com.skyatelier.launcher") })
    }
}
