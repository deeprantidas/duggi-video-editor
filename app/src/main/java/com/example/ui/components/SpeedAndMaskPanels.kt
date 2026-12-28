package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.NotInterested
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EditorUiState
import com.example.model.KeyframeEasing
import com.example.model.MaskSettings
import com.example.model.MaskShape
import com.example.model.SpeedCurvePreset
import com.example.model.SpeedSettings
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage

@Composable
fun SpeedRampToolPanel(
    state: EditorUiState,
    onSelectPreset: (SpeedCurvePreset) -> Unit,
    onFlatSpeedChange: (Float) -> Unit,
    onEasingChange: (KeyframeEasing) -> Unit,
    onOpacityChange: (Float) -> Unit,
) {
    val clip = state.selectedClip
    val speed = clip?.speed ?: SpeedSettings()
    val clipLocalMs = if (clip != null) state.selectedLocalTimeMs else 0L
    val progressNorm = if (clip != null && clip.durationMs > 0L) {
        (clipLocalMs.toFloat() / clip.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val currentSpeed = speed.speedAt(progressNorm)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 186.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Preset Chips: Normal, Montage, Hero, Bullet, Jump Cut
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SpeedCurvePreset.entries.forEach { preset ->
                val active = speed.preset == preset
                FilterChip(
                    selected = active,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldReady.copy(alpha = 0.22f),
                        selectedLabelColor = EmeraldReady,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = StudioOutline,
                        selectedBorderColor = EmeraldReady,
                    ),
                    modifier = Modifier.testTag("speed_preset_${preset.name}"),
                )
            }
        }

        // Live Velocity Curve Graph
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, StudioOutline),
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val steps = 40
                    val maxSpeed = 4.0f
                    fun yForSpeed(v: Float): Float =
                        size.height * (1f - ((v - 0.1f) / (maxSpeed - 0.1f)).coerceIn(0f, 1f))

                    // 1.0x reference line
                    val refY = yForSpeed(1f)
                    drawLine(
                        color = InkSecondary.copy(alpha = 0.3f),
                        start = Offset(0f, refY),
                        end = Offset(size.width, refY),
                        strokeWidth = 1.dp.toPx(),
                    )

                    val curvePath = Path()
                    val fillPath = Path()
                    for (i in 0..steps) {
                        val p = i.toFloat() / steps.toFloat()
                        val x = p * size.width
                        val y = yForSpeed(speed.speedAt(p))
                        if (i == 0) {
                            curvePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            curvePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(size.width, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(EmeraldReady.copy(alpha = 0.36f), Color.Transparent),
                        ),
                    )
                    drawPath(
                        path = curvePath,
                        color = EmeraldReady,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                    )

                    // Live playhead dot traveling along velocity curve
                    val px = progressNorm * size.width
                    val py = yForSpeed(currentSpeed)
                    drawCircle(color = ElectricCyan, radius = 5.5.dp.toPx(), center = Offset(px, py))
                    drawCircle(color = InkOnAccent, radius = 2.5.dp.toPx(), center = Offset(px, py))
                }
                Text(
                    text = "${"%.2f".format(currentSpeed)}x",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan,
                    modifier = Modifier.align(Alignment.TopEnd),
                )
                Text(
                    text = speed.preset.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    modifier = Modifier.align(Alignment.BottomStart),
                )
            }
        }

        // Flat Speed Slider (0.25x .. 4.0x)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Flat Speed", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Text(
                        "${"%.2f".format(if (speed.preset == SpeedCurvePreset.NORMAL) speed.flatSpeed else speed.averageSpeed())}x",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldReady,
                    )
                }
                Slider(
                    value = speed.flatSpeed,
                    onValueChange = onFlatSpeedChange,
                    valueRange = 0.25f..4.0f,
                    colors = SliderDefaults.colors(thumbColor = EmeraldReady, activeTrackColor = EmeraldReady),
                    modifier = Modifier.height(22.dp).testTag("flat_speed_slider"),
                )
            }
            OutlinedButton(
                onClick = { onFlatSpeedChange(1.0f) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                modifier = Modifier.height(30.dp),
            ) {
                Text("1x", style = MaterialTheme.typography.labelSmall)
            }
        }

        // Keyframe Easing & Opacity Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.selectedKeyframes.isNotEmpty()) {
                KeyframeEasing.entries.forEach { easing ->
                    val active = state.activeSpeedEasing == easing
                    FilterChip(
                        selected = active,
                        onClick = { onEasingChange(easing) },
                        label = { Text(easing.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberOverlay.copy(alpha = 0.22f),
                            selectedLabelColor = AmberOverlay,
                        ),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Opacity", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    Text("${(state.activeSelectedOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = AmberOverlay)
                }
                Slider(
                    value = state.activeSelectedOpacity,
                    onValueChange = onOpacityChange,
                    valueRange = 0.05f..1f,
                    colors = SliderDefaults.colors(thumbColor = AmberOverlay, activeTrackColor = AmberOverlay),
                    modifier = Modifier.height(22.dp),
                )
            }
        }
    }
}

