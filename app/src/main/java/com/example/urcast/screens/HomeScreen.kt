
package com.example.urcast.screens

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.urcast.WeatherNode
import com.example.urcast.data.remote.dto.ConditionsResponseDto
import com.example.urcast.data.remote.dto.DailyForecastResponseDto
import com.example.urcast.data.remote.dto.HourlyForecastResponseDto

@SuppressLint("UnusedContentLambdaTargetStateParameter")
@Composable
fun HomeScreen(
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
    ) {

        AnimatedContent(
            targetState = node.name,
            transitionSpec = {
                fadeIn(tween(300)) togetherWith fadeOut(tween(200))
            },
            label = "stationContentTransition"
        ) {
            WeatherDashboardScreen(
                node = node,
                nodes = nodes,
                onNodeSelected = onNodeSelected,
                temperatureUnit = temperatureUnit,
                conditions = conditions,
                hourlyForecast = hourlyForecast,
                dailyForecast = dailyForecast,
                favouriteNodeIds = favouriteNodeIds,
                currentUserId = currentUserId,
                onToggleFavourite = onToggleFavourite,
                requireSignInForFavourites = requireSignInForFavourites
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

    }
}
