package io.github.aneskuki.gymapp.domain.gym

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTest {
    @Test
    fun `suggested weights end exactly on a step`() {
        Device.entries.forEach { device ->
            val weights = device.weights ?: return@forEach
            assertTrue("$device", weights.minKg < weights.maxKg)
            assertEquals("$device", 0.0, (weights.maxKg - weights.minKg) % weights.stepKg, 0.0)
        }
    }

    @Test
    fun `the template has something from every group, but nothing rare`() {
        assertEquals(Device.Group.entries, Device.typical.map { it.group }.distinct())
        assertTrue(Device.LEG_PRESS in Device.typical)
        assertFalse(Device.TRAP_BAR in Device.typical)
    }
}
