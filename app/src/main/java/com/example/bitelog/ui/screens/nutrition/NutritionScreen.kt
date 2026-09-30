package com.example.bitelog.ui.screens.nutrition

import androidx.compose.animation.core.*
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.MacroTotals
import com.example.bitelog.ui.viewmodels.NutritionViewModel
import androidx.compose.ui.platform.LocalContext
import com.example.bitelog.utils.DateUtils
import java.util.*
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(nutritionViewModel: NutritionViewModel, onBack: () -> Unit) {
    val selectedDate by nutritionViewModel.selectedDate.collectAsStateWithLifecycle()
    val dailyMeals by nutritionViewModel.dailyMeals.collectAsStateWithLifecycle()
    val macroTotals by nutritionViewModel.macroTotals.collectAsStateWithLifecycle()

    val isToday = run {
        val todayCal = Calendar.getInstance()
        val selCal = Calendar.getInstance().apply { timeInMillis = selectedDate }
        todayCal.get(Calendar.YEAR) == selCal.get(Calendar.YEAR) &&
                todayCal.get(Calendar.DAY_OF_YEAR) == selCal.get(Calendar.DAY_OF_YEAR)
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text("Nutrition", color = OnBackground) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = OnBackground)
                    }
                },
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
                // Date selector
                DateSelector(
                    selectedDate = selectedDate,
                    isToday = isToday,
                    onPrevious = { nutritionViewModel.goToPreviousDay() },
                    onNext = { nutritionViewModel.goToNextDay() }
                )
            }

            if (dailyMeals.isEmpty()) {
                item {
                    EmptyNutritionState()
                }
            } else {
                item {
                    CalorieSummaryCard(macroTotals = macroTotals)
                }
                item {
                    MacroRingChart(macroTotals = macroTotals)
                }
                item {
                    Text(
                        "Meals",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurfaceVariant
                    )
                }
                items(dailyMeals) { meal ->
                    MealContributionCard(meal = meal)
                }
            }
        }
    }
}

@Composable
private fun DateSelector(
    selectedDate: Long,
    isToday: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevious) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous day", tint = OnBackground)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isToday) "Today" else DateUtils.formatDate(selectedDate),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnBackground,
                    fontWeight = FontWeight.SemiBold
                )
                if (!isToday) {
                    Text(
                        text = DateUtils.formatWeekday(selectedDate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onNext, enabled = !isToday) {
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "Next day",
                    tint = if (!isToday) OnBackground else OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyNutritionState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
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
                "Log meals with catalog products\nto see nutrition data",
                style = MaterialTheme.typography.titleMedium,
                color = OnSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CalorieSummaryCard(macroTotals: MacroTotals) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2A1200), Color(0xFF1A0A2E)),
                    start = Offset(0f, 0f),
                    end = Offset(400f, 200f)
                )
            )
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "${"%.0f".format(macroTotals.calories)}",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp),
                color = Primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "kcal",
                style = MaterialTheme.typography.titleMedium,
                color = OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun MacroRingChart(macroTotals: MacroTotals) {
    val total = macroTotals.fat + macroTotals.carbs + macroTotals.fiber + macroTotals.protein

    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val animatedProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 1200, easing = EaseOut),
        label = "ring_anim"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Macronutrients",
                style = MaterialTheme.typography.titleMedium,
                color = OnBackground,
                fontWeight = FontWeight.SemiBold
            )

            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(modifier = Modifier.size(200.dp)) {
                    val strokeWidth = 24.dp.toPx()
                    val radius = size.width / 2f - strokeWidth / 2f
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(radius * 2, radius * 2)

                    if (total <= 0f) {
                        drawArc(
                            color = Color(0xFF3A3A4A),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(strokeWidth, cap = StrokeCap.Round)
                        )
                        return@Canvas
                    }

                    val macros = listOf(
                        macroTotals.fat          to Primary,
                        macroTotals.carbs        to Tertiary,
                        macroTotals.fiber        to Color(0xFF757575),
                        macroTotals.protein      to Secondary
                    )

                    var startAngle = -90f
                    macros.forEach { (value, color) ->
                        if (value > 0) {
                            val sweep = (value / total).toFloat() * 360f * animatedProgress
                            drawArc(
                                color = color,
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(strokeWidth, cap = StrokeCap.Round)
                            )
                            startAngle += (value / total).toFloat() * 360f
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${"%.0f".format(macroTotals.calories)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = OnBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text("kcal", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MacroLegendItem("Fat",     macroTotals.fat,     total, Primary)
                MacroLegendItem("Carbs",   macroTotals.carbs,   total, Tertiary)
                MacroLegendItem("Fiber",   macroTotals.fiber,   total, Color(0xFF757575))
                MacroLegendItem("Protein", macroTotals.protein, total, Secondary)
            }
        }
    }
}

@Composable
private fun MacroLegendItem(label: String, grams: Double, total: Double, color: Color) {
    val percent = if (total > 0) (grams / total * 100).toInt() else 0
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = OnSurfaceVariant)
        Text("${"%.1f".format(grams)}g", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp), color = color, fontWeight = FontWeight.Bold)
        Text("$percent%", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp), color = OnSurfaceVariant)
    }
}

@Composable
private fun MealContributionCard(meal: MealLogWithItems) {
    val context = LocalContext.current
    val totalCal = meal.items.sumOf { item ->
        val w = item.foodItem.weightGrams ?: 0.0
        (item.product?.caloriesPer100g ?: item.foodItem.caloriesPer100g ?: 0.0) * w / 100.0
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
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
                Text(
                    "${DateUtils.mealLabel(meal.mealLog.timestamp)} · ${DateUtils.formatTime(meal.mealLog.timestamp, context)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
                if (totalCal > 0) {
                    Text(
                        "${"%.0f".format(totalCal)} kcal",
                        style = MaterialTheme.typography.labelLarge,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            meal.items.take(3).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(item.foodItem.name, style = MaterialTheme.typography.bodyMedium, color = OnBackground, modifier = Modifier.weight(1f))
                    val cal = item.foodItem.weightGrams?.let { w ->
                        (item.product?.caloriesPer100g ?: item.foodItem.caloriesPer100g)?.let { it * w / 100.0 }
                    }
                    if (cal != null && cal > 0) {
                        Text("${"%.0f".format(cal)} kcal", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                    }
                }
            }
        }
    }
}
