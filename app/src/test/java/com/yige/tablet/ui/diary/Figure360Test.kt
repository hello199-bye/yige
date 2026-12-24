package com.yige.tablet.ui.diary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Figure360Test {

    @Test
    fun parseFrames_handlesBlankInvalidAndValidJson() {
        assertTrue(Figure360.parseFrames(null).isEmpty())
        assertTrue(Figure360.parseFrames("  ").isEmpty())
        assertTrue(Figure360.parseFrames("not-json").isEmpty())
        assertEquals(listOf("looks/a.png", "looks/b.png"), Figure360.parseFrames("[\"looks/a.png\",\"looks/b.png\"]"))
        assertEquals(listOf("looks/a.png"), Figure360.parseFrames("[\"looks/a.png\",\"\"]"))
    }

    @Test
    fun wrap_normalizesToZeroUntil360() {
        assertEquals(0f, Figure360.wrap(0f), 0.0001f)
        assertEquals(10f, Figure360.wrap(370f), 0.0001f)
        assertEquals(350f, Figure360.wrap(-10f), 0.0001f)
        assertEquals(90f, Figure360.wrap(90f + 720f), 0.0001f)
        assertEquals(270f, Figure360.wrap(-90f), 0.0001f)
    }

    @Test
    fun frameIndex_picksNearestOfTwelveFrames() {
        assertEquals(0, Figure360.frameIndex(0f))
        assertEquals(0, Figure360.frameIndex(14.9f))
        assertEquals(1, Figure360.frameIndex(15f))
        assertEquals(1, Figure360.frameIndex(44.9f))
        assertEquals(6, Figure360.frameIndex(180f))
        assertEquals(11, Figure360.frameIndex(344.9f))
        assertEquals(0, Figure360.frameIndex(345f))
        assertEquals(0, Figure360.frameIndex(359.9f))
    }

    @Test
    fun frameIndex_singleFrameAlwaysZero() {
        assertEquals(0, Figure360.frameIndex(123f, frameCount = 1))
        assertEquals(0, Figure360.frameIndex(123f, frameCount = 0))
    }

    @Test
    fun pose_frontHalfTiltsWithoutMirror() {
        val front = Figure360.pose(0f)
        assertFalse(front.mirrored)
        assertEquals(0f, front.rotationY, 0.001f)

        val quarter = Figure360.pose(45f)
        assertFalse(quarter.mirrored)
        assertEquals(Figure360.MAX_TILT_DEG / 2f, quarter.rotationY, 0.001f)

        val side = Figure360.pose(89.9f)
        assertFalse(side.mirrored)
        assertTrue(side.rotationY <= Figure360.MAX_TILT_DEG + 0.001f)
    }

    @Test
    fun pose_backHalfIsMirroredAndTiltsOppositely() {
        val back = Figure360.pose(180f)
        assertTrue(back.mirrored)
        assertEquals(0f, back.rotationY, 0.001f)

        val leftBack = Figure360.pose(135f)
        assertTrue(leftBack.mirrored)
        assertEquals(-Figure360.MAX_TILT_DEG / 2f, leftBack.rotationY, 0.001f)

        val rightBack = Figure360.pose(225f)
        assertTrue(rightBack.mirrored)
        assertEquals(Figure360.MAX_TILT_DEG / 2f, rightBack.rotationY, 0.001f)
    }

    @Test
    fun pose_neverExceedsMaxTiltAcrossFullTurn() {
        var yaw = 0f
        while (yaw < 360f) {
            val p = Figure360.pose(yaw)
            assertTrue("tilt out of range at $yaw: ${p.rotationY}", kotlin.math.abs(p.rotationY) <= Figure360.MAX_TILT_DEG + 0.001f)
            yaw += 0.5f
        }
        val tail = Figure360.pose(315f)
        assertFalse(tail.mirrored)
        assertEquals(-Figure360.MAX_TILT_DEG / 2f, tail.rotationY, 0.001f)
    }
}
