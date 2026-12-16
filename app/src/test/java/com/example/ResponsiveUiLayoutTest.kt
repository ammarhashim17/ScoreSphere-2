package com.example

import com.example.ui.theme.WidthTier
import com.example.ui.theme.computeResponsiveMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResponsiveUiLayoutTest {

    @Test
    fun widthTierClassificationCoversAllTargetBreakpoints() {
        assertEquals(WidthTier.ULTRA_COMPACT, computeResponsiveMetrics(320f).tier)
        assertEquals(WidthTier.ULTRA_COMPACT, computeResponsiveMetrics(349f).tier)

        assertEquals(WidthTier.COMPACT, computeResponsiveMetrics(350f).tier)
        assertEquals(WidthTier.COMPACT, computeResponsiveMetrics(360f).tier)
        assertEquals(WidthTier.COMPACT, computeResponsiveMetrics(374f).tier)

        assertEquals(WidthTier.MEDIUM, computeResponsiveMetrics(375f).tier)
        assertEquals(WidthTier.MEDIUM, computeResponsiveMetrics(393f).tier)
        assertEquals(WidthTier.MEDIUM, computeResponsiveMetrics(411f).tier)

        assertEquals(WidthTier.STANDARD, computeResponsiveMetrics(412f).tier)
        assertEquals(WidthTier.STANDARD, computeResponsiveMetrics(431f).tier)

        assertEquals(WidthTier.WIDE, computeResponsiveMetrics(432f).tier)
        assertEquals(WidthTier.WIDE, computeResponsiveMetrics(600f).tier)
    }

    @Test
    fun metricsScaleMonotonicallyAcrossViewportWidths() {
        val widths = listOf(320f, 360f, 375f, 412f, 432f)
        val tiers = widths.map { computeResponsiveMetrics(it) }

        for (i in 0 until tiers.lastIndex) {
            val narrow = tiers[i]
            val wider = tiers[i + 1]
            assertTrue(wider.screenHorizontalPaddingDp >= narrow.screenHorizontalPaddingDp)
            assertTrue(wider.cardInnerPaddingDp >= narrow.cardInnerPaddingDp)
            assertTrue(wider.navLabelFontSp >= narrow.navLabelFontSp)
            assertTrue(wider.compactButtonFontSp >= narrow.compactButtonFontSp)
            assertTrue(wider.statColumnWidthDp >= narrow.statColumnWidthDp)
            assertTrue(wider.statWideColumnWidthDp >= narrow.statWideColumnWidthDp)
            assertTrue(wider.tableMetricCompactDp >= narrow.tableMetricCompactDp)
            assertTrue(wider.tableNrrWidthDp >= narrow.tableNrrWidthDp)
        }
    }

    @Test
    fun bottomNavigationLabelsFitSingleLineAcrossAllScreenWidths() {
        val navLabels = listOf("Home", "Matches", "Tournaments", "Teams", "Stats")
        val testWidths = listOf(320f, 360f, 375f, 393f, 412f, 432f, 600f)

        fun tabWeightFor(label: String): Float = when {
            label.length >= 10 -> 1.26f
            label.length >= 7 -> 1.04f
            else -> 0.90f
        }
        val totalWeight = navLabels.sumOf { tabWeightFor(it).toDouble() }.toFloat()

        testWidths.forEach { widthDp ->
            val metrics = computeResponsiveMetrics(widthDp)
            val usableRowDp = widthDp - 8f

            navLabels.forEach { label ->
                val perTabAvailableDp = (usableRowDp * (tabWeightFor(label) / totalWeight)) - 2f
                // Conservative upper-bound proportional sans glyph width estimate (0.55em per char + letterSpacing)
                val estimatedWidthDp = label.length * (metrics.navLabelFontSp * 0.55f + metrics.navLetterSpacingSp)
                assertTrue(
                    "Label '$label' (${estimatedWidthDp}dp) exceeds tab width (${perTabAvailableDp}dp) at ${widthDp}dp",
                    estimatedWidthDp <= perTabAvailableDp
                )
            }
        }
    }

    @Test
    fun primaryActionButtonsHaveRoomForSingleLineShortLabels() {
        val shortActionLabels = listOf(
            "New League",
            "Add Player",
            "Start Scoring",
            "View Scorecard",
            "Edit Ball",
            "End Over"
        )
        val widths = listOf(320f, 360f, 375f, 393f, 412f, 432f)

        widths.forEach { widthDp ->
            val metrics = computeResponsiveMetrics(widthDp)
            val usableRowWidth = widthDp - (metrics.screenHorizontalPaddingDp * 2f)

            shortActionLabels.forEach { label ->
                val estimatedTextWidthDp = label.length * (metrics.compactButtonFontSp * 0.56f)
                val buttonChromeDp = 16f + 6f + 28f // icon + spacer + horizontal padding
                val minButtonWidthDp = estimatedTextWidthDp + buttonChromeDp
                assertTrue(
                    "Button '$label' requires ${minButtonWidthDp}dp which should leave room on ${widthDp}dp screen (usable=$usableRowWidth)",
                    minButtonWidthDp < usableRowWidth * 0.62f
                )
            }
        }
    }

    @Test
    fun scorecardAndPointsTableLeaveHealthyNameColumnWidth() {
        val widths = listOf(320f, 360f, 375f, 393f, 412f, 432f)

        widths.forEach { widthDp ->
            val m = computeResponsiveMetrics(widthDp)
            val innerCardWidth = widthDp - (m.screenHorizontalPaddingDp * 2f) - (m.cardInnerPaddingDp * 2f)

            // Scorecard batting table has: R, B, 4s, 6s (compact) + SR (wide) with gaps
            val battingMetricColumnsWidth =
                (m.statColumnWidthDp * 4f) + m.statWideColumnWidthDp + (m.statColumnGapDp * 4f)
            val remainingBatterNameWidth = innerCardWidth - battingMetricColumnsWidth
            assertTrue(
                "Batter name column too narrow (${remainingBatterNameWidth}dp) at ${widthDp}dp",
                remainingBatterNameWidth >= 100f
            )

            // Points table has: P, W, L, Pts (compact) + NRR (wide)
            val pointsColumnsWidth = (m.tableMetricCompactDp * 4f) + m.tableNrrWidthDp + 24f
            val remainingTeamNameWidth = innerCardWidth - pointsColumnsWidth
            assertTrue(
                "Points table team column too narrow (${remainingTeamNameWidth}dp) at ${widthDp}dp",
                remainingTeamNameWidth >= 100f
            )
        }
    }
}
