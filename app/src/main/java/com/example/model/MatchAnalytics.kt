package com.example.model

import kotlin.math.abs
import kotlin.math.roundToInt

enum class TeamComparisonFilter(val label: String) {
    BOTH("Both Teams"),
    INNINGS_1("1st Innings"),
    INNINGS_2("2nd Innings")
}

enum class ScoringPhaseType(val label: String, val shortLabel: String) {
    POWERPLAY("Powerplay", "PP"),
    MIDDLE("Middle Overs", "Middle"),
    DEATH("Death Overs", "Death")
}

data class PhaseBoundary(
    val type: ScoringPhaseType,
    val startOver: Int, // 1-based inclusive
    val endOver: Int    // 1-based inclusive
) {
    val labelWithRange: String get() = "${type.shortLabel} ($startOver-$endOver)"
}

data class DeliveryWormPoint(
    val deliveryIndex: Int,
    val overNumber: Int,      // 0-based
    val ballInOver: Int,      // 1..6 for legal or ball marker
    val overBallLabel: String,
    val cumulativeLegalBalls: Int,
    val cumulativeOversExact: Float,
    val cumulativeRuns: Int,
    val runsThisBall: Int,
    val isLegal: Boolean,
    val isWicket: Boolean,
    val wicketNumber: Int? = null,
    val dismissedBatterName: String? = null,
    val dismissalText: String? = null
)

data class OverProgressionPoint(
    val overNumber: Int, // 1-based over number
    val runsInOver: Int,
    val wicketsInOver: Int,
    val legalBallsInOver: Int,
    val cumulativeRuns: Int,
    val cumulativeWickets: Int,
    val cumulativeLegalBalls: Int,
    val runRateAfterOver: Double,
    val requiredRunRateAfterOver: Double?
)

data class WicketEventDetail(
    val wicketNumber: Int,
    val overNumber: Int,      // 0-based display over (e.g., 4 in 4.3)
    val ballInOver: Int,      // 1..6 display ball (e.g., 3 in 4.3)
    val overBallLabel: String,
    val cumulativeLegalBalls: Int,
    val scoreAtDismissal: Int,
    val dismissedPlayerId: String,
    val dismissedBatterName: String,
    val bowlerName: String,
    val dismissalText: String,
    val wicketType: WicketType?,
    val deliveryRuns: Int
)

data class ScoringPhaseStats(
    val boundary: PhaseBoundary,
    val hasStarted: Boolean,
    val runs: Int,
    val wickets: Int,
    val legalBalls: Int,
    val runRate: Double?,
    val fours: Int,
    val sixes: Int,
    val boundaries: Int,
    val dotBalls: Int,
    val dotBallPercent: Double?
)

data class PartnershipAnalyticsItem(
    val partnershipNumber: Int,
    val batterAName: String,
    val batterBName: String,
    val batterARuns: Int,
    val batterBRuns: Int,
    val runs: Int,
    val balls: Int,
    val fours: Int,
    val sixes: Int,
    val extras: Int,
    val durationMinutes: Int?, // null when timestamps unavailable or non-distinct
    val milestoneLabel: String?,
    val isUnbroken: Boolean
)

data class ScoringDistributionSummary(
    val totalDeliveries: Int,
    val totalRuns: Int,
    val batRuns: Int,
    val extrasRuns: Int,
    val dotBallsCount: Int,
    val singlesCount: Int,
    val singlesRuns: Int,
    val twosCount: Int,
    val twosRuns: Int,
    val threesCount: Int,
    val threesRuns: Int,
    val foursCount: Int,
    val foursRuns: Int,
    val sixesCount: Int,
    val sixesRuns: Int,
    val otherBatRuns: Int,
    val extrasDeliveriesCount: Int,
    val widesRuns: Int,
    val noBallsRuns: Int,
    val byesRuns: Int,
    val legByesRuns: Int,
    val penaltyRuns: Int
) {
    val hasData: Boolean get() = totalDeliveries > 0
}

