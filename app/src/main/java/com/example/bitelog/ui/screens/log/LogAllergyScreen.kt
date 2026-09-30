package com.example.bitelog.ui.screens.log

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.bitelog.data.db.entities.ALLERGY_SYMPTOMS
import com.example.bitelog.data.db.entities.AllergyEpisode
import com.example.bitelog.ui.components.DateTimePickerRow
import com.example.bitelog.ui.components.rememberConfirmHaptic
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.LogViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LogAllergyScreen(
    logViewModel: LogViewModel,
    episodeId: Long? = null,
    onBack: () -> Unit
) {
    val isEditing = episodeId != null
    var selectedSeverity by remember { mutableStateOf(0) }
    var selectedTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    var symptoms by remember { mutableStateOf(setOf<String>()) }
    var tookMedication by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(!isEditing) }
    val confirmHaptic = rememberConfirmHaptic()

    LaunchedEffect(episodeId) {
        if (episodeId != null) {
            logViewModel.getAllergyEpisodeById(episodeId)?.let { episode ->
                selectedSeverity = episode.severity
                selectedTimestamp = episode.startTime
                symptoms = episode.symptomList.toSet()
                tookMedication = episode.tookMedication
                notes = episode.notes.orEmpty()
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
                .imePadding()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ModeCard(
                        modifier = Modifier.weight(1f),
                        selected = noReaction,
                        color = Secondary,
                        icon = Icons.Filled.CheckCircle,
                        title = "All Clear",
                        subtitle = "No reaction",
                        onClick = { selectedSeverity = 0 }
                    )
                    ModeCard(
                        modifier = Modifier.weight(1f),
                        selected = !noReaction,
                        color = ErrorAllergy,
                        icon = Icons.Filled.Warning,
                        title = "Had Reaction",
                        subtitle = "Add details below",
                        onClick = { if (selectedSeverity == 0) selectedSeverity = 3 }
                    )
                }

                if (!noReaction) {
                    SectionCard(title = "How severe?") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            (1..5).forEach { value ->
                                val isSelected = value == selectedSeverity
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) ErrorAllergy.copy(alpha = 0.3f + value / 5f * 0.7f)
                                            else Color.Transparent
                                        )
                                        .border(2.dp, if (isSelected) ErrorAllergy else Color(0xFF3A3A4A), CircleShape)
                                        .clickable { selectedSeverity = value },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        value.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) Color.White else OnSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            severityLabel(selectedSeverity),
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ErrorAllergy,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    SectionCard(title = "Symptoms") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ALLERGY_SYMPTOMS.forEach { symptom ->
                                val selected = symptom in symptoms
                                FilterChip(
                                    selected = selected,
                                    onClick = { symptoms = if (selected) symptoms - symptom else symptoms + symptom },
                                    label = { Text(symptom) },
                                    colors = allergyChipColors()
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFF2A2A3A))
                        FilterChip(
                            selected = tookMedication,
                            onClick = { tookMedication = !tookMedication },
                            label = { Text("Took medication") },
                            leadingIcon = { Icon(Icons.Filled.Medication, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            colors = allergyChipColors()
                        )
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (optional)", color = OnSurfaceVariant) },
                        placeholder = { Text("Where were you, what did you eat, what helped…", color = OnSurfaceVariant.copy(alpha = 0.6f)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ErrorAllergy,
                            unfocusedBorderColor = Color(0xFF3A3A4A),
                            focusedTextColor = OnBackground,
                            unfocusedTextColor = OnBackground,
                            cursorColor = ErrorAllergy
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                DateTimePickerRow(
                    timestamp = selectedTimestamp,
                    accentColor = accentColor,
                    onTimestampChange = { selectedTimestamp = it }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    confirmHaptic()
                    val episode = AllergyEpisode(
                        id = episodeId ?: 0L,
                        startTime = selectedTimestamp,
                        severity = selectedSeverity,
                        symptoms = if (noReaction) null else ALLERGY_SYMPTOMS.filter { it in symptoms }
                            .joinToString(",").ifEmpty { null },
                        notes = if (noReaction) null else notes.trim().ifEmpty { null },
                        tookMedication = !noReaction && tookMedication
                    )
                    if (isEditing) logViewModel.updateAllergyEpisode(episode)
                    else logViewModel.insertAllergyEpisode(episode)
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Icon(
                    if (noReaction) Icons.Filled.CheckCircle else if (isEditing) Icons.Filled.Save else Icons.Filled.Warning,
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

@Composable
private fun ModeCard(
    modifier: Modifier,
    selected: Boolean,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) color.copy(alpha = 0.18f) else SurfaceVariant),
        border = if (selected) BorderStroke(2.dp, color) else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) color else OnSurfaceVariant, modifier = Modifier.size(30.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (selected) color else OnSurfaceVariant, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) color.copy(alpha = 0.8f) else OnSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun allergyChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = ErrorAllergy.copy(alpha = 0.2f),
    selectedLabelColor = ErrorAllergy,
    selectedLeadingIconColor = ErrorAllergy,
    labelColor = OnSurfaceVariant,
    iconColor = OnSurfaceVariant
)

fun severityLabel(severity: Int): String = when (severity) {
    0 -> "No reaction"
    1 -> "Very mild"
    2 -> "Mild"
    3 -> "Moderate"
    4 -> "Severe"
    5 -> "Very severe"
    else -> ""
}
