package com.example.splashcontrollv001.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.AppConfig
import com.example.splashcontrollv001.ui.theme.TextBlack
import com.example.splashcontrollv001.update.AppReleaseInfo
import com.example.splashcontrollv001.update.AppUpdateManager
import com.example.splashcontrollv001.update.UpdateCheckResult
import com.example.splashcontrollv001.update.formatApkSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File

private val UpdateAccentRed = Color(0xFFD72638)

@Composable
fun AppUpdateAutoChecker() {
    val context = LocalContext.current
    var availableRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }

    LaunchedEffect(Unit) {
        AppUpdateManager.cleanupCachedUpdates(context)
        if (AppConfig.githubUpdateRepo.isBlank()) return@LaunchedEffect
        val result = AppUpdateManager.checkForUpdate()
        if (result is UpdateCheckResult.UpdateAvailable) {
            availableRelease = result.release
        }
    }

    availableRelease?.let { release ->
        AppUpdateDialog(
            release = release,
            onDismiss = { availableRelease = null }
        )
    }
}

@Composable
fun AppUpdateDialog(
    release: AppReleaseInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isDownloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var downloadedApk by remember { mutableStateOf<File?>(null) }
    var needsInstallPermission by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    fun triggerInstall(apkFile: File) {
        if (!AppUpdateManager.canInstallPackages(context)) {
            needsInstallPermission = true
            return
        }
        needsInstallPermission = false
        AppUpdateManager.launchApkInstall(context, apkFile).fold(
            onSuccess = { onDismiss() },
            onFailure = { err ->
                errorMessage = err.localizedMessage ?: "Não foi possível abrir o instalador."
            }
        )
    }

    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val apk = downloadedApk
        if (apk != null && apk.exists()) {
            if (AppUpdateManager.canInstallPackages(context)) {
                triggerInstall(apk)
            } else {
                errorMessage = "Ativa a permissão \"Permitir desta fonte\" para instalar a atualização."
            }
        }
    }

    fun startDownload() {
        errorMessage = ""
        needsInstallPermission = false
        isDownloading = true
        progress = 0f
        downloadJob = scope.launch {
            try {
                val result = AppUpdateManager.downloadApk(context, release) { p ->
                    progress = p
                }
                isDownloading = false
                result.fold(
                    onSuccess = { apkFile ->
                        downloadedApk = apkFile
                        triggerInstall(apkFile)
                    },
                    onFailure = { err ->
                        if (err !is CancellationException) {
                            errorMessage = err.localizedMessage ?: "Erro ao transferir a atualização."
                        }
                    }
                )
            } catch (_: CancellationException) {
                isDownloading = false
            }
        }
    }

    val sizeLabel = remember(release.apkSizeBytes) { formatApkSize(release.apkSizeBytes) }

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) onDismiss()
        },
        containerColor = Color.White,
        title = {
            Text(
                text = "Nova atualização disponível",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = TextBlack
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val versionSubtitle = buildString {
                    append("Versão ${release.versionName} (atual: ${AppConfig.versionName})")
                    if (sizeLabel.isNotEmpty()) append(" · $sizeLabel")
                }
                Text(
                    text = versionSubtitle,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = UpdateAccentRed
                )

                if (release.releaseNotes.isNotBlank() && !isDownloading && !needsInstallPermission) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = release.releaseNotes,
                            fontSize = 13.sp,
                            color = TextBlack.copy(alpha = 0.82f)
                        )
                    }
                } else if (!isDownloading && !needsInstallPermission) {
                    Text(
                        text = "Está pronta uma nova versão do ${AppConfig.appName}. A atualização será transferida e instalada automaticamente.",
                        fontSize = 13.sp,
                        color = TextBlack.copy(alpha = 0.82f)
                    )
                }

                if (isDownloading) {
                    val currentProgress = progress
                    val progressText = if (currentProgress != null) {
                        "A transferir atualização… ${(currentProgress * 100).toInt()}%"
                    } else {
                        "A transferir atualização…"
                    }
                    Text(
                        text = progressText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextBlack
                    )
                    if (currentProgress != null) {
                        LinearProgressIndicator(
                            progress = { currentProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = UpdateAccentRed,
                            trackColor = UpdateAccentRed.copy(alpha = 0.18f)
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = UpdateAccentRed,
                            trackColor = UpdateAccentRed.copy(alpha = 0.18f)
                        )
                    }
                }

                if (needsInstallPermission) {
                    Text(
                        text = "Na primeira vez, o Android precisa da tua autorização para o ${AppConfig.appName} instalar atualizações automaticamente. Toca em \"Permitir\" e volta atrás.",
                        fontSize = 13.sp,
                        color = TextBlack.copy(alpha = 0.85f)
                    )
                }

                if (errorMessage.isNotBlank()) {
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = UpdateAccentRed
                    )
                }
            }
        },
        confirmButton = {
            when {
                isDownloading -> {}
                needsInstallPermission -> {
                    Button(
                        onClick = {
                            installPermissionLauncher.launch(
                                AppUpdateManager.createInstallPermissionIntent(context)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UpdateAccentRed)
                    ) {
                        Text("Permitir")
                    }
                }
                else -> {
                    Button(
                        onClick = {
                            val existing = downloadedApk
                            if (existing != null && existing.exists()) {
                                triggerInstall(existing)
                            } else {
                                startDownload()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UpdateAccentRed)
                    ) {
                        Text(if (errorMessage.isNotBlank()) "Tentar novamente" else "Atualizar agora")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    if (isDownloading) {
                        downloadJob?.cancel()
                        isDownloading = false
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text(
                    text = if (isDownloading) "Cancelar" else "Agora não",
                    color = TextBlack
                )
            }
        }
    )
}
