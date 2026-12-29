package com.skyatelier.launcher.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class IconStyle(val displayName: String, val description: String) {
    NATIVE("Native Full-Color", "Modern Android adaptive icons"),
    CLASSIC_FRAMED("Classic Framed", "1.5dp warm-ink border & offset shadow"),
    GHIBLI_TINTED("Ghibli Tinted", "Monochrome warm ink on rice paper")
}

@Serializable
enum class WallpaperBackdropMode {
    SYSTEM_LIVE,
    IN_APP_PRESET
}

@Serializable
enum class WallpaperPresetId(val title: String, val subtitle: String) {
    SKY_MEADOW("Sky Atelier Meadow", "Sunlit cumulus clouds & rolling green hills"),
    COASTAL_TOWN("Koriko Coast", "Mediterranean terracotta roofs & summer sea"),
    CAMPHOR_FOREST("Camphor Clearing", "Dappled golden morning sunbeams & moss"),
    TWILIGHT_PIER("Bathhouse Twilight", "Lantern-lit dusk bridge & reflective water")
}

@Serializable
enum class WidgetHeightTier(val label: String, val heightDp: Int) {
    COMPACT("Compact", 148),
    MEDIUM("Medium", 224),
    TALL("Tall", 316);

    fun next(): WidgetHeightTier = entries[(ordinal + 1) % entries.size]
}

@Serializable
sealed interface HomeItem {
    val id: String

    @Serializable
    @SerialName("app")
    data class AppShortcut(
        override val id: String,
        val appKey: String
    ) : HomeItem

    @Serializable
    @SerialName("folder")
    data class FolderItem(
        override val id: String,
        val name: String,
        val appKeys: List<String> = emptyList()
    ) : HomeItem

    @Serializable
    @SerialName("widget")
    data class WidgetItem(
        override val id: String,
        val appWidgetId: Int,
        val providerComponent: String,
        val label: String,
        val heightTier: WidgetHeightTier = WidgetHeightTier.MEDIUM,
        val isShaded: Boolean = false
    ) : HomeItem
}

@Serializable
data class HomePage(
    val id: String,
    val items: List<HomeItem> = emptyList()
)

@Serializable
data class LauncherLayoutState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val initialized: Boolean = false,
    val dockAppKeys: List<String> = emptyList(),
    val pages: List<HomePage> = listOf(HomePage(id = "page_0")),
    val iconStyle: IconStyle = IconStyle.NATIVE,
    val showDeskCard: Boolean = true,
    val deskCardShaded: Boolean = false,
    val backdropMode: WallpaperBackdropMode = WallpaperBackdropMode.SYSTEM_LIVE,
    val selectedPreset: WallpaperPresetId = WallpaperPresetId.SKY_MEADOW
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val MAX_DOCK_APPS = 5
        const val MAX_PAGES = 6
    }
}

/**
 * Pure state transitions for the launcher layout. Keeps all layout mutations deterministic
 * and thoroughly unit-testable so pages, dock, folders, and widgets never end up corrupted.
 */
object LayoutReducer {

    fun ensureMinimumPages(state: LauncherLayoutState): LauncherLayoutState {
        if (state.pages.isNotEmpty()) return state
        return state.copy(pages = listOf(HomePage(id = "page_0")))
    }

    fun pinToDock(state: LauncherLayoutState, appKey: String): LauncherLayoutState {
        if (appKey in state.dockAppKeys) return state
        if (state.dockAppKeys.size >= LauncherLayoutState.MAX_DOCK_APPS) {
            return state
        }
        return state.copy(dockAppKeys = state.dockAppKeys + appKey)
    }

    fun unpinFromDock(state: LauncherLayoutState, appKey: String): LauncherLayoutState {
        if (appKey !in state.dockAppKeys) return state
        return state.copy(dockAppKeys = state.dockAppKeys.filterNot { it == appKey })
    }

    fun moveDockApp(state: LauncherLayoutState, appKey: String, delta: Int): LauncherLayoutState {
        val idx = state.dockAppKeys.indexOf(appKey)
        if (idx < 0) return state
        val target = (idx + delta).coerceIn(0, state.dockAppKeys.lastIndex)
        if (target == idx) return state
        val mutable = state.dockAppKeys.toMutableList()
        val item = mutable.removeAt(idx)
        mutable.add(target, item)
        return state.copy(dockAppKeys = mutable)
    }

