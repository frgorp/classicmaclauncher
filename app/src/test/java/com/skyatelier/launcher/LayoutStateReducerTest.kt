package com.skyatelier.launcher

import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.model.HomePage
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.model.LauncherLayoutState
import com.skyatelier.launcher.model.LayoutReducer
import com.skyatelier.launcher.model.WallpaperBackdropMode
import com.skyatelier.launcher.model.WallpaperPresetId
import com.skyatelier.launcher.model.WidgetHeightTier
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutStateReducerTest {

    @Test
    fun pinAndReorderDockRespectsLimitAndUniqueness() {
        var state = LauncherLayoutState()
        listOf("a", "b", "c", "d", "e", "f").forEach { key ->
            state = LayoutReducer.pinToDock(state, key)
        }
        // Capped at MAX_DOCK_APPS (5)
        assertEquals(listOf("a", "b", "c", "d", "e"), state.dockAppKeys)

        // Duplicate pin is a no-op
        state = LayoutReducer.pinToDock(state, "b")
        assertEquals(listOf("a", "b", "c", "d", "e"), state.dockAppKeys)

        // Reorder left and right
        state = LayoutReducer.moveDockApp(state, "c", -1)
        assertEquals(listOf("a", "c", "b", "d", "e"), state.dockAppKeys)

        state = LayoutReducer.unpinFromDock(state, "c")
        assertEquals(listOf("a", "b", "d", "e"), state.dockAppKeys)
    }

    @Test
    fun folderLifecycleAndCrossPageMovement() {
        var state = LauncherLayoutState(
            pages = listOf(HomePage("p0"), HomePage("p1"))
        )
        state = LayoutReducer.createFolder(state, 0, "  Atelier  ", listOf("k1", "k1"), idGenerator = { "f1" })
        val folder = state.pages[0].items.single() as HomeItem.FolderItem
        assertEquals("Atelier", folder.name)
        assertEquals(listOf("k1"), folder.appKeys)

        state = LayoutReducer.toggleAppInFolder(state, 0, "f1", "k2")
        assertEquals(listOf("k1", "k2"), (state.pages[0].items.single() as HomeItem.FolderItem).appKeys)

        state = LayoutReducer.toggleAppInFolder(state, 0, "f1", "k1")
        assertEquals(listOf("k2"), (state.pages[0].items.single() as HomeItem.FolderItem).appKeys)

        state = LayoutReducer.renameFolder(state, 0, "f1", "Studio")
        assertEquals("Studio", (state.pages[0].items.single() as HomeItem.FolderItem).name)

        state = LayoutReducer.moveItemToPage(state, 0, 1, "f1")
        assertTrue(state.pages[0].items.isEmpty())
        assertEquals(1, state.pages[1].items.size)
    }

    @Test
    fun removePageNeverDeletesPageZeroAndPreservesItems() {
        val shortcut = HomeItem.AppShortcut("s1", "pkg/act")
        var state = LauncherLayoutState(
            pages = listOf(
                HomePage("p0"),
                HomePage("p1", listOf(shortcut))
            )
        )
        // Page 0 cannot be removed
        assertEquals(2, LayoutReducer.removePage(state, 0).pages.size)

        // Removing Page 1 preserves its item on Page 0
        state = LayoutReducer.removePage(state, 1)
        assertEquals(1, state.pages.size)
        assertEquals(listOf(shortcut), state.pages[0].items)
    }

    @Test
    fun widgetShadeAndHeightCycling() {
        val widget = HomeItem.WidgetItem(
            id = "w1",
            appWidgetId = 42,
            providerComponent = "com.example/.Widget",
            label = "Weather"
        )
        var state = LayoutReducer.addWidgetToPage(LauncherLayoutState(), 0, widget)
        assertEquals(setOf(42), LayoutReducer.findAllWidgetIds(state))

        state = LayoutReducer.toggleWidgetShaded(state, 0, "w1")
        assertTrue((state.pages[0].items.single() as HomeItem.WidgetItem).isShaded)

        state = LayoutReducer.cycleWidgetHeight(state, 0, "w1")
        assertEquals(WidgetHeightTier.TALL, (state.pages[0].items.single() as HomeItem.WidgetItem).heightTier)

        state = LayoutReducer.cycleWidgetHeight(state, 0, "w1")
        assertEquals(WidgetHeightTier.COMPACT, (state.pages[0].items.single() as HomeItem.WidgetItem).heightTier)
    }

    @Test
    fun pruneMissingAppsCleansUninstalledFromDockHomeAndFolders() {
        val state = LauncherLayoutState(
            dockAppKeys = listOf("keep", "gone"),
            pages = listOf(
                HomePage(
                    id = "p0",
                    items = listOf(
                        HomeItem.AppShortcut("a1", "keep"),
                        HomeItem.AppShortcut("a2", "gone"),
                        HomeItem.FolderItem("f1", "Tools", listOf("keep", "gone")),
                        HomeItem.WidgetItem("w1", 7, "pkg/.W", "Clock")
                    )
                )
            )
        )

        val pruned = LayoutReducer.pruneMissingApps(state, setOf("keep"))
        assertEquals(listOf("keep"), pruned.dockAppKeys)
        assertEquals(3, pruned.pages[0].items.size)
        assertFalse(pruned.pages[0].items.any { it.id == "a2" })
        val folder = pruned.pages[0].items.filterIsInstance<HomeItem.FolderItem>().single()
        assertEquals(listOf("keep"), folder.appKeys)
    }

    @Test
    fun jsonSerializationRoundTripPreservesPolymorphicHomeItems() {
        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
        val original = LauncherLayoutState(
            initialized = true,
            dockAppKeys = listOf("0|com.phone/.Main"),
            pages = listOf(
                HomePage(
                    id = "page_0",
                    items = listOf(
                        HomeItem.AppShortcut("a1", "0|com.maps/.Main"),
                        HomeItem.FolderItem("f1", "Notes", listOf("0|com.keep/.Main")),
                        HomeItem.WidgetItem("w1", 99, "com.weather/.W", "Weather", WidgetHeightTier.TALL, true)
                    )
                )
            ),
            iconStyle = IconStyle.CLASSIC_FRAMED,
            backdropMode = WallpaperBackdropMode.IN_APP_PRESET,
            selectedPreset = WallpaperPresetId.TWILIGHT_PIER
        )

        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<LauncherLayoutState>(encoded)
        assertEquals(original, decoded)
    }
}
