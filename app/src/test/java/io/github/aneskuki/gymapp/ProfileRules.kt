package io.github.aneskuki.gymapp

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.core.app.ApplicationProvider
import io.github.aneskuki.gymapp.data.SavedProfile
import io.github.aneskuki.gymapp.domain.profile.Experience
import io.github.aneskuki.gymapp.domain.profile.Goal
import io.github.aneskuki.gymapp.domain.profile.Profile
import io.github.aneskuki.gymapp.domain.profile.Sex
import io.github.aneskuki.gymapp.domain.profile.TrainingPlace
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

val sampleProfile = Profile(
    goal = Goal.BUILD_MUSCLE,
    sex = Sex.FEMALE,
    birthYear = 1996,
    heightCm = 180,
    weightKg = 80.0,
    targetWeightKg = 84.0,
    experience = Experience.UP_TO_TWO_YEARS,
    trainingDays = 4,
    sessionMinutes = 60,
).withPlace(TrainingPlace.GYM)

val profileDao get() = ApplicationProvider.getApplicationContext<GymApplication>().database.profileDao()

/** Die App startet, als wäre das Onboarding schon erledigt. */
class FinishedOnboarding(private val profile: Profile = sampleProfile) : ExternalResource() {
    override fun before() = runBlocking { profileDao.save(SavedProfile(profile, openStep = null)) }
}

/** Die Datenbank lädt im Hintergrund, darauf wartet Compose nicht von allein. */
fun ComposeTestRule.waitForText(text: String, substring: Boolean = false) = waitFor { onAllNodes(hasText(text, substring)).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.waitUntilSaved(expected: SavedProfile) = waitFor { runBlocking { profileDao.load() } == expected }

fun ComposeTestRule.waitFor(condition: () -> Boolean) = waitUntil(15_000) {
    waitForIdle()
    condition()
}
