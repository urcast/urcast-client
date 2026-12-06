package com.example.urcast.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.urcast.components.ErrorBanner
import com.example.urcast.NotificationNavRequest
import com.example.urcast.NodeStatus
import com.example.urcast.data.remote.TokenManager
import com.example.urcast.data.remote.dto.NodeDto
import com.example.urcast.viewmodel.AuthViewModel
import com.example.urcast.viewmodel.ChangePasswordViewModel
import com.example.urcast.viewmodel.NodeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    isLoggedIn: Boolean,
    username: String,
    onLoginSuccess: (String) -> Unit,
    onLogout: () -> Unit,
    temperatureUnit: String,
    notificationNav: NotificationNavRequest? = null,
    onNotificationNavHandled: () -> Unit = {}
) {
    // Controls which screen is displayed
    var isRegisteringNode by remember { mutableStateOf(false) }
    var isRegisteringContributor by remember { mutableStateOf(false) }
    var isEditingNode by remember { mutableStateOf(false) }
    var isChangingPassword by remember { mutableStateOf(false) }

    // ViewModels
    val nodeViewModel: NodeViewModel = viewModel()
    val nodeState by nodeViewModel.uiState.collectAsState()

    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.uiState.collectAsState()

    val changePasswordViewModel: ChangePasswordViewModel = viewModel()
    val changePasswordState by changePasswordViewModel.uiState.collectAsState()

    // Selected node
    var selectedNode by remember {
        mutableStateOf<NodeDto?>(null)
    }

    // Open the node a tapped notification refers to. The payload carries no node
    // id, so: open the user's only node directly, otherwise land on the list.
    LaunchedEffect(notificationNav, nodeState.nodes, isLoggedIn) {
        val request = notificationNav ?: return@LaunchedEffect
        if (!isLoggedIn || nodeState.nodes.isEmpty()) return@LaunchedEffect

        val myNodes = TokenManager.currentUserId?.let { userId ->
            nodeState.nodes.filter { it.user_id == userId }
        } ?: nodeState.nodes

        if (myNodes.size == 1) {
            selectedNode = myNodes.first()
            onNotificationNavHandled()
        } else if (nodeState.nodes.isNotEmpty()) {
            // Multiple nodes: the user picks from the list; request consumed.
            onNotificationNavHandled()
        }
    }

    // Handle successful login
    LaunchedEffect(authState.isLoggedIn) {
        if (authState.isLoggedIn) {
            TokenManager.currentEmail?.let { onLoginSuccess(it) }
        }
    }

    // Handle successful contributor registration
    LaunchedEffect(authState.isRegistrationSuccessful) {
        if (authState.isRegistrationSuccessful) {
            isRegisteringContributor = false
            authViewModel.resetState()
        }
    }

    // If the session is gone, the token has already been cleared: send the user to login.
    LaunchedEffect(changePasswordState.sessionExpired) {
        if (changePasswordState.sessionExpired) {
            isChangingPassword = false
            changePasswordViewModel.resetState()
            authViewModel.resetState()
            onLogout()
        }
    }

    val profileScreenKey = when {
        !isLoggedIn && isRegisteringContributor -> "registerContributor"
        !isLoggedIn -> "login"
        isRegisteringNode -> "registerNode"
        isChangingPassword -> "changePassword"
        isEditingNode && selectedNode != null -> "editNode"
        selectedNode != null -> "nodeDetails"
        else -> "overview"
    }

    AnimatedContent(
        targetState = profileScreenKey,
        transitionSpec = {
            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
        },
        label = "profileScreenTransition"
    ) { screenKey ->

    when (screenKey) {
        "registerContributor" -> {

        RegisterContributorScreen(
            onRegister = { username, email, password ->
                authViewModel.register(username, email, password)
            },
            onBackToLogin = {
                isRegisteringContributor = false
                authViewModel.resetState()
            },
            isLoading = authState.isLoading,
            errorMessage = authState.errorMessage
        )

        }

        "login" -> {

        LoginScreen(
            onLogin = { email, password ->
                authViewModel.login(email, password)
            },
            onSignUp = {
                authViewModel.resetState()
                isRegisteringContributor = true
            },
            isLoading = authState.isLoading,
            errorMessage = authState.errorMessage
        )

        }

        "registerNode" -> {

        RegisterNodeScreen(
            onNodeRegistered = {
                isRegisteringNode = false
            },
            onCancel = {
                isRegisteringNode = false
            }
        )

        }

        "changePassword" -> {

        ChangePasswordScreen(
            onBack = {
                changePasswordViewModel.resetState()
                isChangingPassword = false
            },
            onSubmit = { current, new ->
                changePasswordViewModel.changePassword(current, new)
            },
            isLoading = changePasswordState.isLoading,
            isSuccess = changePasswordState.isSuccess,
            errorMessage = changePasswordState.errorMessage,
            errorField = changePasswordState.errorField
        )

        }

        "editNode" -> {

        val node = selectedNode

        if (node == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
        EditNodeScreen(
            node = node,
            onNodeUpdated = { updatedNode ->
                selectedNode = updatedNode
                isEditingNode = false
            },
            onCancel = {
                isEditingNode = false
            }
        )
        }

        }

        "nodeDetails" -> {

        val node = selectedNode

        if (node == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
        val isOwner = remember(node, TokenManager.currentUserId, isLoggedIn) {
            isLoggedIn && (TokenManager.currentUserId == null || TokenManager.currentUserId == node.user_id)
        }

        RegisteredNodeDetailsScreen(
            node = node,
            onBack = {
                selectedNode = null
            },
            onEditNode = {
                isEditingNode = true
            },
            onDeleteNode = {
                nodeViewModel.deleteNode(node.node_id) {
                    selectedNode = null
                }
            },
            isOwner = isOwner
        )
        }

        }

        else -> {

        PullToRefreshBox(
            isRefreshing = nodeState.isRefreshing,
            onRefresh = { nodeViewModel.refresh() },
            modifier = Modifier.fillMaxSize()
        ) {
            val myNodes = remember(nodeState.nodes, TokenManager.currentUserId) {
                if (TokenManager.currentUserId != null) {
                    nodeState.nodes.filter { it.user_id == TokenManager.currentUserId }
                } else {
                    nodeState.nodes
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

            // Account Header Card
            item {
            val isDark = MaterialTheme.colorScheme.background.red < 0.5f
            val accountCardColor = if (isDark) Color(0xFF1E2A2C) else Color(0xFFE6F1F0)
            val accountTextColor = if (isDark) Color(0xFFE3F1F0) else Color(0xFF16272B)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = accountCardColor,
                    contentColor = accountTextColor
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = username,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accountTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Contributor",
                            style = MaterialTheme.typography.bodySmall,
                            color = accountTextColor.copy(alpha = 0.75f)
                        )
                    }

                    IconButton(
                        onClick = {
                            authViewModel.resetState()
                            onLogout()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ExitToApp,
                            contentDescription = "Log out",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            }

            // Account actions
            item {
            OutlinedButton(
                onClick = {
                    changePasswordViewModel.resetState()
                    isChangingPassword = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Change Password")
            }
            }

            // User Registered Nodes Section
            item {
            Text(
                text = "MY WEATHER NODES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            }

            // Node List
            when {
                nodeState.isLoading -> {

                    item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    }
                }

                nodeState.errorMessage != null -> {

                    item {
                    ErrorBanner(
                        message = nodeState.errorMessage.orEmpty(),
                        onRetry = if (nodeState.canRetry) {
                            { nodeViewModel.fetchData() }
                        } else {
                            null
                        }
                    )
                    }
                }

                myNodes.isEmpty() -> {

                    item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = "No registered weather nodes found.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                    }
                }

                else -> {

                    items(myNodes, key = { it.node_id }) { node ->

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedNode = node
                                },
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cloud,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )

                                Spacer(Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {

                                    Text(
                                        text = node.node_name,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Text(
                                        text = node.location_name ?: "Location unavailable",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    Text(
                                        text = "Status: ${NodeStatus.from(node.status).label}",
                                        style = MaterialTheme.typography.bodySmall
                                    )

                                    Text(
                                        text = "Last seen: ${node.last_seen ?: "Not recorded"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }

                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "View node details",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp)
            )
            }

            item {
            Button(
                onClick = { isRegisteringNode = true }, // Navigates to RegisterNodeScreen
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Register New Weather Node")
            }
            }
            }
        }
        }
    }
    }
}

//TODO feedback after logout