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
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.data.repository.FavouriteRepository
import com.example.urcast.data.repository.NodeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.example.urcast.data.remote.dto.CreateNodeRequest
import com.example.urcast.data.remote.dto.UpdateNodeRequest

data class NodesUiState(
    val nodes: List<NodeDto> = emptyList(),
    val readings: List<ReadingDto> = emptyList(),
    /** Node ids the signed-in user has favourited. Empty for guests. */
    val favouriteNodeIds: Set<Int> = emptySet(),
    val conditionsByNode: Map<Int, ConditionsResponseDto> = emptyMap(),
    val hourlyForecastsByNode: Map<Int, HourlyForecastResponseDto> = emptyMap(),
    val dailyForecastsByNode: Map<Int, DailyForecastResponseDto> = emptyMap(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val lastUpdated: Long? = null,
    val error: AppError? = null
) {
    val errorMessage: String? get() = error?.message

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
    private val repository: NodeRepository = NodeRepository(),
    private val favouriteRepository: FavouriteRepository = FavouriteRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        NodesUiState(isLoading = true)
    )

    val uiState = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    /** The node whose conditions/forecasts are currently being displayed, if any. */
    private var activeNodeId: Int? = null

    init {
        fetchData()
        loadFavourites()
        startAutoRefresh()
    }

    /**
     * Loads the signed-in user's favourites. Does nothing for guests, since
     * favourites are strictly per-user and require authentication.
     */
    fun loadFavourites() {
        val userId = TokenManager.currentUserId ?: run {
            _uiState.value = _uiState.value.copy(favouriteNodeIds = emptySet())
            return
        }

        viewModelScope.launch {
            try {
                val favouriteIds = favouriteRepository.getFavouriteNodeIds(userId)
                _uiState.value = _uiState.value.copy(favouriteNodeIds = favouriteIds)
            } catch (e: Exception) {
                // Favourites are non-critical enrichment; leave the star state as-is.
            }
        }
    }

    /**
     * Flips the favourite state of [nodeId] for the signed-in user.
     *
     * The UI updates immediately and is reverted if the request fails, so
     * tapping the star always feels instant. The result is reported through
     * [onResult]: `true` on success, `false` when the change could not be saved.
     */
    fun toggleFavourite(nodeId: Int, onResult: (Boolean) -> Unit = {}) {
        val userId = TokenManager.currentUserId ?: run {
            onResult(false)
            return
        }

        val currentlyFavourite = nodeId in _uiState.value.favouriteNodeIds
        val previousIds = _uiState.value.favouriteNodeIds

        _uiState.value = _uiState.value.copy(
            favouriteNodeIds = if (currentlyFavourite) {
                previousIds - nodeId
            } else {
                previousIds + nodeId
            }
        )

        viewModelScope.launch {
            try {
                if (currentlyFavourite) {
                    favouriteRepository.removeFavourite(userId, nodeId)
                } else {
                    favouriteRepository.addFavourite(userId, nodeId)
                }
                onResult(true)
            } catch (e: Exception) {
                // Roll back so the star reflects what is actually stored server-side.
                _uiState.value = _uiState.value.copy(favouriteNodeIds = previousIds)
                onResult(false)
            }
        }
    }

    /**
     * Re-fetches weather data on a fixed interval so the dashboard stays current
     * without the user having to do anything. Runs for the lifetime of the ViewModel.
     */
    private fun startAutoRefresh(intervalMs: Long = AUTO_REFRESH_INTERVAL_MS) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            while (isActive) {
                delay(intervalMs)
                refresh()
            }
        }
    }

    /**
     * Fetches nodes and readings in the background without clearing the screen.
     * Use [fetchData] for the initial load (which shows the full-screen loader).
     */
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
                    lastUpdated = System.currentTimeMillis(),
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

    /**
     * Refreshes everything currently on screen. This is used by periodic auto-refresh
     * and by pull-to-refresh. It keeps existing data visible while updating and
     * exposes progress through [NodesUiState.isRefreshing].
     */
    fun refresh() {
        if (_uiState.value.isRefreshing) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, error = null)

            try {
                val nodes = repository.getNodes()
                val readings = repository.getReadings()

                _uiState.value = _uiState.value.copy(
                    nodes = nodes,
                    readings = readings,
                    lastUpdated = System.currentTimeMillis(),
                    error = null
                )

                activeNodeId?.let { nodeId ->
                    loadConditions(nodeId)
                    loadForecasts(nodeId)
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = NetworkErrorMapper.map(e)
                )
            } finally {
                _uiState.value = _uiState.value.copy(isRefreshing = false)
            }
        }
    }

    fun loadConditions(nodeId: Int, hours: Int = 24) {
        activeNodeId = nodeId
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
        activeNodeId = nodeId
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

    override fun onCleared() {
        refreshJob?.cancel()
        super.onCleared()
    }

    companion object {
        /** How often the dashboard re-fetches weather data in the background. */
        const val AUTO_REFRESH_INTERVAL_MS = 60_000L
    }
}