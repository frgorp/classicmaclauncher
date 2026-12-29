package com.skyatelier.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.skyatelier.launcher.LauncherViewModel
import com.skyatelier.launcher.data.AvailableWidgetInfo
import com.skyatelier.launcher.drawableRes
import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.model.HomePage
import com.skyatelier.launcher.model.LayoutReducer
import com.skyatelier.launcher.model.WallpaperBackdropMode
import com.skyatelier.launcher.ui.components.AboutAtelierDialog
import com.skyatelier.launcher.ui.components.AppActionDialog
import com.skyatelier.launcher.ui.components.AppActionSource
import com.skyatelier.launcher.ui.components.AppDrawerSheet
import com.skyatelier.launcher.ui.components.AppIconTile
import com.skyatelier.launcher.ui.components.BottomAppTray
import com.skyatelier.launcher.ui.components.ClassicMacWidgetFrame
import com.skyatelier.launcher.ui.components.DeskCardWidget
import com.skyatelier.launcher.ui.components.FolderIconTile
import com.skyatelier.launcher.ui.components.FolderWindowDialog
import com.skyatelier.launcher.ui.components.MacMenuBar
import com.skyatelier.launcher.ui.components.SmallMacChip
import com.skyatelier.launcher.ui.components.WallpaperGalleryDialog
import com.skyatelier.launcher.ui.components.WidgetPickerDialog
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.SkyMacCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class ActiveAppAction(
    val app: AppInfo,
    val source: AppActionSource,
    val pageIndex: Int? = null,
    val itemId: String? = null
)

private data class ActiveFolderRef(
    val pageIndex: Int,
    val folderId: String
)

