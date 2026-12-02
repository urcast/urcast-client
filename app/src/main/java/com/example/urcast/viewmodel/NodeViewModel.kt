package com.example.urcast.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val errorMessage: String? = null
)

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
                errorMessage = null
            )

            try {
                val nodes = repository.getNodes()
                val readings = repository.getReadings()

                _uiState.value = _uiState.value.copy(
                    nodes = nodes,
                    readings = readings,
                    isLoading = false,
                    errorMessage = null
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Unable to load weather data"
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
            try {
                repository.createNode(request)

                fetchData()
                onSuccess()

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = e.message ?: "Unable to register node"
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
            try {
                val updatedNode = repository.updateNode(nodeId, request)
                fetchData()
                onSuccess(updatedNode)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = e.message ?: "Unable to update node"
                )
            }
        }
    }

    fun deleteNode(
        nodeId: Int,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.deleteNode(nodeId)
                fetchData()
                onSuccess()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = e.message ?: "Unable to delete node"
                )
            }
        }
    }
}