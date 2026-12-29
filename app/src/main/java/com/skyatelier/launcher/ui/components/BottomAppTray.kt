package com.skyatelier.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyatelier.launcher.model.AppIconAssets
import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.SkyMacCard

/**
 * Sky Atelier's bottom-anchored App Tray:
 * 1) Floating frosted rice-paper dock with up to 5 pinned modern Android icons
 * 2) Classic Mac "Find apps…" search & All Apps trigger right in the natural thumb zone
 */
@Composable
fun BottomAppTray(
    dockApps: List<AppInfo>,
    iconStyle: IconStyle,
    isEditMode: Boolean,
    loadIcon: suspend (String) -> AppIconAssets?,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenDrawer: (focusSearch: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .pointerInput(Unit) {
                var accumulatedDrag = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        accumulatedDrag += dragAmount
                        if (accumulatedDrag < -48f) {
                            accumulatedDrag = 0f
                            onOpenDrawer(false)
                        }
                    }
                )
            },
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Floating Frosted Rice-Paper Dock
        SkyMacCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            backgroundColor = SkyColors.RicePaperFrosted,
            shadowOffset = 3.dp
        ) {
            if (dockApps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenDrawer(false) }
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Long-press any app to pin it to your bottom tray",
                        color = SkyColors.WarmInkSoft,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    dockApps.forEach { app ->
                        Box(contentAlignment = Alignment.TopEnd) {
                            AppIconTile(
                                app = app,
                                iconStyle = iconStyle,
                                loadIcon = loadIcon,
                                onClick = {
                                    if (isEditMode) onAppLongClick(app) else onAppClick(app)
                                },
                                onLongClick = { onAppLongClick(app) },
                                iconSize = 48.dp,
                                showLabel = false
                            )
                            if (isEditMode) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(SkyColors.WarmOchre)
                                        .border(1.dp, SkyColors.WarmInk, RoundedCornerShape(999.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "≡",
                                        color = SkyColors.WarmInk,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Classic Mac "Find apps…" Pill (thumb-friendly drawer + instant search trigger)
        SkyMacCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            cornerRadius = 999.dp,
            backgroundColor = SkyColors.RicePaperFrosted,
            shadowOffset = 3.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onOpenDrawer(true) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Find apps",
                        tint = SkyColors.WarmInk,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Find apps…",
                        color = SkyColors.WarmInkSoft,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SkyColors.WarmInk.copy(alpha = 0.09f))
                        .border(0.9.dp, SkyColors.WarmInk.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
                        .clickable { onOpenDrawer(false) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "All Apps ▴",
                        color = SkyColors.WarmInk,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