    fun addAppToPage(
        state: LauncherLayoutState,
        pageIndex: Int,
        appKey: String,
        idGenerator: () -> String = { "app_${UUID.randomUUID()}" }
    ): LauncherLayoutState {
        val safeState = ensureMinimumPages(state)
        val clamped = pageIndex.coerceIn(0, safeState.pages.lastIndex)
        val page = safeState.pages[clamped]
        val alreadyPresent = page.items.any { it is HomeItem.AppShortcut && it.appKey == appKey }
        if (alreadyPresent) return safeState

        val updatedPages = safeState.pages.toMutableList()
        updatedPages[clamped] = page.copy(
            items = page.items + HomeItem.AppShortcut(id = idGenerator(), appKey = appKey)
        )
        return safeState.copy(pages = updatedPages)
    }

    fun removeItemFromPage(
        state: LauncherLayoutState,
        pageIndex: Int,
        itemId: String
    ): LauncherLayoutState {
        if (pageIndex !in state.pages.indices) return state
        val page = state.pages[pageIndex]
        val filtered = page.items.filterNot { it.id == itemId }
        if (filtered.size == page.items.size) return state
        val updatedPages = state.pages.toMutableList()
        updatedPages[pageIndex] = page.copy(items = filtered)
        return state.copy(pages = updatedPages)
    }

    fun moveItemWithinPage(
        state: LauncherLayoutState,
        pageIndex: Int,
        itemId: String,
        delta: Int
    ): LauncherLayoutState {
        if (pageIndex !in state.pages.indices) return state
        val page = state.pages[pageIndex]
        val idx = page.items.indexOfFirst { it.id == itemId }
        if (idx < 0) return state
        val target = (idx + delta).coerceIn(0, page.items.lastIndex)
        if (target == idx) return state
        val mutableItems = page.items.toMutableList()
        val moved = mutableItems.removeAt(idx)
        mutableItems.add(target, moved)
        val updatedPages = state.pages.toMutableList()
        updatedPages[pageIndex] = page.copy(items = mutableItems)
        return state.copy(pages = updatedPages)
    }

    fun moveItemToPage(
        state: LauncherLayoutState,
        fromPageIndex: Int,
        toPageIndex: Int,
        itemId: String
    ): LauncherLayoutState {
        if (fromPageIndex !in state.pages.indices || toPageIndex !in state.pages.indices) return state
        if (fromPageIndex == toPageIndex) return state
        val sourcePage = state.pages[fromPageIndex]
        val item = sourcePage.items.firstOrNull { it.id == itemId } ?: return state

        val updatedPages = state.pages.toMutableList()
        updatedPages[fromPageIndex] = sourcePage.copy(items = sourcePage.items.filterNot { it.id == itemId })
        val destPage = updatedPages[toPageIndex]
        updatedPages[toPageIndex] = destPage.copy(items = destPage.items + item)
        return state.copy(pages = updatedPages)
    }

    fun createFolder(
        state: LauncherLayoutState,
        pageIndex: Int,
        name: String,
        initialAppKeys: List<String> = emptyList(),
        idGenerator: () -> String = { "folder_${UUID.randomUUID()}" }
    ): LauncherLayoutState {
        val safeState = ensureMinimumPages(state)
        val clamped = pageIndex.coerceIn(0, safeState.pages.lastIndex)
        val trimmedName = name.trim().ifEmpty { "Folder" }
        val page = safeState.pages[clamped]
        val folder = HomeItem.FolderItem(
            id = idGenerator(),
            name = trimmedName,
            appKeys = initialAppKeys.distinct()
        )
        val updatedPages = safeState.pages.toMutableList()
        updatedPages[clamped] = page.copy(items = page.items + folder)
        return safeState.copy(pages = updatedPages)
    }

    fun renameFolder(
        state: LauncherLayoutState,
        pageIndex: Int,
        folderId: String,
        newName: String
    ): LauncherLayoutState {
        if (pageIndex !in state.pages.indices) return state
        val cleaned = newName.trim().ifEmpty { "Folder" }
        return updateItemOnPage(state, pageIndex, folderId) { item ->
            if (item is HomeItem.FolderItem) item.copy(name = cleaned) else item
        }
    }

    fun toggleAppInFolder(
        state: LauncherLayoutState,
        pageIndex: Int,
        folderId: String,
        appKey: String
    ): LauncherLayoutState {
        if (pageIndex !in state.pages.indices) return state
        return updateItemOnPage(state, pageIndex, folderId) { item ->
            if (item is HomeItem.FolderItem) {
                val updatedKeys = if (appKey in item.appKeys) {
                    item.appKeys.filterNot { it == appKey }
                } else {
                    item.appKeys + appKey
                }
                item.copy(appKeys = updatedKeys)
            } else {
                item
            }
        }
    }

