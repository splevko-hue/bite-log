package com.example.bitelog.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.repository.BiteLogRepository
import com.example.bitelog.utils.InsightsCalculator
import com.example.bitelog.utils.InsightsResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*

class InsightsViewModel(repository: BiteLogRepository) : ViewModel() {

    private val _windowHours = MutableStateFlow(24)
    val windowHours: StateFlow<Int> = _windowHours.asStateFlow()

    // null while the first calculation is running, so the screen doesn't flash an empty state.
    val insights: StateFlow<InsightsResult?> = combine(
        repository.getAllMealLogsWithItems(),
        repository.getAllAllergyEpisodes(),
        repository.getAllWellbeingEntries(),
        _windowHours
    ) { meals, episodes, wellbeing, hours ->
        InsightsCalculator.calculate(meals, episodes, wellbeing, hours, System.currentTimeMillis())
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setWindowHours(hours: Int) {
        _windowHours.value = hours
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return InsightsViewModel(repository) as T
        }
    }
}
