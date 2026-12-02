package com.example.splashcontrollv001.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.ui.theme.TextBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ChangePasswordScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var newPass by remember { mutableStateOf("") }
    var confirmPass by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    fun doChange() {
        if (current.isBlank()) { error = "Enter your current password."; return }
        if (newPass.length < 6) { error = "Minimum 6 characters."; return }
        if (newPass != confirmPass) { error = "Passwords do not match."; return }
        if (current == newPass) { error = "The new password must be different from the current one."; return }
        scope.launch {
            isLoading = true
            error = ""
            focusManager.clearFocus()
            delay(600)
            when (val result = viewModel.changePassword(current, newPass)) {
                is AuthRepository.AuthResult.Success -> {
                    success = true
                    current = ""
                    newPass = ""
                    confirmPass = ""
                }
                is AuthRepository.AuthResult.Error -> error = result.message
            }
            isLoading = false
        }
    }

    AuthBackground(compactLogo = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            IconButton(
                onClick = onBack,
                modifier = Modifier.offset(x = (-12).dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextBlack
                )
            }

            Spacer(Modifier.height(8.dp))

            AuthTitle("CHANGE\nPASSWORD")

            Spacer(Modifier.height(12.dp))

            AuthSubtitle("Set a new secure password for your account.")

            Spacer(Modifier.height(40.dp))

            AuthDivider()

            Spacer(Modifier.height(24.dp))

            if (success) {
                SuccessMessage("Password changed successfully!")

                Spacer(Modifier.height(32.dp))

                AuthButton(text = "Back", onClick = onBack)
            } else {
                AuthPasswordField(
                    value = current,
                    onValueChange = { current = it; error = "" },
                    label = "Current password",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    isError = error.contains("current", ignoreCase = true) || error.contains("incorrect", ignoreCase = true)
                )

                Spacer(Modifier.height(20.dp))

                AuthDivider()

                Spacer(Modifier.height(20.dp))

                AuthPasswordField(
                    value = newPass,
                    onValueChange = { newPass = it; error = "" },
                    label = "New password",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    isError = error.contains("characters") || error.contains("different")
                )

                if (newPass.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    PasswordStrengthBar(newPass)
                }

                Spacer(Modifier.height(16.dp))

                AuthPasswordField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it; error = "" },
                    label = "Confirm new password",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { doChange() }),
                    isError = error.contains("match")
                )

                ErrorMessage(error, onDismiss = { error = "" })

                Spacer(Modifier.height(32.dp))

                AuthButton(
                    text = "Change password",
                    onClick = ::doChange,
                    isLoading = isLoading
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}
