package com.skyatelier.launcher.ui.components

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.skyatelier.launcher.BuildConfig
import com.skyatelier.launcher.data.AvailableWidgetInfo
import com.skyatelier.launcher.drawableRes
import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.model.WallpaperBackdropMode
import com.skyatelier.launcher.model.WallpaperPresetId
import com.skyatelier.launcher.ui.theme.LeafMacEmblem
import com.skyatelier.launcher.ui.theme.MacWindowTitleBar
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.SkyMacCard

enum class AppActionSource { DOCK, HOME, DRAWER, FOLDER }

/**
 * Classic Mac contextual popover when long-pressing any app on Home, Bottom Tray, Folder, or Drawer.
 */
@Composable
fun AppActionDialog(
    app: AppInfo,
    source: AppActionSource,
    isPinnedInDock: Boolean,
    pageCount: Int,
    currentPageIndex: Int,
    existingFolders: List<Pair<Int, HomeItem.FolderItem>>,
    onDismiss: () -> Unit,
    onPinToDock: () -> Unit,
    onUnpinFromDock: () -> Unit,
    onMoveDockLeft: () -> Unit,
    onMoveDockRight: () -> Unit,
    onAddToCurrentPage: () -> Unit,
    onRemoveFromHome: (() -> Unit)?,
    onMoveItemLeft: (() -> Unit)?,
    onMoveItemRight: (() -> Unit)?,
    onMoveItemToPage: ((Int) -> Unit)?,
    onAddToFolder: (pageIdx: Int, folderId: String) -> Unit,
    onCreateFolderWithApp: (folderName: String) -> Unit,
    onOpenAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    var pickingFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("Apps") }

    Dialog(onDismissRequest = onDismiss) {
        SkyMacCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            backgroundColor = SkyColors.RicePaperSolid
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MacWindowTitleBar(
                    title = app.label.uppercase(),
                    leftDotColor = SkyColors.Terracotta,
                    onLeftDotClick = onDismiss
                )

                if (pickingFolder) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add \"${app.label}\" to a Classic Mac folder:",
                            color = SkyColors.WarmInkSoft,
                            fontSize = 12.sp
                        )

                        if (existingFolders.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                existingFolders.forEach { (pageIdx, folder) ->
                                    ActionRow(
                                        label = "${folder.name} (Page ${pageIdx + 1})",
                                        trailing = "${folder.appKeys.size} apps"
                                    ) {
                                        onAddToFolder(pageIdx, folder.id)
                                        onDismiss()
                                    }
                                }
                            }
                            HorizontalDivider(color = SkyColors.WarmInkFaint)
                        }

                        Text(
                            text = "Or create a new folder on Page ${currentPageIndex + 1}:",
                            color = SkyColors.WarmInkSoft,
                            fontSize = 12.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SkyColors.RicePaper)
                                    .border(1.2.dp, SkyColors.WarmInk, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                BasicTextField(
                                    value = newFolderName,
                                    onValueChange = { newFolderName = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = SkyColors.WarmInk, fontSize = 13.sp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            SmallMacChip(text = "Create", active = true) {
                                onCreateFolderWithApp(newFolderName.ifBlank { "Folder" })
                                onDismiss()
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        if (isPinnedInDock) {
                            ActionRow(label = "Unpin from Bottom Tray") {
                                onUnpinFromDock()
                                onDismiss()
                            }
                            if (source == AppActionSource.DOCK) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SmallMacChip(text = "← Move Left") {
                                        onMoveDockLeft()
                                        onDismiss()
                                    }
                                    SmallMacChip(text = "Move Right →") {
                                        onMoveDockRight()
                                        onDismiss()
                                    }
                                }
                            }
                        } else {
                            ActionRow(label = "Pin to Bottom Tray") {
                                onPinToDock()
                                onDismiss()
                            }
                        }

                        if (source == AppActionSource.DRAWER || source == AppActionSource.DOCK) {
                            ActionRow(label = "Add to Home (Page ${currentPageIndex + 1})") {
                                onAddToCurrentPage()
                                onDismiss()
                            }
                        }

                        if (source == AppActionSource.HOME) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                onMoveItemLeft?.let {
                                    SmallMacChip(text = "← Earlier") {
                                        it()
                                        onDismiss()
                                    }
                                }
                                onMoveItemRight?.let {
                                    SmallMacChip(text = "Later →") {
                                        it()
                                        onDismiss()
                                    }
                                }
                            }
                            if (pageCount > 1 && onMoveItemToPage != null) {
                                val nextPage = (currentPageIndex + 1) % pageCount
                                ActionRow(label = "Move to Page ${nextPage + 1}") {
                                    onMoveItemToPage(nextPage)
                                    onDismiss()
                                }
                            }
                            onRemoveFromHome?.let {
                                ActionRow(label = "Remove from Home Screen") {
                                    it()
                                    onDismiss()
                                }
                            }
                        }

                        ActionRow(label = "Put in Classic Mac Folder…") {
                            pickingFolder = true
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = SkyColors.WarmInkFaint
                        )

                        ActionRow(label = "App Info", trailing = "⚙") {
                            onDismiss()
                            onOpenAppInfo()
                        }
                        ActionRow(label = "Uninstall", danger = true) {
                            onDismiss()
                            onUninstall()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    label: String,
    trailing: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (danger) SkyColors.Terracotta else SkyColors.WarmInk,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium
        )
        if (trailing != null) {
            Text(
                text = trailing,
                color = SkyColors.WarmInkSoft,
                fontSize = 11.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

/**
 * Searchable picker for hosting any standard Android AppWidget inside a Classic Mac window frame.
 */
@Composable
fun WidgetPickerDialog(
    widgets: List<AvailableWidgetInfo>,
    onDismiss: () -> Unit,
    onSelectWidget: (AvailableWidgetInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(widgets, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) widgets
        else widgets.filter {
            it.appLabel.lowercase().contains(q) || it.widgetLabel.lowercase().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        SkyMacCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            backgroundColor = SkyColors.RicePaperSolid
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MacWindowTitleBar(
                    title = "ADD ANDROID WIDGET",
                    leftDotColor = SkyColors.Terracotta,
                    onLeftDotClick = onDismiss
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(SkyColors.RicePaper)
                            .border(1.2.dp, SkyColors.WarmInk, RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search installed widgets…",
                                color = SkyColors.WarmInkSoft,
                                fontSize = 12.5.sp
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = SkyColors.WarmInk, fontSize = 13.sp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (filtered.isEmpty()) {
                        Text(
                            text = "No matching widgets found on this device.",
                            color = SkyColors.WarmInkSoft,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 360.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(
                                filtered,
                                key = { "${it.providerInfo.provider.flattenToShortString()}_${it.widgetLabel}" }
                            ) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SkyColors.ParchmentChip.copy(alpha = 0.7f))
                                        .border(1.dp, SkyColors.WarmInk.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                        .clickable {
                                            onDismiss()
                                            onSelectWidget(item)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.widgetLabel,
                                            color = SkyColors.WarmInk,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.appLabel,
                                            color = SkyColors.WarmInkSoft,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "+ Frame",
                                        color = SkyColors.MeadowSage,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bundled Ghibli gouache wallpaper gallery + live system wallpaper toggle + icon style selector.
 */
@Composable
fun WallpaperGalleryDialog(
    backdropMode: WallpaperBackdropMode,
    selectedPreset: WallpaperPresetId,
    iconStyle: IconStyle,
    onDismiss: () -> Unit,
    onUseSystemWallpaper: () -> Unit,
    onPreviewPreset: (WallpaperPresetId) -> Unit,
    onApplySystemPreset: (WallpaperPresetId) -> Unit,
    onSelectIconStyle: (IconStyle) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        SkyMacCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            backgroundColor = SkyColors.RicePaperSolid
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MacWindowTitleBar(
                    title = "GHIBLI WALLPAPERS & STYLE",
                    leftDotColor = SkyColors.Terracotta,
                    onLeftDotClick = onDismiss
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // System Wallpaper Mode Banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (backdropMode == WallpaperBackdropMode.SYSTEM_LIVE)
                                    SkyColors.MeadowSageSoft
                                else SkyColors.ParchmentChip
                            )
                            .border(1.2.dp, SkyColors.WarmInk, RoundedCornerShape(10.dp))
                            .clickable(onClick = onUseSystemWallpaper)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Android System Wallpaper",
                                color = SkyColors.WarmInk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (backdropMode == WallpaperBackdropMode.SYSTEM_LIVE)
                                    "Active — respects live & system wallpapers"
                                else "Tap to return to live system wallpaper",
                                color = SkyColors.WarmInkSoft,
                                fontSize = 11.sp
                            )
                        }
                        if (backdropMode == WallpaperBackdropMode.SYSTEM_LIVE) {
                            Text(
                                text = "● Active",
                                color = SkyColors.MeadowSage,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // 4 Bundled Ghibli Paintings Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(WallpaperPresetId.entries) { preset ->
                            val isSelected = backdropMode == WallpaperBackdropMode.IN_APP_PRESET &&
                                selectedPreset == preset
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SkyColors.RicePaper)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.2.dp,
                                        color = if (isSelected) SkyColors.MeadowSage else SkyColors.WarmInk,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Image(
                                    painter = painterResource(preset.drawableRes()),
                                    contentDescription = preset.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.15f)
                                        .clip(RoundedCornerShape(7.dp))
                                        .clickable { onPreviewPreset(preset) }
                                )
                                Text(
                                    text = preset.title,
                                    color = SkyColors.WarmInk,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    SmallMacChip(text = "Preview", active = isSelected) {
                                        onPreviewPreset(preset)
                                    }
                                    SmallMacChip(text = "Set OS") {
                                        onApplySystemPreset(preset)
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = SkyColors.WarmInkFaint)

                    // Icon Style Row
                    Text(
                        text = "Android Icon Style",
                        color = SkyColors.WarmInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconStyle.entries.forEach { style ->
                            val shortName = when (style) {
                                IconStyle.NATIVE -> "Native"
                                IconStyle.CLASSIC_FRAMED -> "Framed"
                                IconStyle.GHIBLI_TINTED -> "Tinted"
                            }
                            SmallMacChip(
                                text = shortName,
                                active = iconStyle == style
                            ) {
                                onSelectIconStyle(style)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Nostalgic Classic Mac "About This Phone" info window.
 */
@Composable
fun AboutAtelierDialog(
    installedAppCount: Int,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        SkyMacCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            backgroundColor = SkyColors.RicePaperSolid
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MacWindowTitleBar(
                    title = "ABOUT SKY ATELIER",
                    leftDotColor = SkyColors.Terracotta,
                    onLeftDotClick = onDismiss
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LeafMacEmblem(modifier = Modifier.padding(4.dp))
                    Text(
                        text = "Sky Atelier Launcher",
                        color = SkyColors.WarmInk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} · Classic Mac × Ghibli",
                        color = SkyColors.WarmInkSoft,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SkyColors.ParchmentChip)
                            .border(1.dp, SkyColors.WarmInk.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Device: ${Build.MANUFACTURER} ${Build.MODEL}",
                            color = SkyColors.WarmInk,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                            color = SkyColors.WarmInk,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Indexed Apps: $installedAppCount",
                            color = SkyColors.WarmInk,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    SmallMacChip(text = "OK", active = true, onClick = onDismiss)
                }
            }
        }
    }
}
