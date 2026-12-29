package com.skyatelier.launcher.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyatelier.launcher.model.AppIconAssets
import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.model.filterAndRankApps
import com.skyatelier.launcher.ui.theme.MacWindowTitleBar
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.SkyMacCard

/**
 * Bottom-anchored Sky Atelier "Applications" Finder drawer with instant Find search
 * and crisp 4-column modern Android app grid.
 */
@Composable
fun AppDrawerSheet(
    visible: Boolean,
    autoFocusSearch: Boolean,
    apps: List<AppInfo>,
    iconStyle: IconStyle,
    loadIcon: suspend (String) -> AppIconAssets?,
    onDismiss: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(visible) {
        if (!visible) {
            query = ""
        } else if (autoFocusSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val filtered = remember(apps, query) {
        filterAndRankApps(apps, query)
    }

    // Scrim backdrop
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SkyColors.Scrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    // Sliding Classic Mac Finder Drawer
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 12.dp, end = 12.dp, top = 44.dp, bottom = 10.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            SkyMacCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                cornerRadius = 18.dp,
                backgroundColor = SkyColors.RicePaperSolid,
                shadowOffset = 3.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    MacWindowTitleBar(
                        title = "APPLICATIONS",
                        leftDotColor = SkyColors.Terracotta,
                        onLeftDotClick = onDismiss,
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(SkyColors.ParchmentChip)
                                    .border(1.dp, SkyColors.WarmInk.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                                    .clickable(onClick = onDismiss)
                                    .padding(horizontal = 8.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "Close ▾",
                                    color = SkyColors.WarmInk,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    )

                    // Find Search Row + Count
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(SkyColors.RicePaper)
                                .border(1.4.dp, SkyColors.WarmInk, RoundedCornerShape(999.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = SkyColors.WarmInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Find an app…",
                                        color = SkyColors.WarmInkSoft,
                                        fontSize = 13.sp
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    cursorBrush = SolidColor(SkyColors.WarmInk),
                                    textStyle = TextStyle(
                                        color = SkyColors.WarmInk,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            filtered.firstOrNull()?.let { topMatch ->
                                                onDismiss()
                                                onLaunchApp(topMatch)
                                            }
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester)
                                )
                            }
                            if (query.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = SkyColors.WarmInkSoft,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { query = "" }
                                )
                            }
                        }

                        Text(
                            text = "${filtered.size}",
                            color = SkyColors.WarmInkSoft,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(SkyColors.WarmInk.copy(alpha = 0.16f))
                    )

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (query.isBlank()) "Loading applications…" else "No apps match \"$query\"",
                                color = SkyColors.WarmInkSoft,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        val pullDownToDismiss = remember(onDismiss) {
                            var overscrollDown = 0f
                            object : NestedScrollConnection {
                                override fun onPostScroll(
                                    consumed: Offset,
                                    available: Offset,
                                    source: NestedScrollSource
                                ): Offset {
                                    if (source == NestedScrollSource.UserInput) {
                                        if (available.y > 0f) {
                                            overscrollDown += available.y
                                            if (overscrollDown > 120f) {
                                                overscrollDown = 0f
                                                onDismiss()
                                            }
                                        } else if (available.y < 0f) {
                                            overscrollDown = 0f
                                        }
                                    }
                                    return Offset.Zero
                                }
                            }
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .nestedScroll(pullDownToDismiss),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filtered, key = { it.key }) { app ->
                                AppIconTile(
                                    app = app,
                                    iconStyle = iconStyle,
                                    loadIcon = loadIcon,
                                    onClick = {
                                        onDismiss()
                                        onLaunchApp(app)
                                    },
                                    onLongClick = { onAppLongClick(app) },
                                    iconSize = 50.dp,
                                    showLabel = true,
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
