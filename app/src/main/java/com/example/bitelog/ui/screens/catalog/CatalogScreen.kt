package com.example.bitelog.ui.screens.catalog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bitelog.data.db.entities.Product
import com.example.bitelog.ui.theme.*
import com.example.bitelog.ui.viewmodels.CatalogViewModel

fun categoryColor(category: String?): Color = when (category?.lowercase()) {
    "fruit" -> CategoryFruit
    "dairy" -> CategoryDairy
    "meat" -> CategoryMeat
    "grain" -> CategoryGrain
    "vegetable" -> CategoryVegetable
    "restaurant" -> CategoryRestaurant
    else -> CategoryOther
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    catalogViewModel: CatalogViewModel,
    onAddProduct: () -> Unit,
    onEditProduct: (Long) -> Unit
) {
    val products by catalogViewModel.products.collectAsStateWithLifecycle()
    val searchQuery by catalogViewModel.searchQuery.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val grouped = products.groupBy { it.category?.lowercase() ?: "other" }
        .toSortedMap()

    Scaffold(
        containerColor = Background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Catalog", color = OnBackground) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddProduct,
                containerColor = Primary,
                contentColor = OnPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add product")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(padding)
        ) {
            // Search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { catalogViewModel.setSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                placeholder = { Text("Search products...", color = OnSurfaceVariant) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = OnSurfaceVariant) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { catalogViewModel.setSearchQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = null, tint = OnSurfaceVariant)
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = Color(0xFF3A3A4A),
                    focusedTextColor = OnBackground,
                    unfocusedTextColor = OnBackground,
                    cursorColor = Primary,
                    unfocusedContainerColor = SurfaceVariant,
                    focusedContainerColor = SurfaceVariant
                ),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            if (products.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(72.dp))
                        Text(
                            "No products yet.\nTap + to add food to your catalog.",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (searchQuery.isBlank()) {
                        grouped.forEach { (category, categoryProducts) ->
                            item(key = "header_$category") {
                                CategoryHeader(
                                    category = category,
                                    color = categoryColor(category)
                                )
                            }
                            items(
                                items = categoryProducts,
                                key = { "product_${it.id}" }
                            ) { product ->
                                var dismissed by remember { mutableStateOf(false) }
                                AnimatedVisibility(
                                    visible = !dismissed,
                                    exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
                                ) {
                                    SwipeToDismissBox(
                                        state = rememberSwipeToDismissBoxState(
                                            confirmValueChange = { value ->
                                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                                    dismissed = true
                                                    catalogViewModel.deleteProduct(product)
                                                    true
                                                } else false
                                            }
                                        ),
                                        backgroundContent = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(ErrorAllergy.copy(alpha = 0.2f)),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(end = 20.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text("Delete", color = ErrorAllergy, style = MaterialTheme.typography.labelLarge)
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = ErrorAllergy)
                                                }
                                            }
                                        },
                                        enableDismissFromStartToEnd = false
                                    ) {
                                        ProductItem(
                                            product = product,
                                            onClick = { onEditProduct(product.id) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = products,
                            key = { "product_${it.id}" }
                        ) { product ->
                            var dismissed by remember { mutableStateOf(false) }
                            AnimatedVisibility(
                                visible = !dismissed,
                                exit = fadeOut(tween(300)) + shrinkVertically(tween(300))
                            ) {
                                SwipeToDismissBox(
                                    state = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                                dismissed = true
                                                catalogViewModel.deleteProduct(product)
                                                true
                                            } else false
                                        }
                                    ),
                                    backgroundContent = {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ErrorAllergy.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = "Delete",
                                                tint = ErrorAllergy,
                                                modifier = Modifier.padding(end = 24.dp)
                                            )
                                        }
                                    },
                                    enableDismissFromStartToEnd = false
                                ) {
                                    ProductItem(
                                        product = product,
                                        onClick = { onEditProduct(product.id) }
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
private fun CategoryHeader(category: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(
            text = category.replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ProductItem(product: Product, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceVariant),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(categoryColor(product.category))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.bodyLarge, color = OnBackground, fontWeight = FontWeight.Medium)
                val summary = buildString {
                    product.caloriesPer100g?.let { append("${"%.0f".format(it)} kcal") }
                    product.proteinPer100g?.let { append(" · P: ${"%.1f".format(it)}g") }
                    product.fatPer100g?.let { append(" · F: ${"%.1f".format(it)}g") }
                    product.saturatedFatPer100g?.let { append(" (sat. ${"%.1f".format(it)}g)") }
                    product.carbsPer100g?.let { append(" · C: ${"%.1f".format(it)}g") }
                }
                if (summary.isNotBlank()) {
                    Text(summary, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = categoryColor(product.category).copy(alpha = 0.15f)
                ) {
                    Text(
                        (product.category ?: "other").replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = categoryColor(product.category)
                    )
                }
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = "Edit",
                    tint = OnSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
