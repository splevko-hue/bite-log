package com.example.bitelog.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.HistoryEntry
import com.example.bitelog.ui.viewmodels.HistoryViewModel
import androidx.compose.ui.platform.LocalContext
import com.example.bitelog.utils.DateUtils
import kotlinx.coroutines.launch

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
    val listState = rememberLazyListState()
    var pendingDeleteEntry by remember { mutableStateOf<HistoryEntry?>(null) }

    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) listState.scrollToItem(entries.size - 1)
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
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Background)
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        Icons.Filled.Restaurant,
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(72.dp)
                    )
                    Text(
                        "Nothing logged yet.\nStart tracking!",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Background)
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(
                    items = entries,
                    key = { entry ->
                        when (entry) {
                            is HistoryEntry.MealEntry -> "meal_${entry.mealWithItems.mealLog.id}"
                            is HistoryEntry.WellbeingEntry -> "wellbeing_${entry.entry.id}"
                            is HistoryEntry.AllergyEntry -> "allergy_${entry.episode.id}"
                        }
                    }
                ) { entry ->
                    val swipeState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                pendingDeleteEntry = entry
                            }
                            false // always snap back; deletion is handled by the dialog
                        }
                    )

                    SwipeToDismissBox(
                            state = swipeState,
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
                                is HistoryEntry.MealEntry -> MealCard(entry.mealWithItems,
                                    onClick = { onEditMeal(entry.mealWithItems.mealLog.id) })
                                is HistoryEntry.WellbeingEntry -> WellbeingCard(entry.entry,
                                    onClick = { onEditWellbeing(entry.entry.id) })
                                is HistoryEntry.AllergyEntry -> AllergyCard(entry.episode,
                                    onClick = { onEditAllergy(entry.episode.id) })
                            }
                        }
                }
            }
        }
    }

    // Confirmation dialog
    pendingDeleteEntry?.let { entryToDelete ->
        val label = when (entryToDelete) {
            is HistoryEntry.MealEntry -> "meal"
            is HistoryEntry.WellbeingEntry -> "wellbeing entry"
            is HistoryEntry.AllergyEntry -> "allergy entry"
        }
        AlertDialog(
            onDismissRequest = { pendingDeleteEntry = null },
            containerColor = androidx.compose.ui.graphics.Color(0xFF1E1E2E),
            title = { Text("Delete $label?", color = OnBackground) },
            text = { Text("This cannot be undone.", color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    when (entryToDelete) {
                        is HistoryEntry.MealEntry -> historyViewModel.deleteMealLog(entryToDelete.mealWithItems.mealLog)
                        is HistoryEntry.WellbeingEntry -> historyViewModel.deleteWellbeingEntry(entryToDelete.entry)
                        is HistoryEntry.AllergyEntry -> historyViewModel.deleteAllergyEpisode(entryToDelete.episode)
                    }
                    pendingDeleteEntry = null
                }) {
                    Text("Delete", color = ErrorAllergy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteEntry = null }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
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
                        text = DateUtils.formatTimestamp(mealWithItems.mealLog.timestamp, context),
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
                "Meal",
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
    val scores = listOf(
        entry.stress, entry.energy, entry.sleepQuality, entry.mood,
        entry.generalWellbeing, entry.physicalActivity, entry.outdoorExposure
    )
    val labels = listOf("Stress", "Energy", "Sleep", "Mood", "Wellbeing", "Activity", "Outdoor")
    val colors = listOf(ErrorAllergy, Primary, Tertiary, Secondary, Color(0xFFE91E63), Color(0xFF26C6DA), Color(0xFFFFCA28))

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
                    DateUtils.formatTimestamp(entry.timestamp, context),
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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(colors[index].copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                score.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors[index],
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            labels[index].take(4),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = androidx.compose.ui.unit.TextUnit.Unspecified),
                            color = OnSurfaceVariant,
                            modifier = Modifier.widthIn(max = 36.dp)
                        )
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Column {
                    Text(
                        if (noReaction) "All Clear" else "Allergy",
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        DateUtils.formatTimestamp(episode.startTime, context),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accentColor.copy(alpha = 0.2f)
            ) {
                Text(
                    if (noReaction) "No reaction" else "Severity ${episode.severity}/5",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
