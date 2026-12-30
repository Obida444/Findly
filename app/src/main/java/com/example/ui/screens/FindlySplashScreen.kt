package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.LocalReducedMotion
import com.example.ui.theme.FindlyBrandIconForeground
import com.example.ui.theme.FindlyBrandIndigo
import com.example.ui.theme.FindlyThemeTokens
import com.example.ui.theme.InterFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FindlySplashScreen(
    modifier: Modifier = Modifier,
) {
    val extColors = FindlyThemeTokens.colors
    val isDark = extColors.isDark
    val reducedMotion = LocalReducedMotion.current

    val backgroundColor = if (isDark) Color(0xFF08080A) else Color(0xFFF8F9FC)
    val glowColor = FindlyBrandIndigo.copy(alpha = if (isDark) 0.22f else 0.11f)
    val titleColor = if (isDark) Color(0xFFF5F6FA) else Color(0xFF111217)
    val subtitleColor = if (isDark) Color(0xFF9B9FA8) else Color(0xFF686C78)
    val spinnerColor = if (isDark) Color(0xFF9FA8DA) else Color(0xFF5759DB)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("findly_splash_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.weight(0.95f))

            // Centered icon with soft ambient radial glow
            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .then(
                            if (!isDark) {
                                Modifier.shadow(
                                    elevation = 16.dp,
                                    shape = RoundedCornerShape(24.dp),
                                    ambientColor = Color(0xFF5759DB).copy(alpha = 0.28f),
                                    spotColor = Color(0xFF5759DB).copy(alpha = 0.25f),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(FindlyBrandIndigo),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_findly_logo),
                        contentDescription = stringResource(R.string.cd_findly_logo),
                        tint = FindlyBrandIconForeground,
                        modifier = Modifier.size(54.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(0.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        letterSpacing = (-0.6).sp,
                    ),
                    color = titleColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                    ),
                    color = subtitleColor,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.weight(1.05f))

            // Subtle bottom loading indicator matching iOS radial spoke reference
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 32.dp),
            ) {
                RadialSpokeSpinner(
                    color = spinnerColor,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = stringResource(R.string.splash_initializing),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                    ),
                    color = subtitleColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_initializing_text"),
                )
            }
        }
    }
}

@Composable
private fun RadialSpokeSpinner(
    color: Color,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val spokeCount = 10
    val phase: Float = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "splashSpinner")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = spokeCount.toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "splashSpinnerPhase",
        )
        animated
    }

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = size.minDimension / 2f
        val innerRadius = outerRadius * 0.50f
        val strokeWidth = size.minDimension * 0.10f
        val activeIndex = phase.toInt() % spokeCount

        for (i in 0 until spokeCount) {
            val angleRad = (2.0 * PI * i / spokeCount) - (PI / 2.0)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            val start = Offset(center.x + innerRadius * cosA, center.y + innerRadius * sinA)
            val end = Offset(center.x + outerRadius * cosA, center.y + outerRadius * sinA)

            val alpha = if (reducedMotion) {
                0.45f
            } else {
                val dist = (activeIndex - i + spokeCount) % spokeCount
                (1f - dist.toFloat() / spokeCount).coerceIn(0.18f, 1f)
            }

            drawLine(
                color = color.copy(alpha = alpha),
                start = start,
                end = end,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round,
            )
        }
    }
}