data class MomentumOverPoint(
    val overNumber: Int, // 1-based
    val inn1RunsInOver: Int?,
    val inn2RunsInOver: Int?,
    val inn1WicketsInOver: Int,
    val inn2WicketsInOver: Int,
    val inn1CumulativeRuns: Int?,
    val inn2CumulativeRuns: Int?,
    val inn1OverRunRate: Double?,
    val inn2OverRunRate: Double?,
    val chaseLeadRuns: Int? // inn2CumulativeRuns - inn1CumulativeRuns when both exist for this over
)

data class InningsAnalyticsSeries(
    val inningsIndex: Int,
    val teamName: String,
    val teamShort: String,
    val totalRuns: Int,
    val wickets: Int,
    val legalBalls: Int,
    val oversString: String,
    val currentRunRate: Double,
    val hasData: Boolean,
    val deliveryPoints: List<DeliveryWormPoint>,
    val overPoints: List<OverProgressionPoint>,
    val wicketEvents: List<WicketEventDetail>,
    val phaseStats: List<ScoringPhaseStats>,
    val partnerships: List<PartnershipAnalyticsItem>,
    val distribution: ScoringDistributionSummary
)

data class MatchAnalyticsDashboardState(
    val matchId: String,
    val format: MatchFormat,
    val effectiveOvers: Int,
    val hasTarget: Boolean,
    val targetScore: Int?,
    val currentRequiredRunRate: Double?,
    val phaseBoundaries: List<PhaseBoundary>,
    val innings1: InningsAnalyticsSeries,
    val innings2: InningsAnalyticsSeries,
    val momentumOvers: List<MomentumOverPoint>,
    val maxPlotRuns: Int,
    val maxPlotOvers: Int
) {
    val hasAnyDeliveries: Boolean get() = innings1.hasData || innings2.hasData
}

/**
 * Resolves format-appropriate phase boundaries (Powerplay / Middle / Death) for any match length.
 * Never hardcodes T20 1-6/7-15/16-20 onto ODI or short Custom matches.
 */
fun resolvePhaseBoundaries(format: MatchFormat, totalOvers: Int): List<PhaseBoundary> {
    val overs = totalOvers.coerceAtLeast(1)
    if (overs <= 2) {
        return listOf(PhaseBoundary(ScoringPhaseType.POWERPLAY, 1, overs))
    }
    return when {
        format == MatchFormat.ODI || overs >= 40 -> {
            val ppEnd = (overs * 0.20f).roundToInt().coerceIn(1, overs - 2)
            val midEnd = (overs * 0.80f).roundToInt().coerceIn(ppEnd + 1, overs - 1)
            listOf(
                PhaseBoundary(ScoringPhaseType.POWERPLAY, 1, ppEnd),
                PhaseBoundary(ScoringPhaseType.MIDDLE, ppEnd + 1, midEnd),
                PhaseBoundary(ScoringPhaseType.DEATH, midEnd + 1, overs)
            )
        }
        format == MatchFormat.T20 && overs in 18..22 -> {
            listOf(
                PhaseBoundary(ScoringPhaseType.POWERPLAY, 1, 6),
                PhaseBoundary(ScoringPhaseType.MIDDLE, 7, 15),
                PhaseBoundary(ScoringPhaseType.DEATH, 16, overs)
            )
        }
        else -> {
            // Proportional configuration for Custom or shortened matches (e.g., 5, 6, 8, 10, 12, 15 overs)
            val ppEnd = (overs * 0.30f).roundToInt().coerceIn(1, overs - 2)
            val midEnd = (overs * 0.75f).roundToInt().coerceIn(ppEnd + 1, overs - 1)
            listOf(
                PhaseBoundary(ScoringPhaseType.POWERPLAY, 1, ppEnd),
                PhaseBoundary(ScoringPhaseType.MIDDLE, ppEnd + 1, midEnd),
                PhaseBoundary(ScoringPhaseType.DEATH, midEnd + 1, overs)
            )
        }
    }
}