/**
 * Root Sky Atelier home screen coordinator:
 * - Transparent backdrop (system wallpaper) or bundled Ghibli painting preview
 * - Persistent Classic Mac Top Menu Bar
 * - Multi-page HorizontalPager supporting Desk Card, App Shortcuts, Classic Mac Folders, and framed Android Widgets
 * - Floating Rice-Paper Bottom App Tray + bottom "Find apps…" drawer
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    homeResetSignal: Int,
    onRequestAddWidget: (pageIndex: Int, info: AvailableWidgetInfo) -> Unit,
    onOpenClockApp: () -> Unit,
    onOpenCalendarApp: () -> Unit,
    onOpenDefaultLauncherSettings: () -> Unit
) {
    val layout by viewModel.layoutState.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val appMap by viewModel.appMap.collectAsStateWithLifecycle()
    val status by viewModel.systemStatus.collectAsStateWithLifecycle()
    val availableWidgets by viewModel.availableWidgets.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { layout.pages.size.coerceAtLeast(1) })

    var menuExpanded by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    var drawerVisible by remember { mutableStateOf(false) }
    var drawerAutoFocus by remember { mutableStateOf(false) }
    var activeFolderRef by remember { mutableStateOf<ActiveFolderRef?>(null) }
    var activeAppAction by remember { mutableStateOf<ActiveAppAction?>(null) }
    var showWidgetPicker by remember { mutableStateOf(false) }
    var showWallpaperGallery by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var bannerToast by remember { mutableStateOf<String?>(null) }

    // Listen to ViewModel one-shot toasts and display in a crisp Classic Mac floating notice
    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            bannerToast = msg
            delay(2000)
            if (bannerToast == msg) bannerToast = null
        }
    }

    // Pressing system Home button resets overlays and scrolls smoothly back to Page 0
    LaunchedEffect(homeResetSignal) {
        if (homeResetSignal > 0) {
            menuExpanded = false
            drawerVisible = false
            activeFolderRef = null
            activeAppAction = null
            showWidgetPicker = false
            showWallpaperGallery = false
            showAboutDialog = false
            isEditMode = false
            if (pagerState.currentPage != 0) {
                pagerState.animateScrollToPage(0)
            }
        }
    }

    // Intercept Back press cleanly — never exit or crash the home screen
    BackHandler(enabled = true) {
        when {
            menuExpanded -> menuExpanded = false
            activeAppAction != null -> activeAppAction = null
            activeFolderRef != null -> activeFolderRef = null
            showWidgetPicker -> showWidgetPicker = false
            showWallpaperGallery -> showWallpaperGallery = false
            showAboutDialog -> showAboutDialog = false
            drawerVisible -> drawerVisible = false
            isEditMode -> isEditMode = false
            pagerState.currentPage > 0 -> scope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    val dockApps = remember(layout.dockAppKeys, appMap) {
        layout.dockAppKeys.mapNotNull { appMap[it] }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Optional in-app Ghibli painting preview; otherwise transparent so Android system wallpaper shines through
        if (layout.backdropMode == WallpaperBackdropMode.IN_APP_PRESET) {
            Image(
                painter = painterResource(layout.selectedPreset.drawableRes()),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Classic Mac Top Menu Bar
            MacMenuBar(
                status = status,
                currentPage = pagerState.currentPage,
                pageCount = layout.pages.size,
                iconStyle = layout.iconStyle,
                isEditMode = isEditMode,
                showDeskCard = layout.showDeskCard,
                menuExpanded = menuExpanded,
                onToggleMenu = { menuExpanded = it },
                onToggleEditMode = { isEditMode = !isEditMode },
                onCycleIconStyle = { viewModel.cycleIconStyle() },
                onAddFolder = {
                    viewModel.createFolder(pagerState.currentPage, "Folder")
                },
                onAddWidget = {
                    viewModel.refreshAvailableWidgets()
                    showWidgetPicker = true
                },
                onAddPage = {
                    val targetPage = layout.pages.size
                    viewModel.addPage()
                    scope.launch {
                        delay(80)
                        if (targetPage < layout.pages.size) {
                            pagerState.animateScrollToPage(targetPage)
                        }
                    }
                },
                onOpenWallpapers = { showWallpaperGallery = true },
                onToggleDeskCard = { viewModel.toggleDeskCardVisibility() },
                onOpenAbout = { showAboutDialog = true },
                onSetDefaultLauncher = onOpenDefaultLauncherSettings
            )

            // 2. Multi-Page Home Screen Canvas (nested scroll opens bottom Find drawer on upward overscroll)
            val swipeUpToDrawer = remember(drawerVisible) {
                var overscrollUp = 0f
                object : NestedScrollConnection {
                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        if (source == NestedScrollSource.UserInput && !drawerVisible) {
                            if (available.y < 0f) {
                                overscrollUp += -available.y
                                if (overscrollUp > 96f) {
                                    overscrollUp = 0f
                                    drawerAutoFocus = false
                                    drawerVisible = true
                                }
                            } else if (available.y > 0f) {
                                overscrollUp = 0f
                            }
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                        if (!drawerVisible && available.y < -900f) {
                            drawerAutoFocus = false
                            drawerVisible = true
                        }
                        overscrollUp = 0f
                        return Velocity.Zero
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(swipeUpToDrawer)
            ) { pageIndex ->
                val page = layout.pages.getOrNull(pageIndex) ?: HomePage("page_$pageIndex")
                HomePageContent(
                    pageIndex = pageIndex,
                    pageCount = layout.pages.size,
                    page = page,
                    showDeskCard = pageIndex == 0 && layout.showDeskCard,
                    deskCardShaded = layout.deskCardShaded,
                    status = status,
                    appMap = appMap,
                    iconStyle = layout.iconStyle,
                    isEditMode = isEditMode,
                    widgetController = viewModel.widgetController,
                    loadIcon = viewModel::loadIconAssets,
                    onToggleDeskShaded = viewModel::toggleDeskCardShaded,
                    onClockClick = onOpenClockApp,
                    onDateClick = onOpenCalendarApp,
                    onOpenWallpapers = { showWallpaperGallery = true },
                    onAppClick = viewModel::launchApp,
                    onAppLongClick = { app, itemId ->
                        activeAppAction = ActiveAppAction(
                            app = app,
                            source = AppActionSource.HOME,
                            pageIndex = pageIndex,
                            itemId = itemId
                        )
                    },
                    onFolderClick = { folder ->
                        activeFolderRef = ActiveFolderRef(pageIndex, folder.id)
                    },
                    onFolderLongClick = { folder ->
                        activeFolderRef = ActiveFolderRef(pageIndex, folder.id)
                    },
                    onToggleWidgetShaded = { widgetId ->
                        viewModel.toggleWidgetShaded(pageIndex, widgetId)
                    },
                    onCycleWidgetHeight = { widgetId ->
                        viewModel.cycleWidgetHeight(pageIndex, widgetId)
                    },
                    onMoveWidgetPage = { widgetId ->
                        if (layout.pages.size > 1) {
                            val next = (pageIndex + 1) % layout.pages.size
                            viewModel.moveItemToPage(pageIndex, next, widgetId)
                        }
                    },
                    onRemoveItem = { item ->
                        viewModel.removeItemFromPage(pageIndex, item)
                    },
                    onAddWidgetHere = {
                        viewModel.refreshAvailableWidgets()
                        showWidgetPicker = true
                    },
                    onAddFolderHere = {
                        viewModel.createFolder(pageIndex, "Folder")
                    },
                    onRemoveThisPage = {
                        viewModel.removePage(pageIndex)
                    }
                )
            }

            // 3. Bottom App Tray (Floating Rice-Paper Dock + "Find apps…" Pill)
            BottomAppTray(
                dockApps = dockApps,
                iconStyle = layout.iconStyle,
                isEditMode = isEditMode,
                loadIcon = viewModel::loadIconAssets,
                onAppClick = viewModel::launchApp,
                onAppLongClick = { app ->
                    activeAppAction = ActiveAppAction(app = app, source = AppActionSource.DOCK)
                },
                onOpenDrawer = { focusSearch ->
                    drawerAutoFocus = focusSearch
                    drawerVisible = true
                }
            )
        }

        // 4. Bottom-Anchored Applications Finder Drawer
        AppDrawerSheet(
            visible = drawerVisible,
            autoFocusSearch = drawerAutoFocus,
            apps = apps,
            iconStyle = layout.iconStyle,
            loadIcon = viewModel::loadIconAssets,
            onDismiss = { drawerVisible = false },
            onLaunchApp = viewModel::launchApp,
            onAppLongClick = { app ->
                activeAppAction = ActiveAppAction(app = app, source = AppActionSource.DRAWER)
            }
        )

        // 5. Crisp Classic Mac Toast Banner
        AnimatedVisibility(
            visible = bannerToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 82.dp)
        ) {
            bannerToast?.let { text ->
                SkyMacCard(
                    cornerRadius = 999.dp,
                    backgroundColor = SkyColors.RicePaperSolid,
                    shadowOffset = 2.dp
                ) {
                    Text(
                        text = text,
                        color = SkyColors.WarmInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    // Active Classic Mac Folder Finder Modal
    activeFolderRef?.let { ref ->
        val folder = layout.pages.getOrNull(ref.pageIndex)
            ?.items
            ?.filterIsInstance<HomeItem.FolderItem>()
            ?.firstOrNull { it.id == ref.folderId }

        if (folder != null) {
            FolderWindowDialog(
                folder = folder,
                allApps = apps,
                appMap = appMap,
                iconStyle = layout.iconStyle,
                loadIcon = viewModel::loadIconAssets,
                onDismiss = { activeFolderRef = null },
                onLaunchApp = viewModel::launchApp,
                onAppLongPress = { app ->
                    activeAppAction = ActiveAppAction(app = app, source = AppActionSource.FOLDER)
                },
                onRenameFolder = { newName ->
                    viewModel.renameFolder(ref.pageIndex, folder.id, newName)
                },
                onToggleAppInFolder = { appKey ->
                    viewModel.toggleAppInFolder(ref.pageIndex, folder.id, appKey)
                },
                onDeleteFolder = {
                    viewModel.removeItemFromPage(ref.pageIndex, folder)
                }
            )
        } else {
            activeFolderRef = null
        }
    }

    // Active App Contextual Action Popover
    activeAppAction?.let { action ->
        val allFolders = remember(layout) { LayoutReducer.findAllFolders(layout) }
        val homeItem = action.pageIndex?.let { pIdx ->
            layout.pages.getOrNull(pIdx)?.items?.firstOrNull { it.id == action.itemId }
        }
        AppActionDialog(
            app = action.app,
            source = action.source,
            isPinnedInDock = action.app.key in layout.dockAppKeys,
            pageCount = layout.pages.size,
            currentPageIndex = pagerState.currentPage,
            existingFolders = allFolders,
            onDismiss = { activeAppAction = null },
            onPinToDock = { viewModel.pinToDock(action.app.key) },
            onUnpinFromDock = { viewModel.unpinFromDock(action.app.key) },
            onMoveDockLeft = { viewModel.moveDockApp(action.app.key, -1) },
            onMoveDockRight = { viewModel.moveDockApp(action.app.key, +1) },
            onAddToCurrentPage = { viewModel.addAppToPage(pagerState.currentPage, action.app.key) },
            onRemoveFromHome = if (action.pageIndex != null && homeItem != null) {
                { viewModel.removeItemFromPage(action.pageIndex, homeItem) }
            } else null,
            onMoveItemLeft = if (action.pageIndex != null && action.itemId != null) {
                { viewModel.moveItemWithinPage(action.pageIndex, action.itemId, -1) }
            } else null,
            onMoveItemRight = if (action.pageIndex != null && action.itemId != null) {
                { viewModel.moveItemWithinPage(action.pageIndex, action.itemId, +1) }
            } else null,
            onMoveItemToPage = if (action.pageIndex != null && action.itemId != null) {
                { dest -> viewModel.moveItemToPage(action.pageIndex, dest, action.itemId) }
            } else null,
            onAddToFolder = { fPage, fId ->
                viewModel.addAppToFolder(fPage, fId, action.app.key)
            },
            onCreateFolderWithApp = { name ->
                viewModel.createFolder(pagerState.currentPage, name, listOf(action.app.key))
            },
            onOpenAppInfo = { viewModel.openAppInfo(action.app) },
            onUninstall = { viewModel.uninstallApp(action.app) }
        )
    }

    if (showWidgetPicker) {
        WidgetPickerDialog(
            widgets = availableWidgets,
            onDismiss = { showWidgetPicker = false },
            onSelectWidget = { widgetInfo ->
                onRequestAddWidget(pagerState.currentPage, widgetInfo)
            }
        )
    }

    if (showWallpaperGallery) {
        WallpaperGalleryDialog(
            backdropMode = layout.backdropMode,
            selectedPreset = layout.selectedPreset,
            iconStyle = layout.iconStyle,
            onDismiss = { showWallpaperGallery = false },
            onUseSystemWallpaper = viewModel::useSystemLiveWallpaper,
            onPreviewPreset = viewModel::previewPresetInLauncher,
            onApplySystemPreset = viewModel::applyPresetToSystemWallpaper,
            onSelectIconStyle = viewModel::setIconStyle
        )
    }

    if (showAboutDialog) {
        AboutAtelierDialog(
            installedAppCount = apps.size,
            onDismiss = { showAboutDialog = false }
        )
    }
}

@Composable
private fun HomePageContent(
    pageIndex: Int,
    pageCount: Int,
    page: HomePage,
    showDeskCard: Boolean,
    deskCardShaded: Boolean,
    status: com.skyatelier.launcher.data.SystemStatus,
    appMap: Map<String, AppInfo>,
    iconStyle: com.skyatelier.launcher.model.IconStyle,
    isEditMode: Boolean,
    widgetController: com.skyatelier.launcher.data.WidgetController,
    loadIcon: suspend (String) -> com.skyatelier.launcher.model.AppIconAssets?,
    onToggleDeskShaded: () -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo, String) -> Unit,
    onFolderClick: (HomeItem.FolderItem) -> Unit,
    onFolderLongClick: (HomeItem.FolderItem) -> Unit,
    onToggleWidgetShaded: (String) -> Unit,
    onCycleWidgetHeight: (String) -> Unit,
    onMoveWidgetPage: (String) -> Unit,
    onRemoveItem: (HomeItem) -> Unit,
    onAddWidgetHere: () -> Unit,
    onAddFolderHere: () -> Unit,
    onRemoveThisPage: () -> Unit
) {
    val widgets = remember(page.items) { page.items.filterIsInstance<HomeItem.WidgetItem>() }
    val gridItems = remember(page.items) {
        page.items.filter { it is HomeItem.AppShortcut || it is HomeItem.FolderItem }
    }

    val scrollState = rememberScrollState()
    val hasWidgets = widgets.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Collapsible Classic Mac Desk Card on Page 0
        if (showDeskCard) {
            DeskCardWidget(
                status = status,
                isShaded = deskCardShaded,
                onToggleShaded = onToggleDeskShaded,
                onClockClick = onClockClick,
                onDateClick = onDateClick,
                onOpenWallpapers = onOpenWallpapers
            )
        }

        // Edit mode quick toolbar for this page
        if (isEditMode) {
            SkyMacCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 12.dp,
                backgroundColor = SkyColors.RicePaperSolid,
                shadowOffset = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Page ${pageIndex + 1}",
                        color = SkyColors.WarmInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallMacChip(text = "+ Folder", onClick = onAddFolderHere)
                        SmallMacChip(text = "+ Widget", onClick = onAddWidgetHere)
                        if (pageIndex > 0) {
                            SmallMacChip(text = "Delete Page", danger = true, onClick = onRemoveThisPage)
                        }
                    }
                }
            }
        }

        // Hosted Android AppWidgets wrapped in Sky Atelier Classic Mac frames
        widgets.forEach { widget ->
            ClassicMacWidgetFrame(
                widget = widget,
                widgetController = widgetController,
                isEditMode = isEditMode,
                canMoveToOtherPage = pageCount > 1,
                onToggleShaded = { onToggleWidgetShaded(widget.id) },
                onCycleHeight = { onCycleWidgetHeight(widget.id) },
                onMovePage = { onMoveWidgetPage(widget.id) },
                onRemove = { onRemoveItem(widget) }
            )
        }

        // Open Ghibli sky breathing space on Page 0 when there are no widgets yet
        if (!hasWidgets && pageIndex == 0 && gridItems.size <= 8) {
            Spacer(modifier = Modifier.weight(1f, fill = true).height(110.dp))
        }

        // Empty secondary page welcome card
        if (pageIndex > 0 && page.items.isEmpty()) {
            Spacer(modifier = Modifier.height(48.dp))
            SkyMacCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                backgroundColor = SkyColors.RicePaperFrosted
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Page ${pageIndex + 1} · Open Canvas",
                        color = SkyColors.WarmInk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add framed Android widgets, Classic Mac folders, or pin apps from the bottom Find drawer.",
                        color = SkyColors.WarmInkSoft,
                        fontSize = 12.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallMacChip(text = "+ Android Widget", active = true, onClick = onAddWidgetHere)
                        SmallMacChip(text = "+ Classic Folder", onClick = onAddFolderHere)
                    }
                }
            }
        }

        // Clean 4-column thumb-friendly Home Shortcuts & Classic Mac Folders
        if (gridItems.isNotEmpty()) {
            val rows = remember(gridItems) { gridItems.chunked(4) }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        rowItems.forEach { item ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                when (item) {
                                    is HomeItem.AppShortcut -> {
                                        val app = appMap[item.appKey]
                                        if (app != null) {
                                            Box(contentAlignment = Alignment.TopEnd) {
                                                AppIconTile(
                                                    app = app,
                                                    iconStyle = iconStyle,
                                                    loadIcon = loadIcon,
                                                    onClick = {
                                                        if (isEditMode) onAppLongClick(app, item.id)
                                                        else onAppClick(app)
                                                    },
                                                    onLongClick = { onAppLongClick(app, item.id) },
                                                    iconSize = 52.dp,
                                                    showLabel = true,
                                                    pillLabel = true
                                                )
                                                if (isEditMode) {
                                                    RemoveBadge { onRemoveItem(item) }
                                                }
                                            }
                                        }
                                    }

                                    is HomeItem.FolderItem -> {
                                        val previewApps = item.appKeys.mapNotNull { appMap[it] }
                                        Box(contentAlignment = Alignment.TopEnd) {
                                            FolderIconTile(
                                                name = item.name,
                                                previewApps = previewApps,
                                                iconStyle = iconStyle,
                                                loadIcon = loadIcon,
                                                onClick = { onFolderClick(item) },
                                                onLongClick = { onFolderLongClick(item) },
                                                iconSize = 52.dp
                                            )
                                            if (isEditMode) {
                                                RemoveBadge { onRemoveItem(item) }
                                            }
                                        }
                                    }

                                    is HomeItem.WidgetItem -> Unit
                                }
                            }
                        }
                        // Balance incomplete final row
                        repeat(4 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RemoveBadge(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(SkyColors.Terracotta)
            .border(1.1.dp, SkyColors.WarmInk, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "×",
            color = SkyColors.RicePaper,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
