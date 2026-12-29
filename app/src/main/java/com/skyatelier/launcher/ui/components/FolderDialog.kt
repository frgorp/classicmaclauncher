package com.skyatelier.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.skyatelier.launcher.model.AppIconAssets
import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.model.filterAndRankApps
import com.skyatelier.launcher.ui.theme.MacWindowTitleBar
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.SkyMacCard

/**
 * Classic Mac Finder window modal for inspecting, launching, renaming, and editing apps inside a folder.
 */
@Composable
fun FolderWindowDialog(
    folder: HomeItem.FolderItem,
    allApps: List<AppInfo>,
    appMap: Map<String, AppInfo>,
    iconStyle: IconStyle,
    loadIcon: suspend (String) -> AppIconAssets?,
    onDismiss: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onRenameFolder: (String) -> Unit,
    onToggleAppInFolder: (String) -> Unit,
    onDeleteFolder: () -> Unit
) {
    var editingApps by remember(folder.id) { mutableStateOf(false) }
    var editingName by remember(folder.id) { mutableStateOf(false) }
    var draftName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    var filterQuery by remember(folder.id) { mutableStateOf("") }

    val folderApps = remember(folder.appKeys, appMap) {
        folder.appKeys.mapNotNull { appMap[it] }
    }

    Dialog(onDismissRequest = onDismiss) {
        SkyMacCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 14.dp,
            backgroundColor = SkyColors.RicePaperSolid
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                MacWindowTitleBar(
                    title = folder.name.uppercase(),
                    leftDotColor = SkyColors.Terracotta,
                    onLeftDotClick = onDismiss
                )

                // Sub-toolbar: Rename / Add Apps / Delete
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SkyColors.ParchmentChip.copy(alpha = 0.65f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${folderApps.size} item${if (folderApps.size == 1) "" else "s"}",
                        color = SkyColors.WarmInkSoft,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallMacChip(
                            text = if (editingName) "Save" else "Rename",
                            active = editingName
                        ) {
                            if (editingName) {
                                onRenameFolder(draftName)
                                editingName = false
                            } else {
                                editingName = true
                            }
                        }
                        SmallMacChip(
                            text = if (editingApps) "Done" else "+ Apps",
                            active = editingApps
                        ) {
                            editingApps = !editingApps
                            filterQuery = ""
                        }
                        SmallMacChip(text = "Remove", danger = true) {
                            onDeleteFolder()
                            onDismiss()
                        }
                    }
                }

                if (editingName) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SkyColors.RicePaper)
                            .border(1.2.dp, SkyColors.WarmInk, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = draftName,
                            onValueChange = { draftName = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = SkyColors.WarmInk,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (editingApps) {
                    // Search & checklist to add/remove any installed app
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(999.dp))
                                .background(SkyColors.RicePaper)
                                .border(1.2.dp, SkyColors.WarmInk, RoundedCornerShape(999.dp))
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            if (filterQuery.isEmpty()) {
                                Text(
                                    text = "Filter installed apps…",
                                    color = SkyColors.WarmInkSoft,
                                    fontSize = 12.5.sp
                                )
                            }
                            BasicTextField(
                                value = filterQuery,
                                onValueChange = { filterQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = SkyColors.WarmInk, fontSize = 12.5.sp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        val filtered = remember(allApps, filterQuery) {
                            filterAndRankApps(allApps, filterQuery)
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp)
                        ) {
                            items(filtered, key = { it.key }) { app ->
                                val checked = app.key in folder.appKeys
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleAppInFolder(app.key) }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleAppInFolder(app.key) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = SkyColors.MeadowSage,
                                            uncheckedColor = SkyColors.WarmInk
                                        )
                                    )
                                    Text(
                                        text = app.label,
                                        color = SkyColors.WarmInk,
                                        fontSize = 13.sp,
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Folder app icon grid
                    if (folderApps.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "This Classic Mac folder is empty.",
                                color = SkyColors.WarmInkSoft,
                                fontSize = 13.sp
                            )
                            SmallMacChip(text = "+ Add Apps to Folder", active = true) {
                                editingApps = true
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(folderApps, key = { it.key }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconStyle = iconStyle,
                                    loadIcon = loadIcon,
                                    onClick = {
                                        onDismiss()
                                        onLaunchApp(app)
                                    },
                                    onLongClick = { onAppLongPress(app) },
                                    iconSize = 48.dp,
                                    pillLabel = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SmallMacChip(
    text: String,
    active: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        danger -> SkyColors.Terracotta.copy(alpha = 0.14f)
        active -> SkyColors.WarmInk
        else -> SkyColors.RicePaper
    }
    val fg = when {
        danger -> SkyColors.Terracotta
        active -> SkyColors.RicePaper
        else -> SkyColors.WarmInk
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, if (danger) SkyColors.Terracotta else SkyColors.WarmInk, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
