package com.example.urcast.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.urcast.data.remote.AppError
import com.example.urcast.data.remote.ErrorKind
import com.example.urcast.data.remote.NetworkErrorMapper
import com.example.urcast.data.remote.dto.ConditionsResponseDto
import com.example.urcast.data.remote.dto.DailyForecastResponseDto
import com.example.urcast.data.remote.dto.HourlyForecastResponseDto
import com.example.urcast.data.remote.dto.NodeDto
import com.example.urcast.data.remote.dto.ReadingDto
import com.example.urcast.data.repository.NodeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.urcast.data.remote.dto.CreateNodeRequest
import com.example.urcast.data.remote.dto.UpdateNodeRequest

data class NodesUiState(
    val nodes: List<NodeDto> = emptyList(),
    val readings: List<ReadingDto> = emptyList(),
    val conditionsByNode: Map<Int, ConditionsResponseDto> = emptyMap(),
    val hourlyForecastsByNode: Map<Int, HourlyForecastResponseDto> = emptyMap(),
    val dailyForecastsByNode: Map<Int, DailyForecastResponseDto> = emptyMap(),
    val isLoading: Boolean = false,
    val error: AppError? = null
) {
    val errorMessage: String? get() = error?.message

    val errorDetails: String? get() = error?.technicalDetails

    val canRetry: Boolean
        get() = error != null && error.kind in setOf(
            ErrorKind.NO_CONNECTION,
            ErrorKind.TIMEOUT,
            ErrorKind.SERVER_UNAVAILABLE,
            ErrorKind.SERVER_ERROR,
            ErrorKind.UNKNOWN
        )
}

class NodeViewModel(
    private val repository: NodeRepository = NodeRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NodesUiState(isLoading = true)
    )

    val uiState = _uiState.asStateFlow()

    init {
        fetchData()
    }

    fun fetchData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )

            try {
                val nodes = repository.getNodes()
                val readings = repository.getReadings()

                _uiState.value = _uiState.value.copy(
                    nodes = nodes,
                    readings = readings,
                    isLoading = false,
                    error = null
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = NetworkErrorMapper.map(e)
                )
            }
        }
    }

    fun loadConditions(nodeId: Int, hours: Int = 24) {
        viewModelScope.launch {
            try {
                val conditions = repository.getConditions(nodeId, hours)

                _uiState.value = _uiState.value.copy(
                    conditionsByNode = _uiState.value.conditionsByNode + (nodeId to conditions)
                )
            } catch (e: Exception) {
                // Keep showing node data; the conditions endpoint is optional enrichment.
            }
        }
    }

    fun loadForecasts(nodeId: Int, hours: Int = 7, days: Int = 7) {
        viewModelScope.launch {
            val hourly = runCatching {
                repository.getHourlyForecast(nodeId, hours)
            }.getOrNull()

            val daily = runCatching {
                repository.getDailyForecast(nodeId, days)
            }.getOrNull()

            if (hourly != null || daily != null) {
                _uiState.value = _uiState.value.copy(
                    hourlyForecastsByNode = hourly?.let {
                        _uiState.value.hourlyForecastsByNode + (nodeId to it)
                    } ?: _uiState.value.hourlyForecastsByNode,
                    dailyForecastsByNode = daily?.let {
                        _uiState.value.dailyForecastsByNode + (nodeId to it)
                    } ?: _uiState.value.dailyForecastsByNode
                )
            }
        }
    }

    fun registerNode(
        request: CreateNodeRequest,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                repository.createNode(request)

                fetchData()
                onSuccess()

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = NetworkErrorMapper.map(e)
                )
            }
        }
    }

    fun updateNode(
        nodeId: Int,
        request: UpdateNodeRequest,
        onSuccess: (NodeDto) -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                val updatedNode = repository.updateNode(nodeId, request)
                fetchData()
                onSuccess(updatedNode)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = NetworkErrorMapper.map(e)
                )
            }
        }
    }

    fun deleteNode(
        nodeId: Int,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                repository.deleteNode(nodeId)
                fetchData()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = NetworkErrorMapper.map(e)
                )
            }
        }
    }
}