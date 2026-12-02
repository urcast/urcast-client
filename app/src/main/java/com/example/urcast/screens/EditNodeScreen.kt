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
import com.example.urcast.data.remote.dto.NodeDto
import com.example.urcast.data.remote.dto.UpdateNodeRequest
import com.example.urcast.viewmodel.NodeViewModel

@Composable
fun EditNodeScreen(
    node: NodeDto,
    onNodeUpdated: (NodeDto) -> Unit,
    onCancel: () -> Unit,
    nodeViewModel: NodeViewModel = viewModel()
) {
    var nodeName by remember(node) { mutableStateOf(node.node_name) }
    var location by remember(node) { mutableStateOf(node.location_name ?: "") }
    var latitude by remember(node) { mutableStateOf(node.latitude?.toString() ?: "") }
    var longitude by remember(node) { mutableStateOf(node.longitude?.toString() ?: "") }
    var status by remember(node) { mutableStateOf(node.status) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val uiState by nodeViewModel.uiState.collectAsState()

    fun save() {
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

                nodeViewModel.updateNode(
                    nodeId = node.node_id,
                    request = UpdateNodeRequest(
                        node_name = nodeName,
                        latitude = lat,
                        longitude = lon,
                        location_name = location,
                        status = status.ifBlank { "Active" }
                    ),
                    onSuccess = { updated ->
                        onNodeUpdated(updated)
                    }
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
            text = "Edit Weather Node",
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

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Status",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            FilterChip(
                selected = status.equals("Active", ignoreCase = true),
                onClick = { status = "Active" },
                label = { Text("Active") },
                modifier = Modifier.weight(1f)
            )

            FilterChip(
                selected = status.equals("Inactive", ignoreCase = true),
                onClick = { status = "Inactive" },
                label = { Text("Inactive") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { save() },
            modifier = Modifier.fillMaxWidth(),
            enabled = !uiState.isLoading
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Text("Save Changes")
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
                onRetry = if (uiState.canRetry) {
                    { save() }
                } else {
                    null
                }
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
