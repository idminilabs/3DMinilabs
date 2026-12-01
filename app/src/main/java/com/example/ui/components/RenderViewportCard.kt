package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompletedRender
import com.example.model.AspectRatioOption
import com.example.ui.AnalysisUiState
import com.example.ui.RenderPipelineState
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.ErrorContainerDark
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.OnErrorContainerDark
import com.example.ui.theme.RayCyan
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioObsidianBg
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun RenderViewportCard(
    baseBitmap: Bitmap?,
    baseSourceLabel: String,
    aspectRatio: AspectRatioOption,
    pipelineState: RenderPipelineState,
    analysisState: AnalysisUiState,
    isExporting: Boolean,
    onPickImageClick: () -> Unit,
    onAnalyzeClick: () -> Unit,
    onCancelRender: () -> Unit,
    onRetryRender: () -> Unit,
    onSaveClick: (Bitmap) -> Unit,
    onShareClick: (Bitmap) -> Unit,
    onInspectClick: (CompletedRender) -> Unit,
    modifier: Modifier = Modifier
) {
    var compareMode by remember { mutableStateOf(CompareDisplayMode.SPLIT) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, StudioBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Viewport Top Status Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when (pipelineState) {
                                    is RenderPipelineState.Rendering -> AmberGlow
                                    is RenderPipelineState.Success -> StudioEmerald
                                    is RenderPipelineState.Error -> ErrorCoral
                                    RenderPipelineState.Idle -> RayCyan
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = baseSourceLabel.ifBlank { "Viewport 3D Kosong" },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (baseBitmap != null && pipelineState !is RenderPipelineState.Rendering) {
                        FilledTonalButton(
                            onClick = onAnalyzeClick,
                            enabled = analysisState !is AnalysisUiState.Analyzing,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("analyze_ai_button")
                        ) {
                            if (analysisState is AnalysisUiState.Analyzing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Analisis…", style = MaterialTheme.typography.labelMedium)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = RayCyan
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.analyze_scene_button),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onPickImageClick,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, StudioBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("pick_base_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = AmberGlow
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (baseBitmap == null) {
                                stringResource(R.string.upload_base_image)
                            } else {
                                stringResource(R.string.change_base_image)
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main 3D Viewport Canvas
            val clampedRatio = aspectRatio.ratioValue.coerceIn(0.62f, 1.8f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(clampedRatio)
                    .clip(RoundedCornerShape(18.dp))
                    .background(StudioObsidianBg)
                    .drawBehind {
                        // Subtle 3D viewport blueprint grid
                        val step = 28.dp.toPx()
                        val gridColor = Color(0xFF1A2232)
                        var x = step
                        while (x < size.width) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = step
                        while (y < size.height) {
                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                    }
                    .border(1.dp, StudioBorder, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    pipelineState is RenderPipelineState.Success -> {
                        BeforeAfterSlider(
                            beforeBitmap = pipelineState.result.inputBitmap,
                            afterBitmap = pipelineState.result.outputBitmap,
                            displayMode = compareMode,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    baseBitmap != null -> {
                        val baseImage = remember(baseBitmap) { baseBitmap.asImageBitmap() }
                        Image(
                            bitmap = baseImage,
                            contentDescription = "Pratinjau gambar dasar 3D",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(if (pipelineState is RenderPipelineState.Rendering) 0.38f else 1f)
                        )

                        // Dimension badge when idle
                        if (pipelineState is RenderPipelineState.Idle) {
                            Surface(
                                color = Color(0xCC0B0E14),
                                shape = RoundedCornerShape(99.dp),
                                border = BorderStroke(1.dp, StudioBorder),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "INPUT ${baseBitmap.width}×${baseBitmap.height}px",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ViewInAr,
                                contentDescription = null,
                                tint = RayCyan,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Unggah Gambar Dasar 3D / Sketsa",
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Mendukung render clay, wireframe CAD, sketsa arsitektur, atau foto produk dasar.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Animated Cloud Ray-Tracing Scanline Overlay during Rendering
                androidx.compose.animation.AnimatedVisibility(
                    visible = pipelineState is RenderPipelineState.Rendering,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val state = pipelineState as? RenderPipelineState.Rendering
                    if (state != null) {
                        RenderingOverlay(
                            elapsedSeconds = state.elapsedSeconds,
                            stageLabel = state.stageLabel,
                            onCancelClick = onCancelRender
                        )
                    }
                }
            }

            // Error Card below viewport (never hides the real error!)
            if (pipelineState is RenderPipelineState.Error) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = ErrorContainerDark,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("render_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorCoral,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Render Cloud Gagal",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnErrorContainerDark
                            )
                            Text(
                                text = pipelineState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnErrorContainerDark.copy(alpha = 0.9f)
                            )
                        }
                        IconButton(
                            onClick = onRetryRender,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.render_retry),
                                tint = OnErrorContainerDark
                            )
                        }
                    }
                }
            }

            // Post-Render Compare Mode & Export Action Bar
            if (pipelineState is RenderPipelineState.Success) {
                val result = pipelineState.result
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier.weight(1f)
                    ) {
                        val modes = listOf(
                            CompareDisplayMode.SPLIT to "Split",
                            CompareDisplayMode.AFTER_ONLY to "Hasil",
                            CompareDisplayMode.BEFORE_ONLY to "Dasar"
                        )
                        modes.forEachIndexed { index, (mode, title) ->
                            SegmentedButton(
                                selected = compareMode == mode,
                                onClick = { compareMode = mode },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                                label = {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { onInspectClick(result) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .background(StudioSurfaceVariant, RoundedCornerShape(12.dp))
                            .testTag("fullscreen_inspect_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fullscreen,
                            contentDescription = stringResource(R.string.fullscreen_inspect),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Telemetry & Export Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val secs = String.format(Locale.US, "%.1f", result.record.durationMs / 1000.0)
                    Text(
                        text = "${result.outputBitmap.width}×${result.outputBitmap.height} • ${secs}s • ${result.record.modelTierLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioEmerald,
                        modifier = Modifier.weight(1f)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onShareClick(result.outputBitmap) },
                            enabled = !isExporting,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            border = BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("share_render_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(stringResource(R.string.share_render), style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = { onSaveClick(result.outputBitmap) },
                            enabled = !isExporting,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGlow),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("save_render_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(stringResource(R.string.save_to_gallery), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderingOverlay(
    elapsedSeconds: Int,
    stageLabel: String,
    onCancelClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "raytrace_scan")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x990B0E14))
            .drawBehind {
                val y = size.height * scanProgress
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            RayCyan.copy(alpha = 0.28f),
                            AmberGlow.copy(alpha = 0.85f),
                            Color.Transparent
                        ),
                        startY = (y - 36.dp.toPx()).coerceAtLeast(0f),
                        endY = (y + 36.dp.toPx()).coerceAtMost(size.height)
                    )
                )
            }
            .testTag("rendering_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xE6131822),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, RayCyan.copy(alpha = 0.45f)),
            modifier = Modifier.padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                CircularProgressIndicator(
                    color = AmberGlow,
                    trackColor = StudioSurfaceVariant,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.rendering_in_progress),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stageLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = RayCyan,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Waktu berjalan: ${elapsedSeconds}s (estimasi 15–45s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onCancelClick,
                    border = BorderStroke(1.dp, StudioBorder),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cancel_render_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Batalkan", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
