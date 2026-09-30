package com.example.bitelog.ui.screens.log

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bitelog.data.db.entities.WellbeingEntry
import com.example.bitelog.ui.components.DateTimePickerRow
import com.example.bitelog.ui.components.rememberConfirmHaptic
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.LogViewModel

enum class WellbeingGroup(val title: String) { NOW("Right now"), TODAY("Today") }

data class WellbeingDimension(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val group: WellbeingGroup,
    val valueLabels: List<String>
)

// Order matches WellbeingEntry.scores.
val wellbeingDimensions = listOf(
    WellbeingDimension("Stress", Icons.Filled.Psychology, ErrorAllergy, WellbeingGroup.NOW,
        listOf("Calm", "Relaxed", "Some stress", "Stressed", "Very stressed")),
    WellbeingDimension("Energy", Icons.Filled.ElectricBolt, Primary, WellbeingGroup.NOW,
        listOf("Exhausted", "Tired", "Okay", "Energetic", "Very energetic")),
    WellbeingDimension("Sleep Quality", Icons.Filled.Bedtime, Tertiary, WellbeingGroup.TODAY,
        listOf("Terrible", "Poor", "Okay", "Good", "Great")),
    WellbeingDimension("Mood", Icons.Filled.SentimentSatisfied, Secondary, WellbeingGroup.NOW,
        listOf("Very low", "Low", "Neutral", "Good", "Great")),
    WellbeingDimension("Overall Wellbeing", Icons.Filled.FavoriteBorder, Color(0xFFE91E63), WellbeingGroup.NOW,
        listOf("Awful", "Poor", "Okay", "Good", "Great")),
    WellbeingDimension("Physical Activity", Icons.Filled.DirectionsRun, Color(0xFF26C6DA), WellbeingGroup.TODAY,
        listOf("None", "Light", "Moderate", "Active", "Intense")),
    WellbeingDimension("Outdoor Time", Icons.Filled.WbSunny, Color(0xFFFFCA28), WellbeingGroup.TODAY,
        listOf("None", "< 15 min", "~30 min", "~1 hour", "2+ hours"))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogWellbeingScreen(
    logViewModel: LogViewModel,
    wellbeingEntryId: Long? = null,
    onBack: () -> Unit
) {
    val isEditing = wellbeingEntryId != null
    var selectedTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    val scores = remember { mutableStateListOf<Int?>(null, null, null, null, null, null, null) }
    val confirmHaptic = rememberConfirmHaptic()

    LaunchedEffect(wellbeingEntryId) {
        if (wellbeingEntryId != null) {
            logViewModel.getWellbeingEntryById(wellbeingEntryId)?.let { entry ->
                selectedTimestamp = entry.timestamp
                entry.scores.forEachIndexed { i, score -> scores[i] = score }
            }
        }
    }

    val ratedCount = scores.count { it != null }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Wellbeing" else "Log Wellbeing", color = OnBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = OnBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(padding)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DateTimePickerRow(
                    timestamp = selectedTimestamp,
                    accentColor = Secondary,
                    onTimestampChange = { selectedTimestamp = it }
                )
                Text(
                    "Rate only what you want — skipped scales stay empty. Tap a value again to clear it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )

                WellbeingGroup.entries.forEach { group ->
                    Text(
                        group.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    wellbeingDimensions.forEachIndexed { index, dimension ->
                        if (dimension.group == group) {
                            WellbeingRow(
                                dimension = dimension,
                                score = scores[index],
                                onScoreChange = { scores[index] = it }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    confirmHaptic()
                    val entry = WellbeingEntry(
                        id = wellbeingEntryId ?: 0L,
                        timestamp = selectedTimestamp,
                        stress = scores[0],
                        energy = scores[1],
                        sleepQuality = scores[2],
                        mood = scores[3],
                        generalWellbeing = scores[4],
                        physicalActivity = scores[5],
                        outdoorExposure = scores[6]
                    )
                    if (isEditing) logViewModel.updateWellbeingEntry(entry)
                    else logViewModel.insertWellbeingEntry(entry)
                    onBack()
                },
                enabled = ratedCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Secondary)
            ) {
                Text(
                    when {
                        ratedCount == 0 -> "Rate at least one scale"
                        isEditing -> "Update Wellbeing"
                        else -> "Save Wellbeing ($ratedCount of ${scores.size})"
                    },
                    color = OnBackground,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun WellbeingRow(
    dimension: WellbeingDimension,
    score: Int?,
    onScoreChange: (Int?) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(dimension.icon, contentDescription = null, tint = dimension.color, modifier = Modifier.size(22.dp))
                Text(
                    dimension.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnBackground,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    score?.let { dimension.valueLabels[it - 1] } ?: "Not rated",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (score != null) dimension.color else OnSurfaceVariant.copy(alpha = 0.6f),
                    fontWeight = if (score != null) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { value ->
                    val isSelected = value == score
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) dimension.color else Color.Transparent)
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) dimension.color else Color(0xFF3A3A4A),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onScoreChange(if (isSelected) null else value) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = value.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) Color.White else OnSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(dimension.valueLabels.first(), style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant.copy(alpha = 0.6f))
                Text(dimension.valueLabels.last(), style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant.copy(alpha = 0.6f))
            }
        }
    }
}
