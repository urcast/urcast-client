
package com.example.urcast.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.urcast.data.remote.dto.NodeDto

@Composable
fun NodeListScreen() {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        // Page heading
        Text("My Weather Nodes")
        Text("View and manage your registered weather nodes.")

        Spacer(modifier = Modifier.height(24.dp))

        // Node 1
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Weather Node 1")
                Text("Location: Unavailable")
                Text("Status: Unknown")
                Text("Last Updated: Unavailable")

                Spacer(modifier = Modifier.height(8.dp))

                Button(onClick = { }) {
                    Text("View Details")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Add a node
        Button(onClick = { }) {
            Text("Register New Node")
        }
    }
}

@Composable
fun RegisteredNodeDetailsScreen(
    node: NodeDto,
    onBack: () -> Unit,
    onEditNode: (() -> Unit)? = null,
    onDeleteNode: (() -> Unit)? = null,
    isOwner: Boolean = false
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("Back to Nodes")
        }

        Text(
            text = node.node_name,
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(20.dp))

        Text("NODE INFORMATION",
            style = MaterialTheme.typography.labelLarge
        )

        Spacer(Modifier.height(12.dp))

        Text("Node ID: ${node.node_id}")
        Text("Owner ID: ${node.user_id}")
        Text("Location: ${node.location_name ?: "Not provided"}")
        Text("Latitude: ${node.latitude ?: "Not provided"}")
        Text("Longitude: ${node.longitude ?: "Not provided"}")
        Text("Status: ${node.status}")
        Text("Installed: ${node.installed_at ?: "Unknown"}")
        Text("Last seen: ${node.last_seen ?: "Not recorded"}")

        if (isOwner) {
            Spacer(Modifier.height(20.dp))

            if (onEditNode != null) {
                Button(
                    onClick = onEditNode,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Edit Weather Node")
                }
            }

            if (onDeleteNode != null) {
                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Delete Weather Node")
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Sensor readings and hardware diagnostics will appear here " +
                    "when their API endpoints are connected."
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Weather Node") },
            text = { Text("Are you sure you want to delete '${node.node_name}'? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteNode?.invoke()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
