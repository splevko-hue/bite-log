package com.example.bitelog.ui.screens.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.ui.screens.log.severityLabel
import com.example.bitelog.ui.screens.log.wellbeingDimensions
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.InsightsViewModel
import com.example.bitelog.utils.DateUtils
import com.example.bitelog.utils.InsightsCalculator
import com.example.bitelog.utils.InsightsResult
import com.example.bitelog.utils.MealBefore
import com.example.bitelog.utils.ReactionContext
import com.example.bitelog.utils.Suspect
import com.example.bitelog.utils.WellbeingComparison
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    insightsViewModel: InsightsViewModel,
    onEditAllergy: (Long) -> Unit
) {
    val result by insightsViewModel.insights.collectAsStateWithLifecycle()
    val windowHours by insightsViewModel.windowHours.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Insights", color = OnBackground) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                WindowSelector(windowHours, onSelect = insightsViewModel::setWindowHours)
            }

            val data = result
            when {
                data == null -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Primary)
                    }
                }
                data.reactionCount == 0 -> item {
                    InfoCard(
                        icon = Icons.Filled.Insights,
                        title = "No reactions logged yet",
                        text = "When you log a reaction, the food you ate in the $windowHours hours before it shows up " +
                            "here. After ${InsightsCalculator.MIN_REACTIONS} reactions BiteLog starts pointing out " +
                            "foods that come up more often than usual."
                    )
                }
                else -> {
                    item { TriggersCard(data) }
                    if (data.wellbeing.isNotEmpty()) {
                        item { WellbeingCard(data.wellbeing) }
                    }
                    item {
                        Text("Before each reaction", style = MaterialTheme.typography.titleMedium, color = OnSurfaceVariant)
                    }
                    val suspectNames = data.suspects.map { it.name.lowercase() }.toSet()
                    items(data.recentReactions, key = { it.episode.id }) { ctx ->
                        ReactionCard(ctx, windowHours, suspectNames, onClick = { onEditAllergy(ctx.episode.id) })
                    }
                }
            }

            item {
                Text(
                    "These are patterns in your own log, not a diagnosis. Coincidences are common with little data — " +
                        "talk to an allergist before cutting out foods.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WindowSelector(selected: Int, onSelect: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Look back", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
        Spacer(Modifier.weight(1f))
        listOf(6, 24, 48).forEach { hours ->
            FilterChip(
                selected = selected == hours,
                onClick = { onSelect(hours) },
                label = { Text("$hours h") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Tertiary.copy(alpha = 0.2f),
                    selectedLabelColor = Tertiary,
                    labelColor = OnSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun InfoCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, tint = Tertiary)
            Text(title, style = MaterialTheme.typography.titleMedium, color = OnBackground, fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
        }
    }
}

@Composable
private fun TriggersCard(data: InsightsResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = ErrorAllergy, modifier = Modifier.size(20.dp))
                Text("Possible triggers", style = MaterialTheme.typography.titleMedium, color = OnBackground, fontWeight = FontWeight.SemiBold)
            }
            val baselinePct = (data.baselineFollowRate * 100).toInt()
            when {
                !data.hasEnoughData -> {
                    Text(
                        "Log at least ${InsightsCalculator.MIN_REACTIONS} reactions to see possible triggers — " +
                            "you have ${data.reactionCount}. Until then, check what you ate before each one below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                    LinearProgressIndicator(
                        progress = { data.reactionCount.toFloat() / InsightsCalculator.MIN_REACTIONS },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
                        color = Tertiary,
                        trackColor = Tertiary.copy(alpha = 0.2f)
                    )
                }
                data.suspects.isEmpty() -> Text(
                    "Nothing stands out yet: no food is followed by a reaction within ${data.windowHours} h more often " +
                        "than your average meal ($baselinePct%).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
                else -> {
                    Text(
                        "Foods followed by a reaction within ${data.windowHours} h more often than your average meal " +
                            "($baselinePct%).",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                    data.suspects.forEach { SuspectRow(it, data.baselineFollowRate, data.reactionCount) }
                }
            }
        }
    }
}

