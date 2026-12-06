package com.example.urcast.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.urcast.R
import com.example.urcast.WeatherNode
import com.example.urcast.NotificationNavigator
import com.example.urcast.NotificationNavRequest
import com.example.urcast.NotificationRouter
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.viewmodel.NodeViewModel
import com.example.urcast.components.ErrorBanner
import com.example.urcast.components.selectWeatherIcon
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MainLayout(
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    fontSize: String,
    onFontSizeChange: (String) -> Unit,
    highContrast: Boolean,
    onHighContrastChange: (Boolean) -> Unit,
    temperatureUnit: String,
    onTemperatureUnitChange: (String) -> Unit
) {
    var selectedScreen by remember { mutableStateOf("Home") }

    val context = LocalContext.current

    val nodeViewModel: NodeViewModel = viewModel()
    val uiState by nodeViewModel.uiState.collectAsState()

    // A tapped notification routes here. Notifications are about the user's own
    // nodes, so we switch to the Profile tab and ask it to open the target node.
    var notificationNav by remember { mutableStateOf<NotificationNavRequest?>(null) }

    LaunchedEffect(Unit) {
        NotificationNavigator.requests.collect { request ->
            selectedScreen = "Profile"
            notificationNav = request
        }
    }

    val nodes = remember(uiState.nodes, uiState.readings) {
        uiState.nodes.map { apiNode ->

            val nodeReadings = uiState.readings
                .filter { it.node_id == apiNode.node_id }
                .sortedBy { it.recorded_at }

            val latestReading = nodeReadings.lastOrNull()
            val previousReading = nodeReadings
                .getOrNull(nodeReadings.lastIndex - 1)

            val temperature = latestReading?.temperature
            val humidity = latestReading?.humidity
            val pressure = latestReading?.pressure
            val lightLevel = latestReading?.light_level

            val icon = selectWeatherIcon(
                temperature = temperature,
                humidity = humidity,
                pressure = pressure,
                previousPressure = previousReading?.pressure,
                lightLevel = lightLevel,
                previousLightLevel = previousReading?.light_level
            )

            WeatherNode(
                name = apiNode.node_name,
                temperature = temperature,
                humidity = humidity?.toInt(),
                pressure = pressure,
                lightLevel = lightLevel,
                lastRecorded = latestReading?.recorded_at ?: "No readings yet",
                iconFileName = icon,
                latitude = apiNode.latitude ?: 0.0,
                longitude = apiNode.longitude ?: 0.0,
                locationName = apiNode.location_name,
                nodeId = apiNode.node_id,
                userId = apiNode.user_id
            )
        }
    }


    var selectedNodeName by remember { mutableStateOf<String?>(null) }

    val selectedNode = nodes.firstOrNull {
        it.name == selectedNodeName
    } ?: nodes.firstOrNull()

    val selectedApiNode = uiState.nodes.firstOrNull {
        it.node_name == selectedNode?.name }

    val selectedConditions = selectedApiNode?.let {
        uiState.conditionsByNode[it.node_id]
    }
    val selectedHourlyForecast = selectedApiNode?.let {
        uiState.hourlyForecastsByNode[it.node_id]
    }
    val selectedDailyForecast = selectedApiNode?.let {
        uiState.dailyForecastsByNode[it.node_id]
    }

    LaunchedEffect(selectedApiNode?.node_id) {
        selectedApiNode?.node_id?.let {
            nodeViewModel.loadConditions(it)
            nodeViewModel.loadForecasts(it)
        }
    }

    var isLoggedIn by remember { mutableStateOf(TokenManager.currentEmail != null) }
    var activeUser by remember {
        mutableStateOf(TokenManager.currentEmail ?: "Guest User")
    }

    // Guests can see the star, but starring is a per-user action so they are
    // prompted to sign in instead.
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun onFavouriteToggle(target: WeatherNode) {
        if (!isLoggedIn || TokenManager.currentUserId == null) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = "Sign in to save favourites"
                )
            }
            return
        }

        nodeViewModel.toggleFavourite(target.nodeId) { saved ->
            if (!saved) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Couldn't update favourites. Please try again."
                    )
                }
            }
        }
    }

    // Hide the bottom navigation while the keyboard is open so it does not
    // cover form fields and buttons.
    val isKeyboardVisible = WindowInsets.isImeVisible

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                title = {
                    Image(
                        painter = painterResource(
                            id = if (isDarkTheme) {
                                R.drawable.urcast_logo_dark
                            } else {
                                R.drawable.urcast_logo_light
                            }
                        ),
                        contentDescription = "urcast logo",
                        modifier = Modifier.height(56.dp),
                        contentScale = ContentScale.Fit
                    )
                },
                actions = {
                    IconButton(onClick = { selectedScreen = "Settings" }) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !isKeyboardVisible,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                NavigationBarItem(
                    selected = selectedScreen == "Home",
                    onClick = { selectedScreen = "Home" },
                    icon = {
                        Icon(Icons.Filled.Home, contentDescription = "Home")
                    },
                    label = { Text("Home") }
                )

                NavigationBarItem(
                    selected = selectedScreen == "Map",
                    onClick = { selectedScreen = "Map" },
                    icon = {
                        Icon(Icons.Filled.Place, contentDescription = "Map")
                    },
                    label = { Text("Map") }
                )

                NavigationBarItem(
                    selected = selectedScreen == "Profile",
                    onClick = { selectedScreen = "Profile" },
                    icon = {
                        Icon(
                            Icons.Filled.AccountCircle,
                            contentDescription = "Profile"
                        )
                    },
                    label = { Text("Profile") }
                )
            }
            }
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = selectedScreen,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(
                        animationSpec = tween(280),
                        initialOffsetX = { it / 12 }
                    )) togetherWith (fadeOut(tween(160)) + slideOutHorizontally(
                        animationSpec = tween(220),
                        targetOffsetX = { -it / 12 }
                    ))
                },
                label = "screenTransition"
            ) { screen ->
                when (screen) {
                    "Home" -> {
                        val homeState = when {
                            uiState.isLoading -> "loading"
                            uiState.errorMessage != null -> "error"
                            selectedNode != null -> "content"
                            else -> "empty"
                        }

                        AnimatedContent(
                            targetState = homeState,
                            transitionSpec = {
                                fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                            },
                            label = "homeStateTransition"
                        ) { state ->
                            when (state) {
                                "loading" -> {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }

                                "error" -> {
                                    ErrorBanner(
                                        message = uiState.errorMessage.orEmpty(),
                                        onRetry = if (uiState.canRetry) {
                                            { nodeViewModel.fetchData() }
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }

                                "content" -> {
                                    PullToRefreshBox(
                                        isRefreshing = uiState.isRefreshing,
                                        onRefresh = { nodeViewModel.refresh() },
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        HomeScreen(
                                            node = selectedNode!!,
                                            nodes = nodes,
                                            onNodeSelected = {
                                                selectedNodeName = it.name
                                            },
                                            temperatureUnit = temperatureUnit,
                                            conditions = selectedConditions,
                                            hourlyForecast = selectedHourlyForecast,
                                            dailyForecast = selectedDailyForecast,
                                            favouriteNodeIds = uiState.favouriteNodeIds,
                                            currentUserId = TokenManager.currentUserId,
                                            onToggleFavourite = ::onFavouriteToggle,
                                            requireSignInForFavourites = true
                                        )
                                    }
                                }

                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No weather stations found.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "Map" -> MapScreen(
                        nodes = uiState.nodes,
                        readings = uiState.readings,
                        favouriteNodeIds = uiState.favouriteNodeIds,
                        currentUserId = TokenManager.currentUserId,
                        onToggleFavourite = { nodeId ->
                            if (!isLoggedIn || TokenManager.currentUserId == null) {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        message = "Sign in to save favourites"
                                    )
                                }
                            } else {
                                nodeViewModel.toggleFavourite(nodeId) { saved ->
                                    if (!saved) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                message = "Couldn't update favourites. Please try again."
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )

                    "Profile" -> ProfileScreen(
                        isLoggedIn = isLoggedIn,
                        username = activeUser,
                        temperatureUnit = temperatureUnit,
                        notificationNav = notificationNav,
                        onNotificationNavHandled = { notificationNav = null },
                        onLoginSuccess = { user ->
                            TokenManager.currentEmail = user
                            activeUser = user
                            isLoggedIn = true
                            // Register this device's token for the new session.
                            com.example.urcast.FcmTokenRegistrar.syncCurrentToken(
                                context
                            )
                            // Favourites are per-user, so reload now that we know who they are.
                            nodeViewModel.loadFavourites()
                        },
                        onLogout = {
                            isLoggedIn = false
                            activeUser = "Guest User"
                            TokenManager.clear()
                            com.example.urcast.FcmTokenRegistrar.clear(context)
                            nodeViewModel.loadFavourites()
                        }
                    )

                    "Settings" -> SettingsScreen(
                        isDarkTheme = isDarkTheme,
                        onThemeChange = onThemeChange,
                        fontSize = fontSize,
                        onFontSizeChange = onFontSizeChange,
                        highContrast = highContrast,
                        onHighContrastChange = onHighContrastChange,
                        temperatureUnit = temperatureUnit,
                        onTemperatureUnitChange = onTemperatureUnitChange
                    )
                }
            }
        }
    }
}