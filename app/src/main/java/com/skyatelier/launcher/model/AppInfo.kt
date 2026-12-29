package com.skyatelier.launcher.model

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Represents a launchable Android app entry across personal and work profiles.
 */
data class AppInfo(
    val key: String,
    val packageName: String,
    val activityName: String,
    val label: String,
    val userSerialNumber: Long = 0L,
    val isWorkProfile: Boolean = false
) {
    companion object {
        fun buildKey(packageName: String, activityName: String, userSerialNumber: Long = 0L): String =
            "$userSerialNumber|$packageName/$activityName"
    }
}

data class AppIconAssets(
    val nativeBitmap: ImageBitmap,
    val monochromeBitmap: ImageBitmap?
)

/**
 * Filters and ranks apps for the Classic Mac "Find apps..." drawer.
 * Prefix matches come first, then word-boundary matches, then general substring matches.
 */
fun filterAndRankApps(apps: List<AppInfo>, rawQuery: String): List<AppInfo> {
    val query = rawQuery.trim().lowercase()
    if (query.isEmpty()) {
        return apps.sortedBy { it.label.lowercase() }
    }

    return apps
        .mapNotNull { app ->
            val lower = app.label.lowercase()
            val pkgLower = app.packageName.lowercase()
            val rank = when {
                lower == query -> 0
                lower.startsWith(query) -> 1
                lower.split(' ', '-', '_', '.').any { it.startsWith(query) } -> 2
                lower.contains(query) -> 3
                pkgLower.contains(query) -> 4
                else -> null
            }
            rank?.let { it to app }
        }
        .sortedWith(compareBy<Pair<Int, AppInfo>>({ it.first }, { it.second.label.lowercase() }))
        .map { it.second }
}
