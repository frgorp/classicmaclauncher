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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyatelier.launcher.data.SystemStatus
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.ui.theme.LeafMacEmblem
import com.skyatelier.launcher.ui.theme.SkyColors

/**
 * Hairline frosted rice-paper Classic Mac top menu bar sitting cleanly under the Android status bar.
 */
@Composable
fun MacMenuBar(
    status: SystemStatus,
    currentPage: Int,
    pageCount: Int,
    iconStyle: IconStyle,
    isEditMode: Boolean,
    showDeskCard: Boolean,
    menuExpanded: Boolean,
    onToggleMenu: (Boolean) -> Unit,
    onToggleEditMode: () -> Unit,
    onCycleIconStyle: () -> Unit,
    onAddFolder: () -> Unit,
    onAddWidget: () -> Unit,
    onAddPage: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onToggleDeskCard: () -> Unit,
    onOpenAbout: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SkyColors.RicePaperSubtle)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Classic Mac Leaf Emblem + Sky Menu
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onToggleMenu(!menuExpanded) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LeafMacEmblem()
                    Text(
                        text = "Sky",
                        color = SkyColors.WarmInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { onToggleMenu(false) },
                    modifier = Modifier
                        .background(SkyColors.RicePaperSolid)
                        .border(1.5.dp, SkyColors.WarmInk, RoundedCornerShape(10.dp))
                ) {
                    MenuEntry(title = "About Sky Atelier", shortcut = "⌘I") {
                        onToggleMenu(false)
                        onOpenAbout()
                    }
                    HorizontalDivider(color = SkyColors.WarmInkFaint)
                    MenuEntry(
                        title = "Icon Style: ${iconStyle.displayName}",
                        shortcut = "⌘T"
                    ) {
                        onToggleMenu(false)
                        onCycleIconStyle()
                    }
                    MenuEntry(
                        title = if (isEditMode) "Done Editing Layout" else "Edit Home Layout",
                        shortcut = "⌘E"
                    ) {
                        onToggleMenu(false)
                        onToggleEditMode()
                    }
                    MenuEntry(title = "New Classic Folder", shortcut = "⌘N") {
                        onToggleMenu(false)
                        onAddFolder()
                    }
                    MenuEntry(title = "Add Android Widget…", shortcut = "⌘W") {
                        onToggleMenu(false)
                        onAddWidget()
                    }
                    MenuEntry(title = "Add Home Page", shortcut = "⌘P") {
                        onToggleMenu(false)
                        onAddPage()
                    }
                    HorizontalDivider(color = SkyColors.WarmInkFaint)
                    MenuEntry(
                        title = if (showDeskCard) "Hide Desk Card" else "Show Desk Card",
                        shortcut = "⌘D"
                    ) {
                        onToggleMenu(false)
                        onToggleDeskCard()
                    }
                    MenuEntry(title = "Ghibli Wallpapers…", shortcut = "⌘G") {
                        onToggleMenu(false)
                        onOpenWallpapers()
                    }
                    HorizontalDivider(color = SkyColors.WarmInkFaint)
                    MenuEntry(title = "Default Home App…", shortcut = "⚙") {
                        onToggleMenu(false)
                        onSetDefaultLauncher()
                    }
                }
            }

            // Center: Page indicator dots or Edit Mode pill
            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SkyColors.MeadowSage)
                        .border(1.2.dp, SkyColors.WarmInk, RoundedCornerShape(999.dp))
                        .clickable(onClick = onToggleEditMode)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Editing · Done",
                        color = SkyColors.RicePaper,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (pageCount > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pageCount) { idx ->
                        val active = idx == currentPage
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 14.dp else 5.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) SkyColors.WarmInk
                                    else SkyColors.WarmInk.copy(alpha = 0.28f)
                                )
                        )
                    }
                }
            }

            // Right: Crisp Classic Mac mono clock & battery indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${status.batteryPercent}%",
                    color = SkyColors.WarmInk,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
                // Mini horizontal classic battery gauge
                Box(
                    modifier = Modifier
                        .size(width = 18.dp, height = 10.dp)
                        .border(1.1.dp, SkyColors.WarmInk, RoundedCornerShape(2.dp))
                        .padding(1.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(status.batteryPercent / 100f)
                            .height(7.dp)
                            .background(
                                if (status.isCharging) SkyColors.MeadowSage
                                else if (status.batteryPercent <= 15) SkyColors.Terracotta
                                else SkyColors.WarmInk
                            )
                    )
                }
                Text(
                    text = status.timeText,
                    color = SkyColors.WarmInk,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Crisp 1dp hairline bottom rule
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(SkyColors.WarmInk.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun MenuEntry(
    title: String,
    shortcut: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = SkyColors.WarmInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = shortcut,
                    color = SkyColors.WarmInkSoft,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        },
        onClick = onClick
    )
}
