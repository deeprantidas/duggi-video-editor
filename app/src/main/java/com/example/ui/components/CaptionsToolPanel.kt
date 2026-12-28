package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StudioCatalog
import com.example.model.CaptionLanguageOption
import com.example.model.CaptionSettings
import com.example.model.CaptionStylePreset
import com.example.model.CaptionUiState
import com.example.model.CaptionWord
import com.example.model.EditorFontOption
import com.example.model.formatTimecode
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated

@Composable
fun CaptionsToolPanel(
    captions: CaptionSettings,
    uiState: CaptionUiState,
    playheadMs: Long,
    hasDeviceAudioOrVideo: Boolean,
    onSelectLanguage: (CaptionLanguageOption) -> Unit,
    onGenerate: (String) -> Unit,
    onSelectStyle: (CaptionStylePreset) -> Unit,
    onSelectFont: (EditorFontOption) -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onYNormChange: (Float) -> Unit,
    onHighlightColorChange: (Long) -> Unit,
    onToggleExport: () -> Unit,
    onUpdateWord: (String, String) -> Unit,
    onDeleteWord: (String) -> Unit,
    onClearCaptions: () -> Unit,
    onSeekToWord: (Long) -> Unit,
) {
    var scriptInput by remember { mutableStateOf("") }
    var editingWord by remember { mutableStateOf<CaptionWord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Language & Gemini Generate Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CaptionLanguageOption.entries.forEach { lang ->
                val selected = captions.language == lang
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguage(lang) },
                    label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyanSoft,
                        selectedLabelColor = ElectricCyan,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = ElectricCyan,
                    ),
                    modifier = Modifier.testTag("caption_lang_${lang.name}"),
                )
            }
        }

        // Script / Context Input + Generate Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = scriptInput,
                onValueChange = { scriptInput = it.take(300) },
                placeholder = {
                    Text(
                        text = if (hasDeviceAudioOrVideo) "Optional context/spelling hint..." else "Type script or leave blank for AI...",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = StudioOutline,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                ),
                modifier = Modifier.weight(1f).testTag("caption_script_input"),
            )
            val isLoading = uiState is CaptionUiState.Loading
            Button(
                onClick = { onGenerate(scriptInput) },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = InkOnAccent),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.testTag("generate_captions_button"),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = InkOnAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isLoading) "Syncing..." else "Auto",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }

        // Real Status / Error Banner
        when (uiState) {
            is CaptionUiState.Loading -> {
                Text(
                    text = uiState.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
            }
            is CaptionUiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CoralPulse.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CoralPulse.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().testTag("caption_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = CoralPulse, modifier = Modifier.size(16.dp))
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            is CaptionUiState.Success -> {
                Text(
                    text = "Ready · ${uiState.wordCount} words (${uiState.sourceLabel})",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldReady,
                )
            }
            CaptionUiState.Idle -> Unit
        }

        // 4 Kinetic Style Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CaptionStylePreset.entries.forEach { preset ->
                val selected = captions.style == preset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectStyle(preset) },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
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
                    modifier = Modifier.testTag("caption_style_${preset.name}"),
                )
            }
        }

        // Font Picker (includes Bengali & Hindi!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorFontOption.entries.forEach { font ->
                val selected = captions.font == font
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) ElectricCyanSoft else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else StudioOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectFont(font) }
                        .testTag("caption_font_${font.name}"),
                ) {
                    Text(
                        text = font.displayName,
                        fontFamily = font.composeFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) ElectricCyan else InkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Highlight Color Swatches + Export Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudioCatalog.textColors.take(6).forEach { c ->
                    val selected = captions.highlightColorArgb == c
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ElectricCyan else StudioOutline,
                                shape = CircleShape,
                            )
                            .clickable { onHighlightColorChange(c) },
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("In Export", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Switch(
                    checked = captions.enabledInExport,
                    onCheckedChange = { onToggleExport() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = InkOnAccent,
                        checkedTrackColor = EmeraldReady,
                    ),
                    modifier = Modifier.testTag("caption_export_toggle"),
                )
            }
        }

        // Size & Vertical Position Sliders
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Size ${captions.fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Slider(
                    value = captions.fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 16f..38f,
                    colors = SliderDefaults.colors(thumbColor = AmberOverlay, activeTrackColor = AmberOverlay),
                    modifier = Modifier.height(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Y Pos ${(captions.yNorm * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Slider(
                    value = captions.yNorm,
                    onValueChange = onYNormChange,
                    valueRange = 0.16f..0.88f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                    modifier = Modifier.height(24.dp),
                )
            }
        }

        // Editable Transcribed Words Strip
        if (captions.words.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Filled.Subtitles, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Tap any word to fix typos (${captions.words.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                }
                TextButton(
                    onClick = onClearCaptions,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text("Clear", style = MaterialTheme.typography.labelSmall, color = CoralPulse)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                captions.words.forEach { word ->
                    val isActive = playheadMs in word.startMs..word.endMs
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isActive) Color(captions.highlightColorArgb).copy(alpha = 0.25f) else StudioSurfaceElevated,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isActive) Color(captions.highlightColorArgb) else StudioOutline,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSeekToWord(word.startMs)
                                editingWord = word
                            }
                            .testTag("caption_word_chip_${word.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(
                                    text = word.text,
                                    fontFamily = captions.font.composeFontFamily,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isActive) Color(captions.highlightColorArgb) else InkPrimary,
                                )
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit word",
                                    tint = InkTertiary,
                                    modifier = Modifier.size(10.dp),
                                )
                            }
                            Text(
                                text = formatTimecode(word.startMs),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = InkTertiary,
                            )
                        }
                    }
                }
            }
        }
    }

    editingWord?.let { target ->
        var value by remember(target.id) { mutableStateOf(target.text) }
        AlertDialog(
            onDismissRequest = { editingWord = null },
            containerColor = StudioSurfaceElevated,
            title = {
                Text(
                    text = "Edit Word (${formatTimecode(target.startMs)})",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                )
            },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.take(32) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_caption_word_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateWord(target.id, value)
                        editingWord = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = InkOnAccent),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onDeleteWord(target.id)
                            editingWord = null
                        },
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = CoralPulse, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", color = CoralPulse)
                    }
                    TextButton(onClick = { editingWord = null }) {
                        Text("Cancel", color = InkSecondary)
                    }
                }
            },
        )
    }
}

