package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StickerAsset
import com.example.data.StudioCatalog
import com.example.model.ColorWheelValue
import com.example.model.DesignerTextStylePreset
import com.example.model.EditorFontOption
import com.example.model.EditorUiState
import com.example.model.EffectAdjustments
import com.example.model.FontStudioGroup
import com.example.model.containsBengali
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontSynthesis
import com.example.model.FilterPreset
import com.example.model.OverlayItem
import com.example.model.OverlayTextAlign
import com.example.model.StickerCategory
import com.example.model.TextEntranceAnimation
import com.example.model.formatTimecode
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage

@Composable
fun RichEffectsToolPanel(
    state: EditorUiState,
    onSelectFilter: (FilterPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onUpdateEffects: ((EffectAdjustments) -> EffectAdjustments) -> Unit,
    onToggleAnimated: ((EffectAdjustments) -> EffectAdjustments) -> Unit,
    onResetEffects: () -> Unit,
    onUpdateLift: (ColorWheelValue, Boolean) -> Unit,
    onUpdateGamma: (ColorWheelValue, Boolean) -> Unit,
    onUpdateGain: (ColorWheelValue, Boolean) -> Unit,
    onResetWheels: () -> Unit,
    onSelectLut: (String?) -> Unit,
    onLutIntensityChange: (Float) -> Unit,
    onImportCubeLut: () -> Unit,
    onDeleteCustomLut: (String) -> Unit,
    onToggleCompare: () -> Unit,
    isHoldComparing: Boolean = false,
    onHoldCompareChange: (Boolean) -> Unit = {},
    initialProColorMode: Boolean = false,
) {
    val fx = state.effects
    var proColorMode by remember(initialProColorMode) { mutableStateOf(initialProColorMode) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 232.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Sub-mode switch: Basic FX vs Pro Color Grading (3-Way Wheels & .cube LUTs)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EffectsSubTabPill(
                label = "Basic FX",
                selected = !proColorMode,
                onClick = { proColorMode = false },
                testTag = "effects_subtab_basic",
                modifier = Modifier.weight(1f),
            )
            EffectsSubTabPill(
                label = "Pro Color Grading",
                selected = proColorMode,
                onClick = { proColorMode = true },
                testTag = "effects_subtab_pro_color",
                modifier = Modifier.weight(1f),
            )
        }

        if (proColorMode) {
            ProColorGradingPanel(
                grading = state.colorGrading,
                savedLuts = state.savedLuts,
                onUpdateLift = onUpdateLift,
                onUpdateGamma = onUpdateGamma,
                onUpdateGain = onUpdateGain,
                onResetWheels = onResetWheels,
                onSelectLut = onSelectLut,
                onLutIntensityChange = onLutIntensityChange,
                onImportCubeLut = onImportCubeLut,
                onDeleteCustomLut = onDeleteCustomLut,
                onToggleCompare = onToggleCompare,
            )
            return@Column
        }

        // Row 1: Insta Filters live thumbnail strip + Intensity slider + Hold-to-Compare Eye
        InstaFiltersStrip(
            state = state,
            isHoldComparing = isHoldComparing,
            onSelectFilter = onSelectFilter,
            onIntensityChange = onIntensityChange,
            onHoldCompareChange = onHoldCompareChange,
            onResetEffects = onResetEffects,
        )

        // Row 2: Animated / Overlay Effect Toggles
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            EffectToggleChip(
                label = "Fade",
                active = fx.fadeEnabled,
                onClick = { onToggleAnimated { it.copy(fadeEnabled = !it.fadeEnabled) } },
                testTag = "effect_toggle_fade",
            )
            EffectToggleChip(
                label = "Zoom Pulse",
                active = fx.zoomPulseEnabled,
                onClick = { onToggleAnimated { it.copy(zoomPulseEnabled = !it.zoomPulseEnabled) } },
                testTag = "effect_toggle_zoom",
            )
            EffectToggleChip(
                label = "Glitch Tint",
                active = fx.glitchTintEnabled,
                onClick = { onToggleAnimated { it.copy(glitchTintEnabled = !it.glitchTintEnabled) } },
                testTag = "effect_toggle_glitch",
            )
            EffectToggleChip(
                label = "Shake",
                active = fx.shakeEnabled,
                onClick = { onToggleAnimated { it.copy(shakeEnabled = !it.shakeEnabled) } },
                testTag = "effect_toggle_shake",
            )
        }

        // Real-time sliders grid (2 columns per row)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EffectMiniSlider(
                label = "Brightness",
                valueText = "${(fx.brightness * 100).toInt()}",
                value = fx.brightness,
                range = -0.5f..0.5f,
                onChange = { v -> onUpdateEffects { it.copy(brightness = v) } },
                modifier = Modifier.weight(1f),
            )
            EffectMiniSlider(
                label = "Contrast",
                valueText = "${(fx.contrast * 100).toInt()}%",
                value = fx.contrast,
                range = 0.4f..1.8f,
                onChange = { v -> onUpdateEffects { it.copy(contrast = v) } },
                modifier = Modifier.weight(1f),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EffectMiniSlider(
                label = "Saturation",
                valueText = "${(fx.saturation * 100).toInt()}%",
                value = fx.saturation,
                range = 0f..2f,
                onChange = { v -> onUpdateEffects { it.copy(saturation = v) } },
                modifier = Modifier.weight(1f),
            )
            EffectMiniSlider(
                label = "Blur",
                valueText = "${fx.blurDp.toInt()}dp",
                value = fx.blurDp,
                range = 0f..14f,
                onChange = { v -> onUpdateEffects { it.copy(blurDp = v) } },
                accent = VioletCollage,
                modifier = Modifier.weight(1f),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EffectMiniSlider(
                label = "Vignette",
                valueText = "${(fx.vignette * 100).toInt()}%",
                value = fx.vignette,
                range = 0f..1f,
                onChange = { v -> onUpdateEffects { it.copy(vignette = v) } },
                accent = AmberOverlay,
                modifier = Modifier.weight(1f),
            )
            EffectMiniSlider(
                label = "Hue Rotate",
                valueText = "${fx.hueRotateDeg.toInt()}°",
                value = fx.hueRotateDeg,
                range = -180f..180f,
                onChange = { v -> onUpdateEffects { it.copy(hueRotateDeg = v) } },
                accent = CoralPulse,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun EffectsSubTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ElectricCyanSoft else StudioSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioOutline),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) ElectricCyan else InkSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EffectToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    FilterChip(
        selected = active,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = VioletCollage.copy(alpha = 0.25f),
            selectedLabelColor = VioletCollage,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = active,
            borderColor = StudioOutline,
            selectedBorderColor = VioletCollage,
        ),
        modifier = Modifier.testTag(testTag),
    )
}

