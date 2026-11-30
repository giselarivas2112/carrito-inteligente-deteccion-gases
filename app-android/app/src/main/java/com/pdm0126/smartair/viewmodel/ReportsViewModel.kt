package com.pdm0126.smartair.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pdm0126.smartair.data.api.ApiService
import com.pdm0126.smartair.data.local.SessionManager
import com.pdm0126.smartair.data.repository.ReportRepository
import com.pdm0126.smartair.model.ReadingDto
import com.pdm0126.smartair.model.ReportDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = false,
    val reports: List<ReportDto> = emptyList(),
    val error: String? = null
)

data class DetailUiState(
    val isLoading: Boolean = false,
    val report: ReportDto? = null,
    val readings: List<ReadingDto> = emptyList(),
    val error: String? = null
)

class ReportsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReportRepository(ApiService(), SessionManager(application))

    private val _history = MutableStateFlow(HistoryUiState())
    val history: StateFlow<HistoryUiState> = _history.asStateFlow()

    private val _detail = MutableStateFlow(DetailUiState())
    val detail: StateFlow<DetailUiState> = _detail.asStateFlow()

    suspend fun refreshReports() {
        _history.update { it.copy(isLoading = true, error = null) }
        repository.getReports()
            .onSuccess { list -> _history.value = HistoryUiState(reports = list) }
            .onFailure { e ->
                _history.update { it.copy(isLoading = false, error = e.message) }
            }
    }

    fun loadReports() {
        viewModelScope.launch { refreshReports() }
    }

    suspend fun refreshReport(reportId: String) {
        _detail.update { it.copy(isLoading = true, error = null) }
        repository.getReport(reportId)
            .onSuccess { res ->
                _detail.value = DetailUiState(report = res.report, readings = res.readings)
            }
            .onFailure { e ->
                _detail.update { it.copy(isLoading = false, error = e.message) }
            }
    }

    fun loadReport(reportId: String) {
        viewModelScope.launch { refreshReport(reportId) }
    }
}
