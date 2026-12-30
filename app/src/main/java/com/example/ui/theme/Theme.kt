package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.LocalReducedMotion
import com.example.ui.rememberReducedMotion

@Immutable
data class FindlyExtendedColors(
    val warningContainer: Color,
    val onWarningContainer: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val queryOperator: Color,
    val queryBoolean: Color,
    val queryExclude: Color,
    val queryPhrase: Color,
    val queryCardBackground: Color,
    val inputBackground: Color,
    val inputBorder: Color,
    val chipBackground: Color,
    val chipBorder: Color,
    val divider: Color,
    val hairline: Color,
    val cardBorder: Color,
    val primaryContainerBorder: Color,
    val cardElevation: Dp,
    val segmentTrack: Color,
    val segmentActiveBg: Color,
    val isDark: Boolean,
)

private val LightExtendedColors = FindlyExtendedColors(
    warningContainer = FindlyLightWarningBg,
    onWarningContainer = FindlyLightWarningFg,
    infoContainer = FindlyLightInfoBg,
    onInfoContainer = FindlyLightInfoFg,
    queryOperator = FindlyLightPrimary,
    queryBoolean = FindlyLightSecondary,
    queryExclude = FindlyLightExclude,
    queryPhrase = FindlyLightOnSurface,
    queryCardBackground = FindlyLightInputSurface,
    inputBackground = FindlyLightInputSurface,
    inputBorder = FindlyLightInputBorder,
    chipBackground = FindlyLightChipSurface,
    chipBorder = FindlyLightChipBorder,
    divider = FindlyLightDivider,
    hairline = FindlyLightOutlineVariant,
    cardBorder = FindlyLightOutlineVariant,
    primaryContainerBorder = FindlyLightPrimaryContainerBorder,
    cardElevation = 1.dp,
    segmentTrack = FindlyLightSurfaceVariant,
    segmentActiveBg = FindlyLightSurface,
    isDark = false,
)

private val DarkExtendedColors = FindlyExtendedColors(
    warningContainer = FindlyDarkWarningBg,
    onWarningContainer = FindlyDarkWarningFg,
    infoContainer = FindlyDarkInfoBg,
    onInfoContainer = FindlyDarkInfoFg,
    queryOperator = FindlyDarkPrimary,
    queryBoolean = FindlyDarkSecondary,
    queryExclude = FindlyDarkExclude,
    queryPhrase = Color(0xFFF2F2F7),
    queryCardBackground = FindlyDarkInputSurface,
    inputBackground = FindlyDarkInputSurface,
    inputBorder = FindlyDarkInputBorder,
    chipBackground = FindlyDarkChipSurface,
    chipBorder = FindlyDarkChipBorder,
    divider = FindlyDarkDivider,
    hairline = Color(0xFF2C2C2E),
    cardBorder = FindlyDarkOutlineVariant,
    primaryContainerBorder = FindlyDarkPrimaryContainerBorder,
    cardElevation = 0.dp,
    segmentTrack = FindlyDarkSurfaceVariant,
    segmentActiveBg = Color(0xFF424248),
    isDark = true,
)

val LocalFindlyColors = staticCompositionLocalOf { LightExtendedColors }

private val FindlyLightColorScheme = lightColorScheme(
    primary = FindlyLightPrimary,
    onPrimary = Color.White,
    primaryContainer = FindlyLightPrimaryContainer,
    onPrimaryContainer = FindlyLightOnPrimaryContainer,
    secondary = FindlyLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = FindlyLightSecondaryContainer,
    onSecondaryContainer = FindlyLightOnSecondaryContainer,
    background = FindlyLightBackground,
    onBackground = FindlyLightOnSurface,
    surface = FindlyLightSurface,
    onSurface = FindlyLightOnSurface,
    surfaceVariant = FindlyLightSurfaceVariant,
    onSurfaceVariant = FindlyLightOnSurfaceVariant,
    outline = FindlyLightOutline,
    outlineVariant = FindlyLightOutlineVariant,
    error = FindlyLightError,
    onError = Color.White,
    errorContainer = FindlyLightErrorContainer,
    onErrorContainer = FindlyLightOnErrorContainer,
    surfaceTint = Color.Transparent,
)

private val FindlyDarkColorScheme = darkColorScheme(
    primary = FindlyDarkPrimary,
    onPrimary = FindlyDarkOnPrimary,
    primaryContainer = FindlyDarkPrimaryContainer,
    onPrimaryContainer = FindlyDarkOnPrimaryContainer,
    secondary = FindlyDarkSecondary,
    onSecondary = FindlyDarkOnSecondary,
    secondaryContainer = FindlyDarkSecondaryContainer,
    onSecondaryContainer = FindlyDarkOnSecondaryContainer,
    background = FindlyDarkBackground,
    onBackground = FindlyDarkOnSurface,
    surface = FindlyDarkSurface,
    onSurface = FindlyDarkOnSurface,
    surfaceVariant = FindlyDarkSurfaceVariant,
    onSurfaceVariant = FindlyDarkOnSurfaceVariant,
    outline = FindlyDarkOutline,
    outlineVariant = FindlyDarkOutlineVariant,
    error = FindlyDarkError,
    onError = Color(0xFF3E0A0A),
    errorContainer = FindlyDarkErrorContainer,
    onErrorContainer = FindlyDarkOnErrorContainer,
    surfaceTint = Color.Transparent,
)

val FindlyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
private fun animateColor(target: Color, durationMs: Int, label: String): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
        label = label,
    ).value

@Composable
private fun animatedColorScheme(target: ColorScheme, durationMs: Int): ColorScheme =
    target.copy(
        primary = animateColor(target.primary, durationMs, "primary"),
        onPrimary = animateColor(target.onPrimary, durationMs, "onPrimary"),
        primaryContainer = animateColor(target.primaryContainer, durationMs, "primaryContainer"),
        onPrimaryContainer = animateColor(target.onPrimaryContainer, durationMs, "onPrimaryContainer"),
        secondary = animateColor(target.secondary, durationMs, "secondary"),
        onSecondary = animateColor(target.onSecondary, durationMs, "onSecondary"),
        secondaryContainer = animateColor(target.secondaryContainer, durationMs, "secondaryContainer"),
        onSecondaryContainer = animateColor(target.onSecondaryContainer, durationMs, "onSecondaryContainer"),
        background = animateColor(target.background, durationMs, "background"),
        onBackground = animateColor(target.onBackground, durationMs, "onBackground"),
        surface = animateColor(target.surface, durationMs, "surface"),
        onSurface = animateColor(target.onSurface, durationMs, "onSurface"),
        surfaceVariant = animateColor(target.surfaceVariant, durationMs, "surfaceVariant"),
        onSurfaceVariant = animateColor(target.onSurfaceVariant, durationMs, "onSurfaceVariant"),
        outline = animateColor(target.outline, durationMs, "outline"),
        outlineVariant = animateColor(target.outlineVariant, durationMs, "outlineVariant"),
        error = animateColor(target.error, durationMs, "error"),
        errorContainer = animateColor(target.errorContainer, durationMs, "errorContainer"),
        onErrorContainer = animateColor(target.onErrorContainer, durationMs, "onErrorContainer"),
    )

@Composable
private fun animatedExtendedColors(target: FindlyExtendedColors, durationMs: Int): FindlyExtendedColors =
    target.copy(
        warningContainer = animateColor(target.warningContainer, durationMs, "warningBg"),
        onWarningContainer = animateColor(target.onWarningContainer, durationMs, "warningFg"),
        infoContainer = animateColor(target.infoContainer, durationMs, "infoBg"),
        onInfoContainer = animateColor(target.onInfoContainer, durationMs, "infoFg"),
        queryOperator = animateColor(target.queryOperator, durationMs, "queryOp"),
        queryBoolean = animateColor(target.queryBoolean, durationMs, "queryBool"),
        queryExclude = animateColor(target.queryExclude, durationMs, "queryExcl"),
        queryPhrase = animateColor(target.queryPhrase, durationMs, "queryPhrase"),
        queryCardBackground = animateColor(target.queryCardBackground, durationMs, "queryCardBg"),
        inputBackground = animateColor(target.inputBackground, durationMs, "inputBg"),
        inputBorder = animateColor(target.inputBorder, durationMs, "inputBorder"),
        chipBackground = animateColor(target.chipBackground, durationMs, "chipBg"),
        chipBorder = animateColor(target.chipBorder, durationMs, "chipBorder"),
        divider = animateColor(target.divider, durationMs, "divider"),
        hairline = animateColor(target.hairline, durationMs, "hairline"),
        cardBorder = animateColor(target.cardBorder, durationMs, "cardBorder"),
        primaryContainerBorder = animateColor(target.primaryContainerBorder, durationMs, "pcBorder"),
        segmentTrack = animateColor(target.segmentTrack, durationMs, "segTrack"),
        segmentActiveBg = animateColor(target.segmentActiveBg, durationMs, "segActive"),
    )

@Composable
fun FindlyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isArabic: Boolean = false,
    animateColors: Boolean = true,
    content: @Composable () -> Unit,
) {
    val reducedMotion = rememberReducedMotion()
    val durationMs = if (reducedMotion || !animateColors) 0 else 260

    val targetColorScheme = if (darkTheme) FindlyDarkColorScheme else FindlyLightColorScheme
    val targetExtended = if (darkTheme) DarkExtendedColors else LightExtendedColors

    val colorScheme = animatedColorScheme(targetColorScheme, durationMs)
    val extendedColors = animatedExtendedColors(targetExtended, durationMs)

    CompositionLocalProvider(
        LocalReducedMotion provides reducedMotion,
        LocalFindlyColors provides extendedColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = findlyTypographyForLocale(isArabic),
            shapes = FindlyShapes,
            content = content,
        )
    }
}

object FindlyThemeTokens {
    val colors: FindlyExtendedColors
        @Composable get() = LocalFindlyColors.current
}
