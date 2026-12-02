package com.example.urcast.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.urcast.components.ErrorBanner

/**
 * Lets a signed-in user change their own password.
 *
 * The current/new/confirm values live only in local composable state and are never
 * stored, logged, or persisted. Confirm is client-side only and never sent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChangePasswordScreen(
    onBack: () -> Unit,
    onSubmit: (currentPassword: String, newPassword: String) -> Unit,
    isLoading: Boolean = false,
    isSuccess: Boolean = false,
    errorMessage: String? = null,
    errorField: com.example.urcast.viewmodel.ChangePasswordField =
        com.example.urcast.viewmodel.ChangePasswordField.NONE
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var currentVisible by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var validationField by remember {
        mutableStateOf(com.example.urcast.viewmodel.ChangePasswordField.NONE)
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // Clear all password text and show a confirmation when the change succeeds.
    LaunchedEffect(isSuccess) {
        if (isSuccess) {
            currentPassword = ""
            newPassword = ""
            confirmPassword = ""
            validationError = null
            validationField = com.example.urcast.viewmodel.ChangePasswordField.NONE
            snackbarHostState.showSnackbar("Password changed")
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                text = "Change Password",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(Modifier.height(8.dp))

            Text("Enter your current password, then choose a new one.")

            Spacer(Modifier.height(24.dp))

            PasswordField(
                value = currentPassword,
                onValueChange = {
                    currentPassword = it
                    validationError = null
                    validationField = com.example.urcast.viewmodel.ChangePasswordField.NONE
                },
                label = "Current password",
                visible = currentVisible,
                onToggleVisibility = { currentVisible = !currentVisible },
                enabled = !isLoading,
                isError = validationField ==
                    com.example.urcast.viewmodel.ChangePasswordField.CURRENT ||
                    errorField == com.example.urcast.viewmodel.ChangePasswordField.CURRENT,
                supportingText = if (
                    validationField == com.example.urcast.viewmodel.ChangePasswordField.CURRENT
                ) validationError else if (
                    errorField == com.example.urcast.viewmodel.ChangePasswordField.CURRENT
                ) errorMessage else null
            )

            Spacer(Modifier.height(12.dp))

            PasswordField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    validationError = null
                    validationField = com.example.urcast.viewmodel.ChangePasswordField.NONE
                },
                label = "New password",
                visible = newVisible,
                onToggleVisibility = { newVisible = !newVisible },
                enabled = !isLoading,
                isError = validationField ==
                    com.example.urcast.viewmodel.ChangePasswordField.NEW ||
                    errorField == com.example.urcast.viewmodel.ChangePasswordField.NEW,
                supportingText = if (
                    validationField == com.example.urcast.viewmodel.ChangePasswordField.NEW
                ) validationError else if (
                    errorField == com.example.urcast.viewmodel.ChangePasswordField.NEW
                ) errorMessage else null
            )

            Spacer(Modifier.height(12.dp))

            PasswordField(
                value = confirmPassword,
                onValueChange = {
                    confirmPassword = it
                    validationError = null
                    validationField = com.example.urcast.viewmodel.ChangePasswordField.NONE
                },
                label = "Confirm new password",
                visible = confirmVisible,
                onToggleVisibility = { confirmVisible = !confirmVisible },
                enabled = !isLoading,
                isError = validationField ==
                    com.example.urcast.viewmodel.ChangePasswordField.NONE &&
                    validationError != null,
                supportingText = if (
                    validationField == com.example.urcast.viewmodel.ChangePasswordField.NONE
                ) validationError else null
            )

            val generalError = errorMessage?.takeIf {
                errorField == com.example.urcast.viewmodel.ChangePasswordField.NONE &&
                    validationError == null
            }

            generalError?.let {
                Spacer(Modifier.height(12.dp))
                ErrorBanner(message = it)
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    val fieldError: Pair<String, com.example.urcast.viewmodel.ChangePasswordField>? =
                        when {
                            currentPassword.isEmpty() ->
                                "Please enter your current password" to
                                    com.example.urcast.viewmodel.ChangePasswordField.CURRENT
                            newPassword.length < 8 ->
                                "New password must be at least 8 characters" to
                                    com.example.urcast.viewmodel.ChangePasswordField.NEW
                            newPassword == currentPassword ->
                                "New password must be different from the current password" to
                                    com.example.urcast.viewmodel.ChangePasswordField.NEW
                            newPassword != confirmPassword ->
                                "Passwords do not match" to
                                    com.example.urcast.viewmodel.ChangePasswordField.NONE
                            else -> null
                        }

                    validationError = fieldError?.first
                    validationField = fieldError?.second
                        ?: com.example.urcast.viewmodel.ChangePasswordField.NONE

                    if (fieldError == null) {
                        onSubmit(currentPassword, newPassword)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Change Password")
                }
            }

            Spacer(Modifier.height(12.dp))

            TextButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                Text("Cancel")
            }
        }
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    visible: Boolean,
    onToggleVisibility: () -> Unit,
    enabled: Boolean,
    isError: Boolean,
    supportingText: String?
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        isError = isError,
        supportingText = supportingText?.let { { Text(it) } },
        visualTransformation = if (visible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = onToggleVisibility) {
                Icon(
                    imageVector = if (visible) {
                        Icons.Filled.VisibilityOff
                    } else {
                        Icons.Filled.Visibility
                    },
                    contentDescription = if (visible) {
                        "Hide $label"
                    } else {
                        "Show $label"
                    }
                )
            }
        }
    )
}
