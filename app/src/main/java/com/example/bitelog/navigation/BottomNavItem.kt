package com.example.bitelog.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Log : BottomNavItem("log", "Log", Icons.Filled.Home)
    object History : BottomNavItem("history", "History", Icons.Filled.History)
    object Nutrition : BottomNavItem("nutrition", "Nutrition", Icons.Filled.BarChart)
    object Catalog : BottomNavItem("catalog", "Catalog", Icons.Filled.MenuBook)
}

val bottomNavItems = listOf(
    BottomNavItem.Log,
    BottomNavItem.History,
    BottomNavItem.Nutrition,
    BottomNavItem.Catalog
)
