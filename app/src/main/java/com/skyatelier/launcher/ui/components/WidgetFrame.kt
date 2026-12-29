package com.skyatelier.launcher.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.skyatelier.launcher.data.WidgetController
import com.skyatelier.launcher.model.HomeItem
import com.skyatelier.launcher.ui.theme.MacWindowTitleBar
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.SkyMacCard

/**
 * Wraps any third-party Android AppWidget inside a frosted Sky Atelier Classic Mac window frame,
 * complete with pinstriped title bar, WindowShade collapse, and Edit Mode resize/remove controls.
 */
@Composable
fun ClassicMacWidgetFrame(
    widget: HomeItem.WidgetItem,
    widgetController: WidgetController,
    isEditMode: Boolean,
    canMoveToOtherPage: Boolean,
    onToggleShaded: () -> Unit,
    onCycleHeight: () -> Unit,
    onMovePage: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    SkyMacCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 12.dp,
        backgroundColor = SkyColors.RicePaperFrosted
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MacWindowTitleBar(
                title = widget.label.uppercase(),
                leftDotColor = if (isEditMode) SkyColors.Terracotta else SkyColors.RicePaper,
                onLeftDotClick = if (isEditMode) onRemove else onToggleShaded,
                isShaded = widget.isShaded,
                onShadeToggle = onToggleShaded
            )

            if (isEditMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmallMacChip(text = "Size: ${widget.heightTier.label}", onClick = onCycleHeight)
                    if (canMoveToOtherPage) {
                        SmallMacChip(text = "Move Page", onClick = onMovePage)
                    }
                    SmallMacChip(text = "Remove", danger = true, onClick = onRemove)
                }
            }

            AnimatedVisibility(
                visible = !widget.isShaded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                val targetHeightDp = widget.heightTier.heightDp
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(targetHeightDp.dp)
                        .padding(6.dp)
                ) {
                    val widthDp = maxWidth.value.toInt().coerceAtLeast(160)
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((targetHeightDp - 12).dp),
                        factory = { ctx ->
                            FrameLayout(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                val hostView = widgetController.createHostView(
                                    appWidgetId = widget.appWidgetId,
                                    widthDp = widthDp,
                                    heightDp = targetHeightDp - 12
                                )
                                if (hostView != null) {
                                    (hostView.parent as? ViewGroup)?.removeView(hostView)
                                    addView(
                                        hostView,
                                        FrameLayout.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                    )
                                }
                            }
                        },
                        update = { container ->
                            val child = container.getChildAt(0) as? android.appwidget.AppWidgetHostView
                            if (child != null) {
                                widgetController.applyWidgetSize(child, widthDp, targetHeightDp - 12)
                            }
                        }
                    )

                    if (widgetController.getProviderInfo(widget.appWidgetId) == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((targetHeightDp - 12).dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Widget unavailable — remove in Edit Layout",
                                color = SkyColors.WarmInkSoft,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
