package com.example.splashcontrollv001.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun RegisterScreen(
    viewModel: AuthViewModel,
    onNavigateToEmailVerification: (String, String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var acceptedTerms by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    fun validate(): String? {
        if (name.isBlank()) return "Name is required."
        if (email.isBlank() || !email.contains("@")) return "Enter a valid email."
        if (password.length < 6) return "Password must be at least 6 characters."
        if (password != confirmPassword) return "Passwords do not match."
        if (!acceptedTerms) return "Accept the terms to continue."
        return null
    }

    fun doRegister() {
        val err = validate()
        if (err != null) {
            error = err; return
        }
        scope.launch {
            isLoading = true
            error = ""
            focusManager.clearFocus()
            delay(600)
            val result = viewModel.register(name.trim(), email.trim(), password)
            if (result.isSuccess) {
                onNavigateToEmailVerification(result.email, "")
            } else {
                error = result.error ?: "Error creating account."
                isLoading = false
            }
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
            Spacer(Modifier.height(8.dp))

            AuthTitle("CREATE\nACCOUNT")

            Spacer(Modifier.height(10.dp))

            AuthSubtitle("Sign up to access all benefits.")

            Spacer(Modifier.height(16.dp))

            AuthDivider()

            Spacer(Modifier.height(16.dp))

            AuthTextField(
                value = name,
                onValueChange = { name = it; error = "" },
                label = "Full name",
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )

            Spacer(Modifier.height(16.dp))

            AuthTextField(
                value = email,
                onValueChange = { email = it; error = "" },
                label = "Email",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = error.contains("email", ignoreCase = true)
            )

            Spacer(Modifier.height(16.dp))

            AuthPasswordField(
                value = password,
                onValueChange = { password = it; error = "" },
                label = "Password",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = error.contains("password", ignoreCase = true)
            )

            if (password.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                PasswordStrengthBar(password)
            }

            Spacer(Modifier.height(16.dp))

            AuthPasswordField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; error = "" },
                label = "Confirm password",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { doRegister() }),
                isError = error.contains("match", ignoreCase = true)
            )

            ErrorMessage(error, onDismiss = { error = "" })

            Spacer(Modifier.height(12.dp))

            AuthCheckbox(
                checked = acceptedTerms,
                onCheckedChange = { acceptedTerms = it; error = "" },
                label = "I accept the terms and conditions of use"
            )

            Spacer(Modifier.height(16.dp))

            AuthButton(
                text = "Create account",
                onClick = ::doRegister,
                isLoading = isLoading
            )

            Spacer(Modifier.height(16.dp))

            AuthDivider()

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuthSubtitle("Already have an account? ")
                AuthLink(text = "Sign in", onClick = onNavigateToLogin)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

