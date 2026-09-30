package com.example.bitelog.ui.screens.log

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.db.entities.Product
import com.example.bitelog.data.db.relations.FoodItemWithProduct
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.ui.components.DateTimePickerRow
import com.example.bitelog.ui.components.rememberConfirmHaptic
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.CatalogViewModel
import com.example.bitelog.ui.viewmodels.FoodItemInput
import com.example.bitelog.ui.viewmodels.LogViewModel
import com.example.bitelog.utils.DateUtils
import com.example.bitelog.utils.toDecimalOrNull
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PendingFoodItem(
    val name: String,
    val weightGrams: Double?,
    val productId: Long?,
    val estimatedCalories: Double?,
    val caloriesPer100g: Double? = null,
    // No longer editable in the UI; kept so edited meals preserve what was stored.
    val itemType: String = "INGREDIENT"
)

private fun FoodItemWithProduct.toPendingFoodItem(): PendingFoodItem {
    val calPer100 = product?.caloriesPer100g ?: foodItem.caloriesPer100g
    val weight = foodItem.weightGrams
    return PendingFoodItem(
        name = foodItem.name,
        weightGrams = weight,
        productId = foodItem.productId,
        estimatedCalories = if (calPer100 != null && weight != null) calPer100 * weight / 100.0 else null,
        caloriesPer100g = foodItem.caloriesPer100g,
        itemType = foodItem.itemType
    )
}

