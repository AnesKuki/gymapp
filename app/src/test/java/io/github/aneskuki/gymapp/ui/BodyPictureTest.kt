package io.github.aneskuki.gymapp.ui

import io.github.aneskuki.gymapp.domain.exercise.Muscle
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyPictureTest {
    @Test
    fun `every muscle has a place on the body`() {
        assertEquals(Muscle.entries.toSet(), Spots.map { it.muscle }.toSet())
    }

    @Test
    fun `every area of the filter warms up something`() {
        FocusArea.entries.forEach { assertTrue(it.name, it.muscles.isNotEmpty()) }
    }
}