/**
 * Live word-by-word kinetic caption renderer drawn over the preview canvas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KineticCaptionOverlay(
    captions: CaptionSettings,
    playheadMs: Long,
    modifier: Modifier = Modifier,
) {
    val chunk = captions.visibleChunkAt(playheadMs) ?: return
    val highlightColor = Color(captions.highlightColorArgb)
    val baseColor = Color(captions.baseColorArgb)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .testTag("kinetic_caption_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        val containerBg = when (captions.style) {
            CaptionStylePreset.MINIMAL_CLEAN -> Color.Black.copy(alpha = 0.52f)
            CaptionStylePreset.KARAOKE_HIGHLIGHT -> Color.Black.copy(alpha = 0.38f)
            CaptionStylePreset.BOLD_VIRAL_POP, CaptionStylePreset.NEON_GLOW -> Color.Transparent
        }
        FlowRow(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(containerBg)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            chunk.words.forEach { word ->
                val isActive = word.id == chunk.activeWordId
                val targetScale = when {
                    !isActive -> 1f
                    captions.style == CaptionStylePreset.BOLD_VIRAL_POP -> 1.24f
                    captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT -> 1.08f
                    captions.style == CaptionStylePreset.NEON_GLOW -> 1.15f
                    else -> 1.03f
                }
                val animScale by animateFloatAsState(
                    targetValue = targetScale,
                    animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f),
                    label = "wordScale",
                )
                val wordBg = if (isActive && captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT) {
                    highlightColor
                } else Color.Transparent

                val textColor = when {
                    isActive && captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT -> ObsidianBase
                    isActive -> highlightColor
                    else -> baseColor
                }

                val shadow = when {
                    isActive && captions.style == CaptionStylePreset.NEON_GLOW -> Shadow(
                        color = highlightColor,
                        offset = Offset.Zero,
                        blurRadius = 22f,
                    )
                    captions.style == CaptionStylePreset.BOLD_VIRAL_POP -> Shadow(
                        color = Color.Black,
                        offset = Offset(2f, 3f),
                        blurRadius = 6f,
                    )
                    else -> Shadow(
                        color = Color.Black.copy(alpha = 0.85f),
                        offset = Offset(1f, 2f),
                        blurRadius = 4f,
                    )
                }

                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = animScale
                            scaleY = animScale
                        }
                        .clip(RoundedCornerShape(6.dp))
                        .background(wordBg)
                        .padding(
                            horizontal = if (isActive && captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT) 6.dp else 1.dp,
                            vertical = if (isActive && captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT) 2.dp else 0.dp,
                        ),
                ) {
                    Text(
                        text = if (captions.style == CaptionStylePreset.BOLD_VIRAL_POP) word.text.uppercase() else word.text,
                        fontFamily = captions.font.composeFontFamily,
                        fontSize = captions.fontSizeSp.sp,
                        fontWeight = if (isActive || captions.style == CaptionStylePreset.BOLD_VIRAL_POP) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = textColor,
                        textDecoration = if (isActive && captions.style == CaptionStylePreset.MINIMAL_CLEAN) TextDecoration.Underline else TextDecoration.None,
                        style = MaterialTheme.typography.titleLarge.copy(shadow = shadow),
                    )
                }
            }
        }
    }
}
