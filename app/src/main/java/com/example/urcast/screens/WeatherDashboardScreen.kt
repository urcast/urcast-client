package com.example.urcast.screens

import com.example.urcast.components.ReadingTile
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.example.urcast.WeatherNode
import com.example.urcast.components.conditionLabel
import com.example.urcast.components.formatLastRecorded
import com.example.urcast.components.getConditionIcon
import com.example.urcast.components.getWeatherIcon
import com.example.urcast.components.FavouriteStarButton
import com.example.urcast.data.remote.dto.ConditionsResponseDto
import com.example.urcast.data.remote.dto.DailyForecastResponseDto
import com.example.urcast.data.remote.dto.HourlyForecastResponseDto

private data class DisplayedMetric(
    val value: Double?,
    val fromForecast: Boolean
)

/** Warm amber used for a filled favourite star in every theme. */
private val FavouriteActiveTint = Color(0xFFFFC107)

@Composable
private fun DiscrepancyRow(label: String, nodeValue: String?, apiValue: String?) {
    if (nodeValue == null && apiValue == null) return

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "${nodeValue ?: "—"} → ${apiValue ?: "—"}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeatherStationDropdown(
    expanded: Boolean,
    anchorBounds: Rect?,
    nodes: List<WeatherNode>,
    selectedNode: WeatherNode,
    onNodeSelected: (WeatherNode) -> Unit,
    onDismiss: () -> Unit,
    favouriteNodeIds: Set<Int>,
    currentUserId: Int?,
    onToggleFavourite: (WeatherNode) -> Unit
) {
    if (anchorBounds == null) return

    val density = LocalDensity.current

    val visibleState = remember { MutableTransitionState(false) }
    visibleState.targetState = expanded

    if (!visibleState.currentState && !visibleState.targetState) return

    Popup(
        popupPositionProvider = remember(density) {
            object : PopupPositionProvider {
                override fun calculatePosition(
                    anchorBounds: IntRect,
                    windowSize: IntSize,
                    layoutDirection: LayoutDirection,
                    popupContentSize: IntSize
                ): IntOffset {
                    val gap = with(density) { 0.dp.roundToPx() }
                    return IntOffset(
                        x = anchorBounds.left,
                        y = anchorBounds.bottom + gap
                    )
                }
            }
        },
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        ),
        onDismissRequest = onDismiss
    ) {
        val measuredWidth = with(density) { anchorBounds.width.toDp() }
        AnimatedVisibility(
            visibleState = visibleState,
            modifier = Modifier.width(measuredWidth).widthIn(max = 480.dp),
            enter = fadeIn(
                animationSpec = tween(
                    durationMillis = 300,
                    easing = LinearOutSlowInEasing
                )
            ) +
                expandVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Top,
                    clip = true
                ) +
                slideInVertically(
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                    initialOffsetY = { -it }
                ),
            exit = fadeOut(
                animationSpec = tween(220, easing = LinearOutSlowInEasing)
            ) +
                shrinkVertically(
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Top,
                    clip = true
                ) +
                slideOutVertically(
                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                    targetOffsetY = { -it }
                )
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                val sections = remember(nodes, favouriteNodeIds, currentUserId) {
                    groupNodesForPicker(nodes, favouriteNodeIds, currentUserId)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(8.dp)
                ) {
                    // Sections are rendered in order (Favourites, My Nodes, Other)
                    // with a divider only between two non-empty sections.
                    sections.forEachIndexed { index, section ->
                        if (index > 0) {
                            item(key = "divider_${section.title}") {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }

                        item(key = "section_${section.title}") {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 12.dp,
                                    top = 8.dp,
                                    bottom = 4.dp
                                )
                            )
                        }

                        items(
                            items = section.nodes,
                            key = { it.nodeId }
                        ) { availableNode ->
                            WeatherStationRow(
                                node = availableNode,
                                isSelected = availableNode.name == selectedNode.name,
                                isFavourite = availableNode.nodeId in favouriteNodeIds,
                                onSelect = { onNodeSelected(availableNode) },
                                onToggleFavourite = { onToggleFavourite(availableNode) }
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherStationRow(
    node: WeatherNode,
    isSelected: Boolean,
    isFavourite: Boolean,
    onSelect: () -> Unit,
    onToggleFavourite: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onSelect),
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.locationName
                        ?.takeIf { it.isNotBlank() }
                        ?: node.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (!node.locationName.isNullOrBlank()) {
                    Text(
                        text = node.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FavouriteStarButton(
                isFavourite = isFavourite,
                onToggle = onToggleFavourite,
                size = 18.dp,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Icon(
                imageVector = if (isSelected) {
                    Icons.Filled.Check
                } else {
                    Icons.Filled.ChevronRight
                },
                contentDescription = null,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

/** A titled group of weather stations inside the station picker. */
private data class WeatherStationSection(
    val title: String,
    val nodes: List<WeatherNode>
)

/**
 * Splits [nodes] into the sections shown by the station picker:
 *
 *  1. Favourites - nodes the signed-in user has starred.
 *  2. My Nodes   - nodes the user contributes, excluding already-listed favourites.
 *  3. Other      - everything left over.
 *
 * A node the user both owns and favourites appears once, under Favourites.
 * Empty sections are dropped so no stray dividers are rendered.
 */
private fun groupNodesForPicker(
    nodes: List<WeatherNode>,
    favouriteNodeIds: Set<Int>,
    currentUserId: Int?
): List<WeatherStationSection> {
    val favourites = nodes.filter { it.nodeId in favouriteNodeIds }
    val favouritesIds = favourites.map { it.nodeId }.toSet()

    val remaining = nodes.filter { it.nodeId !in favouritesIds }

    val myNodes = if (currentUserId != null) {
        remaining.filter { it.userId == currentUserId }
    } else {
        emptyList()
    }
    val myNodeIds = myNodes.map { it.nodeId }.toSet()

    val otherNodes = remaining.filter { it.nodeId !in myNodeIds }

    return listOf(
        WeatherStationSection("Favourites", favourites),
        WeatherStationSection("My Nodes", myNodes),
        WeatherStationSection("Other", otherNodes)
    ).filter { it.nodes.isNotEmpty() }
}

@Composable
fun WeatherDashboardScreen(
    node: WeatherNode,
    nodes: List<WeatherNode>,
    onNodeSelected: (WeatherNode) -> Unit,
    temperatureUnit: String,
    conditions: ConditionsResponseDto?,
    hourlyForecast: HourlyForecastResponseDto?,
    dailyForecast: DailyForecastResponseDto?,
    favouriteNodeIds: Set<Int> = emptySet(),
    currentUserId: Int? = null,
    onToggleFavourite: (WeatherNode) -> Unit = {},
    requireSignInForFavourites: Boolean = false
) {
    val latest = conditions?.readings?.firstOrNull()
    val api = latest?.api
    val apiFilled = latest?.api_filled.orEmpty()

    var nodeMenuExpanded by remember { mutableStateOf(false) }

    // The nearest upcoming hourly forecast, used when the node has no readings.
    val forecastFallback = hourlyForecast?.items?.firstOrNull()

    fun resolveMetric(
        field: String,
        rawNodeValue: String?,
        forecastValue: String?,
        fallback: Double?
    ): DisplayedMetric {
        val nodeValue = rawNodeValue?.toDoubleOrNull()

        if (nodeValue != null) {
            return DisplayedMetric(nodeValue, false)
        }

        // Prefer the API value attached to the reading, then the hourly forecast.
        val filledValue = if (apiFilled.contains(field)) {
            when (field) {
                "temperature" -> api?.temperature
                "humidity" -> api?.humidity
                "pressure" -> api?.pressure
                else -> null
            }?.toDoubleOrNull()
        } else {
            null
        }

        if (filledValue != null) {
            return DisplayedMetric(filledValue, true)
        }

        val forecastNumber = forecastValue?.toDoubleOrNull()
        if (forecastNumber != null) {
            return DisplayedMetric(forecastNumber, true)
        }

        return DisplayedMetric(fallback, false)
    }

    val temperature = resolveMetric(
        "temperature",
        latest?.node?.temperature,
        forecastFallback?.temperature,
        node.temperature
    )
    val humidity = resolveMetric(
        "humidity",
        latest?.node?.humidity,
        forecastFallback?.humidity,
        node.humidity?.toDouble()
    )
    val pressure = resolveMetric(
        "pressure",
        latest?.node?.pressure,
        forecastFallback?.pressure,
        node.pressure
    )
    val lightLevel = resolveMetric(
        "light_level",
        latest?.node?.light_level,
        null,
        node.lightLevel
    )

    val displayedTemperature = temperature.value?.let {
        if (temperatureUnit == "°F") {
            (it * 9 / 5) + 32
        } else {
            it
        }
    }

    val temperatureText = displayedTemperature
        ?.let { "%.0f%s".format(it, temperatureUnit) }
        ?: "--"

    val humidityText = humidity.value
        ?.let { "${it.toInt()}%" }
        ?: "--"

    val pressureText = pressure.value
        ?.let { "${it.toInt()} hPa" }
        ?: "--"

    val lightLevelText = lightLevel.value
        ?.let { "${it.toInt()} lux" }
        ?: "--"

    val isDay = api?.is_day
        ?: forecastFallback?.is_day
        ?: lightLevel.value?.let { it >= 100.0 }
        ?: true

    val displayedCondition = latest?.condition
        ?: forecastFallback?.condition

    val conditionIcon = if (displayedCondition != null) {
        getConditionIcon(displayedCondition, isDay)
    } else {
        getWeatherIcon(node.iconFileName)
    }

    // True when the current reading actually came from the physical node.
    val hasNodeReading = listOfNotNull(
        latest?.node?.temperature,
        latest?.node?.humidity,
        latest?.node?.pressure,
        latest?.node?.light_level
    ).any { it.toDoubleOrNull() != null }

    // The headline data is not from the node when we have no node reading,
    // or the shown temperature was filled in from the weather API.
    val showingForecastData = !hasNodeReading || temperature.fromForecast

    // Drives a gentle entrance animation for the lower sections.
    var sectionsVisible by remember(node.name) { mutableStateOf(false) }
    LaunchedEffect(node.name) {
        sectionsVisible = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // Main weather card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                val contentColor = MaterialTheme.colorScheme.onPrimaryContainer

                var headerBounds by remember { mutableStateOf<Rect?>(null) }
                var lastDismissAt by remember { mutableLongStateOf(0L) }

                // Location header — tap to switch weather station.
                Box {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = contentColor.copy(alpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .onGloballyPositioned { coordinates ->
                                    headerBounds = coordinates.boundsInWindow()
                                }
                                .clickable {
                                    val now = System.currentTimeMillis()
                                    val recentlyDismissed = now - lastDismissAt < 250L
                                    nodeMenuExpanded = !nodeMenuExpanded && !recentlyDismissed
                                }
                                .padding(
                                    start = 16.dp,
                                    top = 4.dp,
                                    end = 16.dp,
                                    bottom = 16.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Place,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(30.dp)
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = node.locationName?.takeIf { it.isNotBlank() }
                                            ?: node.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = contentColor,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )

                                // Favourite star sits beside the node name. The
                                // IconButton consumes the tap so the station
                                // picker does not open when starring.
                                FavouriteStarButton(
                                    isFavourite = node.nodeId in favouriteNodeIds,
                                    onToggle = { onToggleFavourite(node) },
                                    enabled = !requireSignInForFavourites ||
                                            currentUserId != null,
                                    tint = contentColor.copy(alpha = 0.8f),
                                    activeTint = FavouriteActiveTint
                                )
                            }

                                if (!node.locationName.isNullOrBlank()) {
                                    Text(
                                        text = node.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = contentColor.copy(alpha = 0.85f)
                                    )
                                }

                                if (node.latitude != 0.0 || node.longitude != 0.0) {
                                    Text(
                                        text = "%.4f, %.4f".format(
                                            node.latitude,
                                            node.longitude
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = contentColor.copy(alpha = 0.7f)
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = "Select weather station",
                                tint = contentColor,
                                modifier = Modifier.rotate(
                                    if (nodeMenuExpanded) 180f else 0f
                                )
                            )
                        }
                    }

                    WeatherStationDropdown(
                        expanded = nodeMenuExpanded,
                        anchorBounds = headerBounds,
                        nodes = nodes,
                        selectedNode = node,
                        onNodeSelected = {
                            onNodeSelected(it)
                            nodeMenuExpanded = false
                        },
                        onDismiss = {
                            lastDismissAt = System.currentTimeMillis()
                            nodeMenuExpanded = false
                        },
                        favouriteNodeIds = favouriteNodeIds,
                        currentUserId = currentUserId,
                        onToggleFavourite = onToggleFavourite
                    )
                }

                if (showingForecastData) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(
                                horizontal = 10.dp,
                                vertical = 6.dp
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cloud,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = if (hasNodeReading) {
                                    "Partly forecast — some values not from this node"
                                } else {
                                    "Forecast data — not from this node"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Icon sits in a tonal container so it stands out against the card.
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                        modifier = Modifier.size(128.dp)
                    ) {
                        Image(
                            painter = painterResource(id = conditionIcon),
                            contentDescription = if (displayedCondition != null) {
                                "${conditionLabel(displayedCondition)} weather icon"
                            } else {
                                "${node.iconFileName} weather icon"
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    Column {
                        val conditionText = displayedCondition?.let { conditionLabel(it) }
                            ?.takeIf { it.isNotBlank() && it != "Unknown" }

                        if (conditionText != null) {
                            Text(
                                text = conditionText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = contentColor
                            )

                            Spacer(modifier = Modifier.height(2.dp))
                        }

                        Text(
                            text = temperatureText,
                            fontSize = 52.sp,
                            lineHeight = 56.sp,
                            fontWeight = FontWeight.Bold,
                            color = contentColor
                        )

                        Text(
                            text = if (temperature.fromForecast) {
                                "Forecast temperature"
                            } else {
                                "Current temperature"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.7f)
                        )
                    }
                }

                val nodeCondition = latest?.node_condition
                val apiCondition = latest?.api_condition

                if (nodeCondition != null && apiCondition != null) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Sensor: ${conditionLabel(nodeCondition)} · " +
                                "Forecast: ${conditionLabel(apiCondition)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.85f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                HorizontalDivider(
                    color = contentColor.copy(alpha = 0.2f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = contentColor
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = if (hasNodeReading) {
                            "Updated ${formatLastRecorded(node.lastRecorded)}"
                        } else {
                            "No node readings — showing forecast"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor
                    )
                }
            }
        }

        if (latest?.matches == false) {
            Spacer(modifier = Modifier.height(12.dp))

            var showDiscrepancyDialog by remember { mutableStateOf(false) }

            val differences = latest.differences.orEmpty()
            val notes = latest.notes.orEmpty()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDiscrepancyDialog = true },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )

                    Text(
                        text = "Sensor and forecast disagree",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "View discrepancies",
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            if (showDiscrepancyDialog) {
                AlertDialog(
                    onDismissRequest = { showDiscrepancyDialog = false },
                    confirmButton = {
                        TextButton(onClick = { showDiscrepancyDialog = false }) {
                            Text("Close")
                        }
                    },
                    title = {
                        Text(
                            text = "Sensor and forecast disagree",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val node = latest.node
                            val api = latest.api

                            DiscrepancyRow("Condition", latest.node_condition, latest.api_condition)
                            DiscrepancyRow("Temperature", node?.temperature, api?.temperature)
                            DiscrepancyRow("Humidity", node?.humidity, api?.humidity)
                            DiscrepancyRow("Pressure", node?.pressure, api?.pressure)

                            differences.forEach { difference ->
                                Text(
                                    text = difference,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            notes.forEach { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        WeatherOverview(
            temperatureUnit = temperatureUnit,
            readings = conditions?.readings.orEmpty(),
            hourlyForecast = hourlyForecast,
            dailyForecast = dailyForecast
        )

        Spacer(modifier = Modifier.height(20.dp))

        AnimatedVisibility(
            visible = sectionsVisible,
            enter = fadeIn(tween(400)) + slideInVertically(
                animationSpec = tween(400),
                initialOffsetY = { it / 6 }
            )
        ) {
            Column {
                Text(
                    text = "Current readings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (conditions != null && conditions.readings.isEmpty()) {
                    Text(
                        text = "No recent data for this node.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReadingTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Thermostat,
                        label = "Temperature",
                        value = temperatureText,
                        lightContainerColor = Color(0xFFFFEBEE),
                        darkContainerColor = Color(0xFF2C1E1A),
                        iconTint = Color(0xFFE53935),
                        isForecast = temperature.fromForecast
                    )

                    ReadingTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.WaterDrop,
                        label = "Humidity",
                        value = humidityText,
                        lightContainerColor = Color(0xFFE3F2FD),
                        darkContainerColor = Color(0xFF1A2332),
                        iconTint = Color(0xFF1E88E5),
                        isForecast = humidity.fromForecast
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReadingTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Speed,
                        label = "Pressure",
                        value = pressureText,
                        lightContainerColor = Color(0xFFF3E5F5),
                        darkContainerColor = Color(0xFF221A30),
                        iconTint = Color(0xFF8E24AA),
                        isForecast = pressure.fromForecast
                    )

                    ReadingTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.WbSunny,
                        label = "Light level",
                        value = lightLevelText,
                        lightContainerColor = Color(0xFFFFFDE7),
                        darkContainerColor = Color(0xFF2E2A1A),
                        iconTint = Color(0xFFFBC02D)
                    )
                }

                if (api != null) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Forecast conditions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Cloud cover: ${api.cloud_cover ?: "--"}%")
                            Text("Precipitation: ${api.precipitation ?: "--"} mm")
                            Text("Wind speed: ${api.wind_speed ?: "--"} km/h")
                            api.is_day?.let {
                                Text(if (it) "Daytime" else "Night-time")
                            }
                        }
                    }
                }
            }
        }
    }
}
