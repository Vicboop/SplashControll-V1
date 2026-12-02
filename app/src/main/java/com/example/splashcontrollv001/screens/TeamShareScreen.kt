package com.example.splashcontrollv001.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.TeamShareRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun TeamShareScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(TeamShareRepository.State()) }
    var loaded by remember { mutableStateOf(false) }
    var athletes by remember { mutableStateOf<List<AuthRepository.AthleteProfile>>(emptyList()) }
    var groups by remember { mutableStateOf<List<AuthRepository.TrainingGroup>>(emptyList()) }
    var selectedGroupId by rememberSaveable { mutableStateOf<String?>(null) }
    var groupMenuOpen by remember { mutableStateOf(false) }
    var individual by rememberSaveable { mutableStateOf(false) }
    var selectedAthleteId by rememberSaveable { mutableStateOf<String?>(null) }
    var athleteMenuOpen by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("Tempos da equipa") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val isCoach = AuthRepository.currentUser?.accountType == AuthRepository.ACCOUNT_TYPE_COACH

    suspend fun perform(action: suspend () -> TeamShareRepository.State) {
        busy = true; error = ""; message = ""
        try {
            state = action()
            if (!loaded) {
                title = state.title.ifBlank { "Tempos da equipa" }
                individual = state.athleteId != null
                selectedAthleteId = state.athleteId
                selectedGroupId = state.groupId
            }
            loaded = true
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (exception: Exception) { error = exception.message ?: "Não foi possível concluir o pedido." }
        finally { busy = false }
    }
    suspend fun loadState(): TeamShareRepository.State {
        athletes = AuthRepository.getMyAthletes(requireFresh = true)
        groups = AuthRepository.getMyGroups(requireFresh = true)
        return TeamShareRepository.state()
    }
    LaunchedEffect(Unit) {
        if (isCoach) perform { loadState() } else busy = false
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFFFF9F4)).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
            Column {
                Text("Link da equipa", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Tempos de treino e prova", color = Color(0xFF846D70), fontSize = 13.sp)
            }
        }
        if (!isCoach) {
            Text("Apenas o treinador pode gerir o link.")
            return@Column
        }
        if (!state.enabled) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Lock, null, tint = Color(0xFFD72638))
                Text(
                    "Partilha os tempos de um grupo ou atleta por link protegido com palavra-passe.",
                    fontSize = 14.sp,
                    color = Color(0xFF665356)
                )
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth(), color = Color(0xFFD72638))
        if (error.isNotBlank()) Text(error, color = Color(0xFFD72638), fontSize = 13.sp)
        if (!loaded && !busy) TextButton(onClick = { scope.launch { perform { loadState() } } }) { Text("Tentar novamente") }
        if (loaded) {
            if (state.enabled) Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEAE2)), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PARTILHA ATIVA", color = Color(0xFFD72638), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(when {
                        state.groupId != null -> "Grupo: " + (groups.firstOrNull { it.id == state.groupId }?.name ?: "Grupo removido")
                        state.athleteId != null -> "Apenas " + (athletes.firstOrNull { it.id == state.athleteId }?.name ?: "o atleta selecionado")
                        else -> "Partilha geral antiga: escolhe um grupo abaixo para a substituir."
                    }, fontWeight = FontWeight.Bold)
                    Text(state.url, fontSize = 13.sp)
                    if (state.updatedAt > 0) Text("Última sincronização: " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(state.updatedAt)), fontSize = 12.sp, color = Color(0xFF846D70))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(modifier = Modifier.weight(1f), enabled = !busy, onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Link da equipa", state.url))
                            message = "Link copiado. Partilha também a palavra-passe com a equipa."
                        }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD72638))) { Text("Copiar link") }
                        OutlinedButton(enabled = !busy, onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "Consulta os tempos: " + state.url + "\nPede a palavra-passe ao treinador.") }
                            context.startActivity(Intent.createChooser(intent, "Partilhar link"))
                        }) { Text("Partilhar") }
                    }
                    TextButton(enabled = !busy, onClick = { scope.launch { perform { TeamShareRepository.sync() }; if (error.isBlank()) message = "Tempos atualizados." } }) { Text("Sincronizar agora") }
                    TextButton(enabled = !busy, onClick = { scope.launch { perform { TeamShareRepository.disable() }; if (error.isBlank()) message = "Link desativado. O acesso da equipa foi terminado." } }) { Text("Desativar link", color = Color(0xFFD72638)) }
                }
            }
            Text(if (state.enabled) "Configurar partilha" else "Criar link", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("Que tempos queres partilhar?", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !individual, enabled = !busy, onClick = { individual = false }, label = { Text("Um grupo") }, modifier = Modifier.weight(1f))
                FilterChip(selected = individual, enabled = !busy, onClick = { individual = true }, label = { Text("Um atleta") }, modifier = Modifier.weight(1f))
            }
            if (individual) {
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(enabled = !busy && athletes.isNotEmpty(), onClick = { athleteMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(athletes.firstOrNull { it.id == selectedAthleteId }?.name ?: "Escolher atleta", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = athleteMenuOpen, onDismissRequest = { athleteMenuOpen = false }) {
                        athletes.forEach { athlete ->
                            DropdownMenuItem(text = { Text(athlete.name) }, onClick = { selectedAthleteId = athlete.id; athleteMenuOpen = false })
                        }
                    }
                }
                if (athletes.isEmpty()) Text("Cria primeiro um atleta para partilhar tempos individuais.", fontSize = 12.sp, color = Color(0xFF846D70))
            }
            if (!individual) {
                Box(Modifier.fillMaxWidth()) {
                    OutlinedButton(enabled = !busy && groups.isNotEmpty(), onClick = { groupMenuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(groups.firstOrNull { it.id == selectedGroupId }?.name ?: "Escolher grupo / turma", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    DropdownMenu(expanded = groupMenuOpen, onDismissRequest = { groupMenuOpen = false }) {
                        groups.forEach { group ->
                            DropdownMenuItem(text = { Text("${group.name} (${group.athleteIds.size} atletas)") }, onClick = { selectedGroupId = group.id; groupMenuOpen = false })
                        }
                    }
                }
                if (groups.isEmpty()) Text("Cria primeiro uma turma/grupo para partilhar os seus tempos.", fontSize = 12.sp, color = Color(0xFF846D70))
            }
            val requestedAthleteId = if (individual) selectedAthleteId else null
            val requestedGroupId = if (individual) null else selectedGroupId
            val changingScope = state.enabled && (individual && selectedAthleteId == null || requestedAthleteId != state.athleteId || requestedGroupId != state.groupId)
            if (changingScope) Text("Esta seleção vai substituir o link atual. O link anterior deixará de funcionar.", color = Color(0xFF846D70), fontSize = 12.sp)
            AuthTextField(title, { title = it }, "Título da página")
            AuthPasswordField(password, { password = it }, label = "Palavra-passe da equipa")
            AuthPasswordField(confirmPassword, { confirmPassword = it }, label = "Confirmar palavra-passe")
            Text("Mínimo de 10 caracteres. Alterar a palavra-passe termina os acessos anteriores.", color = Color(0xFF846D70), fontSize = 12.sp)
            AuthButton(if (changingScope) "Substituir link" else if (state.enabled) "Guardar alterações" else "Criar link protegido", isLoading = busy, onClick = {
                when {
                    individual && athletes.none { it.id == selectedAthleteId } -> error = "Escolhe o atleta cujos tempos queres partilhar."
                    !individual && groups.none { it.id == selectedGroupId } -> error = "Escolhe o grupo cujos tempos queres partilhar."
                    password.length !in 10..128 -> error = "Usa uma palavra-passe entre 10 e 128 caracteres."
                    password != confirmPassword -> error = "As palavras-passe não coincidem."
                    else -> scope.launch {
                        perform { TeamShareRepository.configure(title, password, requestedAthleteId, requestedGroupId) }
                        if (error.isBlank()) { password = ""; confirmPassword = ""; message = "Link pronto. Copia-o e partilha a palavra-passe com a equipa." }
                    }
                }
            })
        }
        if (message.isNotBlank()) Text(message, color = Color(0xFF327345), fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))
    }
}
