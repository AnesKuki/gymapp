package io.github.aneskuki.gymapp.exchange

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import io.github.aneskuki.gymapp.data.OwnExercise
import io.github.aneskuki.gymapp.domain.exercise.Gear
import io.github.aneskuki.gymapp.domain.exercise.Movement
import io.github.aneskuki.gymapp.domain.plan.Plan
import io.github.aneskuki.gymapp.domain.plan.PlannedExercise
import io.github.aneskuki.gymapp.domain.plan.SetGoal
import io.github.aneskuki.gymapp.domain.plan.Workout
import io.github.aneskuki.gymapp.domain.plan.newId
import io.github.aneskuki.gymapp.domain.plan.suggestPlan
import io.github.aneskuki.gymapp.domain.profile.FocusArea
import io.github.aneskuki.gymapp.sampleProfile
import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PlanFormatTest {
    private val tower = OwnExercise("own-1", "Zugturm", FocusArea.BACK, Movement.PULL, Gear.MACHINE)
    private val plan = Plan(
        "p", "Kraft & Größe", isActive = true,
        days = listOf(
            Workout("a", "Tag „A“", DayOfWeek.MONDAY, listOf(PlannedExercise("1", "Barbell_Squat", SetGoal(4, 5, 8, 180)), PlannedExercise("2", "own-1"))),
            Workout("b", "Frei", exercises = emptyList()),
        ),
    )

    /** Ohne IDs, die sind nach jedem Lesen neu. */
    private fun Plan.content() = name to days.map { day -> Triple(day.name, day.weekday, day.exercises.map { it.exerciseId to it.goal }) }

    private fun problem(text: String) = assertThrows(text.take(80), PlanFormatException::class.java) { PlanFormat.read(text) }.problem

    @Test
    fun `a plan arrives complete, with new ids and only the own exercises it uses`() {
        val shared = PlanFormat.read(PlanFormat.write(plan, listOf(tower, tower.copy(id = "own-2", name = "Unbenutzt"))))
        assertEquals(plan.content(), shared.plan.content())
        assertEquals(listOf(tower), shared.own)
        assertEquals(false, shared.plan.isActive)
        assertTrue(listOf(plan.id, "a", "b", "1", "2").none { old -> old == shared.plan.id || shared.plan.days.any { day -> day.id == old || day.exercises.any { it.id == old } } })
    }

    @Test
    fun `a whole week fits into a code that a reader understands`() {
        val week = suggestPlan(sampleProfile.copy(trainingDays = 6, sessionMinutes = 60)).days.map { Workout(newId(), "${it.kind}", it.weekday, it.exercises) }
        val large = Plan("p", "Sechs Tage", days = week)
        val code = checkNotNull(PlanFormat.writeQr(large, emptyList()))

        // Wie auf dem Bildschirm: jedes Kästchen vier Pixel, ringsum vier leere.
        val matrix = Encoder.encode(code, ErrorCorrectionLevel.L).matrix
        val width = (matrix.width + 8) * 4
        val pixels = IntArray(width * width) { place ->
            val x = place % width / 4 - 4
            val y = place / width / 4 - 4
            if (x in 0 until matrix.width && y in 0 until matrix.height && matrix[x, y].toInt() == 1) 0x000000 else 0xFFFFFF
        }
        val seen = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(width, width, pixels))), mapOf(DecodeHintType.PURE_BARCODE to true)).text
        assertEquals(large.content(), PlanFormat.read(PlanFormat.unpackQr(seen)).plan.content())
    }

    @Test
    fun `a huge plan goes only as a file`() {
        val huge = plan.copy(days = List(14) { day -> Workout("$day", newId(), exercises = List(20) { PlannedExercise(newId(), newId()) }) })
        assertNull(PlanFormat.writeQr(huge, emptyList()))
        assertNotNull(PlanFormat.read(PlanFormat.write(huge, emptyList())))
    }

    @Test
    fun `foreign, broken and impossible content is refused`() {
        val good = PlanFormat.write(plan, listOf(tower))
        listOf(
            "", "{}", "[]", "https://example.org", good.dropLast(20), good.replace("gym-plan", "gym"), good.replace("\"weekday\":1", "\"weekday\":9"),
            good.replace(",4,5,8,180]", ",400,5,8,180]"), good.replace(",4,5,8,180]", ",4,8,5,180]"), good.replace(",4,5,8,180]", ",4,5,8,-1]"), good.replace(",4,5,8,180]", "]"),
            good.replace("\"PULL\"", "\"DROP\""), good.replace("Kraft & Größe", "  "),
        ).forEach { assertEquals(it, PlanProblem.NOT_A_PLAN, problem(it)) }
        assertEquals(PlanProblem.TOO_NEW, problem(good.replace("\"version\":1", "\"version\":2")))

        listOf("4008400401621", "GYM1:", "GYM1:%%%", "GYM1:AAAA").forEach { code ->
            assertEquals(code, PlanProblem.NOT_A_PLAN, assertThrows(code, PlanFormatException::class.java) { PlanFormat.unpackQr(code) }.problem)
        }
    }
}