private fun formatDismissalText(
    delivery: Delivery,
    playerNameLookup: (String) -> String
): String {
    val bowlerName = delivery.bowlerId.takeIf { it.isNotBlank() }?.let(playerNameLookup)?.ifBlank { null } ?: "Bowler"
    val fielderName = delivery.fielderId?.takeIf { it.isNotBlank() }?.let(playerNameLookup)?.ifBlank { null } ?: "Fielder"
    return when (delivery.wicketType) {
        WicketType.BOWLED -> "b $bowlerName"
        WicketType.CAUGHT -> "c $fielderName b $bowlerName"
        WicketType.LBW -> "lbw b $bowlerName"
        WicketType.RUN_OUT -> "run out ($fielderName)"
        WicketType.STUMPED -> "st $fielderName b $bowlerName"
        WicketType.HIT_WICKET -> "hit wicket b $bowlerName"
        WicketType.RETIRED_HURT -> "retired hurt"
        WicketType.RETIRED_OUT -> "retired out"
        WicketType.OBSTRUCTING_FIELD -> "obstructing field"
        WicketType.TIMED_OUT -> "timed out"
        null -> "out"
    }
}

fun computeScoringDistribution(deliveries: List<Delivery>): ScoringDistributionSummary {
    var totalRuns = 0
    var batRuns = 0
    var extrasRuns = 0

    var dotBallsCount = 0
    var singlesCount = 0
    var twosCount = 0
    var threesCount = 0
    var foursCount = 0
    var sixesCount = 0
    var otherBatRuns = 0

    var extrasDeliveriesCount = 0
    var widesRuns = 0
    var noBallsRuns = 0
    var byesRuns = 0
    var legByesRuns = 0
    var penaltyRuns = 0

    for (d in deliveries) {
        val runsThisBall = d.totalRunsThisBall
        totalRuns += runsThisBall

        when (d.extraType) {
            ExtraType.NONE -> {
                batRuns += d.runsOffBat
                when (d.runsOffBat) {
                    0 -> if (!d.isWicket && d.extraRuns == 0) dotBallsCount++
                    1 -> singlesCount++
                    2 -> twosCount++
                    3 -> threesCount++
                    4 -> foursCount++
                    6 -> sixesCount++
                    else -> if (d.runsOffBat > 0) otherBatRuns += d.runsOffBat
                }
                if (d.extraRuns > 0) {
                    extrasRuns += d.extraRuns
                    extrasDeliveriesCount++
                }
            }
            ExtraType.NO_BALL -> {
                // Separate bat runs scored off the no-ball from the no-ball penalty extra
                batRuns += d.runsOffBat
                when (d.runsOffBat) {
                    1 -> singlesCount++
                    2 -> twosCount++
                    3 -> threesCount++
                    4 -> foursCount++
                    6 -> sixesCount++
                    else -> if (d.runsOffBat > 0) otherBatRuns += d.runsOffBat
                }
                val extraPart = d.extraRuns
                extrasRuns += extraPart
                noBallsRuns += extraPart
                extrasDeliveriesCount++
            }
            ExtraType.WIDE -> {
                extrasRuns += runsThisBall
                widesRuns += runsThisBall
                extrasDeliveriesCount++
            }
            ExtraType.BYE -> {
                extrasRuns += runsThisBall
                byesRuns += runsThisBall
                extrasDeliveriesCount++
            }
            ExtraType.LEG_BYE -> {
                extrasRuns += runsThisBall
                legByesRuns += runsThisBall
                extrasDeliveriesCount++
            }
            ExtraType.PENALTY_BATTING, ExtraType.PENALTY_FIELDING -> {
                extrasRuns += runsThisBall
                penaltyRuns += runsThisBall
                extrasDeliveriesCount++
            }
        }
    }

    return ScoringDistributionSummary(
        totalDeliveries = deliveries.size,
        totalRuns = totalRuns,
        batRuns = batRuns,
        extrasRuns = extrasRuns,
        dotBallsCount = dotBallsCount,
        singlesCount = singlesCount,
        singlesRuns = singlesCount,
        twosCount = twosCount,
        twosRuns = twosCount * 2,
        threesCount = threesCount,
        threesRuns = threesCount * 3,
        foursCount = foursCount,
        foursRuns = foursCount * 4,
        sixesCount = sixesCount,
        sixesRuns = sixesCount * 6,
        otherBatRuns = otherBatRuns,
        extrasDeliveriesCount = extrasDeliveriesCount,
        widesRuns = widesRuns,
        noBallsRuns = noBallsRuns,
        byesRuns = byesRuns,
        legByesRuns = legByesRuns,
        penaltyRuns = penaltyRuns
    )
}

