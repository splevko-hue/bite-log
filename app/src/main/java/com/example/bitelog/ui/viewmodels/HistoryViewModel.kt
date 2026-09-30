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
    data class MealEntry(val mealWithItems: MealLogWithItems) : HistoryEntry()
    data class WellbeingEntry(val entry: com.example.bitelog.data.db.entities.WellbeingEntry) : HistoryEntry()
    data class AllergyEntry(val episode: AllergyEpisode) : HistoryEntry()
}

class HistoryViewModel(private val repository: BiteLogRepository) : ViewModel() {

    val historyEntries: StateFlow<List<HistoryEntry>> = combine(
        repository.getAllMealLogsWithItems(),
        repository.getAllWellbeingEntries(),
        repository.getAllAllergyEpisodes()
    ) { meals, wellbeings, allergies ->
        val entries = mutableListOf<HistoryEntry>()
        entries.addAll(meals.map { HistoryEntry.MealEntry(it) })
        entries.addAll(wellbeings.map { HistoryEntry.WellbeingEntry(it) })
        entries.addAll(allergies.map { HistoryEntry.AllergyEntry(it) })
        entries.sortedBy { entry ->
            when (entry) {
                is HistoryEntry.MealEntry -> entry.mealWithItems.mealLog.timestamp
                is HistoryEntry.WellbeingEntry -> entry.entry.timestamp
                is HistoryEntry.AllergyEntry -> entry.episode.startTime
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
