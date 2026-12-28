package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorGradingState
import com.example.model.ColorWheelValue
import com.example.model.SavedLutPreset
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ProColorGradingPanel(
    grading: ColorGradingState,
    savedLuts: List<SavedLutPreset>,
    onUpdateLift: (ColorWheelValue, Boolean) -> Unit,
    onUpdateGamma: (ColorWheelValue, Boolean) -> Unit,
    onUpdateGain: (ColorWheelValue, Boolean) -> Unit,
    onResetWheels: () -> Unit,
    onSelectLut: (String?) -> Unit,
    onLutIntensityChange: (Float) -> Unit,
    onImportCubeLut: () -> Unit,
    onDeleteCustomLut: (String) -> Unit,
    onToggleCompare: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header actions: Compare toggle + Reset Wheels
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (grading.compareEnabled) ElectricCyan else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (grading.compareEnabled) ElectricCyan else StudioOutline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onToggleCompare() }
                        .testTag("color_compare_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Compare,
                            contentDescription = "Before and After compare",
                            tint = if (grading.compareEnabled) InkOnAccent else ElectricCyan,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (grading.compareEnabled) "Comparing" else "Compare",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (grading.compareEnabled) InkOnAccent else InkPrimary,
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onResetWheels,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                border = BorderStroke(1.dp, StudioOutline),
                modifier = Modifier
                    .height(34.dp)
                    .testTag("reset_color_wheels_button"),
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = "Reset wheels", modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Reset Wheels", style = MaterialTheme.typography.labelSmall)
            }
        }

        // 3-Way Interactive Color Wheels (Lift / Gamma / Gain)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InteractiveColorWheelCard(
                title = "Shadows",
                subtitle = "Lift",
                accent = VioletCollage,
                value = grading.lift,
                onChange = onUpdateLift,
                testTag = "color_wheel_lift",
                modifier = Modifier.weight(1f),
            )
            InteractiveColorWheelCard(
                title = "Midtones",
                subtitle = "Gamma",
                accent = ElectricCyan,
                value = grading.gamma,
                onChange = onUpdateGamma,
                testTag = "color_wheel_gamma",
                modifier = Modifier.weight(1f),
            )
            InteractiveColorWheelCard(
                title = "Highlights",
                subtitle = "Gain",
                accent = AmberOverlay,
                value = grading.gain,
                onChange = onUpdateGain,
                testTag = "color_wheel_gain",
                modifier = Modifier.weight(1f),
            )
        }

        // LUT Section Header + Import .cube button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "3D LUT Presets",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ElectricCyanSoft,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onImportCubeLut() }
                    .testTag("import_cube_lut_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Filled.FileUpload, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Import .cube LUT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan,
                    )
                }
            }
        }

        // LUT Swatch Carousel (None + 4 Built-in Cinematic + Imported Custom .cube LUTs)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LutPresetChip(
                name = "None",
                selected = grading.activeLutId == null,
                startColor = Color(0xFF3A4154),
                endColor = Color(0xFF1F2433),
                onClick = { onSelectLut(null) },
                onDelete = null,
                testTag = "lut_preset_none",
            )
            savedLuts.forEach { preset ->
                LutPresetChip(
                    name = preset.name,
                    selected = grading.activeLutId == preset.id,
                    startColor = Color(preset.accentStartArgb),
                    endColor = Color(preset.accentEndArgb),
                    onClick = { onSelectLut(preset.id) },
                    onDelete = if (!preset.isBuiltIn) ({ onDeleteCustomLut(preset.id) }) else null,
                    testTag = "lut_preset_${preset.id}",
                )
            }
        }

        // LUT Intensity slider
        if (grading.activeLutId != null) {
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "LUT Intensity",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                    Text(
                        text = "${(grading.lutIntensity * 100f).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan,
                    )
                }
                Slider(
                    value = grading.lutIntensity,
                    onValueChange = onLutIntensityChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = ElectricCyan,
                        activeTrackColor = ElectricCyan,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .testTag("lut_intensity_slider"),
                )
            }
        }
    }
}

