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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.ui.theme.TextBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ForgotPasswordScreen(
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit,
    onBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    fun doRequestReset() {
        if (!email.contains("@")) {
            error = "Enter a valid email."
            return
        }
        scope.launch {
            isLoading = true
            error = ""
            focusManager.clearFocus()
            delay(600)
            val result = viewModel.requestPasswordReset(email.trim())
            if (result.isSuccess) {
                success = true
            } else {
                error = result.error ?: "Error sending recovery email."
            }
            isLoading = false
        }
    }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(48.dp))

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

            AuthTitle(if (success) "EMAIL\nSENT" else "RESET\nPASSWORD")

            Spacer(Modifier.height(12.dp))

            AuthSubtitle(
                if (success)
                    "We sent a Firebase link to reset your password."
                else
                    "Enter your email to receive the recovery link."
            )

            Spacer(Modifier.height(40.dp))

            AuthDivider()

            Spacer(Modifier.height(24.dp))

            if (success) {
                SuccessMessage("Open the email and follow the link to set a new password.")

                Spacer(Modifier.height(32.dp))

                AuthButton(text = "Go to sign in", onClick = onNavigateToLogin)
            } else {
                AuthTextField(
                    value = email,
                    onValueChange = { email = it; error = "" },
                    label = "Email",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { doRequestReset() }),
                    isError = error.isNotEmpty()
                )

                ErrorMessage(error, onDismiss = { error = "" })

                Spacer(Modifier.height(32.dp))

                AuthButton(
                    text = "Send email",
                    onClick = ::doRequestReset,
                    isLoading = isLoading
                )
            }

            Spacer(Modifier.height(16.dp))

            AuthDivider()

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                AuthSubtitle("I remembered. ")
                AuthLink(text = "Sign in", onClick = onNavigateToLogin)
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

