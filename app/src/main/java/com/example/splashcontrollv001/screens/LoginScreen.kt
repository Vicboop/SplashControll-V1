package com.example.splashcontrollv001.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.auth.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    viewModel: AuthViewModel,
    onNavigateToRegister: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToEmailVerification: (String, String) -> Unit,
    onNavigateToMfaVerify: (String) -> Unit,
    onNavigateToForgotPassword: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    fun doLogin() {
        if (email.isBlank() || password.isBlank()) {
            error = "Fill in all fields."
            return
        }
        scope.launch {
            isLoading = true
            error = ""
            focusManager.clearFocus()
            delay(600)
            when (val result = viewModel.login(email.trim(), password)) {
                is AuthRepository.LoginResult.Success -> onNavigateToHome()
                is AuthRepository.LoginResult.NeedsEmailVerification ->
                    onNavigateToEmailVerification(result.email, "")
                is AuthRepository.LoginResult.NeedsMfa ->
                    onNavigateToMfaVerify(result.email)
                is AuthRepository.LoginResult.Error -> {
                    error = result.message
                    isLoading = false
                }
            }
        }
    }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Spacer(Modifier.height(16.dp))

                AuthTitle("Sign In To Your Account")

                Spacer(Modifier.height(12.dp))

                AuthSubtitle("Welcome back. Enter your credentials to continue.")

                Spacer(Modifier.height(24.dp))

                AuthDivider()

                Spacer(Modifier.height(16.dp))

                AuthTextField(
                    value = email,
                    onValueChange = { email = it; error = "" },
                    label = "Email",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    isError = error.isNotEmpty()
                )

                Spacer(Modifier.height(16.dp))

                AuthPasswordField(
                    value = password,
                    onValueChange = { password = it; error = "" },
                    label = "Password",
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { doLogin() }),
                    isError = error.isNotEmpty()
                )

                ErrorMessage(error, onDismiss = { error = "" })

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    AuthLink(
                        text = "Forgot password",
                        onClick = onNavigateToForgotPassword
                    )
                }

                Spacer(Modifier.height(24.dp))

                AuthButton(
                    text = "Sign in",
                    onClick = ::doLogin,
                    isLoading = isLoading
                )

                Spacer(Modifier.height(16.dp))

                AuthDivider()

                Spacer(Modifier.height(16.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthSubtitle("Don't have an account yet?")
                AuthLink(text = "Create account", onClick = onNavigateToRegister)
            }
        }
    }
}
