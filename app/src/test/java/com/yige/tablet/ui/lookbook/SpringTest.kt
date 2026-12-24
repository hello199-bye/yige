package com.yige.tablet.ui.lookbook

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SpringTest {

    @Test
    fun spring_convergesToTargetAndSettles() {
        val spring = CriticalSpring(0f)
        spring.glideTo(3f)
        assertFalse(spring.settled)

        var now = 0L
        var frames = 0
        while (!spring.settled && frames < 600) {
            now += 16_666_667L
            spring.step(now)
            frames++
        }

        assertTrue("spring should settle, took $frames frames", spring.settled)
        assertEquals(3f, spring.position, 0.0005f)
        assertEquals(0f, spring.velocity, 0.0005f)
        // 临界阻尼 10s 内必然静止
        assertTrue(frames < 600)
    }

    @Test
    fun spring_canCrossZeroAndNegative() {
        val spring = CriticalSpring(0.2f)
        spring.glideTo(-3.2f)
        var now = 0L
        while (!spring.settled) {
            now += 16_666_667L
            spring.step(now)
        }
        assertEquals(-3.2f, spring.position, 0.0005f)
    }

    @Test
    fun snapTo_stopsImmediately() {
        val spring = CriticalSpring(0f)
        spring.glideTo(5f)
        spring.step(16_666_667L)
        spring.snapTo(2f)
        assertTrue(spring.settled)
        assertEquals(2f, spring.position)
        assertEquals(2f, spring.target)
        assertFalse(spring.step(33_333_334L))
    }

    @Test
    fun dragSetPosition_isInstant() {
        val spring = CriticalSpring(0f)
        spring.trackTo(1.37f)
        assertTrue(spring.settled)
        assert(abs(spring.position - 1.37f) < 1e-6f)
    }

    @Test
    fun dtClamp_doesNotExplode() {
        val spring = CriticalSpring(0f)
        spring.glideTo(1f)
        // 模拟极长帧（1s），dt 应被夹到 0.034s，数值稳定收敛
        var now = 0L
        var frames = 0
        while (!spring.settled && frames < 1000) {
            now += 1_000_000_000L
            spring.step(now)
            frames++
        }
        assertTrue(spring.settled)
        assertEquals(1f, spring.position, 0.0005f)
    }
}
