package com.example

import com.example.data.firestore.FirestoreDeliveryDocument
import com.example.data.firestore.toFirestoreMap
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test

class WagonWheelPitchValidationTest {

    private fun baseDelivery(
        id: String = "d1",
        runsOffBat: Int = 0,
        extraType: ExtraType = ExtraType.NONE,
        extraRuns: Int = 0,
        isWicket: Boolean = false,
        wicketType: WicketType? = null,
        shotAngle: Float? = null,
        shotDistance: Float? = null,
        shotZone: String? = null,
        pitchLength: String? = null,
        pitchLine: String? = null
    ) = Delivery(
        id = id,
        matchId = "m1",
        inningsIndex = 1,
        overNumber = 0,
        ballInOver = 1,
        isLegal = extraType.isLegal,
        strikerId = "bat1",
        nonStrikerId = "bat2",
        bowlerId = "bowl1",
        runsOffBat = runsOffBat,
        extraType = extraType,
        extraRuns = extraRuns,
        isWicket = isWicket,
        wicketType = wicketType,
        shotAngle = shotAngle,
        shotDistance = shotDistance,
        shotZone = shotZone,
        pitchLength = pitchLength,
        pitchLine = pitchLine
    )

    @Test
    fun scenario1_inningsWithoutShotLocationsProducesEmptyWagonWheelAndZeroFakeSplit() {
        val deliveries = listOf(
            baseDelivery(id = "d1", runsOffBat = 4),
            baseDelivery(id = "d2", runsOffBat = 6),
            baseDelivery(id = "d3", runsOffBat = 1),
            baseDelivery(id = "d4", runsOffBat = 0),
            baseDelivery(id = "d5", isWicket = true, wicketType = WicketType.BOWLED)
        )

        val summary = computeWagonWheelSummary(deliveries, filterKey = "ALL", inningsTotalRuns = 11)

        assertFalse(summary.hasAnyShotData)
        assertFalse(summary.hasFilteredShotData)
        assertEquals(0, summary.totalMappedDeliveries)
        assertEquals(0, summary.totalMappedRuns)
        assertEquals(11, summary.totalInningsRuns)
        assertTrue(summary.filteredDeliveries.isEmpty())
        assertEquals(0, summary.offSideRuns)
        assertEquals(0, summary.legSideRuns)
        assertEquals(0, summary.offSidePercent)
        assertEquals(0, summary.legSidePercent)
    }

    @Test
    fun scenario2_partialShotDataOnlyPlotsExplicitlyRecordedShots() {
        val deliveries = listOf(
            baseDelivery(id = "d1", runsOffBat = 4, shotAngle = 45f, shotDistance = 0.9f, shotZone = "Cover Drive"),
            baseDelivery(id = "d2", runsOffBat = 6), // No shot data
            baseDelivery(id = "d3", runsOffBat = 2, shotAngle = 250f, shotDistance = 0.6f, shotZone = "Mid Wicket / Flick"),
            baseDelivery(id = "d4", runsOffBat = 1) // No shot data
        )

        val summary = computeWagonWheelSummary(deliveries, filterKey = "ALL", inningsTotalRuns = 13)

        assertTrue(summary.hasAnyShotData)
        assertTrue(summary.hasFilteredShotData)
        assertEquals(13, summary.totalInningsRuns)
        assertEquals(4, summary.totalInningsDeliveries)
        assertEquals(2, summary.totalMappedDeliveries)
        assertEquals(6, summary.totalMappedRuns) // 4 + 2, excludes unmapped 6 and 1
        assertEquals(listOf("d1", "d3"), summary.filteredDeliveries.map { it.id })
        assertEquals(4, summary.offSideRuns)
        assertEquals(2, summary.legSideRuns)
        assertEquals(67, summary.offSidePercent)
        assertEquals(33, summary.legSidePercent)
    }

