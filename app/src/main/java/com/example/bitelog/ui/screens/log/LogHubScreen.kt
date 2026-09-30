package com.example.bitelog.ui.screens.log

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.HistoryEntry
import com.example.bitelog.ui.viewmodels.HistoryViewModel
import com.example.bitelog.data.NutritionGoals
import com.example.bitelog.utils.InsightsCalculator
import com.example.bitelog.utils.InsightsResult
import com.example.bitelog.utils.DateUtils
import java.util.Calendar

private val allergyFacts = listOf(
    "Peanuts are one of the most common food allergens, affecting ~1% of the population worldwide.",
    "Histamine intolerance affects an estimated 1-3% of the population — keeping a food diary helps identify triggers.",
    "Chronic stress elevates cortisol, which can dysregulate immune responses and worsen allergy symptoms.",
    "Poor sleep increases inflammatory markers, potentially amplifying allergic reactions the next day.",
    "The gut microbiome plays a key role in allergy development — fermented foods can support microbial diversity.",
    "Tree nut allergies (cashew, walnut, almond) are distinct from peanut allergy but often co-occur.",
    "Dairy allergies (different from lactose intolerance) trigger IgE immune responses; symptoms appear within minutes to hours.",
    "Gluten sensitivity ranges from celiac disease to non-celiac gluten sensitivity — both benefit from tracking.",
    "Shellfish allergy is the most common adult-onset food allergy, often persisting for life.",
    "Egg white contains several allergenic proteins; some people tolerate baked eggs but not raw.",
    "Anti-inflammatory foods like fatty fish, berries, and leafy greens may help reduce allergy symptom severity.",
    "Nutrition timing matters: eating large meals close to bedtime can worsen histamine reactions during sleep.",
    "Alcohol inhibits DAO enzyme activity, increasing histamine levels — a common hidden allergy trigger.",
    "Omega-3 fatty acids in fish and flaxseed may modulate the immune system and reduce allergic inflammation.",
    "Vitamin D deficiency has been linked to increased allergy risk — outdoor exposure supports natural synthesis."
)

private data class DailyMacros(
    val calories: Double = 0.0,
    val fat: Double = 0.0,
    val saturatedFat: Double = 0.0,
    val carbs: Double = 0.0,
    val sugar: Double = 0.0,
    val fiber: Double = 0.0,
    val protein: Double = 0.0,
    val mealCount: Int = 0
)