fun computePartnershipsAnalytics(
    deliveries: List<Delivery>,
    isInningsCompleted: Boolean,
    playerNameLookup: (String) -> String
): List<PartnershipAnalyticsItem> {
    if (deliveries.isEmpty()) return emptyList()

    val segments = mutableListOf<List<Delivery>>()
    var current = mutableListOf<Delivery>()
    for (d in deliveries) {
        current.add(d)
        if (d.isWicket) {
            segments.add(current)
            current = mutableListOf()
        }
    }
    if (current.isNotEmpty()) {
        segments.add(current)
    }

    return segments.mapIndexed { idx, seg ->
        var runs = 0
        var legalBalls = 0
        var fours = 0
        var sixes = 0
        var extras = 0
        val batterRuns = mutableMapOf<String, Int>()
        val pairOrder = mutableListOf<String>()

        for (d in seg) {
            runs += d.totalRunsThisBall
            if (d.isLegal) legalBalls++

            if (d.extraType == ExtraType.NONE || d.extraType == ExtraType.NO_BALL) {
                if (d.runsOffBat == 4) fours++
                if (d.runsOffBat == 6) sixes++
                extras += d.extraRuns
                if (d.strikerId.isNotBlank()) {
                    batterRuns[d.strikerId] = (batterRuns[d.strikerId] ?: 0) + d.runsOffBat
                }
            } else {
                extras += d.totalRunsThisBall
            }

            if (d.strikerId.isNotBlank() && d.strikerId !in pairOrder) {
                pairOrder.add(d.strikerId)
            }
            if (d.nonStrikerId.isNotBlank() && d.nonStrikerId !in pairOrder) {
                pairOrder.add(d.nonStrikerId)
            }
        }

        val batterAId = pairOrder.getOrNull(0) ?: ""
        val batterBId = pairOrder.getOrNull(1) ?: ""
        val batterAName = if (batterAId.isNotBlank()) playerNameLookup(batterAId).ifBlank { "Batter A" } else "Batter A"
        val batterBName = if (batterBId.isNotBlank()) playerNameLookup(batterBId).ifBlank { "Batter B" } else ""

        // Duration only if both timestamps are valid and span at least 1 realistic minute (<= 8 hours)
        val firstTs = seg.firstOrNull()?.timestamp ?: 0L
        val lastTs = seg.lastOrNull()?.timestamp ?: 0L
        val diffMin = if (firstTs > 0L && lastTs > firstTs) {
            ((lastTs - firstTs) / 60_000L).toInt()
        } else 0
        val validDurationMinutes = if (diffMin in 1..480) diffMin else null

        val milestoneLabel = when {
            runs >= 100 -> "100+ Stand"
            runs >= 50 -> "50+ Stand"
            else -> null
        }

        val endedWithWicket = seg.lastOrNull()?.isWicket == true
        val isUnbroken = !endedWithWicket && (!isInningsCompleted || idx == segments.lastIndex)

        PartnershipAnalyticsItem(
            partnershipNumber = idx + 1,
            batterAName = batterAName,
            batterBName = batterBName,
            batterARuns = batterRuns[batterAId] ?: 0,
            batterBRuns = batterRuns[batterBId] ?: 0,
            runs = runs,
            balls = legalBalls,
            fours = fours,
            sixes = sixes,
            extras = extras,
            durationMinutes = validDurationMinutes,
            milestoneLabel = milestoneLabel,
            isUnbroken = isUnbroken
        )
    }
}

