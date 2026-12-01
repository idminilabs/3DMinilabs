package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompletedRender
import com.example.model.AspectRatioOption
import com.example.model.LightingPreset
import com.example.model.MaterialPreset
import com.example.model.RenderModelTier
import com.example.model.RenderStyle
import com.example.model.ResolutionOption
import com.example.model.SampleScene
import com.example.model.SampleScenes
import com.example.ui.components.RenderViewportCard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnAmberGlow
import com.example.ui.theme.RayCyan
import com.example.ui.theme.RayCyanContainer
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioEmerald
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.StudioSurfaceVariant
import com.example.ui.theme.TextSecondary

@Composable
fun StudioScreen(
    uiState: StudioUiState,
    onPickImageClick: () -> Unit,
    onSelectSample: (SampleScene) -> Unit,
    onAnalyzeScene: () -> Unit,
    onSelectStyle: (RenderStyle) -> Unit,
    onSelectLighting: (LightingPreset) -> Unit,
    onSelectMaterial: (MaterialPreset) -> Unit,
    onSelectModelTier: (RenderModelTier) -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onSelectResolution: (ResolutionOption) -> Unit,
    onCustomPromptChange: (String) -> Unit,
    onStartRender: () -> Unit,
    onCancelRender: () -> Unit,
    onSaveClick: (Bitmap) -> Unit,
    onShareClick: (Bitmap) -> Unit,
    onInspectClick: (CompletedRender) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
            // Two-pane Studio Workstation for Tablets / Foldables
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RenderViewportCard(
                        baseBitmap = uiState.baseBitmap,
                        baseSourceLabel = uiState.baseSourceLabel,
                        aspectRatio = uiState.selectedAspectRatio,
                        pipelineState = uiState.pipelineState,
                        analysisState = uiState.analysisState,
                        isExporting = uiState.isExporting,
                        onPickImageClick = onPickImageClick,
                        onAnalyzeClick = onAnalyzeScene,
                        onCancelRender = onCancelRender,
                        onRetryRender = onStartRender,
                        onSaveClick = onSaveClick,
                        onShareClick = onShareClick,
                        onInspectClick = onInspectClick
                    )
                    SampleScenesStrip(
                        activeSampleId = uiState.activeSampleId,
                        onSelectSample = onSelectSample
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StudioControlsPanel(
                        uiState = uiState,
                        onSelectStyle = onSelectStyle,
                        onSelectLighting = onSelectLighting,
                        onSelectMaterial = onSelectMaterial,
                        onSelectModelTier = onSelectModelTier,
                        onSelectAspectRatio = onSelectAspectRatio,
                        onSelectResolution = onSelectResolution,
                        onCustomPromptChange = onCustomPromptChange,
                        onStartRender = onStartRender
                    )
                }
            }
        } else {
            // Mobile Vertical Studio Flow
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    RenderViewportCard(
                        baseBitmap = uiState.baseBitmap,
                        baseSourceLabel = uiState.baseSourceLabel,
                        aspectRatio = uiState.selectedAspectRatio,
                        pipelineState = uiState.pipelineState,
                        analysisState = uiState.analysisState,
                        isExporting = uiState.isExporting,
                        onPickImageClick = onPickImageClick,
                        onAnalyzeClick = onAnalyzeScene,
                        onCancelRender = onCancelRender,
                        onRetryRender = onStartRender,
                        onSaveClick = onSaveClick,
                        onShareClick = onShareClick,
                        onInspectClick = onInspectClick
                    )

                    SampleScenesStrip(
                        activeSampleId = uiState.activeSampleId,
                        onSelectSample = onSelectSample
                    )

                    StudioControlsPanel(
                        uiState = uiState,
                        onSelectStyle = onSelectStyle,
                        onSelectLighting = onSelectLighting,
                        onSelectMaterial = onSelectMaterial,
                        onSelectModelTier = onSelectModelTier,
                        onSelectAspectRatio = onSelectAspectRatio,
                        onSelectResolution = onSelectResolution,
                        onCustomPromptChange = onCustomPromptChange,
                        onStartRender = onStartRender
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SampleScenesStrip(
    activeSampleId: String?,
    onSelectSample: (SampleScene) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.sample_scenes_title),
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(end = 8.dp)
        ) {
            items(SampleScenes.items, key = { it.id }) { sample ->
                val isSelected = sample.id == activeSampleId
                Surface(
                    color = if (isSelected) RayCyanContainer.copy(alpha = 0.45f) else StudioSurface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) RayCyan else StudioBorder
                    ),
                    modifier = Modifier
                        .width(178.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSelectSample(sample) }
                        .minimumInteractiveComponentSize()
                        .testTag("sample_scene_${sample.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = sample.drawableRes),
                            contentDescription = sample.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sample.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) RayCyan else AmberGlow
                            )
                            Text(
                                text = sample.title,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioControlsPanel(
    uiState: StudioUiState,
    onSelectStyle: (RenderStyle) -> Unit,
    onSelectLighting: (LightingPreset) -> Unit,
    onSelectMaterial: (MaterialPreset) -> Unit,
    onSelectModelTier: (RenderModelTier) -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onSelectResolution: (ResolutionOption) -> Unit,
    onCustomPromptChange: (String) -> Unit,
    onStartRender: () -> Unit
) {
    val isRendering = uiState.pipelineState is RenderPipelineState.Rendering

    // AI Scene Analysis summary chip if available
    AnimatedVisibility(visible = uiState.analysisState is AnalysisUiState.Done) {
        val done = uiState.analysisState as? AnalysisUiState.Done
        if (done != null) {
            Surface(
                color = RayCyanContainer.copy(alpha = 0.35f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, RayCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = RayCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${done.analysis.baseInputType} • ${done.analysis.detectedSubject}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Preset gaya, pencahayaan & prompt dioptimalkan otomatis.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }

    // 1. Gaya Render Section
    SectionHeader(icon = Icons.Rounded.Camera, title = "Gaya Render Fotorealistis")
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(end = 8.dp)
    ) {
        items(RenderStyle.entries, key = { it.id }) { style ->
            val selected = style == uiState.selectedStyle
            Surface(
                color = if (selected) AmberContainer.copy(alpha = 0.7f) else StudioSurface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) AmberGlow else StudioBorder
                ),
                modifier = Modifier
                    .width(146.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .clickable { onSelectStyle(style) }
                    .minimumInteractiveComponentSize()
                    .testTag("style_card_${style.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = style.icon(),
                            contentDescription = null,
                            tint = if (selected) AmberGlow else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Dipilih",
                                tint = AmberGlow,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) OnAmberContainer else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = style.shortHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // 2. Pencahayaan & Material
    Surface(
        color = StudioSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(icon = Icons.Rounded.WbSunny, title = "Pencahayaan Studio")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LightingPreset.entries, key = { it.id }) { lighting ->
                    val selected = lighting == uiState.selectedLighting
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLighting(lighting) },
                        label = { Text(lighting.label, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberContainer,
                            selectedLabelColor = OnAmberContainer
                        ),
                        modifier = Modifier.testTag("lighting_chip_${lighting.id}")
                    )
                }
            }

            SectionHeader(icon = Icons.Rounded.Palette, title = "Material & Tekstur PBR")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MaterialPreset.entries, key = { it.id }) { material ->
                    val selected = material == uiState.selectedMaterial
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMaterial(material) },
                        label = { Text(material.label, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RayCyanContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("material_chip_${material.id}")
                    )
                }
            }

            // Custom Prompt Input
            OutlinedTextField(
                value = uiState.customPrompt,
                onValueChange = onCustomPromptChange,
                label = { Text("Detail Arahan Tambahan (Opsional)") },
                placeholder = {
                    Text(
                        "Contoh: lantai kayu ek hangat, tanaman tropis, pantulan air kolam jernih",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RayCyan,
                    unfocusedBorderColor = StudioBorder,
                    focusedContainerColor = StudioSurfaceVariant.copy(alpha = 0.5f),
                    unfocusedContainerColor = StudioSurfaceVariant.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_prompt_input")
            )
        }
    }

    // 3. Engine AI Cloud & Output Specs
    Surface(
        color = StudioSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionHeader(icon = Icons.Rounded.Tune, title = "Engine AI Cloud & Output")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RenderModelTier.entries.forEach { tier ->
                    val selected = tier == uiState.selectedModelTier
                    Surface(
                        color = if (selected) StudioSurfaceElevated else StudioSurfaceVariant.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) AmberGlow else StudioBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onSelectModelTier(tier) }
                            .minimumInteractiveComponentSize()
                            .testTag("tier_card_${tier.id}")
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (tier == RenderModelTier.EFFICIENT) {
                                        Icons.Rounded.Bolt
                                    } else {
                                        Icons.Rounded.Diamond
                                    },
                                    contentDescription = null,
                                    tint = if (selected) AmberGlow else RayCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tier.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tier.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Aspect ratio & resolution row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Rasio & Resolusi",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ResolutionOption.entries.forEach { res ->
                        val selected = res == uiState.selectedResolution
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectResolution(res) },
                            label = { Text(res.id, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberContainer,
                                selectedLabelColor = OnAmberContainer
                            ),
                            modifier = Modifier.testTag("resolution_chip_${res.id}")
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AspectRatioOption.entries, key = { it.id }) { ratio ->
                    val selected = ratio == uiState.selectedAspectRatio
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectAspectRatio(ratio) },
                        label = { Text(ratio.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("aspect_ratio_chip_${ratio.id}")
                    )
                }
            }
        }
    }

    // 4. Primary Cloud Render Action CTA
    Button(
        onClick = onStartRender,
        enabled = !isRendering && uiState.baseBitmap != null,
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = OnAmberGlow,
            disabledContainerColor = StudioSurfaceVariant,
            disabledContentColor = TextSecondary
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                brush = if (!isRendering && uiState.baseBitmap != null) {
                    Brush.horizontalGradient(
                        colors = listOf(AmberGlow, Color(0xFFFB923C))
                    )
                } else {
                    Brush.horizontalGradient(
                        colors = listOf(StudioSurfaceVariant, StudioSurfaceVariant)
                    )
                }
            )
            .testTag("start_render_button")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isRendering) {
                    stringResource(R.string.rendering_in_progress)
                } else {
                    stringResource(R.string.render_action_button)
                },
                style = MaterialTheme.typography.titleMedium
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(StudioEmerald)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Didukung Cloud AI (${uiState.selectedModelTier.modelName}) • Terenkripsi",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AmberGlow,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun RenderStyle.icon(): ImageVector = when (this) {
    RenderStyle.STUDIO_PHOTOREAL -> Icons.Rounded.Camera
    RenderStyle.ARCHVIZ_EXTERIOR -> Icons.Rounded.Apartment
    RenderStyle.LUXURY_INTERIOR -> Icons.Rounded.Chair
    RenderStyle.CINEMATIC_DRAMATIC -> Icons.Rounded.MovieFilter
    RenderStyle.COMMERCIAL_PRODUCT -> Icons.Rounded.Headphones
}
