package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.OnAmberGlow
import com.example.ui.theme.RayCyan
import kotlin.math.roundToInt

enum class CompareDisplayMode {
    SPLIT,
    AFTER_ONLY,
    BEFORE_ONLY
}

@Composable
fun BeforeAfterSlider(
    beforeBitmap: Bitmap,
    afterBitmap: Bitmap,
    displayMode: CompareDisplayMode,
    modifier: Modifier = Modifier
) {
    val beforeImage = remember(beforeBitmap) { beforeBitmap.asImageBitmap() }
    val afterImage = remember(afterBitmap) { afterBitmap.asImageBitmap() }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF090C11))
            .testTag("before_after_comparator")
    ) {
        val density = LocalDensity.current
        val boxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)

        when (displayMode) {
            CompareDisplayMode.AFTER_ONLY -> {
                Image(
                    bitmap = afterImage,
                    contentDescription = "Hasil Render Fotorealistis",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            CompareDisplayMode.BEFORE_ONLY -> {
                Image(
                    bitmap = beforeImage,
                    contentDescription = "Gambar Dasar 3D",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            CompareDisplayMode.SPLIT -> {
                // Base full photorealistic render underneath
                Image(
                    bitmap = afterImage,
                    contentDescription = "Hasil Render Fotorealistis",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Clipped left side showing the original 3D base image
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(boxWidthPx) {
                            detectTapGestures { offset ->
                                splitFraction = (offset.x / boxWidthPx).coerceIn(0.05f, 0.95f)
                            }
                        }
                        .pointerInput(boxWidthPx) {
                            detectHorizontalDragGestures { change, dragAmount ->
                                change.consume()
                                splitFraction = ((splitFraction * boxWidthPx + dragAmount) / boxWidthPx)
                                    .coerceIn(0.05f, 0.95f)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val splitX = size.width * splitFraction
                        clipRect(left = 0f, top = 0f, right = splitX, bottom = size.height) {
                            // Draw the base image scaled to cover matching the crop of afterImage
                            val imgW = beforeImage.width.toFloat()
                            val imgH = beforeImage.height.toFloat()
                            val scale = kotlin.math.max(size.width / imgW, size.height / imgH)
                            val drawW = imgW * scale
                            val drawH = imgH * scale
                            val offsetX = (size.width - drawW) / 2f
                            val offsetY = (size.height - drawH) / 2f

                            drawImage(
                                image = beforeImage,
                                dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                                dstSize = androidx.compose.ui.unit.IntSize(
                                    drawW.roundToInt(),
                                    drawH.roundToInt()
                                )
                            )
                        }

                        // Crisp glowing divider line
                        drawLine(
                            color = AmberGlow,
                            start = Offset(splitX, 0f),
                            end = Offset(splitX, size.height),
                            strokeWidth = 2.5.dp.toPx()
                        )
                    }

                    // Draggable handle centered on the divider
                    val handleOffsetPx = (boxWidthPx * splitFraction).roundToInt()
                    val halfHandlePx = with(density) { 22.dp.roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(handleOffsetPx - halfHandlePx, 0) }
                            .align(Alignment.CenterStart)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AmberGlow)
                            .border(2.dp, Color(0xFF0B0E14), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = "Geser untuk membandingkan sebelum dan sesudah",
                            tint = OnAmberGlow,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Top overlay labels
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
                .fillMaxHeight(0.15f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (displayMode != CompareDisplayMode.AFTER_ONLY) {
                StudioBadge(
                    text = stringResource(R.string.label_before),
                    accentColor = RayCyan
                )
            }
            if (displayMode != CompareDisplayMode.BEFORE_ONLY) {
                StudioBadge(
                    text = stringResource(R.string.label_after),
                    accentColor = AmberGlow
                )
            }
        }
    }
}

@Composable
private fun StudioBadge(
    text: String,
    accentColor: Color
) {
    Surface(
        color = Color(0xCC0B0E14),
        shape = RoundedCornerShape(99.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