@Composable
private fun EffectMiniSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    accent: Color = ElectricCyan,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold), color = accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier.height(22.dp),
        )
    }
}

@Composable
fun RichStickersToolPanel(
    selectedCategory: StickerCategory,
    selectedSticker: OverlayItem.StickerOverlay?,
    totalDurationMs: Long,
    onSelectCategory: (StickerCategory) -> Unit,
    onAddSticker: (StickerAsset) -> Unit,
    onUploadCustomSticker: () -> Unit,
    onScaleOverlay: (Float) -> Unit,
    onRotateOverlay: (Float) -> Unit,
    onTrimOverlay: (String, Long, Long) -> Unit,
) {
    val items = remember(selectedCategory) {
        StudioCatalog.stickers.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 178.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Upload Custom PNG/WebP + Categories
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onUploadCustomSticker,
                colors = ButtonDefaults.buttonColors(containerColor = AmberOverlay, contentColor = InkOnAccent),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(32.dp).testTag("upload_custom_sticker_button"),
            ) {
                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("PNG/WebP", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }

            StickerCategory.entries.forEach { cat ->
                val selected = cat == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberOverlay.copy(alpha = 0.22f),
                        selectedLabelColor = AmberOverlay,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = AmberOverlay,
                    ),
                    modifier = Modifier.testTag("sticker_cat_${cat.name}"),
                )
            }
        }

        // Sticker Grid Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items.forEach { asset ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, Color(asset.accentArgb).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAddSticker(asset) }
                        .testTag("sticker_${asset.id}"),
                ) {
                    if (asset.isBadgeStyle) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(asset.symbol, fontSize = 15.sp, color = Color(asset.accentArgb))
                            Text(
                                asset.caption,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(asset.accentArgb),
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(asset.symbol, fontSize = 24.sp, color = Color(asset.accentArgb))
                        }
                    }
                }
            }
        }

        // Live controls for selected sticker: Scale, Rotation, Duration window
        if (selectedSticker != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EffectMiniSlider(
                    label = "Size",
                    valueText = "${(selectedSticker.scale * 100).toInt()}%",
                    value = selectedSticker.scale,
                    range = 0.45f..3.0f,
                    onChange = onScaleOverlay,
                    accent = AmberOverlay,
                    modifier = Modifier.weight(1f),
                )
                EffectMiniSlider(
                    label = "Rotate",
                    valueText = "${selectedSticker.rotationDeg.toInt()}°",
                    value = selectedSticker.rotationDeg,
                    range = -180f..180f,
                    onChange = onRotateOverlay,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
            }
            OverlayDurationSlider(
                startMs = selectedSticker.startMs,
                endMs = selectedSticker.endMs,
                totalDurationMs = totalDurationMs,
                onRangeChange = { s, e -> onTrimOverlay(selectedSticker.id, s, e) },
            )
        }
    }
}

