package com.skyatelier.launcher

import android.app.Application
import android.app.WallpaperManager
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.skyatelier.launcher.data.AppRepository
import com.skyatelier.launcher.data.AvailableWidgetInfo
import com.skyatelier.launcher.data.LayoutRepository
import com.skyatelier.launcher.data.SystemStatus
import com.skyatelier.launcher.data.SystemStatusMonitor
import com.skyatelier.launcher.data.WidgetController
import com.skyatelier.launcher.model.AppIconAssets
import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.DefaultLayoutSeeder
import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.model.LauncherLayoutState
import com.skyatelier.launcher.model.LayoutReducer
import com.skyatelier.launcher.model.WallpaperBackdropMode
import com.skyatelier.launcher.model.WallpaperPresetId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@DrawableRes
fun WallpaperPresetId.drawableRes(): Int = when (this) {
    WallpaperPresetId.SKY_MEADOW -> R.drawable.wp_sky_meadow
    WallpaperPresetId.COASTAL_TOWN -> R.drawable.wp_coastal_town
    WallpaperPresetId.CAMPHOR_FOREST -> R.drawable.wp_camphor_forest
    WallpaperPresetId.TWILIGHT_PIER -> R.drawable.wp_twilight_pier
}

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val appRepository = AppRepository(application, viewModelScope)
    val layoutRepository = LayoutRepository(application)
    val widgetController = WidgetController(application)
    private val statusMonitor = SystemStatusMonitor(application)

    val apps: StateFlow<List<AppInfo>> = appRepository.apps

    val appMap: StateFlow<Map<String, AppInfo>> = appRepository.apps
        .combine(MutableStateFlow(Unit)) { list, _ -> list.associateBy { it.key } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val layoutState: StateFlow<LauncherLayoutState> = layoutRepository.layoutFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherLayoutState())

    val systemStatus: StateFlow<SystemStatus> = statusMonitor.observeStatus()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            SystemStatus(
                timeText = "9:41",
                headerDateText = "TUE · DEC 29",
                fullDateText = "Tuesday, December 29",
                batteryPercent = 100,
                isCharging = false,
                nextAlarmText = null
            )
        )

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _availableWidgets = MutableStateFlow<List<AvailableWidgetInfo>>(emptyList())
    val availableWidgets: StateFlow<List<AvailableWidgetInfo>> = _availableWidgets.asStateFlow()

    init {
        appRepository.start()
        observeInstallChangesForSeedingAndPruning()
    }

    private fun observeInstallChangesForSeedingAndPruning() {
        viewModelScope.launch {
            appRepository.apps.collect { installed ->
                if (installed.isEmpty()) return@collect
                val current = layoutRepository.layoutFlow.first()
                if (!current.initialized) {
                    val seeded = DefaultLayoutSeeder.seedInitialLayout(
                        installedApps = installed,
                        selfPackageName = getApplication<Application>().packageName
                    )
                    layoutRepository.save(seeded)
                } else {
                    val keys = installed.map { it.key }.toSet()
                    val pruned = LayoutReducer.pruneMissingApps(current, keys)
                    if (pruned != current) {
                        layoutRepository.save(pruned)
                    }
                    widgetController.pruneOrphanedIds(LayoutReducer.findAllWidgetIds(pruned))
                }
            }
        }
    }

    override fun onCleared() {
        appRepository.stop()
        widgetController.stopListening()
        super.onCleared()
    }

    suspend fun loadIconAssets(appKey: String): AppIconAssets? = appRepository.loadIconAssets(appKey)

    fun launchApp(app: AppInfo) {
        if (!appRepository.launchApp(app)) {
            emitToast("Could not open ${app.label}")
        }
    }

    fun openAppInfo(app: AppInfo) {
        if (!appRepository.openAppInfo(app)) {
            emitToast("Unable to open App Info")
        }
    }

    fun uninstallApp(app: AppInfo) {
        if (!appRepository.requestUninstall(app)) {
            emitToast("Unable to request uninstall")
        }
    }

    fun refreshAvailableWidgets() {
        viewModelScope.launch {
            _availableWidgets.value = withContext(Dispatchers.IO) {
                widgetController.listAvailableWidgets()
            }
        }
    }

    fun setIconStyle(style: IconStyle) {
        updateLayout { it.copy(iconStyle = style) }
        emitToast("Icon style: ${style.displayName}")
    }

    fun cycleIconStyle() {
        val styles = IconStyle.entries
        val next = styles[(layoutState.value.iconStyle.ordinal + 1) % styles.size]
        setIconStyle(next)
    }

    fun toggleDeskCardVisibility() {
        updateLayout { it.copy(showDeskCard = !it.showDeskCard) }
    }

    fun toggleDeskCardShaded() {
        updateLayout { it.copy(deskCardShaded = !it.deskCardShaded) }
    }

    fun pinToDock(appKey: String) {
        val current = layoutState.value
        if (appKey in current.dockAppKeys) {
            emitToast("Already pinned in bottom tray")
            return
        }
        if (current.dockAppKeys.size >= LauncherLayoutState.MAX_DOCK_APPS) {
            emitToast("Bottom tray holds up to 5 apps — unpin one first")
            return
        }
        updateLayout { LayoutReducer.pinToDock(it, appKey) }
        emitToast("Pinned to bottom tray")
    }

    fun unpinFromDock(appKey: String) {
        updateLayout { LayoutReducer.unpinFromDock(it, appKey) }
    }

    fun moveDockApp(appKey: String, delta: Int) {
        updateLayout { LayoutReducer.moveDockApp(it, appKey, delta) }
    }

    fun addAppToPage(pageIndex: Int, appKey: String) {
        updateLayout { LayoutReducer.addAppToPage(it, pageIndex, appKey) }
        emitToast("Added to Page ${pageIndex + 1}")
    }

    fun removeItemFromPage(pageIndex: Int, item: HomeItem) {
        if (item is HomeItem.WidgetItem) {
            widgetController.deleteWidgetId(item.appWidgetId)
        }
        updateLayout { LayoutReducer.removeItemFromPage(it, pageIndex, item.id) }
    }

    fun moveItemWithinPage(pageIndex: Int, itemId: String, delta: Int) {
        updateLayout { LayoutReducer.moveItemWithinPage(it, pageIndex, itemId, delta) }
    }

    fun moveItemToPage(fromPageIndex: Int, toPageIndex: Int, itemId: String) {
        updateLayout { LayoutReducer.moveItemToPage(it, fromPageIndex, toPageIndex, itemId) }
        emitToast("Moved to Page ${toPageIndex + 1}")
    }

    fun createFolder(pageIndex: Int, name: String, initialAppKeys: List<String> = emptyList()) {
        updateLayout { LayoutReducer.createFolder(it, pageIndex, name, initialAppKeys) }
        emitToast("Created folder \"$name\"")
    }

    fun renameFolder(pageIndex: Int, folderId: String, newName: String) {
        updateLayout { LayoutReducer.renameFolder(it, pageIndex, folderId, newName) }
    }

    fun toggleAppInFolder(pageIndex: Int, folderId: String, appKey: String) {
        updateLayout { LayoutReducer.toggleAppInFolder(it, pageIndex, folderId, appKey) }
    }

    fun addAppToFolder(pageIndex: Int, folderId: String, appKey: String) {
        updateLayout { LayoutReducer.addAppToFolder(it, pageIndex, folderId, appKey) }
        emitToast("Added to folder")
    }

    fun addWidgetToPage(pageIndex: Int, widgetItem: HomeItem.WidgetItem) {
        updateLayout { LayoutReducer.addWidgetToPage(it, pageIndex, widgetItem) }
        emitToast("Added ${widgetItem.label} widget")
    }

    fun toggleWidgetShaded(pageIndex: Int, widgetId: String) {
        updateLayout { LayoutReducer.toggleWidgetShaded(it, pageIndex, widgetId) }
    }

    fun cycleWidgetHeight(pageIndex: Int, widgetId: String) {
        updateLayout { LayoutReducer.cycleWidgetHeight(it, pageIndex, widgetId) }
    }

    fun addPage() {
        val before = layoutState.value.pages.size
        if (before >= LauncherLayoutState.MAX_PAGES) {
            emitToast("Maximum of ${LauncherLayoutState.MAX_PAGES} home pages reached")
            return
        }
        updateLayout { LayoutReducer.addPage(it) }
        emitToast("Added Page ${before + 1}")
    }

    fun removePage(pageIndex: Int) {
        if (pageIndex <= 0) return
        updateLayout { LayoutReducer.removePage(it, pageIndex) }
        emitToast("Removed Page ${pageIndex + 1}")
    }

    fun useSystemLiveWallpaper() {
        updateLayout { it.copy(backdropMode = WallpaperBackdropMode.SYSTEM_LIVE) }
        emitToast("Using system Android wallpaper")
    }

    fun previewPresetInLauncher(preset: WallpaperPresetId) {
        updateLayout {
            it.copy(
                backdropMode = WallpaperBackdropMode.IN_APP_PRESET,
                selectedPreset = preset
            )
        }
        emitToast("Previewing ${preset.title}")
    }

    fun applyPresetToSystemWallpaper(preset: WallpaperPresetId) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val app = getApplication<Application>()
                    val bmp = BitmapFactory.decodeResource(app.resources, preset.drawableRes())
                        ?: return@runCatching false
                    try {
                        val wm = WallpaperManager.getInstance(app)
                        wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)
                        true
                    } finally {
                        bmp.recycle()
                    }
                }.getOrDefault(false)
            }
            if (ok) {
                updateLayout {
                    it.copy(
                        backdropMode = WallpaperBackdropMode.SYSTEM_LIVE,
                        selectedPreset = preset
                    )
                }
                emitToast("Applied ${preset.title} as system wallpaper")
            } else {
                // Fall back gracefully to in-app backdrop if device restricts WallpaperManager
                previewPresetInLauncher(preset)
                emitToast("Applied ${preset.title} inside launcher")
            }
        }
    }

    private fun updateLayout(transform: (LauncherLayoutState) -> LauncherLayoutState) {
        viewModelScope.launch {
            layoutRepository.update(transform)
        }
    }

    fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }
}