private fun formatGrams(grams: Double): String =
    if (grams % 1.0 == 0.0) "%.0f".format(grams) else "%.1f".format(grams)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogMealScreen(
    logViewModel: LogViewModel,
    catalogViewModel: CatalogViewModel,
    mealLogId: Long? = null,
    onBack: () -> Unit
) {
    val isEditing = mealLogId != null
    val scope = rememberCoroutineScope()
    val confirmHaptic = rememberConfirmHaptic()
    val recentMeals by logViewModel.recentMeals.collectAsStateWithLifecycle()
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
                foodItems = existing.items.map { it.toPendingFoodItem() }
                originalItems = foodItems
            }
        }
    }

    val mealLabel = DateUtils.mealLabel(selectedTimestamp)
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
                title = { Text(if (isEditing) "Edit $mealLabel" else "Log $mealLabel", color = OnBackground) },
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
                            item { TotalCaloriesCard(totalCalories) }
                        }
                    }
                } else if (!isEditing && recentMeals.isNotEmpty()) {
                    RepeatMealList(
                        modifier = Modifier.weight(1f),
                        meals = recentMeals,
                        onRepeat = { meal ->
                            foodItems = meal.items.map { it.toPendingFoodItem() }
                            saveError = null
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No items added yet.\nTap below to add food.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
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
                        border = BorderStroke(1.dp, Primary)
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
                            confirmHaptic()
                            scope.launch {
                                val itemsList = foodItems.map { item ->
                                    FoodItemInput(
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
                        Text(if (isEditing) "Update" else "Save $mealLabel", color = OnPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Sheet overlay — rendered inline in the main window so adjustResize + imePadding work
            if (sheetVisible) {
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
                        saveError = null
                    }
                )
            }
        }
    }
}

@Composable
private fun TotalCaloriesCard(totalCalories: Double) {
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

@Composable
private fun RepeatMealList(
    modifier: Modifier = Modifier,
    meals: List<MealLogWithItems>,
    onRepeat: (MealLogWithItems) -> Unit
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text("Repeat a recent meal", style = MaterialTheme.typography.titleMedium, color = OnSurfaceVariant)
        }
        items(meals, key = { it.mealLog.id }) { meal ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
                onClick = { onRepeat(meal) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, tint = Primary, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            meal.items.joinToString(", ") { it.foodItem.name },
                            style = MaterialTheme.typography.bodyLarge,
                            color = OnBackground,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${DateUtils.mealLabel(meal.mealLog.timestamp)} · " +
                                DateUtils.formatTimestamp(meal.mealLog.timestamp, context),
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant
                        )
                    }
                    val kcal = meal.totalCalories
                    if (kcal > 0) {
                        Text("${"%.0f".format(kcal)} kcal", style = MaterialTheme.typography.bodyMedium, color = Primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodItemRow(item: PendingFoodItem, onEdit: () -> Unit, onRemove: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        onClick = onEdit
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, color = OnBackground)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.weightGrams?.let {
                        Text("${formatGrams(it)} g", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                    }
                    item.estimatedCalories?.let {
                        Text("${"%.0f".format(it)} kcal", style = MaterialTheme.typography.bodyMedium, color = Primary)
                    }
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Filled.Close, contentDescription = "Remove", tint = OnSurfaceVariant)
            }
        }
    }
}

@Composable
private fun sheetTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Primary,
    unfocusedBorderColor = Color(0xFF3A3A4A),
    focusedTextColor = OnBackground,
    unfocusedTextColor = OnBackground,
    cursorColor = Primary
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddFoodItemSheet(
    modifier: Modifier = Modifier,
    catalogViewModel: CatalogViewModel,
    editItem: PendingFoodItem? = null,
    onAddItem: (PendingFoodItem) -> Unit
) {
    val products by catalogViewModel.products.collectAsStateWithLifecycle()
    val recentProducts by catalogViewModel.recentProducts.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf(if (editItem?.productId != null) editItem.name else "") }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var isManual by remember { mutableStateOf(editItem != null && editItem.productId == null) }
    var manualName by remember { mutableStateOf(if (editItem?.productId == null && editItem != null) editItem.name else "") }
    var manualCalories by remember { mutableStateOf(editItem?.caloriesPer100g?.let { formatGrams(it) } ?: "") }
    var saveToCatalog by remember { mutableStateOf(editItem == null) }
    var isAdding by remember { mutableStateOf(false) }
    var weight by remember { mutableStateOf(TextFieldValue(editItem?.weightGrams?.let { formatGrams(it) } ?: "")) }

    val weightFocusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    // Selected so that typing replaces a suggested weight instead of appending to it.
    fun setWeight(grams: Double) {
        val text = formatGrams(grams)
        weight = TextFieldValue(text, selection = TextRange(0, text.length))
    }

    fun selectProduct(product: Product) {
        selectedProduct = product
        searchQuery = product.name
        if (weight.text.isBlank()) {
            val suggested = recentProducts.find { it.product.id == product.id }?.lastWeightGrams
                ?: product.servingGrams
            suggested?.let { setWeight(it) }
        }
    }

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

    val calPer100 = if (isManual) manualCalories.toDecimalOrNull() else selectedProduct?.caloriesPer100g
    val weightGrams = weight.text.toDecimalOrNull()

    fun tryAddItem() {
        if (isAdding) return
        val name = (if (isManual) manualName else selectedProduct?.name ?: searchQuery).trim()
        if (name.isBlank()) return
        val item = PendingFoodItem(
            name = name,
            weightGrams = weightGrams,
            productId = if (isManual) null else selectedProduct?.id,
            estimatedCalories = if (calPer100 != null && weightGrams != null) calPer100 * weightGrams / 100.0 else null,
            caloriesPer100g = if (isManual) calPer100 else null,
            itemType = editItem?.itemType ?: "INGREDIENT"
        )
        if (isManual && saveToCatalog) {
            isAdding = true
            scope.launch {
                val id = catalogViewModel.createProduct(
                    Product(name = name, caloriesPer100g = calPer100, category = "other")
                )
                onAddItem(item.copy(productId = id, caloriesPer100g = null))
            }
        } else {
            onAddItem(item)
        }
    }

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
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(32.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(OnSurfaceVariant.copy(alpha = 0.4f))
        )

        Text(if (editItem != null) "Edit Food Item" else "Add Food Item", style = MaterialTheme.typography.titleLarge, color = OnBackground)

        if (!isManual) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search products...", color = OnSurfaceVariant) },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = OnSurfaceVariant) },
                colors = sheetTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            val selected = selectedProduct
            if (selected != null) {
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
                            Text(selected.name, color = OnBackground, fontWeight = FontWeight.Medium)
                            selected.caloriesPer100g?.let {
                                Text("${"%.0f".format(it)} kcal/100g", color = OnSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        IconButton(onClick = { selectedProduct = null; searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear selection", tint = OnSurfaceVariant)
                        }
                    }
                }
            } else {
                if (searchQuery.isBlank()) {
                    if (recentProducts.isNotEmpty()) {
                        Text("Recent", style = MaterialTheme.typography.labelLarge, color = OnSurfaceVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            recentProducts.forEach { recent ->
                                ProductPickRow(
                                    name = recent.product.name,
                                    detail = recent.lastWeightGrams?.let { "${formatGrams(it)} g last time" },
                                    onClick = { selectProduct(recent.product) }
                                )
                            }
                        }
                    }
                } else if (products.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(products, key = { it.id }) { product ->
                            ProductPickRow(
                                name = product.name,
                                detail = product.caloriesPer100g?.let { "${"%.0f".format(it)} kcal/100g" },
                                onClick = { selectProduct(product) }
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { isManual = true; manualName = searchQuery },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Tertiary),
                    border = BorderStroke(1.dp, Tertiary.copy(alpha = 0.5f))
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
                colors = sheetTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            OutlinedTextField(
                value = manualCalories,
                onValueChange = { manualCalories = it },
                label = { Text("Calories per 100g (optional)", color = OnSurfaceVariant) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                colors = sheetTextFieldColors(),
                shape = RoundedCornerShape(12.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { saveToCatalog = !saveToCatalog },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = saveToCatalog,
                    onCheckedChange = { saveToCatalog = it },
                    colors = CheckboxDefaults.colors(checkedColor = Primary, checkmarkColor = OnPrimary)
                )
                Text("Save to catalog for next time", color = OnBackground, style = MaterialTheme.typography.bodyMedium)
            }
            TextButton(onClick = { isManual = false }) {
                Text("Search catalog instead", color = Tertiary)
            }
        }

        val serving = if (isManual) null else selectedProduct?.servingGrams
        OutlinedTextField(
            value = weight,
            onValueChange = { weight = it },
            label = { Text("Weight (grams)", color = OnSurfaceVariant) },
            modifier = Modifier.fillMaxWidth().focusRequester(weightFocusRequester),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { tryAddItem() }),
            colors = sheetTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            supportingText = serving?.let { { Text("1 serving ≈ ${formatGrams(it)} g", color = OnSurfaceVariant) } },
            trailingIcon = {
                if (weightGrams != null && calPer100 != null) {
                    Text(
                        "${"%.0f".format(calPer100 * weightGrams / 100.0)} kcal",
                        color = Primary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        )

        val portions = if (serving != null) {
            listOf("½ serving" to serving / 2, "1 serving" to serving, "2 servings" to serving * 2)
        } else {
            listOf("50 g" to 50.0, "100 g" to 100.0, "150 g" to 150.0, "200 g" to 200.0)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            portions.forEach { (label, grams) ->
                FilterChip(
                    selected = weightGrams == grams,
                    onClick = { setWeight(grams) },
                    label = { Text(label) },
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
            enabled = !isAdding,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary)
        ) {
            Text(if (editItem != null) "Update Item" else "Add Item", color = OnPrimary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ProductPickRow(name: String, detail: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, color = OnBackground, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        detail?.let { Text(it, color = OnSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
    }
}
