package com.skyatelier.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.skyatelier.launcher.ui.theme.MacWindowTitleBar
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.SkyMacCard

/**
 * Sky Atelier's signature collapsible At-a-Glance Classic Mac Desk Card.
 * Tap the right WindowShade box to collapse into a slim pinstriped title bar
 * whenever you want maximum breathing room for the Ghibli painting.
 */
@Composable
fun DeskCardWidget(
    status: SystemStatus,
    isShaded: Boolean,
    onToggleShaded: () -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onOpenWallpapers: () -> Unit,
    modifier: Modifier = Modifier
) {
    SkyMacCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 12.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MacWindowTitleBar(
                title = status.headerDateText,
                leftDotColor = if (isShaded) SkyColors.MeadowSage else SkyColors.RicePaper,
                onLeftDotClick = onToggleShaded,
                isShaded = isShaded,
                onShadeToggle = onToggleShaded
            )

            AnimatedVisibility(
                visible = !isShaded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClockClick)
                            .padding(end = 8.dp)
                    ) {
                        Text(
                            text = status.timeText,
                            color = SkyColors.WarmInk,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.2).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = status.fullDateText,
                            color = SkyColors.WarmInkSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable(onClick = onDateClick)
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Meadow-sage status pill (Battery / Charging / Backdrop shortcut)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(SkyColors.ParchmentChip)
                                .border(1.dp, SkyColors.WarmInk.copy(alpha = 0.4f), RoundedCornerShape(999.dp))
                                .clickable(onClick = onOpenWallpapers)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (status.isCharging) SkyColors.MeadowSage
                                        else SkyColors.SkyCerulean
                                    )
                            )
                            Text(
                                text = if (status.isCharging) "Charging · ${status.batteryPercent}%"
                                else "Battery · ${status.batteryPercent}%",
                                color = SkyColors.WarmInk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = status.nextAlarmText?.let { "Alarm · $it" } ?: "Atelier Ready",
                            color = SkyColors.WarmInkSoft,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }
    }
}