@Composable
fun RichTextToolPanel(
    selectedText: OverlayItem.TextOverlay?,
    totalDurationMs: Long,
    onAddNew: () -> Unit,
    onEditSelected: (OverlayItem.TextOverlay) -> Unit,
    onMutateText: (Boolean, (OverlayItem.TextOverlay) -> OverlayItem.TextOverlay) -> Unit,
    onScaleOverlay: (Float) -> Unit,
    onRotateOverlay: (Float) -> Unit,
    onTrimOverlay: (String, Long, Long) -> Unit,
) {
    var activeFontGroup by remember { mutableStateOf(FontStudioGroup.ALL) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 264.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Add / Edit Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onAddNew,
                colors = ButtonDefaults.buttonColors(containerColor = AmberOverlay, contentColor = InkOnAccent),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp).testTag("add_text_button"),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Text", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
            if (selectedText != null) {
                OutlinedButton(
                    onClick = { onEditSelected(selectedText) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).testTag("edit_selected_text_button"),
                ) {
                    Text(
                        text = "Edit \"${selectedText.text.take(12)}\"",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Text(
                    text = "Tap text on preview to customize",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                )
            }
        }

        if (selectedText != null) {
            val hasBengali = remember(selectedText.text) { containsBengali(selectedText.text) }

            // 1. One-Click "Designer Text Styles" Presets
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Designer Text Styles",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = InkSecondary,
                    )
                    if (hasBengali) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ElectricCyan.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "বাংলা safe · paired ${selectedText.font.preferredBengaliFallback.displayName}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold),
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DesignerTextStylePreset.entries.forEach { preset ->
                        val accent = Color(preset.accentHex)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioSurfaceElevated,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onMutateText(true) { preset.applyTo(it) } }
                                .testTag("designer_style_${preset.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .then(
                                        when (preset) {
                                            DesignerTextStylePreset.GOLD_CINEMATIC -> Modifier.background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0x33FFD54F), Color(0x11FF8F00)),
                                                ),
                                            )
                                            DesignerTextStylePreset.NEON_NIGHT -> Modifier.background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0x2800E5FF), Color(0x28FF2EE6)),
                                                ),
                                            )
                                            else -> Modifier
                                        },
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent),
                                )
                                Column {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = preset.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = accent,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Organized Font Category Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FontStudioGroup.entries.forEach { group ->
                    val isGroupSelected = activeFontGroup == group
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isGroupSelected) AmberOverlay.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (isGroupSelected) AmberOverlay else StudioOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeFontGroup = group }
                            .testTag("font_group_${group.name.lowercase()}"),
                    ) {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isGroupSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSynthesis = FontSynthesis.None,
                            ),
                            color = if (isGroupSelected) AmberOverlay else InkSecondary,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            maxLines = 1,
                        )
                    }
                }
            }

            // 3. On-Demand Filtered Font Picker Cards
            val filteredFonts = remember(activeFontGroup) {
                if (activeFontGroup == FontStudioGroup.ALL) {
                    EditorFontOption.entries
                } else {
                    EditorFontOption.entries.filter { it.group == activeFontGroup }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filteredFonts.forEach { fontOpt ->
                    val selected = selectedText.font == fontOpt
                    val family = remember(fontOpt) { fontOpt.composeFontFamily }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) AmberOverlay.copy(alpha = 0.22f) else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (selected) AmberOverlay else StudioOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onMutateText(true) { it.copy(font = fontOpt) } }
                            .testTag("font_${fontOpt.name}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = if (fontOpt.isBengaliFont) "বাংলা • Abc" else fontOpt.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = family,
                                    fontSize = 14.sp,
                                    letterSpacing = if (fontOpt.isBengaliFont) 0.sp else 0.1.sp,
                                    lineHeight = if (fontOpt.isBengaliFont) 21.sp else 17.sp,
                                    fontSynthesis = if (fontOpt.isBengaliFont) FontSynthesis.None else FontSynthesis.All,
                                ),
                                color = if (selected) AmberOverlay else InkPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = if (fontOpt.isBengaliFont) fontOpt.displayName else fontOpt.category,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = InkSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Font Size / Rotate sliders
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                EffectMiniSlider(
                    label = "Font Size",
                    valueText = "${selectedText.fontSizeSp.toInt()}sp",
                    value = selectedText.fontSizeSp,
                    range = 14f..48f,
                    onChange = { v -> onMutateText(false) { it.copy(fontSizeSp = v) } },
                    accent = AmberOverlay,
                    modifier = Modifier.weight(1f),
                )
                EffectMiniSlider(
                    label = "Rotate",
                    valueText = "${selectedText.rotationDeg.toInt()}°",
                    value = selectedText.rotationDeg,
                    range = -180f..180f,
                    onChange = onRotateOverlay,
                    accent = ElectricCyan,
                    modifier = Modifier.weight(1f),
                )
            }

            // Text Color swatches
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Color:", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                StudioCatalog.textColors.forEach { c ->
                    ColorDot(
                        argb = c,
                        selected = selectedText.colorArgb == c,
                        onClick = { onMutateText(true) { it.copy(colorArgb = c) } },
                    )
                }
            }

            // Background Highlight Box toggle + colors
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = selectedText.showBackground,
                    onClick = { onMutateText(true) { it.copy(showBackground = !it.showBackground) } },
                    label = { Text("Box", style = MaterialTheme.typography.labelSmall) },
                )
                if (selectedText.showBackground) {
                    StudioCatalog.textBgColors.forEach { c ->
                        ColorDot(
                            argb = c,
                            selected = selectedText.bgColorArgb == c,
                            onClick = { onMutateText(true) { it.copy(bgColorArgb = c) } },
                        )
                    }
                }
            }

            // Outline / Stroke toggle + color + Shadow toggle
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = selectedText.showOutline,
                    onClick = { onMutateText(true) { it.copy(showOutline = !it.showOutline) } },
                    label = { Text("Stroke", style = MaterialTheme.typography.labelSmall) },
                )
                if (selectedText.showOutline) {
                    StudioCatalog.outlineColors.forEach { c ->
                        ColorDot(
                            argb = c,
                            selected = selectedText.outlineColorArgb == c,
                            onClick = { onMutateText(true) { it.copy(outlineColorArgb = c) } },
                        )
                    }
                }
                FilterChip(
                    selected = selectedText.showShadow,
                    onClick = { onMutateText(true) { it.copy(showShadow = !it.showShadow) } },
                    label = { Text("Shadow", style = MaterialTheme.typography.labelSmall) },
                )
            }

            // Alignment + Entrance Animation
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OverlayTextAlign.entries.forEach { al ->
                    val active = selectedText.alignment == al
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) ElectricCyanSoft else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (active) ElectricCyan else StudioOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onMutateText(true) { it.copy(alignment = al) } },
                    ) {
                        Box(modifier = Modifier.padding(6.dp), contentAlignment = Alignment.Center) {
                            val icon = when (al) {
                                OverlayTextAlign.LEFT -> Icons.AutoMirrored.Filled.FormatAlignLeft
                                OverlayTextAlign.CENTER -> Icons.Filled.FormatAlignCenter
                                OverlayTextAlign.RIGHT -> Icons.AutoMirrored.Filled.FormatAlignRight
                            }
                            Icon(icon, contentDescription = al.label, tint = if (active) ElectricCyan else InkSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                TextEntranceAnimation.entries.forEach { anim ->
                    val active = selectedText.animation == anim
                    FilterChip(
                        selected = active,
                        onClick = { onMutateText(true) { it.copy(animation = anim) } },
                        label = { Text(anim.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("text_anim_${anim.name}"),
                    )
                }
            }

            // Scale + Duration window
            EffectMiniSlider(
                label = "Scale",
                valueText = "${(selectedText.scale * 100).toInt()}%",
                value = selectedText.scale,
                range = 0.45f..3.0f,
                onChange = onScaleOverlay,
                accent = AmberOverlay,
            )
            OverlayDurationSlider(
                startMs = selectedText.startMs,
                endMs = selectedText.endMs,
                totalDurationMs = totalDurationMs,
                onRangeChange = { s, e -> onTrimOverlay(selectedText.id, s, e) },
            )
        }
    }
}

@Composable
private fun ColorDot(
    argb: Long,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(22.dp)
            .clip(CircleShape)
            .background(Color(argb))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ElectricCyan else StudioOutline,
                shape = CircleShape,
            )
            .clickable { onClick() },
    )
}

@Composable
private fun OverlayDurationSlider(
    startMs: Long,
    endMs: Long,
    totalDurationMs: Long,
    onRangeChange: (Long, Long) -> Unit,
) {
    val maxF = totalDurationMs.coerceAtLeast(1000L).toFloat()
    val safeStart = startMs.coerceIn(0L, totalDurationMs - 400L).toFloat()
    val safeEnd = endMs.coerceIn(safeStart.toLong() + 400L, totalDurationMs).toFloat()
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Visible Duration", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Text(
                "${formatTimecode(startMs)} – ${formatTimecode(endMs)}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = AmberOverlay,
            )
        }
        RangeSlider(
            value = safeStart..safeEnd,
            onValueChange = { r ->
                onRangeChange(r.start.toLong(), r.endInclusive.toLong())
            },
            valueRange = 0f..maxF,
            colors = SliderDefaults.colors(
                thumbColor = AmberOverlay,
                activeTrackColor = AmberOverlay,
            ),
            modifier = Modifier.height(26.dp),
        )
    }
}
