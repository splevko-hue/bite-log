package com.example.bitelog.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.bitelog.data.repository.BiteLogRepository
import com.example.bitelog.utils.CsvExporter
import com.example.bitelog.utils.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ExportViewModel(private val repository: BiteLogRepository) : ViewModel() {

    private val _fromDate = MutableStateFlow(DateUtils.addDays(System.currentTimeMillis(), -30))
    val fromDate: StateFlow<Long> = _fromDate.asStateFlow()

    private val _toDate = MutableStateFlow(System.currentTimeMillis())
    val toDate: StateFlow<Long> = _toDate.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    fun setFromDate(millis: Long) {
        _fromDate.value = millis
    }

    fun setToDate(millis: Long) {
        _toDate.value = millis
    }

    fun exportData(context: Context) {
        viewModelScope.launch {
            _isExporting.value = true
            try {
                val startTime = DateUtils.startOfDay(_fromDate.value)
                val endTime = DateUtils.endOfDay(_toDate.value)
                val meals = repository.getMealLogsWithItemsInRange(startTime, endTime)
                val wellbeings = repository.getWellbeingEntriesInRange(startTime, endTime)
                val allergies = repository.getEpisodesInRange(startTime, endTime)
                CsvExporter.exportAndShare(context, meals, wellbeings, allergies)
            } finally {
                _isExporting.value = false
            }
        }
    }

    class Factory(private val repository: BiteLogRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return ExportViewModel(repository) as T
        }
    }
}