fun computePhaseComparison(
    deliveries: List<Delivery>,
    phaseBoundaries: List<PhaseBoundary>
): List<ScoringPhaseStats> {
    // Assign each delivery its chronological 1-based over number cleanly using legal ball count
    val overDeliveriesMap = mutableMapOf<Int, MutableList<Delivery>>()
    var legalCountBefore = 0
    for (d in deliveries) {
        val over1Based = if (d.overNumber >= 0) {
            maxOf(1, (legalCountBefore / 6) + 1)
        } else 1
        // Note: if d.overNumber is explicitly trustworthy and legalCountBefore aligns, (legalCountBefore / 6) + 1 keeps extras inside the active over
        overDeliveriesMap.getOrPut(over1Based) { mutableListOf() }.add(d)
        if (d.isLegal) legalCountBefore++
    }

    return phaseBoundaries.map { boundary ->
        val phaseDeliveries = mutableListOf<Delivery>()
        for (ov in boundary.startOver..boundary.endOver) {
            overDeliveriesMap[ov]?.let { phaseDeliveries.addAll(it) }
        }

        if (phaseDeliveries.isEmpty()) {
            ScoringPhaseStats(
                boundary = boundary,
                hasStarted = false,
                runs = 0,
                wickets = 0,
                legalBalls = 0,
                runRate = null,
                fours = 0,
                sixes = 0,
                boundaries = 0,
                dotBalls = 0,
                dotBallPercent = null
            )
        } else {
            val runs = phaseDeliveries.sumOf { it.totalRunsThisBall }
            val wickets = phaseDeliveries.count { it.isWicket }
            val legalBalls = phaseDeliveries.count { it.isLegal }
            val fours = phaseDeliveries.count { (it.extraType == ExtraType.NONE || it.extraType == ExtraType.NO_BALL) && it.runsOffBat == 4 }
            val sixes = phaseDeliveries.count { (it.extraType == ExtraType.NONE || it.extraType == ExtraType.NO_BALL) && it.runsOffBat == 6 }
            val dotBalls = phaseDeliveries.count { it.isLegal && it.totalRunsThisBall == 0 && !it.isWicket }
            val rr = if (legalBalls > 0) (runs.toDouble() * 6.0) / legalBalls.toDouble() else null
            val dotPct = if (legalBalls > 0) (dotBalls.toDouble() * 100.0) / legalBalls.toDouble() else null

            ScoringPhaseStats(
                boundary = boundary,
                hasStarted = true,
                runs = runs,
                wickets = wickets,
                legalBalls = legalBalls,
                runRate = rr,
                fours = fours,
                sixes = sixes,
                boundaries = fours + sixes,
                dotBalls = dotBalls,
                dotBallPercent = dotPct
            )
        }
    }
}

