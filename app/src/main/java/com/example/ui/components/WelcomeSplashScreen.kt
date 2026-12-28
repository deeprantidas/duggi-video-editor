package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianVoid
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val alphaAnim = remember { Animatable(0f) }
    val scaleAnim = remember { Animatable(0.86f) }
    val glowAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            alphaAnim.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
        launch {
            scaleAnim.animateTo(1f, tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
        launch {
            glowAnim.animateTo(1f, tween(durationMillis = 720, easing = FastOutSlowInEasing))
        }
        delay(1050L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished,
            )
            .testTag("welcome_splash_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val g = glowAnim.value
            val radius = size.minDimension * (0.48f + 0.14f * g)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = 0.22f * g),
                        CoralPulse.copy(alpha = 0.10f * g),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(size.width * 0.5f, size.height * 0.46f),
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    alpha = alphaAnim.value
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            DuggiLogoMark(size = 82.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                ),
                color = InkPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Create · Cut · Groove",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = InkSecondary,
            )
        }
    }
}