@Composable
fun LogHubScreen(
    historyViewModel: HistoryViewModel,
    goals: NutritionGoals,
    insights: InsightsResult?,
    onLogMeal: () -> Unit,
    onLogWellbeing: () -> Unit,
    onLogAllergy: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenSettings: () -> Unit,
    onEditMeal: (Long) -> Unit,
    onEditWellbeing: (Long) -> Unit,
    onEditAllergy: (Long) -> Unit
) {
    val context = LocalContext.current
    val allEntries by historyViewModel.historyEntries.collectAsStateWithLifecycle()
    val recentEntries = remember(allEntries) { allEntries.orEmpty().take(10) }

    val todayMacros = remember(allEntries) {
        val todayStart = DateUtils.startOfDay(System.currentTimeMillis())
        allEntries.orEmpty()
            .filterIsInstance<HistoryEntry.MealEntry>()
            .filter { it.mealWithItems.mealLog.timestamp >= todayStart }
            .fold(DailyMacros()) { acc, entry ->
                val items = entry.mealWithItems.items
                val w = { getter: (com.example.bitelog.data.db.entities.Product) -> Double? ->
                    items.sumOf { item ->
                        (item.product?.let(getter) ?: 0.0) * (item.foodItem.weightGrams ?: 0.0) / 100.0
                    }
                }
                acc.copy(
                    calories     = acc.calories     + entry.mealWithItems.totalCalories,
                    fat          = acc.fat          + w { it.fatPer100g },
                    saturatedFat = acc.saturatedFat + w { it.saturatedFatPer100g },
                    carbs        = acc.carbs        + w { it.carbsPer100g },
                    sugar        = acc.sugar        + w { it.sugarPer100g },
                    fiber        = acc.fiber        + w { it.fiberPer100g },
                    protein      = acc.protein      + w { it.proteinPer100g },
                    mealCount    = acc.mealCount + 1
                )
            }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Today", style = MaterialTheme.typography.headlineSmall, color = OnBackground, fontWeight = FontWeight.Bold)
                Text(
                    "${DateUtils.formatWeekday(System.currentTimeMillis())}, ${DateUtils.formatDate(System.currentTimeMillis())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = OnSurfaceVariant)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionButton(Modifier.weight(1f), "Meal", Icons.Filled.Restaurant, Primary, onLogMeal)
            QuickActionButton(Modifier.weight(1f), "Wellbeing", Icons.Filled.FavoriteBorder, Secondary, onLogWellbeing)
            QuickActionButton(Modifier.weight(1f), "Allergy", Icons.Filled.Warning, ErrorAllergy, onLogAllergy)
        }

        InsightHeaderCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            insights = insights,
            onClick = onOpenInsights
        )

        DailyNutritionCard(
            modifier = Modifier.padding(horizontal = 16.dp),
            macros = todayMacros,
            goals = goals,
            onClick = onOpenNutrition
        )

        if (allEntries != null) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (recentEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceVariant)
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Nothing logged yet — tap Meal, Wellbeing or Allergy above to start",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val rowState = rememberLazyListState()
                    // Keyed lists keep the old first card in view; jump back so a new entry is visible.
                    LaunchedEffect(recentEntries.first().key) { rowState.scrollToItem(0) }
                    LazyRow(
                        state = rowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recentEntries, key = { it.key }) { entry ->
                            RecentActivityCard(
                                entry = entry,
                                context = context,
                                onClick = {
                                    when (entry) {
                                        is HistoryEntry.MealEntry -> onEditMeal(entry.mealWithItems.mealLog.id)
                                        is HistoryEntry.WellbeingEntry -> onEditWellbeing(entry.entry.id)
                                        is HistoryEntry.AllergyEntry -> onEditAllergy(entry.episode.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButton(
    modifier: Modifier,
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(color.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = OnBackground)
    }
}

@Composable
private fun DailyNutritionCard(modifier: Modifier = Modifier, macros: DailyMacros, goals: NutritionGoals, onClick: () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF1C1008), Color(0xFF0E1510))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Today's Nutrition",
                            style = MaterialTheme.typography.labelLarge,
                            color = Primary.copy(alpha = 0.9f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (macros.mealCount == 0) "No meals logged"
                            else "${macros.mealCount} meal${if (macros.mealCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant
                        )
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Open nutrition", tint = OnSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }

                // Calories large display
                val calPct = (macros.calories / goals.calories).coerceIn(0.0, 1.0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        "${"%.0f".format(macros.calories)} kcal",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${"%.0f".format(calPct * 100)}% of ${"%.0f".format(goals.calories)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (calPct >= 1.0) ErrorAllergy else Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                MacroProgressBar(progress = calPct.toFloat(), color = Primary, height = 6.dp)

                HorizontalDivider(
                    color = Color(0xFF2A2A3A),
                    modifier = Modifier.padding(vertical = 2.dp)
                )

                // Macro rows
                MacroRow("Fat",       macros.fat,          goals.fat, Color(0xFF26C6DA),    unit = "g")
                MacroRow("Sat. Fat",  macros.saturatedFat, goals.saturatedFat, ErrorAllergy,         unit = "g", isLimit = true, indent = true)
                MacroRow("Carbs",     macros.carbs,        goals.carbs, Tertiary,             unit = "g")
                MacroRow("Sugar",     macros.sugar,        goals.sugar, Color(0xFFFF8A65),    unit = "g", isLimit = true, indent = true)
                MacroRow("Fiber",     macros.fiber,        goals.fiber, Color(0xFFFFCA28),    unit = "g")
                MacroRow("Protein",   macros.protein,      goals.protein, Secondary,            unit = "g")
            }
        }
    }
}

@Composable
private fun MacroRow(
    label: String,
    consumed: Double,
    target: Double,
    color: Color,
    unit: String,
    isLimit: Boolean = false,
    indent: Boolean = false
) {
    val fraction = (consumed / target).coerceIn(0.0, 1.0)
    val pct = (consumed / target * 100).toInt()
    val overTarget = consumed > target
    val barColor = if (overTarget) ErrorAllergy else color

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (indent) Modifier.padding(start = 14.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (indent) OnSurfaceVariant else OnBackground,
                fontWeight = if (indent) FontWeight.Normal else FontWeight.Medium
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${"%.0f".format(consumed)}$unit / ${"%.0f".format(target)}$unit",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
                Text(
                    "$pct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = barColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        MacroProgressBar(
            progress = fraction.toFloat(),
            color = barColor,
            height = if (indent) 3.dp else 4.dp
        )
    }
}

@Composable
private fun MacroProgressBar(progress: Float, color: Color, height: Dp = 4.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
private fun RecentActivityCard(
    entry: HistoryEntry,
    context: android.content.Context,
    onClick: () -> Unit
) {
    val (accentColor, icon, typeLabel, summary, timestamp) = when (entry) {
        is HistoryEntry.MealEntry -> {
            val meal = entry.mealWithItems
            val itemNames = meal.items.take(2).joinToString(", ") { it.foodItem.name }
            val more = if (meal.items.size > 2) " +${meal.items.size - 2}" else ""
            val totalCal = meal.items.sumOf { i ->
                (i.product?.caloriesPer100g ?: i.foodItem.caloriesPer100g ?: 0.0) * (i.foodItem.weightGrams ?: 0.0) / 100.0
            }
            val calText = if (totalCal > 0) " · ${"%.0f".format(totalCal)} kcal" else ""
            RecentCardData(
                Primary, Icons.Filled.Restaurant, DateUtils.mealLabel(meal.mealLog.timestamp),
                "$itemNames$more$calText",
                DateUtils.formatTimestamp(meal.mealLog.timestamp, context)
            )
        }
        is HistoryEntry.WellbeingEntry -> {
            val wb = entry.entry
            // Averaging would mix scales that point in opposite directions (high stress is bad), so show key ones.
            val summary = listOfNotNull(
                wb.mood?.let { "Mood $it" },
                wb.energy?.let { "Energy $it" },
                wb.stress?.let { "Stress $it" }
            ).joinToString(" · ").ifEmpty { "${wb.scores.count { it != null }} of 7 rated" }
            RecentCardData(
                Secondary, Icons.Filled.FavoriteBorder, "Wellbeing",
                summary,
                DateUtils.formatTimestamp(wb.timestamp, context)
            )
        }
        is HistoryEntry.AllergyEntry -> {
            val ep = entry.episode
            if (ep.severity == 0) {
                RecentCardData(
                    Secondary, Icons.Filled.CheckCircle, "All Clear",
                    "No reaction logged",
                    DateUtils.formatTimestamp(ep.startTime, context)
                )
            } else {
                RecentCardData(
                    ErrorAllergy, Icons.Filled.Warning, "Allergy",
                    (listOf("${severityLabel(ep.severity)} ${ep.severity}/5") + ep.symptomList).joinToString(" · "),
                    DateUtils.formatTimestamp(ep.startTime, context)
                )
            }
        }
    }

    Card(
        modifier = Modifier.width(200.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }
    }
}

private data class RecentCardData(
    val accentColor: Color,
    val icon: ImageVector,
    val typeLabel: String,
    val summary: String,
    val timestamp: String
)

// Personal finding from Insights when there is one; a general tip only while nothing is logged.
@Composable
private fun InsightHeaderCard(modifier: Modifier = Modifier, insights: InsightsResult?, onClick: () -> Unit) {
    val topSuspect = insights?.suspects?.firstOrNull()
    val lastReaction = insights?.recentReactions?.firstOrNull()?.episode
    val (title, body, italic) = when {
        topSuspect != null -> Triple(
            "Possible trigger",
            "${topSuspect.name}: a reaction followed ${topSuspect.timesFollowedByReaction} of " +
                "${topSuspect.timesEaten} times you ate it within ${insights.windowHours} h.",
            false
        )
        insights != null && insights.reactionCount > 0 && !insights.hasEnoughData -> Triple(
            "Insights",
            "${insights.reactionCount} of ${InsightsCalculator.MIN_REACTIONS} reactions logged. " +
                "Keep logging meals — possible triggers show up after ${InsightsCalculator.MIN_REACTIONS}.",
            false
        )
        lastReaction != null -> Triple(
            "Insights",
            "Last reaction ${daysAgoText(lastReaction.startTime)}. Nothing stands out as a trigger yet.",
            false
        )
        else -> Triple("Tip", allergyFacts[DateUtils.dayOfYear() % allergyFacts.size], true)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(colors = listOf(Color(0xFF1A1030), Color(0xFF0E1A20))),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        if (topSuspect != null) Icons.Filled.Search else Icons.Filled.Insights,
                        contentDescription = null,
                        tint = if (topSuspect != null) ErrorAllergy else Tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (topSuspect != null) ErrorAllergy else Tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Open insights", tint = OnSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                Text(
                    body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnBackground,
                    fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

private fun daysAgoText(millis: Long): String {
    val days = ((DateUtils.startOfDay(System.currentTimeMillis()) - DateUtils.startOfDay(millis)) / 86_400_000L).toInt()
    return when (days) {
        0 -> "today"
        1 -> "yesterday"
        else -> "$days days ago"
    }
}
