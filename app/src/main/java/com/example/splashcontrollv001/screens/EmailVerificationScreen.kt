package com.example.splashcontrollv001.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.ui.theme.InputBorderIdle
import com.example.splashcontrollv001.ui.theme.TextBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EmailVerificationScreen(
    email: String,
    previewCode: String,
    viewModel: AuthViewModel,
    onNavigateToLogin: () -> Unit
) {
    var currentPreviewCode by remember { mutableStateOf(previewCode) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }
    var resendCooldown by remember { mutableStateOf(0) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(resendCooldown) {
        if (resendCooldown > 0) {
            delay(1000)
            resendCooldown--
        }
    }

    fun doVerify() {
        scope.launch {
            isLoading = true
            error = ""
            delay(500)
            when (val result = viewModel.verifyEmail(email, "")) {
                is AuthRepository.AuthResult.Success -> {
                    success = true
                    isLoading = false
                }
                is AuthRepository.AuthResult.Error -> {
                    error = result.message
                    isLoading = false
                }
            }
        }
    }

    fun doResend() {
        if (resendCooldown > 0) return
        scope.launch {
            when (val result = viewModel.resendEmailCode(email)) {
                is AuthRepository.AuthResult.Success -> {
                    currentPreviewCode = ""
                    error = ""
                    resendCooldown = 60
                }
                is AuthRepository.AuthResult.Error -> error = result.message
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
            Spacer(Modifier.height(80.dp))

            AuthTitle("VERIFY\nEMAIL")

            Spacer(Modifier.height(12.dp))

            AuthSubtitle("We sent a verification email to\n$email")

            Spacer(Modifier.height(40.dp))

            AuthDivider()

            Spacer(Modifier.height(24.dp))

            if (currentPreviewCode.isNotBlank()) {
                DemoCodeBanner(label = "Demo code", code = currentPreviewCode)
                Spacer(Modifier.height(24.dp))
            }

            Text(
                text = "FIREBASE CONFIRMATION",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextBlack.copy(alpha = 0.6f)
            )

            Spacer(Modifier.height(12.dp))

            AuthSubtitle("After opening the link received by email, come back here and confirm your account status.")

            ErrorMessage(error, onDismiss = { error = "" })

            if (success) {
                SuccessMessage("Email verified successfully!")
            }

            Spacer(Modifier.height(32.dp))

            if (success) {
                AuthButton(
                    text = "Go to sign in",
                    onClick = onNavigateToLogin
                )
            } else {
                AuthButton(
                    text = "I have verified",
                    onClick = ::doVerify,
                    isLoading = isLoading
                )
            }

            Spacer(Modifier.height(16.dp))

            AuthDivider()

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (resendCooldown > 0) {
                    Text(
                        text = "Resend in ${resendCooldown}s",
                        fontSize = 12.sp,
                        color = InputBorderIdle
                    )
                } else {
                    AuthSubtitle("Didn't receive it? ")
                    AuthLink(text = "Resend email", onClick = ::doResend)
                }
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

