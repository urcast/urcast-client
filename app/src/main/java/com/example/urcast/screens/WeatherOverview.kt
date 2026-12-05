
package com.example.urcast.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.urcast.components.conditionLabel
import com.example.urcast.components.getConditionIcon
import com.example.urcast.data.remote.dto.ConditionReadingDto
import com.example.urcast.data.remote.dto.DailyForecastResponseDto
import com.example.urcast.data.remote.dto.HourlyForecastResponseDto

private enum class OverviewTab(val label: String) {
    Hours("Forecast Hours"),
    Days("Forecast Days"),
    HoursHistory("History Hours"),
    DaysHistory("History Days")
}
@Composable
fun WeatherOverview(
    temperatureUnit: String,
    readings: List<ConditionReadingDto>,
    hourlyForecast: HourlyForecastResponseDto?,
    dailyForecast: DailyForecastResponseDto?,
    onPeriodSelected: (Int) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(OverviewTab.Hours) }

    LaunchedEffect(selectedTab) {
        onPeriodSelected(selectedTab.ordinal)
    }

    Column(modifier = Modifier.fillMaxWidth()) {

        Text(
            text = "Weather Overview",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        PrimaryTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            OverviewTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                Tab(
                    selected = selected,
                    onClick = { selectedTab = tab },
                    text = {
                        Text(
                            text = tab.label,
                            fontWeight = if (selected) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            }
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    (fadeIn(spring()) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = spring()
                    )) togetherWith fadeOut(spring())
                },
                label = "overviewTabContent"
            ) { tab ->
                when (tab) {
                    OverviewTab.Hours -> HourlyForecastRow(
                        items = hourlyForecast?.items.orEmpty(),
                        temperatureUnit = temperatureUnit
                    )

                    OverviewTab.Days -> DailyForecastRow(
                        items = dailyForecast?.items.orEmpty(),
                        temperatureUnit = temperatureUnit
                    )

                    OverviewTab.HoursHistory -> HourlyHistoryRow(
                        readings = readings,
                        temperatureUnit = temperatureUnit
                    )

                    OverviewTab.DaysHistory -> DailyHistoryRow(
                        readings = readings,
                        temperatureUnit = temperatureUnit
                    )
                }
            }
        }
    }
}

@Composable
internal fun ScrollableRow(
    empty: Boolean,
    emptyLabel: String,
    content: LazyListScope.() -> Unit
) {
    val listState = rememberLazyListState()

    if (empty) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyRow(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
internal fun ForecastCell(
    headline: String,
    condition: String?,
    isDay: Boolean?,
    primaryValue: String,
    secondaryValue: String?
) {
    Card(
        modifier = Modifier.width(84.dp),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(8.dp))

            Image(
                painter = painterResource(
                    id = getConditionIcon(condition, isDay)
                ),
                contentDescription = condition?.let {
                    "${conditionLabel(it)} weather icon"
                } ?: "Weather icon",
                modifier = Modifier.size(36.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = primaryValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            secondaryValue?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
