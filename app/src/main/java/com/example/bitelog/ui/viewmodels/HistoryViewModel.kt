package com.example.bitelog.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.db.entities.AllergyEpisode
import com.example.bitelog.data.db.relations.MealLogWithItems
import com.example.bitelog.data.repository.BiteLogRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed class HistoryEntry {
    abstract val timestamp: Long

    data class MealEntry(val mealWithItems: MealLogWithItems) : HistoryEntry() {
        override val timestamp get() = mealWithItems.mealLog.timestamp
    }
    data class WellbeingEntry(val entry: com.example.bitelog.data.db.entities.WellbeingEntry) : HistoryEntry() {
        override val timestamp get() = entry.timestamp
    }
    data class AllergyEntry(val episode: AllergyEpisode) : HistoryEntry() {
        override val timestamp get() = episode.startTime
    }

    val key: String
        get() = when (this) {
            is MealEntry -> "meal_${mealWithItems.mealLog.id}"
            is WellbeingEntry -> "wellbeing_${entry.id}"
            is AllergyEntry -> "allergy_${episode.id}"
        }
}

class HistoryViewModel(private val repository: BiteLogRepository) : ViewModel() {

    // Newest first. null until the first load finishes, so screens don't flash an empty state.
    val historyEntries: StateFlow<List<HistoryEntry>?> = combine(
        repository.getAllMealLogsWithItems(),
        repository.getAllWellbeingEntries(),
        repository.getAllAllergyEpisodes()
    ) { meals, wellbeings, allergies ->
        (meals.map { HistoryEntry.MealEntry(it) } +
            wellbeings.map { HistoryEntry.WellbeingEntry(it) } +
            allergies.map { HistoryEntry.AllergyEntry(it) })
            .sortedByDescending { it.timestamp }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun delete(entry: HistoryEntry) {
        viewModelScope.launch {
            when (entry) {
                is HistoryEntry.MealEntry -> repository.deleteMealLog(entry.mealWithItems.mealLog)
                is HistoryEntry.WellbeingEntry -> repository.deleteWellbeingEntry(entry.entry)
                is HistoryEntry.AllergyEntry -> repository.deleteAllergyEpisode(entry.episode)
            }
        }
    }

    // Re-inserts with the original ids so list keys and edit links stay stable.
    fun restore(entry: HistoryEntry) {
        viewModelScope.launch {
            when (entry) {
                is HistoryEntry.MealEntry -> {
                    repository.insertMealLog(entry.mealWithItems.mealLog)
                    entry.mealWithItems.items.forEach { repository.insertFoodItem(it.foodItem) }
                }
                is HistoryEntry.WellbeingEntry -> repository.insertWellbeingEntry(entry.entry)
                is HistoryEntry.AllergyEntry -> repository.insertAllergyEpisode(entry.episode)
            }
        }
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return HistoryViewModel(repository) as T
        }
    }
}
