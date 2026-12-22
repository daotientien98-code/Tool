package com.example

import com.example.core.RoadPredictor
import com.example.core.XorDecoder
import com.example.model.RoadSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XorDecoderAndPredictorTest {

    @Test
    fun xorDecodeRoundTripFiltersValidChars() {
        val raw = "BBPTX1PB"
        val key = 73
        val encoded = XorDecoder.encodeXorRoad(raw, key)
        val decoded = XorDecoder.decodeXorRoad(encoded, key)
        assertEquals(
            listOf(RoadSide.BANKER, RoadSide.BANKER, RoadSide.PLAYER, RoadSide.TIE, RoadSide.PLAYER, RoadSide.BANKER),
            decoded
        )
    }

    @Test
    fun xorDecodeHandlesInvalidBase64Gracefully() {
        assertTrue(XorDecoder.decodeXorRoad("!!!not-base64!!!", 42).isEmpty())
        assertTrue(XorDecoder.decodeXorRoad("", 42).isEmpty())
        assertTrue(XorDecoder.decodeXorRoad(null, 42).isEmpty())
    }

    @Test
    fun predictorWaitsWhenLessThanFourHands() {
        val result = RoadPredictor.predict(listOf(RoadSide.BANKER, RoadSide.PLAYER, RoadSide.TIE))
        assertNull(result.predict)
        assertEquals(0, result.confidence)
        assertEquals(listOf("Chưa đủ 4 ván"), result.reasons)
    }

    @Test
    fun predictorDetectsStreakAndReversal() {
        val streak3 = listOf(RoadSide.PLAYER, RoadSide.BANKER, RoadSide.BANKER, RoadSide.BANKER)
        val res3 = RoadPredictor.predict(streak3)
        assertNotNull(res3.predict)
        assertTrue(res3.reasons.any { it.startsWith("Bệt×3") })
        assertTrue(res3.confidence in 51..78)

        val streak6 = List(6) { RoadSide.BANKER }
        val res6 = RoadPredictor.predict(streak6)
        assertTrue(res6.reasons.any { it.startsWith("Bẻ×6→P") })
    }

    @Test
    fun predictorDetectsAlternatingOneOne() {
        val alt = listOf(RoadSide.BANKER, RoadSide.PLAYER, RoadSide.BANKER, RoadSide.PLAYER)
        val res = RoadPredictor.predict(alt)
        assertTrue(res.reasons.any { it == "1-1→B" })
    }

    @Test
    fun bigRoadGridStacksColumnsAndAttachesTies() {
        val road = listOf(
            RoadSide.BANKER, RoadSide.TIE, RoadSide.BANKER,
            RoadSide.PLAYER, RoadSide.PLAYER, RoadSide.TIE, RoadSide.TIE
        )
        val (points, cols) = RoadPredictor.buildBigRoadGrid(road, maxRows = 6)
        assertEquals(2, cols)
        assertEquals(4, points.size)
        assertEquals(1, points[0].tieCount)
        assertEquals(0, points[0].col)
        assertEquals(0, points[0].row)
        assertEquals(0, points[1].col)
        assertEquals(1, points[1].row)
        assertEquals(1, points[2].col)
        assertEquals(0, points[2].row)
        assertEquals(2, points[3].tieCount)
    }
}
