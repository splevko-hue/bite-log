package com.example.bitelog.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.NutritionGoals
import com.example.bitelog.data.SettingsStore
import com.example.bitelog.ui.theme.*
import com.example.bitelog.utils.toDecimalOrNull

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsStore,
    onBack: () -> Unit
) {
    val goals by settings.goals.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = OnBackground) },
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
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SettingsSection(title = "Daily goals", subtitle = "Used for the progress bars on the home screen.") {
                GoalField("Calories", "kcal", goals.calories) { settings.updateGoals(goals.copy(calories = it)) }
                GoalField("Fat", "g", goals.fat) { settings.updateGoals(goals.copy(fat = it)) }
                GoalField("Saturated fat (limit)", "g", goals.saturatedFat) { settings.updateGoals(goals.copy(saturatedFat = it)) }
                GoalField("Carbs", "g", goals.carbs) { settings.updateGoals(goals.copy(carbs = it)) }
                GoalField("Sugar (limit)", "g", goals.sugar) { settings.updateGoals(goals.copy(sugar = it)) }
                GoalField("Fiber", "g", goals.fiber) { settings.updateGoals(goals.copy(fiber = it)) }
                GoalField("Protein", "g", goals.protein) { settings.updateGoals(goals.copy(protein = it)) }
                TextButton(onClick = { settings.updateGoals(NutritionGoals()) }) {
                    Text("Reset to defaults", color = Tertiary)
                }
            }
        }
    }
}

@Composable
fun SettingsSection(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = OnBackground, fontWeight = FontWeight.SemiBold)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant) }
            content()
        }
    }
}

@Composable
private fun GoalField(label: String, unit: String, value: Double, onChange: (Double) -> Unit) {
    // Raw text stays local so half-typed values aren't reformatted; only an outside change (reset) rewrites it.
    var text by remember { mutableStateOf("%.0f".format(value)) }
    LaunchedEffect(value) {
        if (text.toDecimalOrNull() != value) text = "%.0f".format(value)
    }
    OutlinedTextField(
        value = text,
        onValueChange = { new ->
            text = new
            new.toDecimalOrNull()?.takeIf { it > 0 }?.let(onChange)
        },
        label = { Text(label, color = OnSurfaceVariant) },
        suffix = { Text(unit, color = OnSurfaceVariant) },
        isError = text.toDecimalOrNull()?.let { it <= 0 } ?: true,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = Color(0xFF3A3A4A),
            focusedTextColor = OnBackground,
            unfocusedTextColor = OnBackground,
            cursorColor = Primary
        ),
        shape = RoundedCornerShape(12.dp)
    )
}

@Composable
fun SettingsRow(title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = OnBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
        }
        trailing()
    }
}