@Composable
private fun SuspectRow(suspect: Suspect, baseline: Double, reactionCount: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(suspect.name, style = MaterialTheme.typography.bodyLarge, color = OnBackground, fontWeight = FontWeight.Medium)
            Text("${(suspect.followRate * 100).toInt()}%", style = MaterialTheme.typography.bodyLarge, color = ErrorAllergy, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(ErrorAllergy.copy(alpha = 0.15f))
        ) {
            Box(
                Modifier
                    .fillMaxWidth(suspect.followRate.toFloat())
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(ErrorAllergy)
            )
            // Tick for the average meal, so the bar reads relative to your baseline.
            Box(
                Modifier
                    .fillMaxWidth(baseline.toFloat().coerceIn(0.01f, 1f))
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(Modifier.width(2.dp).fillMaxHeight().background(OnBackground.copy(alpha = 0.7f)))
            }
        }
        Text(
            "Reaction after ${suspect.timesFollowedByReaction} of ${suspect.timesEaten} times eaten · " +
                "before ${suspect.reactionsPreceded} of $reactionCount reactions",
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant
        )
    }
}

@Composable
private fun WellbeingCard(comparisons: List<WellbeingComparison>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Wellbeing on reaction days", style = MaterialTheme.typography.titleMedium, color = OnBackground, fontWeight = FontWeight.SemiBold)
            Text("Average score on days with a reaction vs. other days.", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
            comparisons.forEach { c ->
                val dimension = wellbeingDimensions[c.dimensionIndex]
                val notable = abs(c.reactionDaysAvg - c.otherDaysAvg) >= 0.5
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(dimension.icon, contentDescription = null, tint = dimension.color, modifier = Modifier.size(18.dp))
                    Text(dimension.label, style = MaterialTheme.typography.bodyMedium, color = OnBackground, modifier = Modifier.weight(1f))
                    Text(
                        "%.1f vs %.1f".format(c.reactionDaysAvg, c.otherDaysAvg),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (notable) dimension.color else OnSurfaceVariant,
                        fontWeight = if (notable) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun ReactionCard(ctx: ReactionContext, windowHours: Int, suspectNames: Set<String>, onClick: () -> Unit) {
    val context = LocalContext.current
    val episode = ctx.episode
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        onClick = onClick
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(DateUtils.formatTimestamp(episode.startTime, context), style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                Text(
                    "${severityLabel(episode.severity)} · ${episode.severity}/5",
                    style = MaterialTheme.typography.labelLarge,
                    color = ErrorAllergy,
                    fontWeight = FontWeight.Bold
                )
            }
            if (episode.symptomList.isNotEmpty()) {
                Text(episode.symptomList.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = OnBackground)
            }
            HorizontalDivider(color = OnSurfaceVariant.copy(alpha = 0.15f))
            if (ctx.mealsBefore.isEmpty()) {
                Text("No meals logged in the $windowHours h before", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
            } else {
                ctx.mealsBefore.forEach { MealBeforeRow(it, suspectNames) }
            }
        }
    }
}

@Composable
private fun MealBeforeRow(meal: MealBefore, suspectNames: Set<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            if (meal.hoursBefore < 1) "< 1 h" else "%.0f h".format(meal.hoursBefore),
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant,
            modifier = Modifier.width(48.dp)
        )
        Text(
            buildAnnotatedString {
                meal.foodNames.forEachIndexed { i, name ->
                    if (i > 0) append(", ")
                    if (name.lowercase() in suspectNames) {
                        withStyle(SpanStyle(color = ErrorAllergy, fontWeight = FontWeight.SemiBold)) { append(name) }
                    } else {
                        append(name)
                    }
                }
            },
            style = MaterialTheme.typography.bodyMedium,
            color = OnBackground
        )
    }
}