@Composable
private fun InteractiveColorWheelCard(
    title: String,
    subtitle: String,
    accent: Color,
    value: ColorWheelValue,
    onChange: (ColorWheelValue, Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onChange)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianBase,
        border = BorderStroke(1.dp, if (!value.isNeutral) accent.copy(alpha = 0.6f) else StudioOutline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                )
                Text(
                    text = "($subtitle)",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = accent,
                    maxLines = 1,
                )
            }

            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                latestOnChange(latestValue.copy(dx = 0f, dy = 0f), true)
                            },
                            onTap = { pos ->
                                val r = (size.width / 2f).coerceAtLeast(1f)
                                val rawX = (pos.x - r) / r
                                val rawY = (pos.y - r) / r
                                val mag = hypot(rawX, rawY)
                                val clampedX = if (mag > 1f) rawX / mag else rawX
                                val clampedY = if (mag > 1f) rawY / mag else rawY
                                latestOnChange(latestValue.copy(dx = clampedX, dy = clampedY), true)
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { latestOnChange(latestValue, true) },
                            onDragCancel = { latestOnChange(latestValue, true) },
                            onDrag = { change, _ ->
                                change.consume()
                                val r = (size.width / 2f).coerceAtLeast(1f)
                                val rawX = (change.position.x - r) / r
                                val rawY = (change.position.y - r) / r
                                val mag = hypot(rawX, rawY)
                                val clampedX = if (mag > 1f) rawX / mag else rawX
                                val clampedY = if (mag > 1f) rawY / mag else rawY
                                latestOnChange(latestValue.copy(dx = clampedX, dy = clampedY), false)
                            },
                        )
                    }
                    .testTag(testTag),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Hue wheel sweep
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFFFF4D4D), // 0° red (right)
                                Color(0xFFFF4DFF), // magenta (bottom-right)
                                Color(0xFF4D6BFF), // blue
                                Color(0xFF00E5FF), // cyan
                                Color(0xFF4DFF88), // green
                                Color(0xFFFFEB3B), // yellow
                                Color(0xFFFF4D4D), // wrap
                            ),
                            center = center,
                        ),
                        radius = radius,
                        center = center,
                    )
                    // White neutral center radial overlay
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFEAEFF7),
                                Color(0xAAEAEFF7),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                    // Subtle crosshair lines
                    drawLine(
                        color = Color.Black.copy(alpha = 0.25f),
                        start = Offset(center.x - radius, center.y),
                        end = Offset(center.x + radius, center.y),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawLine(
                        color = Color.Black.copy(alpha = 0.25f),
                        start = Offset(center.x, center.y - radius),
                        end = Offset(center.x, center.y + radius),
                        strokeWidth = 1.dp.toPx(),
                    )
                    // Outer ring
                    drawCircle(
                        color = if (!value.isNeutral) accent else Color.White.copy(alpha = 0.3f),
                        radius = radius - 1.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                    // Draggable dot puck
                    val puck = Offset(
                        x = center.x + value.dx * (radius - 6.dp.toPx()),
                        y = center.y + value.dy * (radius - 6.dp.toPx()),
                    )
                    drawCircle(color = Color.Black.copy(alpha = 0.5f), radius = 6.5.dp.toPx(), center = puck)
                    drawCircle(color = Color.White, radius = 5.dp.toPx(), center = puck)
                    drawCircle(color = accent, radius = 2.6.dp.toPx(), center = puck)
                }
            }

            // Compact Luminance / Brightness slider under wheel
            val lumaPct = (value.luma * 100f).roundToInt()
            Text(
                text = "Lum ${if (lumaPct > 0) "+$lumaPct" else "$lumaPct"}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Medium),
                color = if (lumaPct != 0) accent else InkSecondary,
            )
            Slider(
                value = value.luma,
                onValueChange = { l -> onChange(value.copy(luma = l), false) },
                onValueChangeFinished = { onChange(value, true) },
                valueRange = -0.5f..0.5f,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = StudioOutline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .testTag("${testTag}_luma"),
            )
        }
    }
}

@Composable
private fun LutPresetChip(
    name: String,
    selected: Boolean,
    startColor: Color,
    endColor: Color,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ElectricCyanSoft else StudioSurfaceElevated,
        border = BorderStroke(1.5.dp, if (selected) ElectricCyan else StudioOutline),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(
                start = 7.dp,
                end = if (onDelete != null) 0.dp else 9.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(startColor, endColor))),
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) ElectricCyan else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove $name",
                        tint = CoralPulse,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
