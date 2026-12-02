package com.example.splashcontrollv001.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.AppConfig
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.auth.ImportedAthleteCard
import com.example.splashcontrollv001.auth.parseHtmlEvolutionSheet
import com.example.splashcontrollv001.ui.theme.InputBorderIdle
import com.example.splashcontrollv001.ui.theme.SuccessGreen
import com.example.splashcontrollv001.ui.theme.TextBlack
import com.example.splashcontrollv001.update.AppReleaseInfo
import com.example.splashcontrollv001.update.AppUpdateManager
import com.example.splashcontrollv001.update.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun ProfileScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToMfaSetup: () -> Unit
) {
    val user = viewModel.currentUser
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var compactMode by remember { mutableStateOf(false) }
    var appNotifications by remember { mutableStateOf(true) }

    // Photo state — initialised from the user's stored photo
    var photoBase64 by remember { mutableStateOf(user?.photoBase64 ?: "") }
    var photoBitmap by remember {
        mutableStateOf(
            user?.photoBase64?.takeIf { it.isNotBlank() }?.let { b64 ->
                runCatching {
                    val bytes = Base64.decode(b64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }.getOrNull()
            }
        )
    }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var photoSaved by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val inputStream = context.contentResolver.openInputStream(it)
            val original = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()
            if (original != null) {
                val maxDim = 256
                val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(original, (original.width * scale).toInt(), (original.height * scale).toInt(), true)
                } else original
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
                photoBase64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                photoBitmap = scaled
                photoSaved = false
                photoError = ""
            }
        }
    }

    val initials = (user?.name ?: "")
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "?" }

    AuthBackground(compactLogo = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextBlack)
            }

            Spacer(Modifier.height(8.dp))
            AuthTitle("PERFIL")
            Spacer(Modifier.height(4.dp))
            AuthSubtitle("Foto de perfil e definições da conta.")
            Spacer(Modifier.height(28.dp))

            // ── Photo avatar ─────────────────────────────────────────────
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    // Circle avatar
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD72638).copy(alpha = 0.15f))
                            .border(2.dp, Color(0xFFD72638).copy(alpha = 0.35f), CircleShape)
                            .clickable { photoPickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoBitmap != null) {
                            Image(
                                bitmap = photoBitmap!!.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        } else {
                            Text(
                                initials,
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Black,
                                fontSize = 32.sp,
                                color = Color(0xFFD72638)
                            )
                        }
                    }
                    // Camera badge
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD72638))
                            .clickable { photoPickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Alterar foto", tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    user?.name ?: "",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = TextBlack
                )
                Text(
                    user?.email ?: "",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    color = TextBlack.copy(alpha = 0.50f)
                )

                // Save/status for photo
                if (photoBase64 != (user?.photoBase64 ?: "") && !photoSaved) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFD72638))
                            .clickable(enabled = !isSavingPhoto) {
                                scope.launch {
                                    isSavingPhoto = true
                                    photoError = ""
                                    val result = viewModel.updateCoachPhoto(photoBase64)
                                    isSavingPhoto = false
                                    if (result is AuthRepository.AuthResult.Success) {
                                        photoSaved = true
                                    } else {
                                        photoError = "Erro ao guardar a foto. Tenta novamente."
                                    }
                                }
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (isSavingPhoto) "A guardar…" else "GUARDAR FOTO",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
                if (photoSaved) {
                    Spacer(Modifier.height(8.dp))
                    Text("Foto guardada!", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = SuccessGreen)
                }
                if (photoError.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(photoError, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = Color(0xFFD72638))
                }
            }

            Spacer(Modifier.height(28.dp))

            // ── Account info panel ────────────────────────────────────────
            ProfilePanel {
                ProfileRow("Nome", user?.name ?: "-")
                AuthDivider()
                ProfileRow("Email", user?.email ?: "-")
                AuthDivider()
                ProfileRow(
                    "Tipo de conta",
                    when (user?.accountType) {
                        AuthRepository.ACCOUNT_TYPE_ATHLETE -> "Atleta"
                        else -> "Coach"
                    },
                    if (user?.accountType == AuthRepository.ACCOUNT_TYPE_ATHLETE) InputBorderIdle else SuccessGreen
                )
                if (user?.accountType == AuthRepository.ACCOUNT_TYPE_ATHLETE) {
                    AuthDivider()
                    ProfileRow("Coach ID", user.coachId ?: "-")
                }
                AuthDivider()
                ProfileRow("Email verificado", if (user?.isEmailVerified == true) "Sim" else "Não")
                AuthDivider()
                ProfileRow("2FA", if (user?.isMfaEnabled == true) "Activo" else "Inactivo")
            }

            Spacer(Modifier.height(24.dp))

            Text(
                "DEFINIÇÕES",
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                color = TextBlack.copy(alpha = 0.5f)
            )

            Spacer(Modifier.height(16.dp))

            ProfilePanel {
                SettingRow("Notificações", "Preferência local para notificações.", appNotifications) { appNotifications = it }
                AuthDivider()
                SettingRow("Modo compacto", "Espaçamento mais reduzido nos ecrãs.", compactMode) { compactMode = it }
                AuthDivider()
                ProfileRow("Ambiente", AppConfig.appEnv)
                AuthDivider()
                ProfileRow("Versão", "v${AppConfig.versionName} (${AppConfig.versionCode})")
                AuthDivider()
                var secretTapCount by remember { mutableIntStateOf(0) }
                var showSecretMenu by remember { mutableStateOf(false) }
                ProfileRow(
                    label = "Aplicação",
                    value = AppConfig.appName,
                    modifier = Modifier.clickable {
                        secretTapCount++
                        if (secretTapCount >= 5) {
                            secretTapCount = 0
                            showSecretMenu = true
                        }
                    }
                )
                if (showSecretMenu) {
                    SecretHtmlImportDialog(
                        viewModel = viewModel,
                        onDismiss = { showSecretMenu = false }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            var isCheckingUpdate by remember { mutableStateOf(false) }
            var updateStatusMessage by remember { mutableStateOf("") }
            var updateStatusIsError by remember { mutableStateOf(false) }
            var pendingRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }

            pendingRelease?.let { release ->
                AppUpdateDialog(
                    release = release,
                    onDismiss = { pendingRelease = null }
                )
            }

            AuthButton(
                text = "Procurar atualizações",
                isLoading = isCheckingUpdate,
                onClick = {
                    scope.launch {
                        isCheckingUpdate = true
                        updateStatusMessage = ""
                        updateStatusIsError = false
                        when (val result = AppUpdateManager.checkForUpdate()) {
                            is UpdateCheckResult.UpdateAvailable -> {
                                pendingRelease = result.release
                            }
                            UpdateCheckResult.UpToDate -> {
                                updateStatusMessage = "Já tens a versão mais recente (v${AppConfig.versionName})."
                            }
                            UpdateCheckResult.NotConfigured -> {
                                updateStatusIsError = true
                                updateStatusMessage = "Configura GITHUB_UPDATE_REPO no ficheiro .env para ativar atualizações automáticas."
                            }
                            is UpdateCheckResult.Error -> {
                                updateStatusIsError = true
                                updateStatusMessage = result.message
                            }
                        }
                        isCheckingUpdate = false
                    }
                }
            )
            if (updateStatusMessage.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = updateStatusMessage,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (updateStatusIsError) Color(0xFFD72638) else SuccessGreen
                )
            }
            Spacer(Modifier.height(12.dp))
            AuthButton(text = "Alterar palavra-passe", onClick = onNavigateToChangePassword)
            Spacer(Modifier.height(12.dp))
            AuthButton(text = if (user?.isMfaEnabled == true) "Gerir 2FA" else "Activar 2FA", onClick = onNavigateToMfaSetup)
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun SecretHtmlImportDialog(
    viewModel: AuthViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFileName by remember { mutableStateOf("") }
    var rawHtml by remember { mutableStateOf("") }
    var parsedCards by remember { mutableStateOf<List<ImportedAthleteCard>>(emptyList()) }
    var createMissing by remember { mutableStateOf(true) }
    var asRaceTimes by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var isReading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }
    var isSuccess by remember { mutableStateOf(false) }

    val htmlPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            isReading = true
            rawHtml = ""
            parsedCards = emptyList()
            selectedFileName = ""
            statusMessage = "A ler ficheiro…"
            isSuccess = false
            scope.launch {
                try {
                    val (content, cards, displayName) = withContext(Dispatchers.IO) {
                        val resolver = context.contentResolver
                        val content = checkNotNull(resolver.openInputStream(uri))
                            .bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val name = resolver.query(
                            uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
                        )?.use { if (it.moveToFirst()) it.getString(0) else null }
                        Triple(content, parseHtmlEvolutionSheet(content), name ?: "ficheiro.html")
                    }
                    rawHtml = content
                    parsedCards = cards
                    selectedFileName = displayName
                    statusMessage = if (cards.isEmpty()) "Nenhum atleta detetado neste ficheiro." else ""
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    statusMessage = "Não foi possível ler o ficheiro HTML."
                } finally {
                    isReading = false
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        containerColor = Color(0xFFFFF9F4),
        shape = RoundedCornerShape(26.dp),
        title = {
            Column {
                Text("MENU SECRETO", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                Text("Importar evolução HTML", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = TextBlack)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Escolhe um ficheiro HTML (ex.: Calhaus Náuticos) para associar automaticamente todos os tempos aos atletas.",
                    fontSize = 12.sp, color = TextBlack.copy(alpha = 0.68f)
                )
                Button(
                    onClick = { htmlPicker.launch("text/html") },
                    enabled = !isImporting && !isReading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C1A1D)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (selectedFileName.isBlank()) "Escolher ficheiro .html" else selectedFileName, maxLines = 1)
                }

                if (parsedCards.isNotEmpty()) {
                    val totalTimes = parsedCards.sumOf { it.times.size }
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFEFE4)).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "${parsedCards.size} atletas · $totalTimes tempos detetados",
                            fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFFD72638)
                        )
                        parsedCards.take(8).forEach { card ->
                            Text(
                                "• ${card.fullName.ifBlank { card.nickname }} (${card.nickname}) — ${card.times.size} tempos",
                                fontSize = 11.sp, color = TextBlack.copy(alpha = 0.78f)
                            )
                        }
                        if (parsedCards.size > 8) {
                            Text("+ ${parsedCards.size - 8} mais…", fontSize = 11.sp, color = TextBlack.copy(alpha = 0.55f))
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { createMissing = !createMissing }
                    ) {
                        Checkbox(
                            checked = createMissing,
                            onCheckedChange = { createMissing = it },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFFD72638))
                        )
                        Text("Criar atletas que ainda não existam", fontSize = 12.sp, color = TextBlack)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { asRaceTimes = !asRaceTimes }
                    ) {
                        Checkbox(
                            checked = asRaceTimes,
                            onCheckedChange = { asRaceTimes = it },
                            colors = CheckboxDefaults.colors(checkedColor = Color(0xFFD72638))
                        )
                        Text("Importar como tempos de prova", fontSize = 12.sp, color = TextBlack)
                    }
                }

                if (statusMessage.isNotBlank()) {
                    Text(
                        statusMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSuccess) SuccessGreen else Color(0xFFD72638)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        isImporting = true
                        statusMessage = "A importar tempos…"
                        val result = viewModel.importHtmlTimes(rawHtml, asRaceTimes = asRaceTimes, createMissingAthletes = createMissing)
                        isImporting = false
                        result.fold(
                            onSuccess = { summary ->
                                isSuccess = true
                                val skippedNote = if (summary.skippedAthletes.isNotEmpty()) "\nIgnorados: ${summary.skippedAthletes.joinToString()}" else ""
                                statusMessage = "Importados ${summary.importedTimes} tempos (${summary.matchedAthletes} atletas associados, ${summary.createdAthletes} criados).$skippedNote"
                            },
                            onFailure = { err ->
                                isSuccess = false
                                statusMessage = err.localizedMessage ?: "Erro ao importar ficheiro."
                            }
                        )
                    }
                },
                enabled = parsedCards.any { it.times.isNotEmpty() } && !isImporting && !isReading,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD72638))
            ) {
                Text(if (isImporting) "A importar…" else "Importar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isImporting) {
                Text("Fechar", color = TextBlack)
            }
        }
    )
}

@Composable
private fun ProfilePanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(18.dp, RoundedCornerShape(24.dp), ambientColor = Color(0xFF7A0610).copy(alpha = 0.14f), spotColor = Color(0xFF7A0610).copy(alpha = 0.12f))
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF5B0710).copy(alpha = 0.62f))
            .border(1.dp, Color(0xFFFFD7C2).copy(alpha = 0.34f), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
private fun ProfileRow(label: String, value: String, valueColor: Color = Color.White, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = Color.White.copy(alpha = 0.64f))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

@Composable
private fun SettingRow(label: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(description, fontSize = 11.sp, color = Color.White.copy(alpha = 0.62f))
        }
        Spacer(Modifier.width(16.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
