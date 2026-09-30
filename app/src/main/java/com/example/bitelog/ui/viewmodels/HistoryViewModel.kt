package com.example.bitelog.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.db.entities.AllergyEpisode
import com.example.bitelog.data.db.entities.MealLog
import com.example.bitelog.data.db.entities.WellbeingEntry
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

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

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

    fun deleteMealLog(mealLog: MealLog) {
        viewModelScope.launch {
            repository.deleteMealLog(mealLog)
            _snackbarMessage.value = "Meal deleted"
        }
    }

    fun undoDeleteMealLog(mealWithItems: MealLogWithItems) {
        viewModelScope.launch {
            val newId = repository.insertMealLog(mealWithItems.mealLog.copy(id = 0))
            mealWithItems.items.forEach { itemWithProduct ->
                repository.insertFoodItem(itemWithProduct.foodItem.copy(id = 0, mealLogId = newId))
            }
        }
    }

    fun deleteWellbeingEntry(entry: WellbeingEntry) {
        viewModelScope.launch {
            repository.deleteWellbeingEntry(entry)
            _snackbarMessage.value = "Wellbeing entry deleted"
        }
    }

    fun undoDeleteWellbeingEntry(entry: WellbeingEntry) {
        viewModelScope.launch {
            repository.insertWellbeingEntry(entry.copy(id = 0))
        }
    }

    fun deleteAllergyEpisode(episode: AllergyEpisode) {
        viewModelScope.launch {
            repository.deleteAllergyEpisode(episode)
            _snackbarMessage.value = "Allergy episode deleted"
        }
    }

    fun undoDeleteAllergyEpisode(episode: AllergyEpisode) {
        viewModelScope.launch {
            repository.insertAllergyEpisode(episode.copy(id = 0))
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return HistoryViewModel(repository) as T
        }
    }
}
