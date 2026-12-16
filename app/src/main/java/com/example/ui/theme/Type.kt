package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal)
)

val ScoreSphereTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp
    )
)

/**
 * Responsive portrait width tiers for handhelds, compact phones, standard phones, and large screens.
 * Designed around common viewport widths: 320dp, 360dp, 375dp, 393dp, 412dp, 432dp+.
 */
enum class WidthTier {
    ULTRA_COMPACT, // < 350dp (e.g., 320dp compact phones / split screen)
    COMPACT,       // 350dp .. 374dp (e.g., 360dp Android baseline)
    MEDIUM,        // 375dp .. 411dp (e.g., 375dp, 393dp)
    STANDARD,      // 412dp .. 431dp (e.g., 412dp Pixel/Galaxy)
    WIDE           // >= 432dp (large phones, foldables, tablets)
}

data class ResponsiveMetrics(
    val tier: WidthTier,
    val widthDp: Float,
    val screenHorizontalPaddingDp: Float,
    val cardInnerPaddingDp: Float,
    val sectionGapDp: Float,
    val navLabelFontSp: Float,
    val navLetterSpacingSp: Float,
    val compactButtonFontSp: Float,
    val chipFontSp: Float,
    val statColumnWidthDp: Float,
    val statWideColumnWidthDp: Float,
    val statColumnGapDp: Float,
    val tableMetricCompactDp: Float,
    val tableNrrWidthDp: Float
)

fun computeResponsiveMetrics(widthDp: Float): ResponsiveMetrics {
    val tier = when {
        widthDp < 350f -> WidthTier.ULTRA_COMPACT
        widthDp < 375f -> WidthTier.COMPACT
        widthDp < 412f -> WidthTier.MEDIUM
        widthDp < 432f -> WidthTier.STANDARD
        else -> WidthTier.WIDE
    }
    return when (tier) {
        WidthTier.ULTRA_COMPACT -> ResponsiveMetrics(
            tier = tier,
            widthDp = widthDp,
            screenHorizontalPaddingDp = 12f,
            cardInnerPaddingDp = 12f,
            sectionGapDp = 10f,
            navLabelFontSp = 10.5f,
            navLetterSpacingSp = -0.15f,
            compactButtonFontSp = 11.5f,
            chipFontSp = 11f,
            statColumnWidthDp = 18f,
            statWideColumnWidthDp = 34f,
            statColumnGapDp = 7f,
            tableMetricCompactDp = 20f,
            tableNrrWidthDp = 46f
        )
        WidthTier.COMPACT -> ResponsiveMetrics(
            tier = tier,
            widthDp = widthDp,
            screenHorizontalPaddingDp = 14f,
            cardInnerPaddingDp = 14f,
            sectionGapDp = 12f,
            navLabelFontSp = 11f,
            navLetterSpacingSp = -0.1f,
            compactButtonFontSp = 12f,
            chipFontSp = 11.5f,
            statColumnWidthDp = 20f,
            statWideColumnWidthDp = 38f,
            statColumnGapDp = 10f,
            tableMetricCompactDp = 22f,
            tableNrrWidthDp = 50f
        )
        WidthTier.MEDIUM -> ResponsiveMetrics(
            tier = tier,
            widthDp = widthDp,
            screenHorizontalPaddingDp = 16f,
            cardInnerPaddingDp = 14f,
            sectionGapDp = 12f,
            navLabelFontSp = 11.5f,
            navLetterSpacingSp = 0f,
            compactButtonFontSp = 12.5f,
            chipFontSp = 12f,
            statColumnWidthDp = 22f,
            statWideColumnWidthDp = 42f,
            statColumnGapDp = 12f,
            tableMetricCompactDp = 24f,
            tableNrrWidthDp = 54f
        )
        WidthTier.STANDARD -> ResponsiveMetrics(
            tier = tier,
            widthDp = widthDp,
            screenHorizontalPaddingDp = 16f,
            cardInnerPaddingDp = 16f,
            sectionGapDp = 14f,
            navLabelFontSp = 12f,
            navLetterSpacingSp = 0f,
            compactButtonFontSp = 13f,
            chipFontSp = 12f,
            statColumnWidthDp = 22f,
            statWideColumnWidthDp = 42f,
            statColumnGapDp = 14f,
            tableMetricCompactDp = 24f,
            tableNrrWidthDp = 56f
        )
        WidthTier.WIDE -> ResponsiveMetrics(
            tier = tier,
            widthDp = widthDp,
            screenHorizontalPaddingDp = 18f,
            cardInnerPaddingDp = 16f,
            sectionGapDp = 16f,
            navLabelFontSp = 12f,
            navLetterSpacingSp = 0f,
            compactButtonFontSp = 13.5f,
            chipFontSp = 12.5f,
            statColumnWidthDp = 24f,
            statWideColumnWidthDp = 44f,
            statColumnGapDp = 14f,
            tableMetricCompactDp = 26f,
            tableNrrWidthDp = 58f
        )
    }
}

