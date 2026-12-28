package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MeasureAnythingApp
import com.example.core.model.AreaUnit
import com.example.core.model.DeviceCapabilities
import com.example.core.model.LinearUnit
import com.example.core.model.ThemeMode
import com.example.data.local.MeasurementEntity
import com.example.data.repository.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as MeasureAnythingApp).container
    private val historyRepo = container.historyRepository
    private val prefsRepo = container.preferencesRepository
    private val capabilityManager = container.capabilityManager

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    private val _capabilities = MutableStateFlow(DeviceCapabilities())
    val capabilities: StateFlow<DeviceCapabilities> = _capabilities.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _typeFilter = MutableStateFlow<String?>(null)
    val typeFilter: StateFlow<String?> = _typeFilter.asStateFlow()

    val recentMeasurements: StateFlow<List<MeasurementEntity>> = historyRepo.allMeasurements.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val filteredHistory: StateFlow<List<MeasurementEntity>> =
        combine(_searchQuery, _typeFilter) { query, filter -> query to filter }
            .flatMapLatest { (query, filter) -> historyRepo.search(query, filter) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    init {
        refreshCapabilities()
    }

    fun refreshCapabilities(forceRefresh: Boolean = false) {
        viewModelScope.launch(Dispatchers.Default) {
            _capabilities.value = capabilityManager.checkCapabilities(forceRefresh = forceRefresh)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateTypeFilter(type: String?) {
        _typeFilter.value = type
    }

    fun observeMeasurementById(id: Long) = historyRepo.observeById(id)

    fun updateMeasurementMeta(id: Long, name: String, notes: String) {
        viewModelScope.launch {
            historyRepo.updateMeta(id, name, notes)
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            historyRepo.deleteById(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepo.deleteAll()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { prefsRepo.setOnboardingCompleted(true) }
    }

    fun setDefaultLinearUnit(unit: LinearUnit) {
        viewModelScope.launch { prefsRepo.setDefaultLinearUnit(unit) }
    }

    fun setDefaultAreaUnit(unit: AreaUnit) {
        viewModelScope.launch { prefsRepo.setDefaultAreaUnit(unit) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setShowConfidenceWarnings(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowConfidenceWarnings(enabled) }
    }

    fun setShowPlaneGrid(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowPlaneGrid(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticFeedback(enabled) }
    }
}
