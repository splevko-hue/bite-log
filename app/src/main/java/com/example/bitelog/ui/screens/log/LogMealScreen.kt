package com.example.bitelog.ui.screens.log

import com.example.bitelog.ui.components.DateTimePickerRow
import com.example.bitelog.utils.toDecimalOrNull
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.db.entities.Product
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.CatalogViewModel
import com.example.bitelog.ui.viewmodels.LogViewModel
import com.example.bitelog.utils.DateUtils
import kotlinx.coroutines.launch
import java.util.*

data class PendingFoodItem(
    val name: String,
    val weightGrams: Double?,
    val itemType: String,
    val productId: Long?,
    val estimatedCalories: Double?,
    val caloriesPer100g: Double? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogMealScreen(
    logViewModel: LogViewModel,
    catalogViewModel: CatalogViewModel,
    mealLogId: Long? = null,
    onBack: () -> Unit
) {
    val isEditing = mealLogId != null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    var foodItems by remember { mutableStateOf(listOf<PendingFoodItem>()) }
    var showBottomSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PendingFoodItem?>(null) }
    var editingIndex by remember { mutableStateOf(-1) }
    var saveError by remember { mutableStateOf<String?>(null) }
    var originalTimestamp by remember { mutableStateOf<Long?>(null) }
    var originalItems by remember { mutableStateOf(listOf<PendingFoodItem>()) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(mealLogId) {
        if (mealLogId != null) {
            logViewModel.getMealLogWithItems(mealLogId)?.let { existing ->
                selectedTimestamp = existing.mealLog.timestamp
                originalTimestamp = existing.mealLog.timestamp
                foodItems = existing.items.map { itemWithProduct ->
                    val fi = itemWithProduct.foodItem
                    val product = itemWithProduct.product
                    val calPer100 = product?.caloriesPer100g ?: fi.caloriesPer100g
                    PendingFoodItem(
                        name = fi.name,
                        weightGrams = fi.weightGrams,
                        itemType = fi.itemType,
                        productId = fi.productId,
                        caloriesPer100g = fi.caloriesPer100g,
                        estimatedCalories = if (calPer100 != null && fi.weightGrams != null)
                            calPer100 * fi.weightGrams / 100.0
                        else null
                    )
                }
                originalItems = foodItems
            }
        }
    }

    val totalCalories = foodItems.mapNotNull { it.estimatedCalories }.sum()
    val sheetVisible = showBottomSheet || editingItem != null
    val hasUnsavedChanges = if (isEditing) {
        originalTimestamp != null && (foodItems != originalItems || selectedTimestamp != originalTimestamp)
    } else {
        foodItems.isNotEmpty()
    }

    val closeSheet = {
        showBottomSheet = false
        editingItem = null
        editingIndex = -1
    }
    val requestExit = { if (hasUnsavedChanges) showDiscardDialog = true else onBack() }

    BackHandler(enabled = sheetVisible) { closeSheet() }
    BackHandler(enabled = !sheetVisible && hasUnsavedChanges) { showDiscardDialog = true }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = SurfaceVariant,
            title = { Text("Discard this meal?", color = OnBackground) },
            text = { Text("Your changes haven't been saved.", color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false; onBack() }) {
                    Text("Discard", color = ErrorAllergy, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing", color = OnSurfaceVariant)
                }
            }
        )
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Meal" else "Log Meal", color = OnBackground) },
                navigationIcon = {
                    IconButton(onClick = requestExit) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = OnBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(padding)
        ) {
            // Main content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                DateTimePickerRow(
                    timestamp = selectedTimestamp,
                    onTimestampChange = { selectedTimestamp = it }
                )

                if (foodItems.isNotEmpty()) {
                    Text("Added Items", style = MaterialTheme.typography.titleMedium, color = OnSurfaceVariant)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(foodItems) { item ->
                            FoodItemRow(
                                item = item,
                                onEdit = {
                                    editingIndex = foodItems.indexOf(item)
                                    editingItem = item
                                },
                                onRemove = { foodItems = foodItems - item }
                            )
                        }
                        if (totalCalories > 0) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Primary.copy(alpha = 0.1f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Total", style = MaterialTheme.typography.titleMedium, color = OnBackground)
                                        Text(
                                            "${"%.0f".format(totalCalories)} kcal",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No items added yet.\nTap below to add food.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                saveError?.let { err ->
                    Text(err, color = ErrorAllergy, style = MaterialTheme.typography.bodyMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { showBottomSheet = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Primary)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Food")
                    }
                    Button(
                        onClick = {
                            if (foodItems.isEmpty()) {
                                saveError = "Add at least one food item"
                                return@Button
                            }
                            scope.launch {
                                val itemsList = foodItems.map { item ->
                                    com.example.bitelog.ui.viewmodels.FoodItemInput(
                                        name = item.name,
                                        weightGrams = item.weightGrams,
                                        itemType = item.itemType,
                                        productId = item.productId,
                                        caloriesPer100g = item.caloriesPer100g
                                    )
                                }
                                if (isEditing && mealLogId != null) {
                                    logViewModel.updateMealWithItems(mealLogId, selectedTimestamp, itemsList)
                                } else {
                                    logViewModel.insertMealWithItems(selectedTimestamp, itemsList)
                                }
                                onBack()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text(if (isEditing) "Update Meal" else "Save Meal", color = OnPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Sheet overlay — rendered inline in the main window so adjustResize + imePadding work
            if (sheetVisible) {
                // Scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = closeSheet
                        )
                )

                AddFoodItemSheet(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    catalogViewModel = catalogViewModel,
                    editItem = editingItem,
                    onAddItem = { item ->
                        if (editingItem != null && editingIndex >= 0) {
                            foodItems = foodItems.toMutableList().also { it[editingIndex] = item }
                            editingItem = null
                            editingIndex = -1
                        } else {
                            foodItems = foodItems + item
                            showBottomSheet = false
                        }
                    },
                    onDismiss = closeSheet
                )
            }
        }
    }
}

@Composable
private fun FoodItemRow(item: PendingFoodItem, onEdit: () -> Unit, onRemove: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, color = OnBackground)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item.weightGrams?.let {
                        Text("${"%.0f".format(it)}g", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (item.itemType == "INGREDIENT") Primary.copy(alpha = 0.2f) else Secondary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            item.itemType,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (item.itemType == "INGREDIENT") Primary else Secondary
                        )
                    }
                    item.estimatedCalories?.let {
                        Text("${"%.0f".format(it)} kcal", style = MaterialTheme.typography.bodyMedium, color = Primary)
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = Primary)
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = "Remove", tint = OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AddFoodItemSheet(
    modifier: Modifier = Modifier,
    catalogViewModel: CatalogViewModel,
    editItem: PendingFoodItem? = null,
    onAddItem: (PendingFoodItem) -> Unit,
    onDismiss: () -> Unit
) {
    val products by catalogViewModel.products.collectAsStateWithLifecycle()
    var searchQuery by remember { mutableStateOf(if (editItem?.productId != null) editItem.name else "") }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var manualName by remember { mutableStateOf(if (editItem?.productId == null && editItem != null) editItem.name else "") }
    var weightText by remember { mutableStateOf(editItem?.weightGrams?.let { "%.0f".format(it) } ?: "") }
    var itemType by remember { mutableStateOf(editItem?.itemType ?: "INGREDIENT") }
    var isManual by remember { mutableStateOf(editItem?.productId == null && editItem != null) }
    var manualCalories by remember { mutableStateOf(editItem?.caloriesPer100g?.let { "%.0f".format(it) } ?: "") }

    val weightFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    LaunchedEffect(products, editItem) {
        if (editItem?.productId != null && selectedProduct == null) {
            selectedProduct = products.find { it.id == editItem.productId }
        }
    }

    LaunchedEffect(selectedProduct) {
        if (selectedProduct != null) {
            weightFocusRequester.requestFocus()
            delay(350)
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    LaunchedEffect(searchQuery) {
        catalogViewModel.setSearchQuery(searchQuery)
    }

    // The catalog ViewModel is shared with the Catalog tab — don't leave our query behind.
    DisposableEffect(Unit) {
        onDispose { catalogViewModel.setSearchQuery("") }
    }

    val filteredProducts = if (searchQuery.isBlank()) emptyList() else products

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceVariant, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .imePadding()
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(32.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(OnSurfaceVariant.copy(alpha = 0.4f))
        )

        val tryAddItem = {
            val name = if (isManual) manualName else (selectedProduct?.name ?: searchQuery)
            if (name.isNotBlank()) {
                val weight = weightText.toDecimalOrNull()
                val calPer100 = if (isManual) manualCalories.toDecimalOrNull()
                                else selectedProduct?.caloriesPer100g
                val calories = if (calPer100 != null && weight != null) calPer100 * weight / 100.0 else null
                onAddItem(PendingFoodItem(
                    name = name,
                    weightGrams = weight,
                    itemType = itemType,
                    productId = selectedProduct?.id,
                    estimatedCalories = calories,
                    caloriesPer100g = if (isManual) calPer100 else null
                ))
            }
        }

        Text(if (editItem != null) "Edit Food Item" else "Add Food Item", style = MaterialTheme.typography.titleLarge, color = OnBackground)

        if (!isManual) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search products...", color = OnSurfaceVariant) },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = OnSurfaceVariant) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color(0xFF3A3A4A),
                    focusedTextColor = OnBackground,
                    unfocusedTextColor = OnBackground,
                    cursorColor = Primary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            if (selectedProduct != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Primary.copy(alpha = 0.15f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(selectedProduct!!.name, color = OnBackground, fontWeight = FontWeight.Medium)
                            selectedProduct!!.caloriesPer100g?.let {
                                Text("${"%.0f".format(it)} kcal/100g", color = OnSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        IconButton(onClick = { selectedProduct = null }) {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = OnSurfaceVariant)
                        }
                    }
                }
            } else {
                // Search results — only shown when there is a query
                if (filteredProducts.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredProducts) { product ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedProduct = product; searchQuery = product.name }
                                    .background(Surface, RoundedCornerShape(8.dp))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(product.name, color = OnBackground)
                                product.caloriesPer100g?.let {
                                    Text("${"%.0f".format(it)} kcal", color = OnSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                // Add Manually — always visible
                OutlinedButton(
                    onClick = { isManual = true; manualName = searchQuery },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Tertiary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Tertiary.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Manually")
                }
            }
        } else {
            OutlinedTextField(
                value = manualName,
                onValueChange = { manualName = it },
                label = { Text("Food name", color = OnSurfaceVariant) },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color(0xFF3A3A4A),
                    focusedTextColor = OnBackground,
                    unfocusedTextColor = OnBackground,
                    cursorColor = Primary
                ),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            OutlinedTextField(
                value = manualCalories,
                onValueChange = { manualCalories = it },
                label = { Text("Calories per 100g (optional)", color = OnSurfaceVariant) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color(0xFF3A3A4A),
                    focusedTextColor = OnBackground,
                    unfocusedTextColor = OnBackground,
                    cursorColor = Primary
                ),
                shape = RoundedCornerShape(12.dp)
            )
            TextButton(onClick = { isManual = false }) {
                Text("Search catalog instead", color = Tertiary)
            }
        }

        // Weight field
        OutlinedTextField(
            value = weightText,
            onValueChange = { weightText = it },
            label = { Text("Weight (grams)", color = OnSurfaceVariant) },
            modifier = Modifier.fillMaxWidth().focusRequester(weightFocusRequester),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { tryAddItem() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Primary,
                unfocusedBorderColor = Color(0xFF3A3A4A),
                focusedTextColor = OnBackground,
                unfocusedTextColor = OnBackground,
                cursorColor = Primary
            ),
            shape = RoundedCornerShape(12.dp),
            trailingIcon = {
                val weight = weightText.toDecimalOrNull()
                val calPer100 = if (isManual) manualCalories.toDecimalOrNull()
                                else selectedProduct?.caloriesPer100g
                if (weight != null && calPer100 != null) {
                    Text(
                        "${"%.0f".format(calPer100 * weight / 100.0)} kcal",
                        color = Primary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        )

        // Type toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("INGREDIENT", "WHOLE_MEAL").forEach { type ->
                FilterChip(
                    selected = itemType == type,
                    onClick = { itemType = type },
                    label = { Text(type.replace("_", " ")) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary.copy(alpha = 0.2f),
                        selectedLabelColor = Primary,
                        labelColor = OnSurfaceVariant
                    )
                )
            }
        }

        Button(
            onClick = { tryAddItem() },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary)
        ) {
            Text(if (editItem != null) "Update Item" else "Add Item", color = OnPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}
