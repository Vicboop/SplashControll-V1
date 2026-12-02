package com.example.splashcontrollv001.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.ui.theme.TextBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MfaVerifyScreen(
    viewModel: AuthViewModel,
    onNavigateToHome: () -> Unit,
    onBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val scope = rememberCoroutineScope()

    fun doVerify() {
        if (code.length != 6) { error = "Enter the 6-digit code."; return }
        scope.launch {
            isLoading = true
            error = ""
            delay(500)
            when (val result = viewModel.verifyMfaLogin(code)) {
                is AuthRepository.AuthResult.Success -> onNavigateToHome()
                is AuthRepository.AuthResult.Error -> {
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

            AuthTitle("VERIFY\nIDENTITY")

            Spacer(Modifier.height(12.dp))

            AuthSubtitle("Open your authenticator app and enter the 6-digit code.")

            Spacer(Modifier.height(40.dp))

            AuthDivider()

            Spacer(Modifier.height(24.dp))

            Text(
                text = "2FA CODE",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextBlack.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(12.dp))

            OtpInput(
                value = code,
                onValueChange = { code = it; error = "" }
            )

            ErrorMessage(error, onDismiss = { error = "" })

            Spacer(Modifier.height(32.dp))

            AuthButton(
                text = "Verify",
                onClick = ::doVerify,
                isLoading = isLoading,
                enabled = code.length == 6
            )

            Spacer(Modifier.height(40.dp))
        }
    }
}

