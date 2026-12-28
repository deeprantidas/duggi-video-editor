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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EditorFontOption
import com.example.model.EditorUiState
import com.example.model.LyricAnimationStyle
import com.example.model.LyricLine
import com.example.model.LyricsBackgroundMode
import com.example.model.LyricsDecodeUiState
import com.example.model.LyricsGradientPreset
import com.example.model.LyricsLanguageOption
import com.example.model.LyricsVideoSettings
import com.example.model.VisualizerStyle
import com.example.model.formatTimecode
import com.example.model.toColors
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.CoralPulseSoft
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage

@Composable
fun LyricsVideoToolPanel(
    state: EditorUiState,
    onSelectLanguage: (LyricsLanguageOption) -> Unit,
    onAutoDecodeLyrics: () -> Unit,
    onImportLyricsFile: () -> Unit,
    onPasteRawLyrics: (String) -> Unit,
    onStartTapSync: () -> Unit,
    onTapSyncLine: () -> Unit,
    onStopTapSync: () -> Unit,
    onUpdateLineText: (String, String) -> Unit,
    onSplitLine: (String) -> Unit,
    onDeleteLine: (String) -> Unit,
    onClearLyrics: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onSelectStyle: (LyricAnimationStyle) -> Unit,
    onSelectFont: (EditorFontOption) -> Unit,
    onTextColor: (Long) -> Unit,
    onHighlightColor: (Long) -> Unit,
    onToggleOutline: () -> Unit,
    onToggleShadow: () -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onYNormChange: (Float) -> Unit,
    onSelectVisualizer: (VisualizerStyle) -> Unit,
    onSelectBgMode: (LyricsBackgroundMode) -> Unit,
    onSelectGradient: (LyricsGradientPreset) -> Unit,
    onPickBgPhoto: () -> Unit,
    onBgBlurChange: (Float) -> Unit,
    onBgDimmerChange: (Float) -> Unit,
    onToggleExport: () -> Unit,
) {
    val cfg = state.lyricsVideo
    val decode = state.lyricsDecodeState
    var showPasteDialog by remember { mutableStateOf(false) }
    var editingLine by remember { mutableStateOf<LyricLine?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. Auto Decode Lyrics + Language Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onAutoDecodeLyrics,
                enabled = decode !is LyricsDecodeUiState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = VioletCollage, contentColor = InkPrimary),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("auto_decode_lyrics_button"),
            ) {
                if (decode is LyricsDecodeUiState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = InkPrimary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Decoding...", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                } else {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Auto Decode Lyrics", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            }
            LyricsLanguageOption.entries.forEach { lang ->
                val selected = cfg.language == lang
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLanguage(lang) },
                    label = { Text(lang.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletCollage.copy(alpha = 0.25f),
                        selectedLabelColor = VioletCollage,
                    ),
                    modifier = Modifier.testTag("lyrics_lang_${lang.name.lowercase()}"),
                )
            }
        }

        // Decode status / error banner
        when (decode) {
            is LyricsDecodeUiState.Loading -> Text(
                text = decode.status,
                style = MaterialTheme.typography.labelSmall,
                color = VioletCollage,
            )
            is LyricsDecodeUiState.Success -> Text(
                text = "✓ ${decode.lineCount} lines ready (${decode.sourceLabel})",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldReady,
            )
            is LyricsDecodeUiState.Error -> Surface(
                shape = RoundedCornerShape(8.dp),
                color = CoralPulseSoft,
                border = BorderStroke(1.dp, CoralPulse.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = decode.message,
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralPulse,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
            LyricsDecodeUiState.Idle -> Unit
        }

        // 2. Local Offline Fallbacks: Paste Raw, Import .lrc/.srt, Tap-to-Sync
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { showPasteDialog = true },
                border = BorderStroke(1.dp, ElectricCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("paste_lyrics_button"),
            ) {
                Icon(Icons.Filled.Lyrics, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Paste Lyrics", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = onImportLyricsFile,
                border = BorderStroke(1.dp, AmberOverlay),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.testTag("import_lrc_srt_button"),
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, tint = AmberOverlay, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import .lrc / .srt", color = AmberOverlay, style = MaterialTheme.typography.labelSmall)
            }
            if (cfg.lines.isNotEmpty()) {
                OutlinedButton(
                    onClick = if (state.tapSyncActive) onStopTapSync else onStartTapSync,
                    border = BorderStroke(1.dp, if (state.tapSyncActive) CoralPulse else EmeraldReady),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("tap_sync_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (state.tapSyncActive) Icons.Filled.Stop else Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = if (state.tapSyncActive) CoralPulse else EmeraldReady,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (state.tapSyncActive) "Stop Sync" else "Tap to Sync",
                        color = if (state.tapSyncActive) CoralPulse else EmeraldReady,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        // Active Tap-to-Sync Pad
        if (state.tapSyncActive && cfg.lines.isNotEmpty()) {
            val nextIdx = state.tapSyncIndex.coerceIn(0, cfg.lines.lastIndex)
            val nextLine = cfg.lines[nextIdx]
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldReady.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, EmeraldReady),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Line ${nextIdx + 1}/${cfg.lines.size} • Space or Tap:",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldReady,
                        )
                        Text(
                            text = nextLine.text,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onTapSyncLine,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldReady, contentColor = InkOnAccent),
                        modifier = Modifier.testTag("tap_sync_lock_button"),
                    ) {
                        Text("TAP", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
                    }
                }
            }
        }

        // 3. Animation Styles (5 Canvas Templates)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Style:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = InkSecondary)
            LyricAnimationStyle.entries.forEach { st ->
                val selected = cfg.style == st
                FilterChip(
                    selected = selected,
                    onClick = { onSelectStyle(st) },
                    label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyanSoft,
                        selectedLabelColor = ElectricCyan,
                    ),
                    modifier = Modifier.testTag("lyric_style_${st.name.lowercase()}"),
                )
            }
        }

        // 4. Font Family Picker (Noto Sans Bengali, Hind Siliguri, Baloo Da 2, Poppins, Playfair, Pacifico...)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Font:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = InkSecondary)
            LyricsVideoSettings.recommendedFonts.forEach { font ->
                val selected = cfg.font == font
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFont(font) },
                    label = {
                        Text(
                            text = font.displayName,
                            fontFamily = font.composeFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberOverlay.copy(alpha = 0.22f),
                        selectedLabelColor = AmberOverlay,
                    ),
                    modifier = Modifier.testTag("lyric_font_${font.name.lowercase()}"),
                )
            }
        }

        // 5. Text & Highlight Colors + Outline/Shadow + Export toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Text:", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            LyricsVideoSettings.textSwatches.forEach { argb ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (cfg.textColorArgb == argb) 2.dp else 1.dp, if (cfg.textColorArgb == argb) ElectricCyan else StudioOutline, CircleShape)
                        .clickable { onTextColor(argb) },
                )
            }
            Text("Glow:", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            LyricsVideoSettings.highlightSwatches.forEach { argb ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(if (cfg.highlightColorArgb == argb) 2.dp else 1.dp, if (cfg.highlightColorArgb == argb) Color.White else StudioOutline, CircleShape)
                        .clickable { onHighlightColor(argb) },
                )
            }
            FilterChip(
                selected = cfg.showOutline,
                onClick = onToggleOutline,
                label = { Text("Outline", style = MaterialTheme.typography.labelSmall) },
            )
            FilterChip(
                selected = cfg.showShadow,
                onClick = onToggleShadow,
                label = { Text("Shadow", style = MaterialTheme.typography.labelSmall) },
            )
        }

        // Font size & Vertical position sliders
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Size ${cfg.fontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Slider(
                    value = cfg.fontSizeSp,
                    onValueChange = onFontSizeChange,
                    valueRange = 16f..38f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                    modifier = Modifier.height(22.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Position ${(cfg.yNorm * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Slider(
                    value = cfg.yNorm,
                    onValueChange = onYNormChange,
                    valueRange = 0.16f..0.84f,
                    colors = SliderDefaults.colors(thumbColor = VioletCollage, activeTrackColor = VioletCollage),
                    modifier = Modifier.height(22.dp),
                )
            }
        }

        // 6. Audio Visualizer Overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(16.dp))
            Text("Visualizer:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EmeraldReady)
            VisualizerStyle.entries.forEach { vis ->
                FilterChip(
                    selected = cfg.visualizerStyle == vis,
                    onClick = { onSelectVisualizer(vis) },
                    label = { Text(vis.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldReady.copy(alpha = 0.22f),
                        selectedLabelColor = EmeraldReady,
                    ),
                    modifier = Modifier.testTag("visualizer_${vis.name.lowercase()}"),
                )
            }
        }

        // 7. Music Video Background & Dimmer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("BG:", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = InkSecondary)
            LyricsBackgroundMode.entries.forEach { mode ->
                FilterChip(
                    selected = cfg.bgMode == mode,
                    onClick = { onSelectBgMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("lyrics_bg_${mode.name.lowercase()}"),
                )
            }
            if (cfg.bgMode == LyricsBackgroundMode.BLURRED_PHOTO) {
                OutlinedButton(
                    onClick = onPickBgPhoto,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("pick_lyrics_bg_photo"),
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Photo", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (cfg.bgMode == LyricsBackgroundMode.GRADIENT) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LyricsGradientPreset.entries.forEach { gp ->
                    val active = cfg.gradientPreset == gp
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.horizontalGradient(gp.toColors()))
                            .border(if (active) 2.dp else 1.dp, if (active) ElectricCyan else StudioOutline, RoundedCornerShape(8.dp))
                            .clickable { onSelectGradient(gp) }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(gp.label, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Dimmer ${(cfg.bgDimmer * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                Slider(
                    value = cfg.bgDimmer,
                    onValueChange = onBgDimmerChange,
                    valueRange = 0f..0.85f,
                    colors = SliderDefaults.colors(thumbColor = AmberOverlay, activeTrackColor = AmberOverlay),
                    modifier = Modifier.height(22.dp),
                )
            }
            if (cfg.bgMode == LyricsBackgroundMode.BLURRED_PHOTO) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Blur ${cfg.bgBlurDp.toInt()}dp", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Slider(
                        value = cfg.bgBlurDp,
                        onValueChange = onBgBlurChange,
                        valueRange = 0f..28f,
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                        modifier = Modifier.height(22.dp),
                    )
                }
            } else {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("In Export", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Switch(
                        checked = cfg.enabledInExport,
                        onCheckedChange = { onToggleExport() },
                        colors = SwitchDefaults.colors(checkedThumbColor = InkOnAccent, checkedTrackColor = EmeraldReady),
                    )
                }
            }
        }

        // 8. Editable Line-by-Line List
        if (cfg.lines.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Synced Lines (${cfg.lines.size})",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkSecondary,
                )
                TextButton(onClick = onClearLyrics) {
                    Text("Clear All", style = MaterialTheme.typography.labelSmall, color = CoralPulse)
                }
            }
            cfg.lines.forEach { line ->
                val isCurrent = state.playheadMs in line.startMs..line.endMs
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrent) VioletCollage.copy(alpha = 0.22f) else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (isCurrent) VioletCollage else StudioOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSeekToMs(line.startMs) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${formatTimecode(line.startMs)} – ${formatTimecode(line.endMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) ElectricCyan else InkSecondary,
                            )
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                fontFamily = cfg.font.composeFontFamily,
                                color = InkPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { editingLine = line }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit line", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onSplitLine(line.id) }) {
                            Icon(Icons.Filled.CallSplit, contentDescription = "Split line", tint = AmberOverlay, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { onDeleteLine(line.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete line", tint = CoralPulse, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        var raw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            containerColor = StudioSurfaceElevated,
            title = { Text("Paste Lyrics (or .lrc / .srt)", color = InkPrimary) },
            text = {
                OutlinedTextField(
                    value = raw,
                    onValueChange = { raw = it },
                    placeholder = { Text("One lyric line per row, or paste [00:05.00] LRC / SRT timestamps...") },
                    minLines = 5,
                    maxLines = 10,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("paste_lyrics_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPasteRawLyrics(raw)
                        showPasteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = InkOnAccent),
                    modifier = Modifier.testTag("confirm_paste_lyrics_button"),
                ) {
                    Text("Import & Sync")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            },
        )
    }

    editingLine?.let { line ->
        var text by remember(line.id) { mutableStateOf(line.text) }
        AlertDialog(
            onDismissRequest = { editingLine = null },
            containerColor = StudioSurfaceElevated,
            title = { Text("Edit Lyric Line", color = InkPrimary) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(120) },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateLineText(line.id, text)
                        editingLine = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = InkOnAccent),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLine = null }) {
                    Text("Cancel", color = InkSecondary)
                }
            },
        )
    }
}
