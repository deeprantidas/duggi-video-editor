package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.MaskSettings
import com.example.model.MaskShape
import com.example.model.drawMaskAlphaOnCanvas
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkOnAccent
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Applies a true feathered shape mask (Linear wipe, Circle, Rectangle, Heart)
 * using an offscreen compositing layer + native Android BlurMaskFilter / LinearGradient.
 */
fun Modifier.applyShapeMask(mask: MaskSettings): Modifier {
    if (!mask.isActive) return this
    return this
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val paint = android.graphics.Paint()
            val blend = if (mask.invert) BlendMode.DstOut else BlendMode.DstIn
            drawContext.canvas.save()
            // Apply DstIn/DstOut mask using a Paint xfermode on the native canvas
            val native = drawContext.canvas.nativeCanvas
            val layerPaint = android.graphics.Paint().apply {
                xfermode = android.graphics.PorterDuffXfermode(
                    if (mask.invert) android.graphics.PorterDuff.Mode.DST_OUT
                    else android.graphics.PorterDuff.Mode.DST_IN,
                )
            }
            val saved = native.saveLayer(0f, 0f, size.width, size.height, layerPaint)
            drawMaskAlphaOnCanvas(
                canvas = native,
                width = size.width,
                height = size.height,
                mask = mask,
                paint = paint,
            )
            native.restoreToCount(saved)
            drawContext.canvas.restore()
            // Suppress unused warning
            blend
        }
}

/**
 * Interactive on-canvas Mask guide & draggable handles:
 * - Center handle moves the mask (centerX, centerY)
 * - Outer handle resizes (size) and rotates (rotationDeg)
 */
@Composable
fun InteractiveMaskOverlay(
    mask: MaskSettings,
    stageWidthPx: Float,
    stageHeightPx: Float,
    onMaskChange: (MaskSettings, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!mask.isActive) return
    val latestMask by rememberUpdatedState(mask)
    val latestOnChange by rememberUpdatedState(onMaskChange)

    val minDim = min(stageWidthPx, stageHeightPx)
    val cxPx = mask.centerX * stageWidthPx
    val cyPx = mask.centerY * stageHeightPx
    val radiusPx = (mask.size * minDim * 0.5f).coerceAtLeast(18f)
    val rad = Math.toRadians(mask.rotationDeg.toDouble())
    val edgeHandleX = cxPx + (cos(rad) * radiusPx).toFloat()
    val edgeHandleY = cyPx + (sin(rad) * radiusPx).toFloat()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("interactive_mask_overlay"),
    ) {
        // Dashed shape guide outline
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(
                width = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
            )
            translate(left = cxPx, top = cyPx) {
                rotate(degrees = mask.rotationDeg) {
                    when (mask.shape) {
                        MaskShape.NONE -> Unit
                        MaskShape.CIRCLE -> {
                            drawCircle(
                                color = ElectricCyan,
                                radius = radiusPx,
                                center = Offset.Zero,
                                style = stroke,
                            )
                        }
                        MaskShape.RECTANGLE -> {
                            val w = radiusPx * 2.1f
                            val h = radiusPx * 1.64f
                            drawRoundRect(
                                color = ElectricCyan,
                                topLeft = Offset(-w / 2f, -h / 2f),
                                size = Size(w, h),
                                cornerRadius = CornerRadius(radiusPx * 0.16f, radiusPx * 0.16f),
                                style = stroke,
                            )
                        }
                        MaskShape.HEART -> {
                            val w = radiusPx * 1.1f
                            val h = radiusPx * 1.0f
                            val path = Path().apply {
                                moveTo(0f, h * 0.78f)
                                cubicTo(-w * 1.18f, h * 0.15f, -w * 1.12f, -h * 0.85f, 0f, -h * 0.30f)
                                cubicTo(w * 1.12f, -h * 0.85f, w * 1.18f, h * 0.15f, 0f, h * 0.78f)
                                close()
                            }
                            drawPath(path, ElectricCyan, style = stroke)
                        }
                        MaskShape.LINEAR -> {
                            val span = hypot(size.width, size.height)
                            drawLine(
                                color = ElectricCyan,
                                start = Offset(-span, 0f),
                                end = Offset(span, 0f),
                                strokeWidth = 2.5.dp.toPx(),
                            )
                            val featherPx = mask.feather * minDim * 0.16f
                            if (featherPx > 4f) {
                                drawLine(
                                    color = ElectricCyan.copy(alpha = 0.45f),
                                    start = Offset(-span, featherPx),
                                    end = Offset(span, featherPx),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Center Drag Handle (Move mask)
        Surface(
            shape = CircleShape,
            color = ElectricCyan,
            modifier = Modifier
                .offset {
                    IntOffset((cxPx - 14.dp.toPx()).roundToInt(), (cyPx - 14.dp.toPx()).roundToInt())
                }
                .size(28.dp)
                .border(2.dp, InkOnAccent, CircleShape)
                .pointerInput(stageWidthPx, stageHeightPx) {
                    detectDragGestures(
                        onDragEnd = { latestOnChange(latestMask, true) },
                        onDrag = { change, drag ->
                            change.consume()
                            val m = latestMask
                            latestOnChange(
                                m.copy(
                                    centerX = (m.centerX + drag.x / stageWidthPx).coerceIn(0.05f, 0.95f),
                                    centerY = (m.centerY + drag.y / stageHeightPx).coerceIn(0.05f, 0.95f),
                                ),
                                false,
                            )
                        },
                    )
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.OpenWith,
                    contentDescription = "Move mask",
                    tint = InkOnAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Outer Resize + Rotate Handle
        Surface(
            shape = CircleShape,
            color = InkOnAccent,
            modifier = Modifier
                .offset {
                    IntOffset((edgeHandleX - 13.dp.toPx()).roundToInt(), (edgeHandleY - 13.dp.toPx()).roundToInt())
                }
                .size(26.dp)
                .border(2.dp, ElectricCyan, CircleShape)
                .pointerInput(stageWidthPx, stageHeightPx) {
                    detectDragGestures(
                        onDragEnd = { latestOnChange(latestMask, true) },
                        onDrag = { change, _ ->
                            change.consume()
                            val m = latestMask
                            val cx = m.centerX * stageWidthPx
                            val cy = m.centerY * stageHeightPx
                            // Convert local handle position relative to mask center
                            val px = edgeHandleX + change.position.x - 13.dp.toPx()
                            val py = edgeHandleY + change.position.y - 13.dp.toPx()
                            val dx = px - cx
                            val dy = py - cy
                            val newSize = ((hypot(dx, dy) * 2f) / minDim).coerceIn(0.18f, 1.45f)
                            val newRot = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            latestOnChange(
                                m.copy(size = newSize, rotationDeg = newRot),
                                false,
                            )
                        },
                    )
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.RotateRight,
                    contentDescription = "Resize or rotate mask",
                    tint = ElectricCyan,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
