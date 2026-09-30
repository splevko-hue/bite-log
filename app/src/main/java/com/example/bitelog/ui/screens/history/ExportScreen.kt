package com.example.bitelog.ui.screens.history

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.ExportViewModel
import com.example.bitelog.utils.DateUtils
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen(
    exportViewModel: ExportViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val fromDate by exportViewModel.fromDate.collectAsStateWithLifecycle()
    val toDate by exportViewModel.toDate.collectAsStateWithLifecycle()
    val isExporting by exportViewModel.isExporting.collectAsStateWithLifecycle()

    fun openFromDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = fromDate }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                cal.set(year, month, day)
                exportViewModel.setFromDate(cal.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun openToDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = toDate }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                cal.set(year, month, day)
                exportViewModel.setToDate(cal.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Export Data", color = OnBackground) },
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Description
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Info, contentDescription = null, tint = Tertiary, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            "Exports 3 CSV files:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnBackground,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        listOf("meals.csv — food items with nutrition", "wellbeing.csv — daily scores", "allergy.csv — reactions, symptoms & notes").forEach {
                            Text("• $it", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        }
                    }
                }
            }

            Text(
                "Date Range",
                style = MaterialTheme.typography.titleMedium,
                color = OnSurfaceVariant
            )

            // From date
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openFromDatePicker() },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = Primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("From", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        Text(DateUtils.formatDate(fromDate), style = MaterialTheme.typography.bodyLarge, color = OnBackground)
                    }
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }

            // To date
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openToDatePicker() },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = Primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("To", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        Text(DateUtils.formatDate(toDate), style = MaterialTheme.typography.bodyLarge, color = OnBackground)
                    }
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { exportViewModel.exportData(context) },
                enabled = !isExporting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = OnPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Filled.FileDownload, contentDescription = null, tint = OnPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Export CSV",
                        color = OnPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
