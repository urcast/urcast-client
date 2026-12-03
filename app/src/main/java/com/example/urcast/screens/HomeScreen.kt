
package com.example.urcast.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.urcast.WeatherNode
import com.example.urcast.data.remote.dto.ConditionsResponseDto
import com.example.urcast.data.remote.dto.DailyForecastResponseDto
import com.example.urcast.data.remote.dto.HourlyForecastResponseDto

@Composable
fun HomeScreen(
    node: WeatherNode,
    nodes: List<WeatherNode>,
    onNodeSelected: (WeatherNode) -> Unit,
    temperatureUnit: String,
    conditions: ConditionsResponseDto?,
    hourlyForecast: HourlyForecastResponseDto?,
    dailyForecast: DailyForecastResponseDto?
) {
    var nodeMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        // Weather station selector
        Box {
            val containerColor by animateColorAsState(
                targetValue = if (nodeMenuExpanded) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                },
                animationSpec = tween(250),
                label = "stationSelectorColor"
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { nodeMenuExpanded = true },
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = containerColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            "SELECT WEATHER STATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            node.locationName?.takeIf { it.isNotBlank() } ?: node.name,
                            style = MaterialTheme.typography.titleMedium,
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

                    Icon(
                        Icons.Filled.ArrowDropDown,
                        contentDescription = "Select weather station",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            DropdownMenu(
                expanded = nodeMenuExpanded,
                onDismissRequest = {
                    nodeMenuExpanded = false
                }
            ) {
                nodes.forEach { availableNode ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    availableNode.locationName
                                        ?.takeIf { it.isNotBlank() }
                                        ?: availableNode.name
                                )
                                if (!availableNode.locationName.isNullOrBlank()) {
                                    Text(
                                        text = availableNode.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        onClick = {
                            onNodeSelected(availableNode)
                            nodeMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
            targetState = node.name,
            transitionSpec = {
                fadeIn(tween(300)) togetherWith fadeOut(tween(200))
            },
            label = "stationContentTransition"
        ) {
            WeatherDashboardScreen(
                node = node,
                temperatureUnit = temperatureUnit,
                conditions = conditions,
                hourlyForecast = hourlyForecast,
                dailyForecast = dailyForecast
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

    }
}
