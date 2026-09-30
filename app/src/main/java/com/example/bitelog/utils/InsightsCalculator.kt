package com.example.bitelog.utils

import com.example.bitelog.data.db.entities.AllergyEpisode
import com.example.bitelog.data.db.entities.WellbeingEntry
import com.example.bitelog.data.db.relations.MealLogWithItems
import java.util.Calendar

data class MealBefore(val hoursBefore: Double, val foodNames: List<String>)

data class ReactionContext(val episode: AllergyEpisode, val mealsBefore: List<MealBefore>)

data class Suspect(
    val name: String,
    val timesEaten: Int,
    val timesFollowedByReaction: Int,
    val reactionsPreceded: Int
) {
    val followRate: Double get() = timesFollowedByReaction.toDouble() / timesEaten
}

data class WellbeingComparison(
    val dimensionIndex: Int,
    val reactionDaysAvg: Double,
    val otherDaysAvg: Double
)

data class InsightsResult(
    val windowHours: Int,
    val reactionCount: Int,
    val baselineFollowRate: Double,
    val hasEnoughData: Boolean,
    val suspects: List<Suspect>,
    val recentReactions: List<ReactionContext>,
    val wellbeing: List<WellbeingComparison>
)

object InsightsCalculator {
    const val MIN_REACTIONS = 3
    const val MIN_FOLLOWED = 2
    const val MIN_DAYS_PER_GROUP = 3
    private const val HOUR_MS = 3_600_000L

    fun calculate(
        meals: List<MealLogWithItems>,
        episodes: List<AllergyEpisode>,
        wellbeing: List<WellbeingEntry>,
        windowHours: Int,
        now: Long
    ): InsightsResult {
        val windowMs = windowHours * HOUR_MS
        val reactions = episodes.filter { it.severity > 0 }.sortedByDescending { it.startTime }
        val reactionTimes = reactions.map { it.startTime }

        // Same food logged via the catalog or typed by hand should count as one.
        fun key(name: String) = name.trim().lowercase()
        val mealsWithFoods = meals
            .map { meal -> meal.mealLog.timestamp to meal.items.map { it.foodItem.name.trim() }.filter { it.isNotEmpty() } }
            .filter { (_, names) -> names.isNotEmpty() }

        fun followedByReaction(mealTime: Long) = reactionTimes.any { it >= mealTime && it <= mealTime + windowMs }

        // A meal from the last `windowHours` can't be judged yet — a reaction may still come.
        val judgedMeals = mealsWithFoods.filter { (time, _) -> time + windowMs <= now }
        val baseline = if (judgedMeals.isEmpty()) 0.0
            else judgedMeals.count { (time, _) -> followedByReaction(time) }.toDouble() / judgedMeals.size

        val displayNames = mutableMapOf<String, String>()
        val eaten = mutableMapOf<String, Int>()
        val followed = mutableMapOf<String, Int>()
        judgedMeals.sortedBy { it.first }.forEach { (time, names) ->
            val isFollowed = followedByReaction(time)
            names.map { it to key(it) }.distinctBy { it.second }.forEach { (name, k) ->
                displayNames[k] = name
                eaten[k] = (eaten[k] ?: 0) + 1
                if (isFollowed) followed[k] = (followed[k] ?: 0) + 1
            }
        }

        val recentReactions = reactions.map { reaction ->
            val before = mealsWithFoods
                .filter { (time, _) -> time <= reaction.startTime && time >= reaction.startTime - windowMs }
                .sortedByDescending { it.first }
                .map { (time, names) -> MealBefore((reaction.startTime - time).toDouble() / HOUR_MS, names) }
            ReactionContext(reaction, before)
        }

        val preceded = mutableMapOf<String, Int>()
        recentReactions.forEach { ctx ->
            ctx.mealsBefore.flatMap { it.foodNames }.map { key(it) }.distinct().forEach { k ->
                preceded[k] = (preceded[k] ?: 0) + 1
            }
        }

        val hasEnoughData = reactions.size >= MIN_REACTIONS
        val suspects = if (!hasEnoughData) emptyList() else eaten.keys
            .map { k -> Suspect(displayNames.getValue(k), eaten.getValue(k), followed[k] ?: 0, preceded[k] ?: 0) }
            .filter { it.timesFollowedByReaction >= MIN_FOLLOWED && it.followRate > baseline }
            .sortedWith(compareByDescending<Suspect> { it.timesFollowedByReaction }.thenByDescending { it.followRate })
            .take(10)

        return InsightsResult(
            windowHours = windowHours,
            reactionCount = reactions.size,
            baselineFollowRate = baseline,
            hasEnoughData = hasEnoughData,
            suspects = suspects,
            recentReactions = recentReactions.take(10),
            wellbeing = compareWellbeing(wellbeing, reactionTimes)
        )
    }

    private fun compareWellbeing(entries: List<WellbeingEntry>, reactionTimes: List<Long>): List<WellbeingComparison> {
        val reactionDays = reactionTimes.map(::dayOf).toSet()
        val byDay = entries.groupBy { dayOf(it.timestamp) }
        val dimensionCount = entries.firstOrNull()?.scores?.size ?: return emptyList()

        return (0 until dimensionCount).mapNotNull { dim ->
            val dayAverages = byDay.mapNotNull { (day, dayEntries) ->
                val values = dayEntries.mapNotNull { it.scores[dim] }
                if (values.isEmpty()) null else (day in reactionDays) to values.average()
            }
            val onReactionDays = dayAverages.filter { it.first }.map { it.second }
            val onOtherDays = dayAverages.filter { !it.first }.map { it.second }
            if (onReactionDays.size < MIN_DAYS_PER_GROUP || onOtherDays.size < MIN_DAYS_PER_GROUP) null
            else WellbeingComparison(dim, onReactionDays.average(), onOtherDays.average())
        }
    }

    private fun dayOf(millis: Long): Long = Calendar.getInstance().apply {
        timeInMillis = millis
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
