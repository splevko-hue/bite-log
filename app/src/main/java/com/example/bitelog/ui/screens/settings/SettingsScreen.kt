package com.example.bitelog.ui.screens.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.DatabaseBackup
import com.example.bitelog.data.NutritionGoals
import com.example.bitelog.data.SettingsStore
import com.example.bitelog.reminders.Reminder
import com.example.bitelog.reminders.ReminderConfig
import com.example.bitelog.reminders.ReminderScheduler
import com.example.bitelog.ui.theme.*
import com.example.bitelog.utils.DateUtils
import com.example.bitelog.utils.toDecimalOrNull
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: SettingsStore,
    backup: DatabaseBackup,
    onBack: () -> Unit
) {
    val goals by settings.goals.collectAsStateWithLifecycle()
    val lastBackupAt by settings.lastBackupAt.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRestore by remember { mutableStateOf<DatabaseBackup.ImportCheck.Ready?>(null) }
    var busy by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val message = runCatching { backup.export(uri) }
                .fold(onSuccess = { settings.markBackedUp(); "Backup saved" }, onFailure = { "Couldn't save the backup" })
            busy = false
            snackbarHostState.showSnackbar(message)
        }
    }
    val reminders by settings.reminders.collectAsStateWithLifecycle()
    var pendingEnable by remember { mutableStateOf<Reminder?>(null) }

    fun setReminder(reminder: Reminder, config: ReminderConfig) {
        settings.updateReminder(reminder, config)
        ReminderScheduler.apply(context, reminder, config)
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val reminder = pendingEnable ?: return@rememberLauncherForActivityResult
        pendingEnable = null
        if (granted) {
            setReminder(reminder, reminders.getValue(reminder).copy(enabled = true))
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Notifications are blocked for BiteLog. Allow them in system settings to get reminders.")
            }
        }
    }

    fun toggleReminder(reminder: Reminder, enabled: Boolean) {
        val needsPermission = enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingEnable = reminder
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            setReminder(reminder, reminders.getValue(reminder).copy(enabled = enabled))
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            val check = runCatching { backup.checkImport(uri) }.getOrNull()
            busy = false
            when (check) {
                is DatabaseBackup.ImportCheck.Ready -> pendingRestore = check
                is DatabaseBackup.ImportCheck.Invalid -> snackbarHostState.showSnackbar(check.reason)
                null -> snackbarHostState.showSnackbar("Couldn't read that file")
            }
        }
    }

    pendingRestore?.let { ready ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            containerColor = SurfaceVariant,
            title = { Text("Restore this backup?", color = OnBackground) },
            text = {
                Text(
                    "All data currently in BiteLog will be replaced by the backup, then the app restarts. " +
                        "A copy of the current data is kept on the device just in case.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    scope.launch {
                        busy = true
                        val ok = runCatching { backup.import(ready) }.isSuccess
                        if (ok) backup.restartApp()
                        busy = false
                        snackbarHostState.showSnackbar("Couldn't restore the backup")
                    }
                }) { Text("Replace data", color = ErrorAllergy, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("Cancel", color = OnSurfaceVariant) }
            }
        )
    }

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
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

            SettingsSection(
                title = "Reminders",
                subtitle = "Skipped automatically when you've already logged — a meal in the last 3 hours, or wellbeing today."
            ) {
                Reminder.entries.forEach { reminder ->
                    val config = reminders.getValue(reminder)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(reminder.label, style = MaterialTheme.typography.bodyLarge, color = OnBackground)
                            TextButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute -> setReminder(reminder, config.copy(hour = hour, minute = minute)) },
                                        config.hour, config.minute, DateFormat.is24HourFormat(context)
                                    ).show()
                                },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text(
                                    formatClock(config.hour, config.minute, context),
                                    color = if (config.enabled) Primary else OnSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        Switch(
                            checked = config.enabled,
                            onCheckedChange = { toggleReminder(reminder, it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = Primary, checkedThumbColor = OnPrimary)
                        )
                    }
                }
            }

            SettingsSection(
                title = "Backup",
                subtitle = "Everything BiteLog knows lives only on this phone. Save a backup file to Drive or your computer now and then."
            ) {
                Text(
                    lastBackupAt?.let { "Last backup: ${DateUtils.formatDateTime(it, context)}" } ?: "No backup made yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (lastBackupAt == null) ErrorAllergy else OnSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { exportLauncher.launch("bitelog-backup-${backupDateStamp()}.db") },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) { Text("Export", color = OnPrimary, fontWeight = FontWeight.SemiBold) }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OnBackground)
                    ) { Text("Restore…") }
                }
            }
        }
    }
}

private fun formatClock(hour: Int, minute: Int, context: android.content.Context): String {
    val millis = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, hour)
        set(java.util.Calendar.MINUTE, minute)
    }.timeInMillis
    return DateUtils.formatTime(millis, context)
}

private fun backupDateStamp(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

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
