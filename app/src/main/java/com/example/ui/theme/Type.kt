package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Real static font weight files (400 / 500 / 600 / 700) so Compose renders true bold weights
val InterFontFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
)

val FindlyTypography = Typography(
    // Main screen headings — SemiBold (600)
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    // Section headings — SemiBold (600)
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.5.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    ),
    // Field labels — Medium (500)
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.5.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    // Body / input text — Regular (400)
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp,
        lineHeight = 17.5.sp,
    ),
    // Important labels & button CTAs — Bold (700)
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp,
    ),
    // Chip / group labels — Medium (500) default, overridden to Bold (700) when selected
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 17.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.1.sp,
    ),
)

/**
 * Negative letter spacing causes HarfBuzz/Compose width mismeasurement on cursive
 * Arabic script (splitting trailing characters onto a second line). Always use 0.sp
 * tracking when rendering Arabic text.
 */
fun findlyTypographyForLocale(isArabic: Boolean): Typography =
    if (!isArabic) {
        FindlyTypography
    } else {
        FindlyTypography.copy(
            headlineSmall = FindlyTypography.headlineSmall.copy(letterSpacing = 0.sp, lineHeight = 32.sp),
            titleLarge = FindlyTypography.titleLarge.copy(letterSpacing = 0.sp, lineHeight = 29.sp),
            titleMedium = FindlyTypography.titleMedium.copy(letterSpacing = 0.sp, lineHeight = 24.sp),
            titleSmall = FindlyTypography.titleSmall.copy(letterSpacing = 0.sp, lineHeight = 22.sp),
            bodyLarge = FindlyTypography.bodyLarge.copy(letterSpacing = 0.sp, lineHeight = 24.sp),
            bodyMedium = FindlyTypography.bodyMedium.copy(letterSpacing = 0.sp, lineHeight = 22.sp),
            bodySmall = FindlyTypography.bodySmall.copy(letterSpacing = 0.sp, lineHeight = 19.sp),
            labelLarge = FindlyTypography.labelLarge.copy(letterSpacing = 0.sp, lineHeight = 22.sp),
            labelMedium = FindlyTypography.labelMedium.copy(letterSpacing = 0.sp, lineHeight = 19.sp),
            labelSmall = FindlyTypography.labelSmall.copy(letterSpacing = 0.sp, lineHeight = 17.sp),
        )
    }
