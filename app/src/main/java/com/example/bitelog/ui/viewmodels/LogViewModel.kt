package com.example.bitelog.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.db.entities.*
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.data.repository.BiteLogRepository
import kotlinx.coroutines.launch

data class FoodItemInput(
    val name: String,
    val weightGrams: Double?,
    val itemType: String,
    val productId: Long?,
    val caloriesPer100g: Double? = null
)

class LogViewModel(private val repository: BiteLogRepository) : ViewModel() {

    // ── Meal ──────────────────────────────────────────────────────────────────

    suspend fun getMealLogWithItems(id: Long): MealLogWithItems? =
        repository.getMealLogWithItems(id)

    suspend fun insertMealWithItems(timestamp: Long, items: List<FoodItemInput>): Long {
        val mealId = repository.insertMealLog(MealLog(timestamp = timestamp))
        items.forEach { input ->
            repository.insertFoodItem(
                FoodItem(mealLogId = mealId, name = input.name, weightGrams = input.weightGrams,
                    itemType = input.itemType, productId = input.productId,
                    caloriesPer100g = input.caloriesPer100g)
            )
        }
        return mealId
    }

    suspend fun updateMealWithItems(mealId: Long, timestamp: Long, items: List<FoodItemInput>) {
        repository.updateMealLog(MealLog(id = mealId, timestamp = timestamp))
        val existing = repository.getMealLogWithItems(mealId) ?: return
        existing.items.forEach { repository.deleteFoodItem(it.foodItem) }
        items.forEach { input ->
            repository.insertFoodItem(
                FoodItem(mealLogId = mealId, name = input.name, weightGrams = input.weightGrams,
                    itemType = input.itemType, productId = input.productId,
                    caloriesPer100g = input.caloriesPer100g)
            )
        }
    }

    // ── Wellbeing ─────────────────────────────────────────────────────────────

    suspend fun getWellbeingEntryById(id: Long): WellbeingEntry? =
        repository.getWellbeingEntryById(id)

    fun insertWellbeingEntry(entry: WellbeingEntry) {
        viewModelScope.launch { repository.insertWellbeingEntry(entry) }
    }

    fun updateWellbeingEntry(entry: WellbeingEntry) {
        viewModelScope.launch { repository.updateWellbeingEntry(entry) }
    }

    // ── Allergy ───────────────────────────────────────────────────────────────

    suspend fun getAllergyEpisodeById(id: Long): AllergyEpisode? =
        repository.getEpisodeById(id)

    fun logAllergyPoint(severity: Int, timestamp: Long) {
        viewModelScope.launch {
            repository.insertAllergyEpisode(AllergyEpisode(startTime = timestamp, severity = severity))
        }
    }

    fun updateAllergyPoint(id: Long, severity: Int, timestamp: Long) {
        viewModelScope.launch {
            repository.updateAllergyEpisode(AllergyEpisode(id = id, startTime = timestamp, severity = severity))
        }
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return LogViewModel(repository) as T
        }
    }
}