    @Test
    fun scenario3_filtersOperateStrictlyOnValidRecordedShotDeliveries() {
        val deliveries = listOf(
            baseDelivery(id = "d_four_mapped", runsOffBat = 4, shotAngle = 70f, shotDistance = 0.92f),
            baseDelivery(id = "d_four_unmapped", runsOffBat = 4),
            baseDelivery(id = "d_six_unmapped", runsOffBat = 6),
            baseDelivery(id = "d_single_mapped", runsOffBat = 1, shotAngle = 220f, shotDistance = 0.45f),
            baseDelivery(id = "d_dot_mapped", runsOffBat = 0, shotAngle = 10f, shotDistance = 0.25f),
            baseDelivery(id = "d_wide_zero_bat", runsOffBat = 0, extraType = ExtraType.WIDE, extraRuns = 1, shotAngle = 15f, shotDistance = 0.3f),
            baseDelivery(id = "d_wicket_unmapped", isWicket = true, wicketType = WicketType.CAUGHT),
            baseDelivery(id = "d_wicket_mapped", isWicket = true, wicketType = WicketType.CAUGHT, shotAngle = 120f, shotDistance = 0.65f)
        )

        val fours = computeWagonWheelSummary(deliveries, "4S")
        assertEquals(listOf("d_four_mapped"), fours.filteredDeliveries.map { it.id })

        val sixes = computeWagonWheelSummary(deliveries, "6S")
        assertTrue(sixes.hasAnyShotData)
        assertFalse(sixes.hasFilteredShotData)
        assertTrue(sixes.filteredDeliveries.isEmpty())

        val singlesTwos = computeWagonWheelSummary(deliveries, "1-3")
        assertEquals(listOf("d_single_mapped"), singlesTwos.filteredDeliveries.map { it.id })

        val dots = computeWagonWheelSummary(deliveries, "DOTS")
        assertEquals(listOf("d_dot_mapped"), dots.filteredDeliveries.map { it.id })

        val wickets = computeWagonWheelSummary(deliveries, "WICKETS")
        assertEquals(listOf("d_wicket_mapped"), wickets.filteredDeliveries.map { it.id })
    }

    @Test
    fun scenario4_boundaryAndStraightAnglesHandledWithoutDoubleCounting180() {
        val deliveries = listOf(
            baseDelivery(id = "d0", runsOffBat = 4, shotAngle = 0f, shotDistance = 0.9f),
            baseDelivery(id = "d180", runsOffBat = 2, shotAngle = 180f, shotDistance = 0.5f),
            baseDelivery(id = "d360", runsOffBat = 6, shotAngle = 360f, shotDistance = 0.95f), // 360 == 0
            baseDelivery(id = "d270", runsOffBat = 4, shotAngle = 270f, shotDistance = 0.85f)
        )

        val summary = computeWagonWheelSummary(deliveries, "ALL", inningsTotalRuns = 16)

        assertEquals(12, summary.offSideRuns) // 4 + 2 + 6
        assertEquals(4, summary.legSideRuns)
        assertEquals(75, summary.offSidePercent)
        assertEquals(25, summary.legSidePercent)
        assertEquals(16, summary.offSideRuns + summary.legSideRuns)
    }

    @Test
    fun scenario5_invalidMalformedShotAndPitchFieldsAreRejectedCleanly() {
        val missingDistance = baseDelivery(id = "bad1", runsOffBat = 4, shotAngle = 45f, shotDistance = null)
        val zeroDistance = baseDelivery(id = "bad2", runsOffBat = 4, shotAngle = 45f, shotDistance = 0f)
        val negativeDistance = baseDelivery(id = "bad3", runsOffBat = 4, shotAngle = 45f, shotDistance = -0.3f)
        val overOneDistance = baseDelivery(id = "bad4", runsOffBat = 4, shotAngle = 45f, shotDistance = 1.5f)
        val nanAngle = baseDelivery(id = "bad5", runsOffBat = 4, shotAngle = Float.NaN, shotDistance = 0.8f)
        val outOfRangeAngle = baseDelivery(id = "bad6", runsOffBat = 4, shotAngle = 400f, shotDistance = 0.8f)
        val penaltyWithShot = baseDelivery(
            id = "bad7",
            extraType = ExtraType.PENALTY_BATTING,
            extraRuns = 5,
            shotAngle = 90f,
            shotDistance = 0.5f,
            pitchLength = "Full",
            pitchLine = "Off Stump"
        )
        val onlyPitchLength = baseDelivery(id = "badPitch1", pitchLength = "Good Length", pitchLine = null)
        val onlyPitchLine = baseDelivery(id = "badPitch2", pitchLength = null, pitchLine = "Middle")
        val invalidPitchValues = baseDelivery(id = "badPitch3", pitchLength = "Half Volley", pitchLine = "Wide Outside")

        listOf(missingDistance, zeroDistance, negativeDistance, overOneDistance, nanAngle, outOfRangeAngle, penaltyWithShot)
            .forEach { assertFalse("${it.id} should be invalid shot data", it.hasValidShotData()) }

        listOf(onlyPitchLength, onlyPitchLine, invalidPitchValues, penaltyWithShot)
            .forEach { assertFalse("${it.id} should be invalid pitch data", it.hasValidPitchData()) }

        // Original scoring fields remain intact
        assertEquals(4, missingDistance.runsOffBat)
        assertEquals(4, outOfRangeAngle.runsOffBat)
    }

