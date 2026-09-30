package com.example.bitelog.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.data.repository.BiteLogRepository
import com.example.bitelog.utils.DateUtils
import kotlinx.coroutines.flow.*

data class MacroTotals(
    val calories: Double = 0.0,
    val fat: Double = 0.0,
    val saturatedFat: Double = 0.0,
    val carbs: Double = 0.0,
    val sugar: Double = 0.0,
    val fiber: Double = 0.0,
    val protein: Double = 0.0
)

class NutritionViewModel(private val repository: BiteLogRepository) : ViewModel() {

    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    val dailyMeals: StateFlow<List<MealLogWithItems>> = _selectedDate
        .flatMapLatest { date ->
            val start = DateUtils.startOfDay(date)
            val end = DateUtils.endOfDay(date)
            repository.getMealLogsWithItemsInRangeFlow(start, end)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val macroTotals: StateFlow<MacroTotals> = dailyMeals.map { meals ->
        var calories = 0.0
        var fat = 0.0
        var saturatedFat = 0.0
        var carbs = 0.0
        var sugar = 0.0
        var fiber = 0.0
        var protein = 0.0
        for (meal in meals) {
            for (itemWithProduct in meal.items) {
                val weight = itemWithProduct.foodItem.weightGrams ?: continue
                val product = itemWithProduct.product
                val calPer100 = product?.caloriesPer100g ?: itemWithProduct.foodItem.caloriesPer100g ?: 0.0
                calories     += calPer100 * weight / 100.0
                if (product != null) {
                    fat          += (product.fatPer100g          ?: 0.0) * weight / 100.0
                    saturatedFat += (product.saturatedFatPer100g ?: 0.0) * weight / 100.0
                    carbs        += (product.carbsPer100g        ?: 0.0) * weight / 100.0
                    sugar        += (product.sugarPer100g        ?: 0.0) * weight / 100.0
                    fiber        += (product.fiberPer100g        ?: 0.0) * weight / 100.0
                    protein      += (product.proteinPer100g      ?: 0.0) * weight / 100.0
                }
            }
        }
        MacroTotals(calories, fat, saturatedFat, carbs, sugar, fiber, protein)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MacroTotals())

    fun goToPreviousDay() {
        _selectedDate.value = DateUtils.addDays(_selectedDate.value, -1)
    }

    fun goToNextDay() {
        _selectedDate.value = DateUtils.addDays(_selectedDate.value, 1)
    }

    fun setDate(millis: Long) {
        _selectedDate.value = millis
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return NutritionViewModel(repository) as T
        }
    }
}