fun computeInningsAnalyticsSeries(
    inningsIndex: Int,
    teamName: String,
    teamShort: String,
    inningsState: MatchInnings,
    deliveries: List<Delivery>,
    effectiveOvers: Int,
    targetScoreForChase: Int?,
    phaseBoundaries: List<PhaseBoundary>,
    playerNameLookup: (String) -> String
): InningsAnalyticsSeries {
    val deliveryPoints = mutableListOf<DeliveryWormPoint>()
    val overPoints = mutableListOf<OverProgressionPoint>()
    val wicketEvents = mutableListOf<WicketEventDetail>()

    var cumRuns = 0
    var cumLegalBalls = 0
    var cumWickets = 0

    // Group by 1-based over using running legal ball position so partial/extra deliveries stay accurately placed
    val overBuckets = linkedMapOf<Int, MutableList<Delivery>>()

    deliveries.forEachIndexed { idx, d ->
        val activeOver1Based = (cumLegalBalls / 6) + 1
        overBuckets.getOrPut(activeOver1Based) { mutableListOf() }.add(d)

        cumRuns += d.totalRunsThisBall
        if (d.isLegal) cumLegalBalls++

        val displayOver0Based = if (d.isLegal) ((cumLegalBalls - 1).coerceAtLeast(0)) / 6 else (cumLegalBalls / 6)
        val displayBallInOver = if (d.isLegal) (((cumLegalBalls - 1).coerceAtLeast(0)) % 6) + 1 else (cumLegalBalls % 6)
        val overBallLabel = "$displayOver0Based.$displayBallInOver"
        val exactOvers = cumLegalBalls.toFloat() / 6.0f

        var wicketNum: Int? = null
        var dismissedName: String? = null
        var dismissalText: String? = null

        if (d.isWicket) {
            cumWickets++
            wicketNum = cumWickets
            val dismissedId = d.dismissedPlayerId?.takeIf { it.isNotBlank() } ?: d.strikerId
            dismissedName = if (dismissedId.isNotBlank()) playerNameLookup(dismissedId).ifBlank { "Batter" } else "Batter"
            val bowlerName = if (d.bowlerId.isNotBlank()) playerNameLookup(d.bowlerId).ifBlank { "Bowler" } else "Bowler"
            dismissalText = formatDismissalText(d, playerNameLookup)

            wicketEvents.add(
                WicketEventDetail(
                    wicketNumber = cumWickets,
                    overNumber = displayOver0Based,
                    ballInOver = displayBallInOver,
                    overBallLabel = "$overBallLabel ov",
                    cumulativeLegalBalls = cumLegalBalls,
                    scoreAtDismissal = cumRuns,
                    dismissedPlayerId = dismissedId,
                    dismissedBatterName = dismissedName,
                    bowlerName = bowlerName,
                    dismissalText = dismissalText,
                    wicketType = d.wicketType,
                    deliveryRuns = d.totalRunsThisBall
                )
            )
        }

        deliveryPoints.add(
            DeliveryWormPoint(
                deliveryIndex = idx,
                overNumber = displayOver0Based,
                ballInOver = displayBallInOver,
                overBallLabel = overBallLabel,
                cumulativeLegalBalls = cumLegalBalls,
                cumulativeOversExact = exactOvers,
                cumulativeRuns = cumRuns,
                runsThisBall = d.totalRunsThisBall,
                isLegal = d.isLegal,
                isWicket = d.isWicket,
                wicketNumber = wicketNum,
                dismissedBatterName = dismissedName,
                dismissalText = dismissalText
            )
        )
    }

    var overCumRuns = 0
    var overCumWickets = 0
    var overCumBalls = 0
    val totalTargetBalls = effectiveOvers.coerceAtLeast(1) * 6

    overBuckets.forEach { (overNum, overDels) ->
        val runsInOver = overDels.sumOf { it.totalRunsThisBall }
        val wktsInOver = overDels.count { it.isWicket }
        val legalInOver = overDels.count { it.isLegal }
        overCumRuns += runsInOver
        overCumWickets += wktsInOver
        overCumBalls += legalInOver

        val rrAfter = if (overCumBalls > 0) (overCumRuns.toDouble() * 6.0) / overCumBalls.toDouble() else 0.0
        val reqRrAfter = if (targetScoreForChase != null && overCumRuns < targetScoreForChase) {
            val remBalls = (totalTargetBalls - overCumBalls).coerceAtLeast(0)
            if (remBalls > 0) ((targetScoreForChase - overCumRuns).toDouble() * 6.0) / remBalls.toDouble() else null
        } else null

        overPoints.add(
            OverProgressionPoint(
                overNumber = overNum,
                runsInOver = runsInOver,
                wicketsInOver = wktsInOver,
                legalBallsInOver = legalInOver,
                cumulativeRuns = overCumRuns,
                cumulativeWickets = overCumWickets,
                cumulativeLegalBalls = overCumBalls,
                runRateAfterOver = rrAfter,
                requiredRunRateAfterOver = reqRrAfter
            )
        )
    }

    val resolvedRuns = if (deliveries.isNotEmpty()) cumRuns else inningsState.totalRuns
    val resolvedWickets = if (deliveries.isNotEmpty()) cumWickets else inningsState.wickets
    val resolvedLegalBalls = if (deliveries.isNotEmpty()) cumLegalBalls else inningsState.legalBalls
    val resolvedOversString = "${resolvedLegalBalls / 6}.${resolvedLegalBalls % 6}"
    val resolvedCrr = if (resolvedLegalBalls > 0) (resolvedRuns.toDouble() * 6.0) / resolvedLegalBalls.toDouble() else 0.0

    val phaseStats = computePhaseComparison(deliveries, phaseBoundaries)
    val partnerships = computePartnershipsAnalytics(
        deliveries = deliveries,
        isInningsCompleted = inningsState.isCompleted,
        playerNameLookup = playerNameLookup
    )
    val distribution = computeScoringDistribution(deliveries)

    return InningsAnalyticsSeries(
        inningsIndex = inningsIndex,
        teamName = teamName,
        teamShort = teamShort,
        totalRuns = resolvedRuns,
        wickets = resolvedWickets,
        legalBalls = resolvedLegalBalls,
        oversString = resolvedOversString,
        currentRunRate = resolvedCrr,
        hasData = deliveries.isNotEmpty(),
        deliveryPoints = deliveryPoints,
        overPoints = overPoints,
        wicketEvents = wicketEvents,
        phaseStats = phaseStats,
        partnerships = partnerships,
        distribution = distribution
    )
}

