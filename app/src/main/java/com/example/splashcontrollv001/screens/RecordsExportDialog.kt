package com.example.splashcontrollv001.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.athleteRecordsText
import com.example.splashcontrollv001.auth.teamRecordsBackupText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun RecordsExportDialog(athleteId: String? = null, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var pendingExportPath by rememberSaveable { mutableStateOf<String?>(null) }
    var loadError by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var actionError by remember { mutableStateOf("") }
    val backup = athleteId == null
    val documentTitle = if (backup) "Backup dos recordes" else "Partilhar melhores tempos"

    suspend fun load() {
        loading = true; loadError = ""; text = ""
        try {
            val uid = AuthRepository.currentUser?.id ?: error("Inicia sessão na app.")
            if (backup) check(AuthRepository.currentUser?.accountType == AuthRepository.ACCOUNT_TYPE_COACH) { "Apenas o treinador pode exportar os recordes da equipa." }
            val athletes = AuthRepository.getMyAthletes(requireFresh = true)
            check(AuthRepository.currentUser?.id == uid) { "A sessão mudou. Abre novamente a exportação." }
            val exportedAt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date())
            text = withContext(Dispatchers.Default) {
                if (backup) {
                    check(athletes.isNotEmpty()) { "Ainda não há atletas para exportar." }
                    teamRecordsBackupText(athletes, exportedAt)
                } else athleteRecordsText(athletes.firstOrNull { it.id == athleteId } ?: error("Atleta não encontrado."), exportedAt)
            }
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (exception: Exception) { loadError = exception.message ?: "Não foi possível carregar os recordes." }
        finally { loading = false }
    }
    LaunchedEffect(athleteId) { load() }

    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val sourcePath = pendingExportPath
        scope.launch {
            try {
                if (uri != null) {
                    check(sourcePath != null) { "Exportação indisponível." }
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri, "w") ?: error("Não foi possível abrir o ficheiro.")
                        stream.use { output -> File(sourcePath).inputStream().use { input -> input.copyTo(output) } }
                    }
                    feedback = "Ficheiro de texto guardado."
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { actionError = "Não foi possível guardar. Escolhe outro destino e tenta novamente." }
            finally {
                withContext(Dispatchers.IO) { sourcePath?.let { File(it).delete() } }
                pendingExportPath = null
                saving = false
            }
        }
    }

    Dialog(onDismissRequest = { if (!saving) onDismiss() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.88f).padding(horizontal = 18.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFFFFF9F4)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(documentTitle, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f), color = Color(0xFF2C1A1D))
                IconButton(enabled = !saving, onClick = onDismiss) { Icon(Icons.Filled.Close, "Fechar") }
            }
            Text(if (backup) "Recordes de todos os atletas, de treino e prova, com os detalhes guardados." else "Melhor tempo por estilo e distância, separado em treino e prova.", fontSize = 12.sp, color = Color(0xFF846D70))
            Box(Modifier.fillMaxWidth().weight(1f).background(Color.White, RoundedCornerShape(14.dp)).padding(12.dp)) {
                when {
                    loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color(0xFFD72638))
                    loadError.isNotBlank() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(loadError, color = Color(0xFFD72638), fontSize = 13.sp)
                        TextButton(onClick = { scope.launch { load() } }) { Text("Tentar novamente") }
                    }
                    else -> SelectionContainer {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text(text.take(20000), fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 18.sp, color = Color(0xFF2C1A1D))
                            if (text.length > 20000) Text("Pré-visualização abreviada. A exportação inclui o texto completo.", fontSize = 12.sp, color = Color(0xFF846D70))
                        }
                    }
                }
            }
            if (feedback.isNotBlank()) Text(feedback, fontSize = 12.sp, color = Color(0xFF327345))
            if (actionError.isNotBlank()) Text(actionError, fontSize = 12.sp, color = Color(0xFFD72638))
            val ready = !loading && !saving && loadError.isBlank() && text.isNotBlank()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = ready, modifier = Modifier.weight(1f), onClick = {
                    actionError = ""; feedback = ""
                    runCatching {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(documentTitle, text))
                    }.onSuccess { feedback = "Texto copiado." }.onFailure { actionError = "Não foi possível copiar. Guarda antes o ficheiro .txt." }
                }) { Text("Copiar") }
                Button(enabled = ready, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD72638)), onClick = {
                    actionError = ""; feedback = ""
                    runCatching {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, documentTitle)
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(intent, documentTitle))
                    }.onFailure { actionError = "Não foi possível partilhar. Guarda antes o ficheiro .txt." }
                }) { Text("Partilhar") }
            }
            OutlinedButton(enabled = ready, modifier = Modifier.fillMaxWidth(), onClick = {
                actionError = ""; feedback = ""
                val contents = text
                val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(Date())
                saving = true
                scope.launch {
                    try {
                        val staged = withContext(Dispatchers.IO) {
                            File.createTempFile("records-export-", ".txt", context.cacheDir).apply { writeText(contents, Charsets.UTF_8) }
                        }
                        pendingExportPath = staged.absolutePath
                        saveFile.launch("splashcontroll-${if (backup) "backup-recordes" else "melhores-tempos"}-$timestamp.txt")
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) {
                        withContext(Dispatchers.IO) { pendingExportPath?.let { File(it).delete() } }
                        pendingExportPath = null
                        saving = false
                        actionError = "Não foi possível abrir o seletor de ficheiros."
                    }
                }
            }) { Text(if (saving) "A guardar…" else "Guardar ficheiro .txt") }
        }
    }
}
