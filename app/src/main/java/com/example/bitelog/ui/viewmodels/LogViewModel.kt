package com.example.bitelog.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.db.entities.*
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.data.repository.BiteLogRepository
import com.example.bitelog.utils.DateUtils
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FoodItemInput(
    val name: String,
    val weightGrams: Double?,
    val itemType: String,
    val productId: Long?,
    val caloriesPer100g: Double? = null
)

data class SaveEvent(val message: String, val undo: (() -> Unit)? = null)

class LogViewModel(private val repository: BiteLogRepository) : ViewModel() {

    private val _saveEvents = MutableSharedFlow<SaveEvent>(extraBufferCapacity = 1)
    val saveEvents: SharedFlow<SaveEvent> = _saveEvents.asSharedFlow()

    // Distinct by item names so "the same breakfast every day" shows up once.
    val recentMeals: StateFlow<List<MealLogWithItems>> = repository.getRecentMealLogsWithItems(30)
        .map { meals ->
            meals.filter { it.items.isNotEmpty() }
                .distinctBy { meal -> meal.items.map { it.foodItem.name.lowercase() }.sorted() }
                .take(5)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
        _saveEvents.tryEmit(SaveEvent("${DateUtils.mealLabel(timestamp)} saved") {
            viewModelScope.launch { repository.deleteMealLog(MealLog(id = mealId, timestamp = timestamp)) }
        })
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
        _saveEvents.tryEmit(SaveEvent("${DateUtils.mealLabel(timestamp)} updated"))
    }

    // ── Wellbeing ─────────────────────────────────────────────────────────────

    suspend fun getWellbeingEntryById(id: Long): WellbeingEntry? =
        repository.getWellbeingEntryById(id)

    fun insertWellbeingEntry(entry: WellbeingEntry) {
        viewModelScope.launch {
            val id = repository.insertWellbeingEntry(entry)
            _saveEvents.tryEmit(SaveEvent("Wellbeing saved") {
                viewModelScope.launch { repository.deleteWellbeingEntry(entry.copy(id = id)) }
            })
        }
    }

    fun updateWellbeingEntry(entry: WellbeingEntry) {
        viewModelScope.launch {
            repository.updateWellbeingEntry(entry)
            _saveEvents.tryEmit(SaveEvent("Wellbeing updated"))
        }
    }

    // ── Allergy ───────────────────────────────────────────────────────────────

    suspend fun getAllergyEpisodeById(id: Long): AllergyEpisode? =
        repository.getEpisodeById(id)

    fun logAllergyPoint(severity: Int, timestamp: Long) {
        viewModelScope.launch {
            val episode = AllergyEpisode(startTime = timestamp, severity = severity)
            val id = repository.insertAllergyEpisode(episode)
            val message = if (severity == 0) "All clear logged" else "Reaction logged"
            _saveEvents.tryEmit(SaveEvent(message) {
                viewModelScope.launch { repository.deleteAllergyEpisode(episode.copy(id = id)) }
            })
        }
    }

    fun updateAllergyPoint(id: Long, severity: Int, timestamp: Long) {
        viewModelScope.launch {
            repository.updateAllergyEpisode(AllergyEpisode(id = id, startTime = timestamp, severity = severity))
            _saveEvents.tryEmit(SaveEvent("Allergy entry updated"))
        }
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return LogViewModel(repository) as T
        }
    }
}
