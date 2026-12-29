package com.skyatelier.launcher.model

/**
 * Picks sensible cross-device initial bottom tray and home shortcuts on first launch
 * so the launcher looks immediately welcoming on Pixel, Samsung, OnePlus, or emulator devices.
 */
object DefaultLayoutSeeder {

    private val dockCategories: List<List<String>> = listOf(
        listOf("dialer", "phone", "call"),
        listOf("messaging", "messages", "sms", "mms"),
        listOf("chrome", "browser", "firefox", "brave", "opera", "vivaldi"),
        listOf("camera", "gcam"),
        listOf("spotify", "music", "photos", "gallery", "youtube")
    )

    private val homeCategories: List<List<String>> = listOf(
        listOf("calendar"),
        listOf("maps", "navigation"),
        listOf("photos", "gallery"),
        listOf("keep", "notes", "gmail", "mail", "files")
    )

    fun seedInitialLayout(
        installedApps: List<AppInfo>,
        selfPackageName: String
    ): LauncherLayoutState {
        val candidates = installedApps.filterNot { it.packageName == selfPackageName }
        if (candidates.isEmpty()) {
            return LauncherLayoutState(initialized = true)
        }

        val usedKeys = mutableSetOf<String>()

        fun pickFor(keywords: List<String>): AppInfo? {
            for (kw in keywords) {
                val match = candidates.firstOrNull { app ->
                    app.key !in usedKeys && (
                        app.packageName.lowercase().contains(kw) ||
                            app.label.lowercase().contains(kw)
                        )
                }
                if (match != null) {
                    usedKeys += match.key
                    return match
                }
            }
            return null
        }

        val dockApps = mutableListOf<AppInfo>()
        for (cat in dockCategories) {
            pickFor(cat)?.let { dockApps += it }
        }
        // Fill remaining dock slots (up to 5) with alphabetically first unused apps
        val fallbackOrder = candidates.sortedBy { it.label.lowercase() }
        for (app in fallbackOrder) {
            if (dockApps.size >= LauncherLayoutState.MAX_DOCK_APPS) break
            if (app.key !in usedKeys) {
                usedKeys += app.key
                dockApps += app
            }
        }

        val homeApps = mutableListOf<AppInfo>()
        for (cat in homeCategories) {
            pickFor(cat)?.let { homeApps += it }
        }
        for (app in fallbackOrder) {
            if (homeApps.size >= 4) break
            if (app.key !in usedKeys) {
                usedKeys += app.key
                homeApps += app
            }
        }

        val page0Items = homeApps.mapIndexed { idx, app ->
            HomeItem.AppShortcut(id = "seed_app_$idx", appKey = app.key)
        }

        return LauncherLayoutState(
            initialized = true,
            dockAppKeys = dockApps.map { it.key },
            pages = listOf(
                HomePage(id = "page_0", items = page0Items),
                HomePage(id = "page_1", items = emptyList())
            ),
            iconStyle = IconStyle.NATIVE,
            showDeskCard = true,
            deskCardShaded = false,
            backdropMode = WallpaperBackdropMode.SYSTEM_LIVE,
            selectedPreset = WallpaperPresetId.SKY_MEADOW
        )
    }
}
