package com.example.bitelog.ui.screens.log

import com.example.bitelog.ui.components.DateTimePickerRow
import com.example.bitelog.ui.components.rememberConfirmHaptic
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bitelog.data.db.entities.WellbeingEntry
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.LogViewModel
import com.example.bitelog.utils.DateUtils
import java.util.*

data class WellbeingDimension(
    val label: String,
    val icon: ImageVector,
    val color: Color
)

val wellbeingDimensions = listOf(
    WellbeingDimension("Stress", Icons.Filled.Psychology, ErrorAllergy),
    WellbeingDimension("Energy", Icons.Filled.ElectricBolt, Primary),
    WellbeingDimension("Sleep Quality", Icons.Filled.Bedtime, Tertiary),
    WellbeingDimension("Mood", Icons.Filled.SentimentSatisfied, Secondary),
    WellbeingDimension("General Wellbeing", Icons.Filled.FavoriteBorder, Color(0xFFE91E63)),
    WellbeingDimension("Physical Activity", Icons.Filled.DirectionsRun, Color(0xFF26C6DA)),
    WellbeingDimension("Outdoor Exposure", Icons.Filled.WbSunny, Color(0xFFFFCA28))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogWellbeingScreen(
    logViewModel: LogViewModel,
    wellbeingEntryId: Long? = null,
    onBack: () -> Unit
) {
    val isEditing = wellbeingEntryId != null
    val context = LocalContext.current
    var selectedTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    val scores = remember { mutableStateListOf(3, 3, 3, 3, 3, 3, 3) }
    val confirmHaptic = rememberConfirmHaptic()

    LaunchedEffect(wellbeingEntryId) {
        if (wellbeingEntryId != null) {
            logViewModel.getWellbeingEntryById(wellbeingEntryId)?.let { entry ->
                selectedTimestamp = entry.timestamp
                scores[0] = entry.stress
                scores[1] = entry.energy
                scores[2] = entry.sleepQuality
                scores[3] = entry.mood
                scores[4] = entry.generalWellbeing
                scores[5] = entry.physicalActivity
                scores[6] = entry.outdoorExposure
            }
        }
    }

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
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DateTimePickerRow(
                timestamp = selectedTimestamp,
                accentColor = Secondary,
                onTimestampChange = { selectedTimestamp = it }
            )

            // Wellbeing dimensions
            wellbeingDimensions.forEachIndexed { index, dimension ->
                WellbeingRow(
                    dimension = dimension,
                    score = scores[index],
                    onScoreChange = { scores[index] = it }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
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
                    confirmHaptic()
                    if (isEditing) logViewModel.updateWellbeingEntry(entry)
                    else logViewModel.insertWellbeingEntry(entry)
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Secondary)
            ) {
                Text(if (isEditing) "Update Wellbeing" else "Save Wellbeing", color = OnBackground, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun WellbeingRow(
    dimension: WellbeingDimension,
    score: Int,
    onScoreChange: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = dimension.icon,
                contentDescription = null,
                tint = dimension.color,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = dimension.label,
                style = MaterialTheme.typography.bodyLarge,
                color = OnBackground,
                modifier = Modifier.weight(1f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { value ->
                    val isSelected = value == score
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (isSelected) dimension.color else Color.Transparent
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) dimension.color else Color(0xFF3A3A4A),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { onScoreChange(value) },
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
        }
    }
}
