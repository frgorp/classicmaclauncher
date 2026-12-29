package com.skyatelier.launcher.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Draws the signature Classic Macintosh solid offset shadow behind any rice-paper card or pill.
 */
fun Modifier.macOffsetShadow(
    cornerRadius: Dp = 14.dp,
    offsetX: Dp = 3.dp,
    offsetY: Dp = 3.dp,
    shadowColor: Color = SkyColors.ShadowInk
): Modifier = this.drawBehind {
    val rad = cornerRadius.toPx()
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(offsetX.toPx(), offsetY.toPx()),
        size = size,
        cornerRadius = CornerRadius(rad, rad)
    )
}

/**
 * Frosted rice-paper surface framed with a razor-sharp 1.5dp warm-ink border and offset shadow.
 */
@Composable
fun SkyMacCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    backgroundColor: Color = SkyColors.RicePaperFrosted,
    shadowOffset: Dp = 3.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .macOffsetShadow(cornerRadius = cornerRadius, offsetX = shadowOffset, offsetY = shadowOffset)
            .clip(shape)
            .background(backgroundColor)
            .border(1.5.dp, SkyColors.WarmInk, shape),
        content = content
    )
}

/**
 * Crisp horizontal Classic Mac pinstripes rendered directly on Canvas for razor-sharp 1dp lines.
 */
@Composable
fun MacPinstripes(
    modifier: Modifier = Modifier,
    stripeColor: Color = SkyColors.WarmInk.copy(alpha = 0.28f),
    stripeCount: Int = 3
) {
    Canvas(modifier = modifier.height(10.dp)) {
        val spacing = size.height / (stripeCount + 1)
        val strokePx = 1.dp.toPx()
        for (i in 1..stripeCount) {
            val y = spacing * i
            drawLine(
                color = stripeColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokePx
            )
        }
    }
}

/**
 * Classic Macintosh pinstriped window title bar with left close/accent box and optional
 * right WindowShade collapse toggle.
 */
@Composable
fun MacWindowTitleBar(
    title: String,
    modifier: Modifier = Modifier,
    leftDotColor: Color = SkyColors.RicePaper,
    onLeftDotClick: (() -> Unit)? = null,
    isShaded: Boolean = false,
    onShadeToggle: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left Classic Mac Close/Accent dot
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(leftDotColor)
                    .border(1.25.dp, SkyColors.WarmInk, CircleShape)
                    .let { base ->
                        if (onLeftDotClick != null) base.clickable(onClick = onLeftDotClick) else base
                    }
            )

            MacPinstripes(modifier = Modifier.weight(1f))

            Text(
                text = title,
                color = SkyColors.WarmInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            MacPinstripes(modifier = Modifier.weight(1f))

            if (trailingContent != null) {
                trailingContent()
            }

            if (onShadeToggle != null) {
                // Classic Mac WindowShade collapse box
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(SkyColors.RicePaper)
                        .border(1.2.dp, SkyColors.WarmInk, RoundedCornerShape(3.dp))
                        .clickable(onClick = onShadeToggle),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .height(if (isShaded) 2.5.dp else 1.5.dp)
                            .background(SkyColors.WarmInk)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(SkyColors.WarmInk.copy(alpha = 0.22f))
        )
    }
}

/**
 * Custom botanical leaf-apple Macintosh emblem for the top menu bar.
 */
@Composable
fun LeafMacEmblem(
    modifier: Modifier = Modifier,
    color: Color = SkyColors.WarmInk,
    veinColor: Color = SkyColors.RicePaper
) {
    Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height

        // Little top sprout/leaf
        val stemPath = Path().apply {
            moveTo(w * 0.52f, h * 0.24f)
            cubicTo(w * 0.56f, h * 0.08f, w * 0.72f, h * 0.04f, w * 0.80f, h * 0.06f)
            cubicTo(w * 0.78f, h * 0.19f, w * 0.66f, h * 0.25f, w * 0.52f, h * 0.24f)
            close()
        }
        drawPath(stemPath, color = SkyColors.MeadowSage)

        // Rounded botanical apple/leaf body
        val bodyPath = Path().apply {
            moveTo(w * 0.50f, h * 0.28f)
            cubicTo(w * 0.22f, h * 0.28f, w * 0.16f, h * 0.54f, w * 0.24f, h * 0.76f)
            cubicTo(w * 0.30f, h * 0.90f, w * 0.42f, h * 0.94f, w * 0.50f, h * 0.94f)
            cubicTo(w * 0.58f, h * 0.94f, w * 0.70f, h * 0.90f, w * 0.76f, h * 0.76f)
            cubicTo(w * 0.84f, h * 0.54f, w * 0.78f, h * 0.28f, w * 0.50f, h * 0.28f)
            close()
        }
        drawPath(bodyPath, color = color)

        // Delicate leaf vein inside
        val stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(
            color = veinColor,
            start = Offset(w * 0.50f, h * 0.38f),
            end = Offset(w * 0.50f, h * 0.84f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = veinColor,
            start = Offset(w * 0.50f, h * 0.58f),
            end = Offset(w * 0.64f, h * 0.48f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
        drawLine(
            color = veinColor,
            start = Offset(w * 0.50f, h * 0.68f),
            end = Offset(w * 0.36f, h * 0.58f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }
}