fun computeMatchMomentum(
    inn1: InningsAnalyticsSeries,
    inn2: InningsAnalyticsSeries
): List<MomentumOverPoint> {
    val maxOv = maxOf(
        inn1.overPoints.maxOfOrNull { it.overNumber } ?: 0,
        inn2.overPoints.maxOfOrNull { it.overNumber } ?: 0
    )
    if (maxOv == 0) return emptyList()

    val map1 = inn1.overPoints.associateBy { it.overNumber }
    val map2 = inn2.overPoints.associateBy { it.overNumber }

    return (1..maxOv).map { ov ->
        val p1 = map1[ov]
        val p2 = map2[ov]
        val rr1 = if (p1 != null && p1.legalBallsInOver > 0) (p1.runsInOver.toDouble() * 6.0) / p1.legalBallsInOver else null
        val rr2 = if (p2 != null && p2.legalBallsInOver > 0) (p2.runsInOver.toDouble() * 6.0) / p2.legalBallsInOver else null
        val lead = if (p1 != null && p2 != null) p2.cumulativeRuns - p1.cumulativeRuns else null

        MomentumOverPoint(
            overNumber = ov,
            inn1RunsInOver = p1?.runsInOver,
            inn2RunsInOver = p2?.runsInOver,
            inn1WicketsInOver = p1?.wicketsInOver ?: 0,
            inn2WicketsInOver = p2?.wicketsInOver ?: 0,
            inn1CumulativeRuns = p1?.cumulativeRuns,
            inn2CumulativeRuns = p2?.cumulativeRuns,
            inn1OverRunRate = rr1,
            inn2OverRunRate = rr2,
            chaseLeadRuns = lead
        )
    }
}

