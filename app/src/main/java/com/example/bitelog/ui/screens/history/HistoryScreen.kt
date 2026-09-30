package com.example.bitelog.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.db.entities.AllergyEpisode
import com.example.bitelog.data.db.entities.WellbeingEntry
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.ui.screens.log.severityLabel
import com.example.bitelog.ui.screens.log.wellbeingDimensions
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.HistoryEntry
import com.example.bitelog.ui.viewmodels.HistoryViewModel
import androidx.compose.ui.platform.LocalContext
import com.example.bitelog.utils.DateUtils
import kotlinx.coroutines.launch

private enum class HistoryFilter(val label: String) { ALL("All"), MEALS("Meals"), WELLBEING("Wellbeing"), ALLERGY("Allergy") }

private fun HistoryFilter.matches(entry: HistoryEntry) = when (this) {
    HistoryFilter.ALL -> true
    HistoryFilter.MEALS -> entry is HistoryEntry.MealEntry
    HistoryFilter.WELLBEING -> entry is HistoryEntry.WellbeingEntry
    HistoryFilter.ALLERGY -> entry is HistoryEntry.AllergyEntry
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    historyViewModel: HistoryViewModel,
    onExport: () -> Unit,
    onEditMeal: (Long) -> Unit,
    onEditWellbeing: (Long) -> Unit,
    onEditAllergy: (Long) -> Unit
) {
    val entries by historyViewModel.historyEntries.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var filter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }

    val onDelete: (HistoryEntry) -> Unit = { entry ->
        historyViewModel.delete(entry)
        val label = when (entry) {
            is HistoryEntry.MealEntry -> DateUtils.mealLabel(entry.timestamp)
            is HistoryEntry.WellbeingEntry -> "Wellbeing entry"
            is HistoryEntry.AllergyEntry -> "Allergy entry"
        }
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "$label deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) historyViewModel.restore(entry)
        }
    }

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("History", color = OnBackground) },
                actions = {
                    IconButton(onClick = onExport) {
                        Icon(Icons.Filled.FileDownload, contentDescription = "Export", tint = Primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        }
    ) { padding ->
        val all = entries ?: return@Scaffold
        val visible = all.filter { filter.matches(it) }
        val byDay = visible.groupBy { DateUtils.startOfDay(it.timestamp) }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            item(key = "filters") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryFilter.entries.forEach { f ->
                        FilterChip(
                            selected = filter == f,
                            onClick = { filter = f },
                            label = { Text(f.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Primary.copy(alpha = 0.2f),
                                selectedLabelColor = Primary,
                                labelColor = OnSurfaceVariant
                            )
                        )
                    }
                }
            }

            if (visible.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(64.dp))
                        Text(
                            if (all.isEmpty()) "Nothing logged yet.\nStart from the Log tab."
                            else "No ${filter.label.lowercase()} entries yet.",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            byDay.forEach { (day, dayEntries) ->
                item(key = "day_$day") {
                    Text(
                        DateUtils.formatDayHeader(day),
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurfaceVariant,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(items = dayEntries, key = { it.key }) { entry ->
                    SwipeableHistoryEntry(
                        entry = entry,
                        onDelete = { onDelete(entry) },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableHistoryEntry(entry: HistoryEntry, onDelete: () -> Unit, onClick: () -> Unit) {
    SwipeToDismissBox(
        state = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    onDelete()
                    true
                } else false
            }
        ),
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ErrorAllergy.copy(alpha = 0.2f)),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = ErrorAllergy,
                    modifier = Modifier.padding(end = 24.dp)
                )
            }
        },
        enableDismissFromStartToEnd = false
    ) {
        when (entry) {
            is HistoryEntry.MealEntry -> MealCard(entry.mealWithItems, onClick)
            is HistoryEntry.WellbeingEntry -> WellbeingCard(entry.entry, onClick)
            is HistoryEntry.AllergyEntry -> AllergyCard(entry.episode, onClick)
        }
    }
}

@Composable
private fun MealCard(mealWithItems: MealLogWithItems, onClick: () -> Unit) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Primary)
                    )
                    Text(
                        text = DateUtils.formatTime(mealWithItems.mealLog.timestamp, context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
                val totalCal = mealWithItems.items.sumOf { item ->
                    val w = item.foodItem.weightGrams ?: 0.0
                    (item.product?.caloriesPer100g ?: item.foodItem.caloriesPer100g ?: 0.0) * w / 100.0
                }
                if (totalCal > 0) {
                    Text(
                        "${"%.0f".format(totalCal)} kcal",
                        style = MaterialTheme.typography.labelLarge,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                DateUtils.mealLabel(mealWithItems.mealLog.timestamp),
                style = MaterialTheme.typography.titleMedium,
                color = OnBackground,
                fontWeight = FontWeight.SemiBold
            )

            mealWithItems.items.take(3).forEach { itemWithProduct ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        itemWithProduct.foodItem.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    itemWithProduct.foodItem.weightGrams?.let { w ->
                        Text(
                            "${"%.0f".format(w)}g",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
            if (mealWithItems.items.size > 3) {
                Text(
                    "+${mealWithItems.items.size - 3} more items",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Primary
                )
            }
        }
    }
}

@Composable
private fun WellbeingCard(entry: WellbeingEntry, onClick: () -> Unit) {
    val context = LocalContext.current
    val scores = entry.scores

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Secondary)
                )
                Text(
                    DateUtils.formatTime(entry.timestamp, context),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
            }
            Text(
                "Wellbeing",
                style = MaterialTheme.typography.titleMedium,
                color = OnBackground,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                scores.forEachIndexed { index, score ->
                    val dimension = wellbeingDimensions[index]
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val color = if (score != null) dimension.color else OnSurfaceVariant.copy(alpha = 0.4f)
                        Icon(
                            dimension.icon,
                            contentDescription = dimension.label,
                            tint = color,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = if (score != null) 0.3f else 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                score?.toString() ?: "–",
                                style = MaterialTheme.typography.labelLarge,
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllergyCard(episode: AllergyEpisode, onClick: () -> Unit) {
    val context = LocalContext.current
    val noReaction = episode.severity == 0
    val cardBg = if (noReaction) Color(0xFF0A1E0F) else Color(0xFF1E0A0A)
    val accentColor = if (noReaction) Secondary else ErrorAllergy

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        if (noReaction) "All Clear" else "Allergy",
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        DateUtils.formatTime(episode.startTime, context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                    val details = buildList {
                        addAll(episode.symptomList)
                        if (episode.tookMedication) add("took medication")
                    }
                    if (details.isNotEmpty()) {
                        Text(details.joinToString(", "), style = MaterialTheme.typography.bodyMedium, color = OnBackground)
                    }
                    episode.notes?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.2f)
            ) {
                Text(
                    if (noReaction) "No reaction" else "${severityLabel(episode.severity)} · ${episode.severity}/5",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
