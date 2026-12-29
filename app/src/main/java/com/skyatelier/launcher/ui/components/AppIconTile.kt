package com.skyatelier.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyatelier.launcher.model.AppIconAssets
import com.skyatelier.launcher.model.AppInfo
import com.skyatelier.launcher.model.IconStyle
import com.skyatelier.launcher.ui.theme.SkyColors
import com.skyatelier.launcher.ui.theme.macOffsetShadow

/**
 * Renders any modern Android app icon seamlessly across all three Sky Atelier icon styles:
 * - NATIVE: crisp unmodified adaptive squircle
 * - CLASSIC_FRAMED: 1.5dp warm-ink outline + Classic Mac offset drop shadow
 * - GHIBLI_TINTED: monochrome ink icon mounted on a warm rice-paper tile
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppInfo,
    iconStyle: IconStyle,
    loadIcon: suspend (String) -> AppIconAssets?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 52.dp,
    showLabel: Boolean = true,
    pillLabel: Boolean = true
) {
    var assets by remember(app.key) { mutableStateOf<AppIconAssets?>(null) }

    LaunchedEffect(app.key) {
        assets = loadIcon(app.key)
    }

    Column(
        modifier = modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconGraphic(
            app = app,
            assets = assets,
            iconStyle = iconStyle,
            iconSize = iconSize
        )

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            if (pillLabel) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SkyColors.RicePaper.copy(alpha = 0.84f))
                        .border(0.75.dp, SkyColors.WarmInk.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = app.label,
                        color = SkyColors.WarmInk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 68.dp)
                    )
                }
            } else {
                Text(
                    text = app.label,
                    color = SkyColors.WarmInk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 72.dp)
                )
            }
        }
    }
}

@Composable
fun AppIconGraphic(
    app: AppInfo,
    assets: AppIconAssets?,
    iconStyle: IconStyle,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val radius = (iconSize.value * 0.26f).dp
    val shape = RoundedCornerShape(radius)

    val containerModifier = when (iconStyle) {
        IconStyle.NATIVE -> modifier
            .size(iconSize)
            .shadow(elevation = 3.dp, shape = shape, clip = false)
            .clip(shape)
            .background(SkyColors.RicePaper)

        IconStyle.CLASSIC_FRAMED -> modifier
            .size(iconSize)
            .macOffsetShadow(cornerRadius = radius, offsetX = 2.dp, offsetY = 2.dp)
            .clip(shape)
            .background(SkyColors.RicePaper)
            .border(1.5.dp, SkyColors.WarmInk, shape)

        IconStyle.GHIBLI_TINTED -> modifier
            .size(iconSize)
            .macOffsetShadow(cornerRadius = radius, offsetX = 2.dp, offsetY = 2.dp)
            .clip(shape)
            .background(SkyColors.ParchmentChip)
            .border(1.4.dp, SkyColors.WarmInk, shape)
    }

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        when {
            assets == null -> {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = SkyColors.WarmInk,
                    fontSize = (iconSize.value * 0.38f).sp,
                    fontWeight = FontWeight.Bold
                )
            }

            iconStyle == IconStyle.GHIBLI_TINTED -> {
                val bmp = assets.monochromeBitmap ?: assets.nativeBitmap
                Image(
                    bitmap = bmp,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    colorFilter = if (assets.monochromeBitmap != null) {
                        ColorFilter.tint(SkyColors.WarmInk)
                    } else null,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (assets.monochromeBitmap != null) 4.dp else 2.dp)
                )
            }

            else -> {
                Image(
                    bitmap = assets.nativeBitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/**
 * Classic Mac desktop folder icon with a subtle top tab and a live 2x2 preview of the apps inside.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconTile(
    name: String,
    previewApps: List<AppInfo>,
    iconStyle: IconStyle,
    loadIcon: suspend (String) -> AppIconAssets?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 52.dp
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(width = iconSize, height = iconSize)) {
            // Classic Mac folder top tab
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 3.dp)
                    .size(width = 22.dp, height = 8.dp)
                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                    .background(SkyColors.ParchmentChip)
                    .border(1.4.dp, SkyColors.WarmInk, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
            )
            // Main folder body
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = iconSize, height = iconSize - 4.dp)
                    .macOffsetShadow(cornerRadius = 11.dp, offsetX = 2.dp, offsetY = 2.dp)
                    .clip(shape)
                    .background(SkyColors.RicePaperFrosted)
                    .border(1.5.dp, SkyColors.WarmInk, shape)
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                if (previewApps.isEmpty()) {
                    Text(
                        text = "Empty",
                        color = SkyColors.WarmInkSoft,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    val slots = previewApps.take(4)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            slots.getOrNull(0)?.let { MiniFolderIcon(it, iconStyle, loadIcon) }
                            slots.getOrNull(1)?.let { MiniFolderIcon(it, iconStyle, loadIcon) }
                        }
                        if (slots.size > 2) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                slots.getOrNull(2)?.let { MiniFolderIcon(it, iconStyle, loadIcon) }
                                slots.getOrNull(3)?.let { MiniFolderIcon(it, iconStyle, loadIcon) }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(SkyColors.RicePaper.copy(alpha = 0.84f))
                .border(0.75.dp, SkyColors.WarmInk.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                .padding(horizontal = 7.dp, vertical = 2.dp)
        ) {
            Text(
                text = name,
                color = SkyColors.WarmInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 68.dp)
            )
        }
    }
}

@Composable
private fun MiniFolderIcon(
    app: AppInfo,
    iconStyle: IconStyle,
    loadIcon: suspend (String) -> AppIconAssets?
) {
    var assets by remember(app.key) { mutableStateOf<AppIconAssets?>(null) }
    LaunchedEffect(app.key) { assets = loadIcon(app.key) }
    AppIconGraphic(
        app = app,
        assets = assets,
        iconStyle = if (iconStyle == IconStyle.GHIBLI_TINTED) IconStyle.GHIBLI_TINTED else IconStyle.NATIVE,
        iconSize = 17.dp
    )
}
