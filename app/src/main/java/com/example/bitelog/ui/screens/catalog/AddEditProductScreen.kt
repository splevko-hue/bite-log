package com.example.bitelog.ui.screens.catalog

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.db.entities.Product
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.CatalogViewModel
import com.example.bitelog.utils.NutritionLabelScanner
import com.example.bitelog.utils.toDecimalOrNull
import com.example.bitelog.utils.toInputText
import java.io.File

val categories = listOf("dairy", "grain", "meat", "fruit", "vegetable", "restaurant", "other")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    productId: Long?,
    catalogViewModel: CatalogViewModel,
    onBack: () -> Unit
) {
    val products by catalogViewModel.products.collectAsStateWithLifecycle()
    val existingProduct = remember(products, productId) {
        if (productId != null) products.find { it.id == productId } else null
    }

    var name by remember(existingProduct) { mutableStateOf(existingProduct?.name ?: "") }
    var category by remember(existingProduct) { mutableStateOf(existingProduct?.category ?: "other") }
    var calories by remember(existingProduct) { mutableStateOf(existingProduct?.caloriesPer100g?.toInputText() ?: "") }
    var protein by remember(existingProduct) { mutableStateOf(existingProduct?.proteinPer100g?.toInputText() ?: "") }
    var fat by remember(existingProduct) { mutableStateOf(existingProduct?.fatPer100g?.toInputText() ?: "") }
    var saturatedFat by remember(existingProduct) { mutableStateOf(existingProduct?.saturatedFatPer100g?.toInputText() ?: "") }
    var carbs by remember(existingProduct) { mutableStateOf(existingProduct?.carbsPer100g?.toInputText() ?: "") }
    var sugar by remember(existingProduct) { mutableStateOf(existingProduct?.sugarPer100g?.toInputText() ?: "") }
    var fiber by remember(existingProduct) { mutableStateOf(existingProduct?.fiberPer100g?.toInputText() ?: "") }
    var serving by remember(existingProduct) { mutableStateOf(existingProduct?.servingGrams?.toInputText() ?: "") }
    var nameError by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }
    var scanError by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val isEditing = existingProduct != null

    // Temp file for camera capture
    val cameraImageFile = remember { File(context.cacheDir, "camera/scan_temp.jpg").also { it.parentFile?.mkdirs() } }
    val cameraImageUri: Uri = remember {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", cameraImageFile)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            isScanning = true
            scanError = false
            val bitmap = BitmapFactory.decodeFile(cameraImageFile.absolutePath)
            if (bitmap != null) {
                NutritionLabelScanner.scan(
                    bitmap = bitmap,
                    onResult = { result ->
                        isScanning = false
                        if (result.hasAnyValue) {
                            result.calories?.let { calories = "%.1f".format(it) }
                            result.protein?.let { protein = "%.1f".format(it) }
                            result.fat?.let { fat = "%.1f".format(it) }
                            result.saturatedFat?.let { saturatedFat = "%.1f".format(it) }
                            result.carbs?.let { carbs = "%.1f".format(it) }
                            result.sugar?.let { sugar = "%.1f".format(it) }
                            result.fiber?.let { fiber = "%.1f".format(it) }
                        } else {
                            scanError = true
                        }
                    },
                    onError = {
                        isScanning = false
                        scanError = true
                    }
                )
            } else {
                isScanning = false
                scanError = true
            }
        }
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Edit Product" else "Add Product", color = OnBackground) },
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
            // Name
            val focusManager = LocalFocusManager.current
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text("Product Name *", color = OnSurfaceVariant) },
                modifier = Modifier.fillMaxWidth(),
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Name is required", color = ErrorAllergy) }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                colors = styledTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // Category dropdown
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it }
            ) {
                OutlinedTextField(
                    value = category.replaceFirstChar { it.uppercase() },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category", color = OnSurfaceVariant) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    colors = styledTextFieldColors(),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false },
                    modifier = Modifier.background(SurfaceVariant)
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.replaceFirstChar { it.uppercase() }, color = OnBackground) },
                            onClick = {
                                category = cat
                                categoryExpanded = false
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(categoryColor(cat), RoundedCornerShape(3.dp))
                                )
                            }
                        )
                    }
                }
            }

            NumericField("Serving size (g, optional)", serving) { serving = it }

            HorizontalDivider(color = Color(0xFF2A2A3A))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Per 100g",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedButton(
                    onClick = { takePictureLauncher.launch(cameraImageUri) },
                    enabled = !isScanning,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Primary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Primary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Scanning…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Label", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (scanError) {
                Text(
                    "Couldn't read nutrition values — try a clearer photo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorAllergy
                )
            }

            NumericField("Calories (kcal)", calories) { calories = it }
            NumericField("Fat (g)", fat) { fat = it }
            NumericField("  ↳ of which Saturated (g)", saturatedFat) { saturatedFat = it }
            NumericField("Carbohydrates (g)", carbs) { carbs = it }
            NumericField("  ↳ of which Sugar (g)", sugar) { sugar = it }
            NumericField("Fiber (g)", fiber) { fiber = it }
            NumericField("Protein (g)", protein, imeAction = ImeAction.Done) { protein = it }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                        return@Button
                    }
                    val product = Product(
                        id = existingProduct?.id ?: 0L,
                        name = name.trim(),
                        category = category,
                        caloriesPer100g = calories.toDecimalOrNull(),
                        proteinPer100g = protein.toDecimalOrNull(),
                        fatPer100g = fat.toDecimalOrNull(),
                        saturatedFatPer100g = saturatedFat.toDecimalOrNull(),
                        carbsPer100g = carbs.toDecimalOrNull(),
                        sugarPer100g = sugar.toDecimalOrNull(),
                        fiberPer100g = fiber.toDecimalOrNull(),
                        servingGrams = serving.toDecimalOrNull(),
                        isArchived = existingProduct?.isArchived ?: false
                    )
                    catalogViewModel.saveProduct(product)
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                Text(
                    if (isEditing) "Update Product" else "Save Product",
                    color = OnPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    imeAction: ImeAction = ImeAction.Next,
    onValueChange: (String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = OnSurfaceVariant) },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) },
            onDone = { focusManager.clearFocus() }
        ),
        colors = styledTextFieldColors(),
        shape = RoundedCornerShape(12.dp),
        singleLine = true
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun styledTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Primary,
    unfocusedBorderColor = Color(0xFF3A3A4A),
    focusedTextColor = OnBackground,
    unfocusedTextColor = OnBackground,
    cursorColor = Primary,
    unfocusedLabelColor = OnSurfaceVariant,
    focusedLabelColor = Primary
)