fun computeMatchAnalyticsDashboard(
    match: CricketMatch,
    deliveriesInn1: List<Delivery>,
    deliveriesInn2: List<Delivery>,
    playerNameLookup: (String) -> String
): MatchAnalyticsDashboardState {
    val inn1BatTeamId = match.innings1.battingTeamId
    val inn1IsTeamA = inn1BatTeamId.isBlank() || inn1BatTeamId == match.teamAId
    val inn1TeamName = if (inn1IsTeamA) match.teamAName else match.teamBName
    val inn1TeamShort = if (inn1IsTeamA) {
        match.teamAShort.ifBlank { match.teamAName.take(3).uppercase() }
    } else {
        match.teamBShort.ifBlank { match.teamBName.take(3).uppercase() }
    }
    val inn2TeamName = if (inn1IsTeamA) match.teamBName else match.teamAName
    val inn2TeamShort = if (inn1IsTeamA) {
        match.teamBShort.ifBlank { match.teamBName.take(3).uppercase() }
    } else {
        match.teamAShort.ifBlank { match.teamAName.take(3).uppercase() }
    }

    val effectiveOvers = maxOf(match.effectiveOvers, 1)
    val phaseBoundaries = resolvePhaseBoundaries(match.format, effectiveOvers)

    val hasTarget = (match.isSecondInnings || deliveriesInn2.isNotEmpty() || match.status == MatchStatus.COMPLETED) &&
        (match.innings1.totalRuns > 0 || deliveriesInn1.isNotEmpty() || match.dlsRevisedTarget != null)
    val targetScore = if (hasTarget) match.targetScore else null

    val inn1Series = computeInningsAnalyticsSeries(
        inningsIndex = 1,
        teamName = inn1TeamName.ifBlank { "Team 1" },
        teamShort = inn1TeamShort.ifBlank { "T1" },
        inningsState = match.innings1,
        deliveries = deliveriesInn1,
        effectiveOvers = effectiveOvers,
        targetScoreForChase = null,
        phaseBoundaries = phaseBoundaries,
        playerNameLookup = playerNameLookup
    )

    val inn2Series = computeInningsAnalyticsSeries(
        inningsIndex = 2,
        teamName = inn2TeamName.ifBlank { "Team 2" },
        teamShort = inn2TeamShort.ifBlank { "T2" },
        inningsState = match.innings2,
        deliveries = deliveriesInn2,
        effectiveOvers = effectiveOvers,
        targetScoreForChase = targetScore,
        phaseBoundaries = phaseBoundaries,
        playerNameLookup = playerNameLookup
    )

    val currentRequiredRunRate = if (hasTarget && targetScore != null && match.status != MatchStatus.COMPLETED) {
        val remRuns = (targetScore - inn2Series.totalRuns).coerceAtLeast(0)
        val remBalls = ((effectiveOvers * 6) - inn2Series.legalBalls).coerceAtLeast(0)
        if (remBalls > 0 && remRuns > 0) (remRuns.toDouble() * 6.0) / remBalls.toDouble() else 0.0
    } else null

    val momentumOvers = computeMatchMomentum(inn1Series, inn2Series)

    val maxOversObserved = maxOf(
        effectiveOvers,
        inn1Series.overPoints.maxOfOrNull { it.overNumber } ?: 0,
        inn2Series.overPoints.maxOfOrNull { it.overNumber } ?: 0
    ).coerceAtLeast(1)

    val maxRunsObserved = maxOf(
        10,
        inn1Series.totalRuns,
        inn2Series.totalRuns,
        targetScore ?: 0
    )

    return MatchAnalyticsDashboardState(
        matchId = match.id,
        format = match.format,
        effectiveOvers = effectiveOvers,
        hasTarget = hasTarget,
        targetScore = targetScore,
        currentRequiredRunRate = currentRequiredRunRate,
        phaseBoundaries = phaseBoundaries,
        innings1 = inn1Series,
        innings2 = inn2Series,
        momentumOvers = momentumOvers,
        maxPlotRuns = maxRunsObserved,
        maxPlotOvers = maxOversObserved
    )
}
