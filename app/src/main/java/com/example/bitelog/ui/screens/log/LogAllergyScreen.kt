package com.example.bitelog.ui.screens.log

import com.example.bitelog.ui.components.DateTimePickerRow
import com.example.bitelog.ui.components.rememberConfirmHaptic
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.LogViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogAllergyScreen(
    logViewModel: LogViewModel,
    episodeId: Long? = null,
    onBack: () -> Unit
) {
    val isEditing = episodeId != null
    var selectedSeverity by remember { mutableStateOf(0) }
    var selectedTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    var loaded by remember { mutableStateOf(!isEditing) }
    val confirmHaptic = rememberConfirmHaptic()

    LaunchedEffect(episodeId) {
        if (episodeId != null) {
            logViewModel.getAllergyEpisodeById(episodeId)?.let { episode ->
                selectedSeverity = episode.severity
                selectedTimestamp = episode.startTime
            }
            loaded = true
        }
    }

    val noReaction = selectedSeverity == 0
    val accentColor = if (noReaction) Secondary else ErrorAllergy

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Allergy Entry" else "Log Allergy", color = OnBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = OnBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        }
    ) { padding ->
        if (!loaded) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // No Reaction button
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedSeverity = 0 },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (noReaction) Secondary.copy(alpha = 0.2f) else SurfaceVariant
                    ),
                    border = if (noReaction) androidx.compose.foundation.BorderStroke(2.dp, Secondary) else null
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (noReaction) Secondary else OnSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            "All Clear",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (noReaction) Secondary else OnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "No reaction today",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (noReaction) Secondary.copy(alpha = 0.8f) else OnSurfaceVariant.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Had a reaction button
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { if (selectedSeverity == 0) selectedSeverity = 3 },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!noReaction) ErrorAllergy.copy(alpha = 0.15f) else SurfaceVariant
                    ),
                    border = if (!noReaction) androidx.compose.foundation.BorderStroke(2.dp, ErrorAllergy) else null
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (!noReaction) ErrorAllergy else OnSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            "Had Reaction",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (!noReaction) ErrorAllergy else OnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Rate severity below",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (!noReaction) ErrorAllergy.copy(alpha = 0.8f) else OnSurfaceVariant.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Severity picker — only shown when reaction is logged
            if (!noReaction) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "How severe was the reaction?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            (1..5).forEach { value ->
                                val isSelected = value == selectedSeverity
                                val alpha = 0.3f + (value / 5f) * 0.7f
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) ErrorAllergy.copy(alpha = alpha)
                                            else Color.Transparent
                                        )
                                        .border(
                                            width = 2.dp,
                                            color = if (isSelected) ErrorAllergy else Color(0xFF3A3A4A),
                                            shape = CircleShape
                                        )
                                        .clickable { selectedSeverity = value },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = value.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) Color.White else OnSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = severityLabel(selectedSeverity),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorAllergy,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            DateTimePickerRow(
                timestamp = selectedTimestamp,
                accentColor = accentColor,
                onTimestampChange = { selectedTimestamp = it }
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    confirmHaptic()
                    if (isEditing && episodeId != null) {
                        logViewModel.updateAllergyPoint(episodeId, selectedSeverity, selectedTimestamp)
                    } else {
                        logViewModel.logAllergyPoint(selectedSeverity, selectedTimestamp)
                    }
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Icon(
                    if (noReaction) Icons.Filled.CheckCircle
                    else if (isEditing) Icons.Filled.Save
                    else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    when {
                        isEditing -> "Update Entry"
                        noReaction -> "Log All Clear"
                        else -> "Log Reaction"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

private fun severityLabel(severity: Int): String = when (severity) {
    0 -> "No Reaction"
    1 -> "Mild"
    2 -> "Moderate"
    3 -> "Notable"
    4 -> "Severe"
    5 -> "Critical"
    else -> ""
}