    @Test
    fun scenario6_pitchMapRequiresExplicitLengthAndLineAndRespectsFilters() {
        val deliveries = listOf(
            baseDelivery(id = "p1", runsOffBat = 4, pitchLength = "full", pitchLine = "outside off"),
            baseDelivery(id = "p2", runsOffBat = 0, pitchLength = "Yorker", pitchLine = "Middle"),
            baseDelivery(id = "p3", runsOffBat = 6, pitchLength = "Good Length", pitchLine = null), // Missing line -> excluded
            baseDelivery(id = "p4", runsOffBat = 1) // No pitch data
        )

        val allSummary = computePitchMapSummary(deliveries, "ALL")
        assertTrue(allSummary.hasAnyPitchData)
        assertTrue(allSummary.hasFilteredPitchData)
        assertEquals(4, allSummary.totalInningsDeliveries)
        assertEquals(2, allSummary.totalMappedDeliveries)
        assertEquals(listOf("p1", "p2"), allSummary.filteredDeliveries.map { it.id })
        assertEquals(1, allSummary.countsByLength["Full"])
        assertEquals(1, allSummary.countsByLength["Yorker"])
        assertEquals(0, allSummary.countsByLength["Good Length"])
        assertEquals(1, allSummary.countsByLine["Outside Off"])
        assertEquals(1, allSummary.countsByLine["Middle"])

        val sixSummary = computePitchMapSummary(deliveries, "6S")
        assertTrue(sixSummary.hasAnyPitchData)
        assertFalse(sixSummary.hasFilteredPitchData)
        assertTrue(sixSummary.filteredDeliveries.isEmpty())

        val noPitchSummary = computePitchMapSummary(listOf(baseDelivery(id = "empty1", runsOffBat = 2)), "ALL")
        assertFalse(noPitchSummary.hasAnyPitchData)
        assertEquals(0, noPitchSummary.totalMappedDeliveries)
    }

    @Test
    fun scenario7_firestoreDeliveryMappingPreservesNullAndValidTelemetry() {
        val withoutTelemetry = baseDelivery(id = "d_plain", runsOffBat = 4)
        val mapPlain = withoutTelemetry.toFirestoreMap("user1")
        assertNull(mapPlain["shotAngle"])
        assertNull(mapPlain["shotDistance"])
        assertNull(mapPlain["pitchLength"])
        assertNull(mapPlain["pitchLine"])

        val docLegacy = FirestoreDeliveryDocument(
            deliveryId = "d_plain",
            matchId = "m1",
            userId = "user1",
            runsOffBat = 4
        )
        val restoredPlain = docLegacy.toDelivery()
        assertFalse(restoredPlain.hasValidShotData())
        assertFalse(restoredPlain.hasValidPitchData())

        val withTelemetry = baseDelivery(
            id = "d_tel",
            runsOffBat = 6,
            shotAngle = 295f,
            shotDistance = 0.96f,
            shotZone = "Long On / Lofted",
            pitchLength = "Full",
            pitchLine = "Leg Stump"
        )
        val mapTel = withTelemetry.toFirestoreMap("user1")
        val docTel = FirestoreDeliveryDocument(
            deliveryId = "d_tel",
            matchId = "m1",
            userId = "user1",
            runsOffBat = 6,
            shotAngle = mapTel["shotAngle"] as Double?,
            shotDistance = mapTel["shotDistance"] as Double?,
            shotZone = mapTel["shotZone"] as String?,
            pitchLength = mapTel["pitchLength"] as String?,
            pitchLine = mapTel["pitchLine"] as String?
        )
        val restoredTel = docTel.toDelivery()
        assertTrue(restoredTel.hasValidShotData())
        assertTrue(restoredTel.hasValidPitchData())
        assertEquals(295f, restoredTel.shotAngle!!, 0.01f)
        assertEquals(0.96f, restoredTel.shotDistance!!, 0.01f)
        assertEquals("Full", restoredTel.canonicalPitchLength())
        assertEquals("Leg Stump", restoredTel.canonicalPitchLine())
    }
}