@Composable
fun MaskToolPanel(
    mask: MaskSettings,
    targetLabel: String,
    onSelectShape: (MaskShape) -> Unit,
    onUpdateMask: (Boolean, (MaskSettings) -> MaskSettings) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 186.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Shape selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MaskShape.entries.forEach { shape ->
                val selected = mask.shape == shape
                val icon = when (shape) {
                    MaskShape.NONE -> Icons.Filled.NotInterested
                    MaskShape.LINEAR -> Icons.Filled.LinearScale
                    MaskShape.CIRCLE -> Icons.Filled.Circle
                    MaskShape.RECTANGLE -> Icons.Filled.CheckBoxOutlineBlank
                    MaskShape.HEART -> Icons.Filled.Favorite
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) ElectricCyanSoft else StudioSurfaceElevated,
                    border = BorderStroke(1.5.dp, if (selected) ElectricCyan else StudioOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .width(66.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectShape(shape) }
                        .testTag("mask_shape_${shape.name}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = shape.label,
                            tint = if (selected) ElectricCyan else InkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = shape.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) ElectricCyan else InkPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (mask.isActive) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Feather", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        Text("${(mask.feather * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = VioletCollage)
                    }
                    Slider(
                        value = mask.feather,
                        onValueChange = { v -> onUpdateMask(false) { it.copy(feather = v) } },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = VioletCollage, activeTrackColor = VioletCollage),
                        modifier = Modifier.height(22.dp).testTag("mask_feather_slider"),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Size", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        Text("${(mask.size * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                    Slider(
                        value = mask.size,
                        onValueChange = { v -> onUpdateMask(false) { it.copy(size = v) } },
                        valueRange = 0.18f..1.45f,
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                        modifier = Modifier.height(22.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rotate", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                        Text("${mask.rotationDeg.toInt()}°", style = MaterialTheme.typography.labelSmall, color = CoralPulse)
                    }
                    Slider(
                        value = mask.rotationDeg,
                        onValueChange = { v -> onUpdateMask(false) { it.copy(rotationDeg = v) } },
                        valueRange = -180f..180f,
                        colors = SliderDefaults.colors(thumbColor = CoralPulse, activeTrackColor = CoralPulse),
                        modifier = Modifier.height(22.dp),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Invert", style = MaterialTheme.typography.labelSmall, color = InkPrimary)
                    Switch(
                        checked = mask.invert,
                        onCheckedChange = { inv -> onUpdateMask(true) { it.copy(invert = inv) } },
                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan, checkedThumbColor = InkOnAccent),
                    )
                }
            }
        } else {
            Text(
                text = "Target: $targetLabel · Select a shape mask above, then drag handles on preview.",
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
            )
        }
    }
}
