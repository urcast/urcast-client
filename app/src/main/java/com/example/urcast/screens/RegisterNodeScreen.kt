package com.example.urcast.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.urcast.components.ErrorBanner
import com.example.urcast.data.remote.dto.CreateNodeRequest
import com.example.urcast.viewmodel.NodeViewModel
@Composable
fun RegisterNodeScreen(
    onNodeRegistered: () -> Unit,
    onCancel: () -> Unit,
    nodeViewModel: NodeViewModel = viewModel()
){
    var nodeName by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val uiState by nodeViewModel.uiState.collectAsState()

    val isValidInput = nodeName.isNotBlank() &&
            location.isNotBlank() &&
            latitude.toDoubleOrNull() != null &&
            longitude.toDoubleOrNull() != null

    fun submit() {
        val lat = latitude.toDoubleOrNull()
        val lon = longitude.toDoubleOrNull()

        when {
            nodeName.isBlank() || location.isBlank() -> {
                errorMessage = "Please complete all fields."
            }
            lat == null || lon == null ||
                    lat !in -90.0..90.0 ||
                    lon !in -180.0..180.0 -> {
                errorMessage = "Please enter valid coordinates."
            }
            else -> {
                errorMessage = null

                nodeViewModel.registerNode(
                    CreateNodeRequest(
                        node_name = nodeName,
                        latitude = lat,
                        longitude = lon,
                        location_name = location
                    ),
                    onSuccess = onNodeRegistered
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Register New Node",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = nodeName,
            onValueChange = { nodeName = it },
            label = { Text("Node Name") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Location") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = latitude,
            onValueChange = { latitude = it },
            label = { Text("Latitude") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = longitude,
            onValueChange = { longitude = it },
            label = { Text("Longitude") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { submit() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isLoading
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Submit Registration")
            }
        }

        errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            ErrorBanner(message = it)
        }

        uiState.errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            ErrorBanner(
                message = it,
                onRetry = if (isValidInput) {
                    { submit() }
                } else {
                    null
                },
                retryLabel = "Try again"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel")
        }
    }
    }
}