package com.example.model

import kotlin.math.roundToInt

val VALID_PITCH_LENGTHS: List<String> = listOf(
    "Yorker",
    "Full",
    "Good Length",
    "Short",
    "Bouncer"
)

val VALID_PITCH_LINES: List<String> = listOf(
    "Outside Off",
    "Off Stump",
    "Middle",
    "Leg Stump",
    "Down Leg"
)

private val CANONICAL_PITCH_LENGTH_MAP = VALID_PITCH_LENGTHS.associateBy { it.lowercase() }
private val CANONICAL_PITCH_LINE_MAP = VALID_PITCH_LINES.associateBy { it.lowercase() }

/**
 * Normalizes a pitch length value to its canonical label if valid, or returns null.
 */
fun normalizeValidPitchLength(raw: String?): String? {
    val trimmed = raw?.trim()?.lowercase() ?: return null
    if (trimmed.isEmpty()) return null
    return CANONICAL_PITCH_LENGTH_MAP[trimmed]
}

/**
 * Normalizes a pitch line value to its canonical label if valid, or returns null.
 */
fun normalizeValidPitchLine(raw: String?): String? {
    val trimmed = raw?.trim()?.lowercase() ?: return null
    if (trimmed.isEmpty()) return null
    return CANONICAL_PITCH_LINE_MAP[trimmed]
}

/**
 * Returns true strictly when this delivery carries explicit, finite, valid Wagon Wheel coordinates.
 * Never infers coordinates from runs, extras, or missing values.
 */
fun Delivery.hasValidShotData(): Boolean {
    if (extraType == ExtraType.PENALTY_BATTING || extraType == ExtraType.PENALTY_FIELDING) {
        return false
    }
    val angle = shotAngle ?: return false
    val dist = shotDistance ?: return false
    if (!angle.isFinite() || angle < 0f || angle > 360f) return false
    if (!dist.isFinite() || dist <= 0f || dist > 1.0f) return false
    return true
}

/**
 * Returns true strictly when this delivery carries both a valid pitch length and valid pitch line.
 */
fun Delivery.hasValidPitchData(): Boolean {
    if (extraType == ExtraType.PENALTY_BATTING || extraType == ExtraType.PENALTY_FIELDING) {
        return false
    }
    return canonicalPitchLength() != null && canonicalPitchLine() != null
}

fun Delivery.canonicalPitchLength(): String? = normalizeValidPitchLength(pitchLength)

fun Delivery.canonicalPitchLine(): String? = normalizeValidPitchLine(pitchLine)

/**
 * Matches a delivery against Scorecard Wagon Wheel / Pitch Map filter keys:
 * ALL, 4S, 6S, 1-3, DOTS, WICKETS.
 */
fun Delivery.matchesTelemetryFilter(filterKey: String): Boolean {
    return when (filterKey) {
        "4S" -> runsOffBat == 4
        "6S" -> runsOffBat == 6
        "1-3" -> runsOffBat in 1..3
        "DOTS" -> runsOffBat == 0 && extraRuns == 0 && !isWicket
        "WICKETS" -> isWicket
        else -> true
    }
}

/**
 * Normalizes shotAngle into [0f, 360f) and returns true for Off Side (0..180 inclusive),
 * false for Leg Side (> 180). Caller must ensure [hasValidShotData] is true.
 */
fun isOffSideShotAngle(angleDeg: Float): Boolean {
    val normalized = ((angleDeg % 360f) + 360f) % 360f
    return normalized <= 180f
}

data class WagonWheelSummary(
    val totalInningsRuns: Int,
    val totalInningsDeliveries: Int,
    val totalMappedDeliveries: Int,
    val totalMappedRuns: Int,
    val filteredDeliveries: List<Delivery>,
    val filteredMappedRuns: Int,
    val offSideRuns: Int,
    val legSideRuns: Int,
    val offSidePercent: Int,
    val legSidePercent: Int,
    val hasAnyShotData: Boolean,
    val hasFilteredShotData: Boolean
)

/**
 * Computes Wagon Wheel filtered deliveries and Off/Leg distribution strictly over deliveries
 * that have explicit valid shot-location telemetry.
 */
fun computeWagonWheelSummary(
    inningsDeliveries: List<Delivery>,
    filterKey: String = "ALL",
    inningsTotalRuns: Int? = null
): WagonWheelSummary {
    val resolvedInningsRuns = inningsTotalRuns ?: inningsDeliveries.sumOf { it.totalRunsThisBall }
    val allMapped = inningsDeliveries.filter { it.hasValidShotData() }
    val filtered = allMapped.filter { it.matchesTelemetryFilter(filterKey) }

    val totalMappedRuns = allMapped.sumOf { it.runsOffBat }
    val filteredMappedRuns = filtered.sumOf { it.runsOffBat }

    val offSideRuns = filtered
        .filter { isOffSideShotAngle(it.shotAngle!!) }
        .sumOf { it.runsOffBat }
    val legSideRuns = filtered
        .filter { !isOffSideShotAngle(it.shotAngle!!) }
        .sumOf { it.runsOffBat }

    val splitTotal = offSideRuns + legSideRuns
    val offPercent = if (splitTotal > 0) ((offSideRuns * 100.0) / splitTotal).roundToInt() else 0
    val legPercent = if (splitTotal > 0) 100 - offPercent else 0

    return WagonWheelSummary(
        totalInningsRuns = resolvedInningsRuns,
        totalInningsDeliveries = inningsDeliveries.size,
        totalMappedDeliveries = allMapped.size,
        totalMappedRuns = totalMappedRuns,
        filteredDeliveries = filtered,
        filteredMappedRuns = filteredMappedRuns,
        offSideRuns = offSideRuns,
        legSideRuns = legSideRuns,
        offSidePercent = offPercent,
        legSidePercent = legPercent,
        hasAnyShotData = allMapped.isNotEmpty(),
        hasFilteredShotData = filtered.isNotEmpty()
    )
}

data class PitchMapSummary(
    val totalInningsDeliveries: Int,
    val totalMappedDeliveries: Int,
    val filteredDeliveries: List<Delivery>,
    val countsByLength: Map<String, Int>,
    val countsByLine: Map<String, Int>,
    val hasAnyPitchData: Boolean,
    val hasFilteredPitchData: Boolean
)

/**
 * Computes Pitch Map filtered deliveries and length/line counts strictly over deliveries
 * that have explicit valid pitch-length and pitch-line telemetry.
 */
fun computePitchMapSummary(
    inningsDeliveries: List<Delivery>,
    filterKey: String = "ALL"
): PitchMapSummary {
    val allMapped = inningsDeliveries.filter { it.hasValidPitchData() }
    val filtered = allMapped.filter { it.matchesTelemetryFilter(filterKey) }

    val countsByLength = VALID_PITCH_LENGTHS.associateWith { len ->
        filtered.count { it.canonicalPitchLength() == len }
    }
    val countsByLine = VALID_PITCH_LINES.associateWith { line ->
        filtered.count { it.canonicalPitchLine() == line }
    }

    return PitchMapSummary(
        totalInningsDeliveries = inningsDeliveries.size,
        totalMappedDeliveries = allMapped.size,
        filteredDeliveries = filtered,
        countsByLength = countsByLength,
        countsByLine = countsByLine,
        hasAnyPitchData = allMapped.isNotEmpty(),
        hasFilteredPitchData = filtered.isNotEmpty()
    )
}