    fun addAppToFolder(
        state: LauncherLayoutState,
        pageIndex: Int,
        folderId: String,
        appKey: String
    ): LauncherLayoutState {
        if (pageIndex !in state.pages.indices) return state
        return updateItemOnPage(state, pageIndex, folderId) { item ->
            if (item is HomeItem.FolderItem && appKey !in item.appKeys) {
                item.copy(appKeys = item.appKeys + appKey)
            } else {
                item
            }
        }
    }

    fun addWidgetToPage(
        state: LauncherLayoutState,
        pageIndex: Int,
        widget: HomeItem.WidgetItem
    ): LauncherLayoutState {
        val safeState = ensureMinimumPages(state)
        val clamped = pageIndex.coerceIn(0, safeState.pages.lastIndex)
        val page = safeState.pages[clamped]
        if (page.items.any { it is HomeItem.WidgetItem && it.appWidgetId == widget.appWidgetId }) {
            return safeState
        }
        val updatedPages = safeState.pages.toMutableList()
        updatedPages[clamped] = page.copy(items = page.items + widget)
        return safeState.copy(pages = updatedPages)
    }

    fun toggleWidgetShaded(
        state: LauncherLayoutState,
        pageIndex: Int,
        widgetId: String
    ): LauncherLayoutState {
        return updateItemOnPage(state, pageIndex, widgetId) { item ->
            if (item is HomeItem.WidgetItem) item.copy(isShaded = !item.isShaded) else item
        }
    }

    fun cycleWidgetHeight(
        state: LauncherLayoutState,
        pageIndex: Int,
        widgetId: String
    ): LauncherLayoutState {
        return updateItemOnPage(state, pageIndex, widgetId) { item ->
            if (item is HomeItem.WidgetItem) item.copy(heightTier = item.heightTier.next()) else item
        }
    }

    fun addPage(
        state: LauncherLayoutState,
        idGenerator: () -> String = { "page_${UUID.randomUUID()}" }
    ): LauncherLayoutState {
        if (state.pages.size >= LauncherLayoutState.MAX_PAGES) return state
        return state.copy(pages = state.pages + HomePage(id = idGenerator()))
    }

    fun removePage(state: LauncherLayoutState, pageIndex: Int): LauncherLayoutState {
        if (pageIndex <= 0 || pageIndex !in state.pages.indices || state.pages.size <= 1) {
            return state
        }
        val pageToRemove = state.pages[pageIndex]
        val remaining = state.pages.toMutableList().apply { removeAt(pageIndex) }
        // Preserve any non-empty items by moving them safely to the previous page
        if (pageToRemove.items.isNotEmpty()) {
            val targetIdx = (pageIndex - 1).coerceAtLeast(0)
            remaining[targetIdx] = remaining[targetIdx].copy(
                items = remaining[targetIdx].items + pageToRemove.items
            )
        }
        return state.copy(pages = remaining)
    }

    fun pruneMissingApps(
        state: LauncherLayoutState,
        installedKeys: Set<String>
    ): LauncherLayoutState {
        if (installedKeys.isEmpty()) return state
        val prunedDock = state.dockAppKeys.filter { it in installedKeys }
        val prunedPages = state.pages.map { page ->
            val prunedItems = page.items.mapNotNull { item ->
                when (item) {
                    is HomeItem.AppShortcut -> if (item.appKey in installedKeys) item else null
                    is HomeItem.FolderItem -> item.copy(appKeys = item.appKeys.filter { it in installedKeys })
                    is HomeItem.WidgetItem -> item
                }
            }
            page.copy(items = prunedItems)
        }
        return state.copy(dockAppKeys = prunedDock, pages = prunedPages)
    }

    fun findAllFolders(state: LauncherLayoutState): List<Pair<Int, HomeItem.FolderItem>> =
        state.pages.flatMapIndexed { pageIdx, page ->
            page.items.filterIsInstance<HomeItem.FolderItem>().map { pageIdx to it }
        }

    fun findAllWidgetIds(state: LauncherLayoutState): Set<Int> =
        state.pages.flatMap { it.items }
            .filterIsInstance<HomeItem.WidgetItem>()
            .map { it.appWidgetId }
            .toSet()

    private fun updateItemOnPage(
        state: LauncherLayoutState,
        pageIndex: Int,
        itemId: String,
        transform: (HomeItem) -> HomeItem
    ): LauncherLayoutState {
        if (pageIndex !in state.pages.indices) return state
        val page = state.pages[pageIndex]
        var changed = false
        val newItems = page.items.map { item ->
            if (item.id == itemId) {
                val updated = transform(item)
                if (updated != item) changed = true
                updated
            } else {
                item
            }
        }
        if (!changed) return state
        val updatedPages = state.pages.toMutableList()
        updatedPages[pageIndex] = page.copy(items = newItems)
        return state.copy(pages = updatedPages)
    }
}
