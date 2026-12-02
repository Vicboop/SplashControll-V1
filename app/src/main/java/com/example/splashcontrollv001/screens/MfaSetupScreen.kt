package com.example.splashcontrollv001.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
fun MfaSetupScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    var secret by remember { mutableStateOf("") }
    var verifyCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }
    var isMfaCurrentlyEnabled by remember {
        mutableStateOf(viewModel.currentUser?.isMfaEnabled == true)
    }

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (!isMfaCurrentlyEnabled) {
            secret = viewModel.initMfaSetup()
        }
    }

    fun doEnable() {
        if (verifyCode.length != 6) { error = "Enter the 6-digit code."; return }
        scope.launch {
            isLoading = true
            error = ""
            delay(500)
            when (val result = viewModel.enableMfa(verifyCode)) {
                is AuthRepository.AuthResult.Success -> {
                    success = true
                    isMfaCurrentlyEnabled = true
                }
                is AuthRepository.AuthResult.Error -> error = result.message
            }
            isLoading = false
        }
    }

    fun doDisable() {
        scope.launch {
            isLoading = true
            delay(500)
            viewModel.disableMfa()
            isMfaCurrentlyEnabled = false
            success = false
            verifyCode = ""
            secret = viewModel.initMfaSetup()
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

            AuthTitle("TWO-FACTOR\nAUTH")

            Spacer(Modifier.height(12.dp))

            AuthSubtitle(
                if (isMfaCurrentlyEnabled && !success)
                    "Two-factor authentication is active."
                else
                    "Add an extra layer of security to your account."
            )

            Spacer(Modifier.height(40.dp))

            AuthDivider()

            Spacer(Modifier.height(24.dp))

            if (isMfaCurrentlyEnabled && !success) {
                StatusCard(
                    label = "Status",
                    value = "Active",
                    valueColor = com.example.splashcontrollv001.ui.theme.SuccessGreen
                )

                Spacer(Modifier.height(32.dp))

                AuthSubtitle("To disable two-factor authentication, tap the button below.")

                Spacer(Modifier.height(24.dp))

                AuthButton(
                    text = "Disable 2FA",
                    onClick = ::doDisable,
                    isLoading = isLoading
                )
            } else if (success) {
                SuccessMessage("Two-factor authentication enabled successfully!")

                Spacer(Modifier.height(32.dp))

                AuthButton(text = "Done", onClick = onDone)
            } else {
                AuthSubtitle("Use an authenticator app such as Google Authenticator or Authy to scan the code below.")

                Spacer(Modifier.height(20.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(160.dp)
                        .shadow(18.dp, RoundedCornerShape(28.dp), ambientColor = Color(0xFF7A0610).copy(alpha = 0.14f), spotColor = Color(0xFF7A0610).copy(alpha = 0.12f))
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFF5B0710).copy(alpha = 0.68f))
                        .border(1.dp, Color(0xFFFFD7C2).copy(alpha = 0.34f), RoundedCornerShape(28.dp))
                        .align(Alignment.CenterHorizontally)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("[ QR CODE ]", fontSize = 12.sp, color = InputBorderIdle)
                        Spacer(Modifier.height(4.dp))
                        Text("Demo App", fontSize = 10.sp, color = InputBorderIdle)
                    }
                }

                Spacer(Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(18.dp, RoundedCornerShape(24.dp), ambientColor = Color(0xFF7A0610).copy(alpha = 0.12f), spotColor = Color(0xFF7A0610).copy(alpha = 0.1f))
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF5B0710).copy(alpha = 0.62f))
                        .border(1.dp, Color(0xFFFFD7C2).copy(alpha = 0.34f), RoundedCornerShape(24.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "SECRET KEY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = secret.chunked(4).joinToString(" "),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Use this key if you cannot scan the QR code.",
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }

                Spacer(Modifier.height(24.dp))

                Text(
                    text = "VERIFICATION CODE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = TextBlack.copy(alpha = 0.6f)
                )

                Spacer(Modifier.height(12.dp))

                OtpInput(
                    value = verifyCode,
                    onValueChange = { verifyCode = it; error = "" }
                )

                ErrorMessage(error, onDismiss = { error = "" })

                Spacer(Modifier.height(32.dp))

                AuthButton(
                    text = "Enable 2FA",
                    onClick = ::doEnable,
                    isLoading = isLoading,
                    enabled = verifyCode.length == 6
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun StatusCard(label: String, value: String, valueColor: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(24.dp), ambientColor = Color(0xFF7A0610).copy(alpha = 0.12f), spotColor = Color(0xFF7A0610).copy(alpha = 0.1f))
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF5B0710).copy(alpha = 0.62f))
            .border(1.dp, Color(0xFFFFD7C2).copy(alpha = 0.34f), RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = Color.White.copy(alpha = 0.68f)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            fontSize = 18.sp,
            fontWeight = FontWeight.Black,
            color = valueColor
        )
    }
}

