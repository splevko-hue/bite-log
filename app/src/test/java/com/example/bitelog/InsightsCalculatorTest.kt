package com.example.bitelog

import com.example.bitelog.data.db.entities.AllergyEpisode
import com.example.bitelog.data.db.entities.FoodItem
import com.example.bitelog.data.db.entities.MealLog
import com.example.bitelog.data.db.entities.WellbeingEntry
import com.example.bitelog.data.db.relations.FoodItemWithProduct
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.utils.InsightsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsCalculatorTest {

    private val hour = 3_600_000L
    private val day = 24 * hour
    // Local midnight, so "same day" in the wellbeing test doesn't depend on the machine's time zone.
    private val start = java.util.Calendar.getInstance().apply {
        set(2026, java.util.Calendar.JANUARY, 5, 0, 0, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    private val now = start + 60 * day

    private var nextId = 1L

    private fun meal(time: Long, vararg foods: String): MealLogWithItems {
        val id = nextId++
        return MealLogWithItems(
            MealLog(id = id, timestamp = time),
            foods.map { FoodItemWithProduct(FoodItem(mealLogId = id, name = it), null) }
        )
    }

    private fun reaction(time: Long, severity: Int = 3) = AllergyEpisode(id = nextId++, startTime = time, severity = severity)

    private fun wellbeing(time: Long, sleep: Int?) =
        WellbeingEntry(timestamp = time, stress = null, energy = null, sleepQuality = sleep, mood = null,
            generalWellbeing = null, physicalActivity = null, outdoorExposure = null)

    @Test
    fun `food eaten before most reactions becomes a suspect`() {
        val meals = (0 until 6).map { d ->
            // Cheese on days 0,1,2 (each followed by a reaction), bread every day.
            if (d < 3) meal(start + d * day, "Cheese", "Bread") else meal(start + d * day, "Bread")
        }
        val reactions = (0 until 3).map { d -> reaction(start + d * day + 3 * hour) }

        val result = InsightsCalculator.calculate(meals, reactions, emptyList(), 24, now)

        assertTrue(result.hasEnoughData)
        assertEquals(0.5, result.baselineFollowRate, 1e-9)
        val cheese = result.suspects.single()
        assertEquals("Cheese", cheese.name)
        assertEquals(3, cheese.timesEaten)
        assertEquals(3, cheese.timesFollowedByReaction)
        assertEquals(3, cheese.reactionsPreceded)
    }

    @Test
    fun `no suspects are reported below the minimum number of reactions`() {
        val meals = listOf(meal(start, "Cheese"), meal(start + day, "Cheese"))
        val reactions = listOf(reaction(start + hour), reaction(start + day + hour))

        val result = InsightsCalculator.calculate(meals, reactions, emptyList(), 24, now)

        assertFalse(result.hasEnoughData)
        assertTrue(result.suspects.isEmpty())
        // The per-reaction timeline is still available.
        assertEquals(2, result.recentReactions.size)
        assertEquals(listOf("Cheese"), result.recentReactions.first().mealsBefore.single().foodNames)
    }

    @Test
    fun `window limits which meals count as before a reaction`() {
        val meals = listOf(meal(start, "Early"), meal(start + 20 * hour, "Late"))
        val reactions = listOf(reaction(start + 22 * hour))

        val short = InsightsCalculator.calculate(meals, reactions, emptyList(), 6, now)
        val long = InsightsCalculator.calculate(meals, reactions, emptyList(), 24, now)

        assertEquals(listOf("Late"), short.recentReactions.single().mealsBefore.flatMap { it.foodNames })
        assertEquals(listOf("Late", "Early"), long.recentReactions.single().mealsBefore.flatMap { it.foodNames })
        assertEquals(2.0, long.recentReactions.single().mealsBefore.first().hoursBefore, 1e-9)
    }

    @Test
    fun `all clear entries are not treated as reactions`() {
        val meals = listOf(meal(start, "Cheese"))
        val episodes = listOf(reaction(start + hour, severity = 0))

        val result = InsightsCalculator.calculate(meals, episodes, emptyList(), 24, now)

        assertEquals(0, result.reactionCount)
        assertEquals(0.0, result.baselineFollowRate, 1e-9)
    }

    @Test
    fun `meals too recent to be judged are left out of the rates`() {
        val recentMeal = meal(now - 2 * hour, "Cheese")
        val result = InsightsCalculator.calculate(listOf(recentMeal), emptyList(), emptyList(), 24, now)

        assertEquals(0.0, result.baselineFollowRate, 1e-9)
    }

    @Test
    fun `same food with different casing is counted once`() {
        val meals = (0 until 3).map { d -> meal(start + d * day, if (d % 2 == 0) "Cheese" else "cheese ") } +
            (3 until 6).map { d -> meal(start + d * day, "Bread") }
        val reactions = (0 until 3).map { d -> reaction(start + d * day + hour) }

        val result = InsightsCalculator.calculate(meals, reactions, emptyList(), 24, now)

        assertEquals(3, result.suspects.single().timesEaten)
    }

    @Test
    fun `wellbeing is compared between reaction days and other days`() {
        val reactions = (0 until 3).map { d -> reaction(start + d * day + 12 * hour) }
        val entries = (0 until 3).map { d -> wellbeing(start + d * day + 8 * hour, sleep = 2) } +
            (3 until 6).map { d -> wellbeing(start + d * day + 8 * hour, sleep = 4) }

        val result = InsightsCalculator.calculate(emptyList(), reactions, entries, 24, now)

        val sleep = result.wellbeing.single()
        assertEquals(2, sleep.dimensionIndex)
        assertEquals(2.0, sleep.reactionDaysAvg, 1e-9)
        assertEquals(4.0, sleep.otherDaysAvg, 1e-9)
    }
}
