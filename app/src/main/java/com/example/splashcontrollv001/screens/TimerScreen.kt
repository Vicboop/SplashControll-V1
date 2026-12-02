package com.example.splashcontrollv001.screens

import android.content.Context
import android.os.SystemClock
import androidx.core.content.edit
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.auth.personalBestMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

private val timerStyles = listOf("Freestyle", "Backstroke", "Breaststroke", "Butterfly", "Medley")

// Cumulative time + split since previous lap + optional rest taken after this lap
data class LapRecord(val number: Int, val cumulativeMillis: Long, val splitMillis: Long, val restAfterMillis: Long = 0L)

@Composable
fun TimerScreen(
    viewModel: AuthViewModel,
    initialAthletes: List<AuthRepository.AthleteProfile> = emptyList(),
    initialGroups: List<AuthRepository.TrainingGroup> = emptyList(),
    initialSessions: List<AuthRepository.TimerTrainingSession> = emptyList(),
    isLoadingTargets: Boolean = false,
    onAthletesUpdated: (List<AuthRepository.AthleteProfile>) -> Unit = {},
    onOpenAthleteRecord: (String, String, Int) -> Unit
) {
    val context = LocalContext.current
    val userId = viewModel.currentUser?.id.orEmpty()
    // Ensure timers are loaded from disk (if process was recreated) and caught up to current real time immediately
    remember(userId) {
        TimerSessionStore.ensureLoaded(context, userId)
        TimerSessionStore.syncNow()
        true
    }

    var sessionTitle by TimerSessionStore::sessionTitle
    var showTitleEditor by rememberSaveable { mutableStateOf(false) }
    var titleDraft by rememberSaveable { mutableStateOf("") }
    var sessionComment by TimerSessionStore::sessionComment
    var showCommentEditor by rememberSaveable { mutableStateOf(false) }
    var commonStyle by TimerSessionStore::commonStyle
    var commonDistance by TimerSessionStore::commonDistance
    var individualSwim by TimerSessionStore::individualSwim
    var showCommonSwim by remember { mutableStateOf(false) }
    val timers = TimerSessionStore.timers
    val timerListState = rememberLazyListState()
    val athletes = initialAthletes
    val groups = initialGroups
    var recentSessions by remember { mutableStateOf(initialSessions) }
    val recordNotifications = remember { SnackbarHostState() }
    var saveMessage by remember { mutableStateOf("") }
    var showTrainingLog by remember { mutableStateOf(false) }
    var pendingDeleteSession by remember { mutableStateOf<AuthRepository.TimerTrainingSession?>(null) }
    var pendingSaveTimer by remember { mutableStateOf<StopwatchCardState?>(null) }
    val scope = rememberCoroutineScope()
    var workingGroupId by TimerSessionStore::workingGroupId
    val workingGroup = groups.firstOrNull { it.id == workingGroupId }
    val selectableGroups = if (workingGroupId == null) groups else groups.filter { it.id == workingGroupId }
    val selectableAthletes = if (workingGroupId == null) athletes else
        athletes.filter { it.id in workingGroup?.athleteIds.orEmpty() }

    fun persistState() {
        TimerSessionStore.persist(context, userId)
    }

    DisposableEffect(userId) {
        TimerSessionStore.syncNow()
        onDispose {
            TimerSessionStore.persist(context, userId)
        }
    }

    fun selectWorkingGroup(groupId: String?) {
        workingGroupId = groupId
        if (groupId != null) {
            val group = groups.firstOrNull { it.id == groupId }
            if (group != null) {
                // Keep the swimmer attached to a time already underway or recorded.
                timers.filter { it.elapsedMillis == 0L && !it.isRunning && !it.isPaused }.forEach { timer ->
                    timer.selectedAthleteIds.retainAll(group.athleteIds.toSet())
                    if (timer.selectedGroupId != groupId) timer.selectedGroupId = ""
                    if (group.subGroups.none { "$groupId::${it.id}" == timer.selectedSubGroupId }) timer.selectedSubGroupId = ""
                    timer.excludedAthleteIds.retainAll(group.athleteIds.toSet())
                }
            }
        }
        persistState()
    }

    LaunchedEffect(viewModel, userId) {
        recentSessions = viewModel.getRecentTimerTrainingSessions()
    }

    LaunchedEffect(Unit) {
        snapshotFlow { timers.any { it.isRunning || it.isResting } }
            .collectLatest { anyActive ->
                if (!anyActive) return@collectLatest
                while (true) {
                    TimerSessionStore.syncNow()
                    delay(60)
                }
            }
    }

    fun targetAthleteIds(timer: StopwatchCardState): List<String> =
        resolvedTargetAthleteIds(timer, groups)

    fun idsInOtherLanes(timer: StopwatchCardState): Set<String> =
        timers.filter { it.id != timer.id }.flatMap { targetAthleteIds(it) }.toSet()

    // Appends the final split record at the stop point (or Lap 1 if no intermediate laps were pressed)
    fun sealLaps(timer: StopwatchCardState) {
        val prev = timer.laps.lastOrNull()?.cumulativeMillis ?: 0L
        if (timer.elapsedMillis > prev) {
            timer.laps.add(LapRecord(timer.laps.size + 1, timer.elapsedMillis, timer.elapsedMillis - prev))
        }
    }

    fun saveTimer(timer: StopwatchCardState) {
        val athleteIds = targetAthleteIds(timer)
        val groupId = when (timer.targetType) {
            TimerTargetType.Group -> timer.selectedGroupId
            TimerTargetType.SubGroup -> timer.selectedSubGroupId.substringBefore("::").takeIf { timer.selectedSubGroupId.contains("::") }.orEmpty()
            TimerTargetType.Athletes -> workingGroupId.orEmpty()
        }
        val hasTarget = hasValidTarget(timer)
        if (!individualSwim && timerDistanceMeters(timer.distance) <= 0) {
            timer.isPaused = true
            timer.isResting = false
            showCommonSwim = true
            persistState()
            return
        }
        if (!hasTarget || timerDistanceMeters(timer.distance) <= 0) {
            // Restore paused state so the timer card keeps its buttons when the sheet is dismissed
            timer.isPaused = true
            timer.isResting = false
            pendingSaveTimer = timer
            persistState()
            return
        }
        if (timer.elapsedMillis <= 0L) {
            saveMessage = "Inicia o cronómetro antes de guardar."
            return
        }
        val duplicates = idsInOtherLanes(timer).intersect(athleteIds.toSet())
        if (duplicates.isNotEmpty()) {
            val names = athletes.filter { it.id in duplicates }.joinToString(", ") { it.name }
            saveMessage = "Atletas duplicados noutras pistas: $names."
            // Keep the unsaved time on screen so it can be saved after fixing the lanes
            timer.isPaused = true
            timer.isResting = false
            persistState()
            return
        }
        sealLaps(timer)
        // If saving while in rest (or after resting), attach that rest to the last lap and calculate total rest
        if (timer.restMillis > 0L && timer.laps.isNotEmpty() && timer.laps.last().restAfterMillis == 0L) {
            timer.laps[timer.laps.lastIndex] = timer.laps.last().copy(restAfterMillis = timer.restMillis)
        }
        val totalRestMillis = timer.laps.sumOf { it.restAfterMillis }.let { if (it > 0L) it else timer.restMillis }
        val time = formatStopwatch(timer.elapsedMillis)
        val distance = normalizeDistance(timer.distance)
        val savedTitle = timer.title.trim()
        val savedComment = timer.comment.trim()
        // Snapshot now: the card may be reset/restarted before the network call returns
        val savedLaps = timer.laps.map {
            val restSuffix = if (it.restAfterMillis > 0L) " · rest ${formatStopwatch(it.restAfterMillis)}" else ""
            "Lap ${it.number}: split ${formatStopwatch(it.splitMillis)} @ ${formatStopwatch(it.cumulativeMillis)}$restSuffix"
        }
        val savedRest = if (totalRestMillis > 0L) formatStopwatch(totalRestMillis) else ""
        val savedLabel = targetSummary(timer, athletes, groups)
        val savedType = timer.targetType.name
        val savedStyle = timer.style
        timer.targetExpanded = false
        timer.swimExpanded = false
        persistState()
        scope.launch {
            var newRecordIds = emptySet<String>()
            if (athleteIds.isNotEmpty()) {
                val athleteResult = viewModel.saveTrainingTime(
                    athleteIds = athleteIds, style = savedStyle, distance = distance, time = time,
                    title = savedTitle, comment = savedComment, laps = savedLaps,
                    onRecordsSaved = { newRecordIds = it }
                )
                if (athleteResult is AuthRepository.AuthResult.Error) {
                    saveMessage = athleteResult.message
                    return@launch
                }
            }
            if (athleteIds.isNotEmpty()) {
                val recordHolders = athletes.filter { it.id in newRecordIds }.map { it.name }
                if (recordHolders.isNotEmpty()) {
                    scope.launch {
                        recordNotifications.showSnackbar(
                            "Novo recorde! ${recordHolders.joinToString()} · $distance · $time",
                            withDismissAction = true
                        )
                    }
                }
            }
            val sessionResult = viewModel.saveTimerTrainingSession(
                AuthRepository.TimerTrainingSession(
                    targetLabel = savedLabel,
                    targetType = savedType,
                    athleteIds = athleteIds,
                    style = savedStyle,
                    distance = distance,
                    time = time,
                    restTime = savedRest,
                    title = savedTitle,
                    comment = savedComment,
                    laps = savedLaps,
                    groupId = groupId
                )
            )
            if (athleteIds.isNotEmpty()) {
                val refreshedAthletes = viewModel.getMyAthletes()
                if (refreshedAthletes.isNotEmpty()) onAthletesUpdated(refreshedAthletes)
            }
            recentSessions = viewModel.getRecentTimerTrainingSessions()
            saveMessage = when (sessionResult) {
                is AuthRepository.AuthResult.Success -> "Saved $savedStyle $distance — $time"
                is AuthRepository.AuthResult.Error -> sessionResult.message
            }
        }
    }

    fun resumeTimer(timer: StopwatchCardState) {
        val now = SystemClock.elapsedRealtime()
        if (timer.isResting) {
            timer.restMillis += (now - timer.lastRestTickMillis).coerceAtLeast(0L)
            if (timer.laps.isNotEmpty() && timer.restMillis > 0L) {
                timer.laps[timer.laps.lastIndex] = timer.laps.last().copy(restAfterMillis = timer.restMillis)
            }
        }
        timer.lastTickMillis = now
        timer.lastRestTickMillis = now
        timer.isResting = false
        timer.restMillis = 0L
        timer.isPaused = false
        timer.isRunning = true
        persistState()
    }

    fun startTimer(timer: StopwatchCardState) {
        if (timer.isRunning) return
        if (timer.isPaused) {
            resumeTimer(timer)
            return
        }
        val now = SystemClock.elapsedRealtime()
        // Fresh rep: the previous time (and its laps) was already saved
        timer.elapsedMillis = 0L
        timer.laps.clear()
        timer.title = sessionTitle
        timer.lastTickMillis = now
        timer.lastRestTickMillis = now
        timer.restMillis = 0L
        timer.isResting = false
        timer.isPaused = false
        timer.isRunning = true
        persistState()
    }

    fun pauseTimer(timer: StopwatchCardState) {
        val now = SystemClock.elapsedRealtime()
        if (timer.isRunning) timer.elapsedMillis += (now - timer.lastTickMillis).coerceAtLeast(0L)
        timer.lastTickMillis = now
        timer.lastRestTickMillis = now
        timer.isRunning = false
        timer.isResting = false
        timer.isPaused = true
        persistState()
    }

    /** Enters interval rest during a series: freezes swim time (and seals the split) while counting rest time. */
    fun restTimer(timer: StopwatchCardState) {
        val now = SystemClock.elapsedRealtime()
        if (timer.isRunning) timer.elapsedMillis += (now - timer.lastTickMillis).coerceAtLeast(0L)
        sealLaps(timer)
        timer.lastTickMillis = now
        timer.lastRestTickMillis = now
        timer.restMillis = 0L
        timer.isRunning = false
        timer.isResting = true
        timer.isPaused = true
        persistState()
    }

    fun stopTimer(timer: StopwatchCardState, save: Boolean, startRest: Boolean) {
        val now = SystemClock.elapsedRealtime()
        if (timer.isRunning) timer.elapsedMillis += (now - timer.lastTickMillis).coerceAtLeast(0L)
        if (timer.isResting) timer.restMillis += (now - timer.lastRestTickMillis).coerceAtLeast(0L)
        timer.lastTickMillis = now
        timer.lastRestTickMillis = now
        timer.isRunning = false
        timer.isPaused = false
        if (save) {
            timer.isResting = startRest; saveTimer(timer)
        } else {
            timer.isResting = startRest
            persistState()
        }
    }

    fun resetTimer(timer: StopwatchCardState) {
        val now = SystemClock.elapsedRealtime()
        timer.elapsedMillis = 0L
        timer.restMillis = 0L
        timer.isRunning = false
        timer.isPaused = false
        timer.isResting = false
        timer.laps.clear()
        timer.lastTickMillis = now
        timer.lastRestTickMillis = now
        timer.title = sessionTitle
        timer.comment = sessionComment
        persistState()
    }

    fun addLap(timer: StopwatchCardState) {
        val now = SystemClock.elapsedRealtime()
        if (timer.isRunning) {
            timer.elapsedMillis += (now - timer.lastTickMillis).coerceAtLeast(0L)
            timer.lastTickMillis = now
        }
        if (timer.elapsedMillis <= 0L) return
        val prevCumulative = timer.laps.lastOrNull()?.cumulativeMillis ?: 0L
        timer.laps.add(LapRecord(timer.laps.size + 1, timer.elapsedMillis, timer.elapsedMillis - prevCumulative))
        persistState()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth().weight(1f)
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("TIMER", modifier = Modifier.weight(1f), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 30.sp, color = Color(0xFF2C1A1D))
                WorkingGroupPicker(
                    groups = groups,
                    selectedGroupId = workingGroupId,
                    isLoading = isLoadingTargets,
                    onSelect = ::selectWorkingGroup,
                    modifier = Modifier.widthIn(max = 112.dp)
                )
            }
            Text("Cronometra e regista tempos de treino.", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.52f))
            Spacer(Modifier.height(12.dp))
            val canConfigureSwim = timers.none { it.isRunning }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TimerSettingChip(sessionTitle.ifBlank { "Título" }, Modifier.weight(1f), sessionTitle.isNotBlank()) {
                    titleDraft = sessionTitle; showTitleEditor = true
                }
                TimerSettingChip("Comentário", Modifier.weight(1f), sessionComment.isNotBlank()) { showCommentEditor = true }
                TimerSettingChip(if (commonDistance.isBlank()) "Distância" else normalizeDistance(commonDistance), Modifier.weight(1f), commonDistance.isNotBlank(), canConfigureSwim) { showCommonSwim = true }
                TimerSettingChip("≠", Modifier.width(44.dp), individualSwim, canConfigureSwim, "Personalizar estilo e distância por atleta") {
                    individualSwim = !individualSwim
                    if (!individualSwim) timers.forEach { it.style = commonStyle; it.distance = commonDistance }
                    persistState()
                }
            }
            if (commonDistance.isNotBlank() || individualSwim) {
                Spacer(Modifier.height(6.dp))
                Text(if (individualSwim) "Estilo e distância por atleta" else "$commonStyle · ${normalizeDistance(commonDistance)} para todos",
                    fontSize = 10.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.6f))
            }
            Spacer(Modifier.height(12.dp))
            if (saveMessage.isNotBlank()) {
                val isSuccess = saveMessage.startsWith("Saved") || saveMessage.endsWith("saved.")
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(if (isSuccess) Color(0xFF2E7D32).copy(alpha = 0.09f) else Color(0xFFD72638).copy(alpha = 0.09f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isSuccess) Icons.Filled.CheckCircle else Icons.Filled.Info,
                        contentDescription = null,
                        tint = if (isSuccess) Color(0xFF2E7D32) else Color(0xFFD72638),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(saveMessage, fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.76f))
                }
                Spacer(Modifier.height(10.dp))
            }

            val columnCount = if (timers.size <= 2) 1 else 2
            val timerRows = timers.chunked(columnCount)
            LazyColumn(
                state = timerListState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(timerRows, key = { _, row -> row.first().id }) { rowIndex, rowTimers ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowTimers.forEachIndexed { colIndex, timer ->
                            val timerIndex = rowIndex * columnCount + colIndex
                            key(timer.id) {
                                StopwatchCard(
                                    timer = timer,
                                    index = timerIndex + 1,
                                    totalLanes = timers.size,
                                    individualSwim = individualSwim,
                                    athletes = athletes,
                                    groups = groups,
                                    selectableAthletes = selectableAthletes,
                                    selectableGroups = selectableGroups,
                                    isLoadingTargets = isLoadingTargets,
                                    otherLaneAthleteIds = idsInOtherLanes(timer),
                                    modifier = Modifier.weight(1f),
                                    onStartStop = {
                                        when {
                                            timer.isRunning -> pauseTimer(timer)
                                            timer.isPaused -> resumeTimer(timer)
                                            else -> startTimer(timer)
                                        }
                                    },
                                    onSave = { stopTimer(timer, save = true, startRest = true) },
                                    onLap = { addLap(timer) },
                                    onRest = { restTimer(timer) },
                                    onReset = { resetTimer(timer) },
                                    onDelete = {
                                        if (timers.size > 1) {
                                            timers.remove(timer)
                                            persistState()
                                        }
                                    },
                                    onOpenAthleteRecord = onOpenAthleteRecord,
                                    onConfigChanged = ::persistState
                                )
                            }
                        }
                        repeat(columnCount - rowTimers.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        SnackbarHost(recordNotifications, modifier = Modifier.padding(horizontal = 16.dp))
        TimerControlsCard(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp),
            onAdd = {
                timers.add(StopwatchCardState(id = (timers.maxOfOrNull { it.id } ?: 0) + 1, initialTitle = sessionTitle).apply {
                    style = commonStyle
                    distance = commonDistance
                    comment = sessionComment
                })
                persistState()
                val columns = if (timers.size <= 2) 1 else 2
                timerListState.requestScrollToItem((timers.size - 1) / columns)
            },
            onStartAll = { timers.forEach(::startTimer) },
            onStopAll = { timers.forEach { stopTimer(it, save = it.isRunning || it.isPaused, startRest = false) } },
            onViewLog = { showTrainingLog = true },
            onResetAll = { timers.forEach(::resetTimer); saveMessage = "" }
        )
    }

    if (showTitleEditor) {
        fun applyTitle() {
            sessionTitle = titleDraft.trim()
            timers.forEach { it.title = sessionTitle }
            showTitleEditor = false
            persistState()
        }
        AlertDialog(
            onDismissRequest = { showTitleEditor = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = Color(0xFFFFF9F4),
            icon = {
                Box(Modifier.size(48.dp).background(Color(0xFFD72638).copy(alpha = 0.1f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = Color(0xFFD72638))
                }
            },
            title = { Text("Título do treino", fontWeight = FontWeight.Bold, color = Color(0xFF2C1A1D)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Um título para os tempos de todos os atletas.", fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.6f))
                    OutlinedTextField(
                        value = titleDraft, onValueChange = { titleDraft = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        placeholder = { Text("Ex.: Série de velocidade", fontSize = 14.sp) },
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFD72638), cursorColor = Color(0xFFD72638)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { applyTitle() })
                    )
                    if (sessionTitle.isNotBlank()) TextButton(onClick = { titleDraft = ""; applyTitle() }) {
                        Text("Remover título", color = Color(0xFFD72638))
                    }
                }
            },
            confirmButton = {
                Button(onClick = { applyTitle() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD72638))) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showTitleEditor = false }) { Text("Cancelar", color = Color(0xFF2C1A1D)) } }
        )
    }

    if (showCommentEditor) TimerNoteDialog(
        title = "Comentário do treino", initialValue = sessionComment, multiline = true,
        onDismiss = { showCommentEditor = false }, onSave = { value ->
            sessionComment = value; timers.forEach { it.comment = value }; showCommentEditor = false
            persistState()
        }
    )
    if (showCommonSwim) TimerSwimDialog(
        title = "Estilo e distância para todos", initialStyle = commonStyle, initialDistance = commonDistance,
        onDismiss = { showCommonSwim = false }, onSave = { style, distance ->
            commonStyle = style; commonDistance = distance
            timers.forEach { it.style = style; it.distance = distance }
            showCommonSwim = false
            persistState()
        }
    )

    if (showTrainingLog) {
        TrainingLogSheet(
            sessions = recentSessions,
            onDismiss = { showTrainingLog = false },
            onDelete = { pendingDeleteSession = it }
        )
    }

    pendingDeleteSession?.let { session ->
        DeleteSessionDialog(
            session = session,
            onDismiss = { pendingDeleteSession = null },
            onConfirm = { removeFromAthletes ->
                pendingDeleteSession = null
                scope.launch {
                    val result = viewModel.deleteTimerTrainingSession(session, removeFromAthletes)
                    recentSessions = viewModel.getRecentTimerTrainingSessions()
                    saveMessage = when (result) {
                        is AuthRepository.AuthResult.Success -> "Resultado apagado."
                        is AuthRepository.AuthResult.Error -> result.message
                    }
                }
            }
        )
    }

    pendingSaveTimer?.let { timer ->
        SaveTargetSheet(
            allowIndividualSwim = individualSwim,
            timer = timer,
            athletes = selectableAthletes,
            groups = selectableGroups,
            isLoadingTargets = isLoadingTargets,
            otherLaneAthleteIds = idsInOtherLanes(timer),
            onConfirm = {
                pendingSaveTimer = null
                stopTimer(timer, save = true, startRest = true)
            },
            onDismiss = { pendingSaveTimer = null }
        )
    }
}

private enum class TimerTargetType { Athletes, Group, SubGroup }

private object TimerSessionStore {
    private const val PREFS_NAME = "splash_timer_session_store"
    private const val KEY_PREFIX = "timer_session_v1_"

    var loadedUserKey: String? = null
        private set

    var sessionTitle by mutableStateOf("")
    var sessionComment by mutableStateOf("")
    var commonStyle by mutableStateOf(timerStyles.first())
    var commonDistance by mutableStateOf("")
    var individualSwim by mutableStateOf(false)
    var workingGroupId by mutableStateOf<String?>(null)
    val timers = mutableStateListOf<StopwatchCardState>()

    private fun defaultTimer(): StopwatchCardState =
        StopwatchCardState(id = 1, initialTitle = sessionTitle).apply {
            style = commonStyle
            distance = commonDistance
            comment = sessionComment
        }

    fun syncNow(nowElapsed: Long = SystemClock.elapsedRealtime()) {
        timers.forEach { timer ->
            if (timer.isRunning) {
                val delta = (nowElapsed - timer.lastTickMillis).coerceAtLeast(0L)
                if (delta > 0L) {
                    timer.elapsedMillis += delta
                    timer.lastTickMillis = nowElapsed
                }
            } else if (timer.isResting) {
                val delta = (nowElapsed - timer.lastRestTickMillis).coerceAtLeast(0L)
                if (delta > 0L) {
                    timer.restMillis += delta
                    timer.lastRestTickMillis = nowElapsed
                }
            }
        }
    }

    fun ensureLoaded(context: Context, userId: String) {
        val key = userId.ifBlank { "default" }
        if (loadedUserKey == key && timers.isNotEmpty()) {
            syncNow()
            return
        }
        loadedUserKey = key
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_PREFIX$key", null)
        if (raw.isNullOrBlank()) {
            sessionTitle = ""
            sessionComment = ""
            commonStyle = timerStyles.first()
            commonDistance = ""
            individualSwim = false
            workingGroupId = null
            timers.clear()
            timers.add(defaultTimer())
            return
        }
        runCatching {
            val root = JSONObject(raw)
            val savedElapsed = root.optLong("savedAtElapsedRealtime", 0L)
            val savedWall = root.optLong("savedAtWallClockMillis", 0L)
            val nowElapsed = SystemClock.elapsedRealtime()
            val nowWall = System.currentTimeMillis()
            val elapsedDiff = nowElapsed - savedElapsed
            val wallDiff = (nowWall - savedWall).coerceAtLeast(0L)
            val awayMillis = if (savedElapsed > 0L && elapsedDiff >= 0L && abs(elapsedDiff - wallDiff) < 10_000L) {
                elapsedDiff
            } else if (savedWall > 0L) {
                wallDiff
            } else {
                0L
            }

            sessionTitle = root.optString("sessionTitle", "")
            sessionComment = root.optString("sessionComment", "")
            commonStyle = root.optString("commonStyle", timerStyles.first()).takeIf { it in timerStyles } ?: timerStyles.first()
            commonDistance = root.optString("commonDistance", "")
            individualSwim = root.optBoolean("individualSwim", false)
            workingGroupId = root.optString("workingGroupId", "").takeIf { it.isNotBlank() }

            val restoredTimers = mutableListOf<StopwatchCardState>()
            val arr = root.optJSONArray("timers") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val isRunning = obj.optBoolean("isRunning", false)
                val isPaused = obj.optBoolean("isPaused", false)
                val isResting = obj.optBoolean("isResting", false)
                val baseElapsed = obj.optLong("elapsedMillis", 0L)
                val baseRest = obj.optLong("restMillis", 0L)
                val card = StopwatchCardState(
                    id = obj.optInt("id", i + 1),
                    initialTitle = obj.optString("title", sessionTitle)
                ).apply {
                    this.elapsedMillis = if (isRunning) baseElapsed + awayMillis else baseElapsed
                    this.restMillis = if (isResting) baseRest + awayMillis else baseRest
                    this.lastTickMillis = nowElapsed
                    this.lastRestTickMillis = nowElapsed
                    this.isRunning = isRunning
                    this.isPaused = isPaused
                    this.isResting = isResting
                    this.targetType = runCatching {
                        TimerTargetType.valueOf(obj.optString("targetType", TimerTargetType.Athletes.name))
                    }.getOrDefault(TimerTargetType.Athletes)
                    this.selectedGroupId = obj.optString("selectedGroupId", "")
                    this.selectedSubGroupId = obj.optString("selectedSubGroupId", "")
                    this.style = obj.optString("style", commonStyle).takeIf { it in timerStyles } ?: commonStyle
                    this.distance = obj.optString("distance", commonDistance)
                    this.comment = obj.optString("comment", sessionComment)

                    val selIds = obj.optJSONArray("selectedAthleteIds")
                    if (selIds != null) {
                        for (j in 0 until selIds.length()) {
                            selIds.optString(j).takeIf { it.isNotBlank() }?.let { selectedAthleteIds.add(it) }
                        }
                    }
                    val excIds = obj.optJSONArray("excludedAthleteIds")
                    if (excIds != null) {
                        for (j in 0 until excIds.length()) {
                            excIds.optString(j).takeIf { it.isNotBlank() }?.let { excludedAthleteIds.add(it) }
                        }
                    }
                    val lapsArr = obj.optJSONArray("laps")
                    if (lapsArr != null) {
                        for (j in 0 until lapsArr.length()) {
                            val lapObj = lapsArr.optJSONObject(j) ?: continue
                            laps.add(
                                LapRecord(
                                    number = lapObj.optInt("number", j + 1),
                                    cumulativeMillis = lapObj.optLong("cumulativeMillis", 0L),
                                    splitMillis = lapObj.optLong("splitMillis", 0L),
                                    restAfterMillis = lapObj.optLong("restAfterMillis", 0L)
                                )
                            )
                        }
                    }
                }
                restoredTimers.add(card)
            }
            timers.clear()
            if (restoredTimers.isEmpty()) {
                timers.add(defaultTimer())
            } else {
                timers.addAll(restoredTimers)
            }
        }.onFailure {
            if (timers.isEmpty()) timers.add(defaultTimer())
        }
    }

    fun persist(context: Context, userId: String) {
        val key = userId.ifBlank { loadedUserKey ?: "default" }
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        syncNow(nowElapsed)

        val root = JSONObject().apply {
            put("savedAtElapsedRealtime", nowElapsed)
            put("savedAtWallClockMillis", nowWall)
            put("sessionTitle", sessionTitle)
            put("sessionComment", sessionComment)
            put("commonStyle", commonStyle)
            put("commonDistance", commonDistance)
            put("individualSwim", individualSwim)
            put("workingGroupId", workingGroupId.orEmpty())

            val arr = JSONArray()
            timers.forEach { t ->
                val obj = JSONObject().apply {
                    put("id", t.id)
                    put("elapsedMillis", t.elapsedMillis)
                    put("restMillis", t.restMillis)
                    put("isRunning", t.isRunning)
                    put("isPaused", t.isPaused)
                    put("isResting", t.isResting)
                    put("targetType", t.targetType.name)
                    put("selectedGroupId", t.selectedGroupId)
                    put("selectedSubGroupId", t.selectedSubGroupId)
                    put("style", t.style)
                    put("distance", t.distance)
                    put("title", t.title)
                    put("comment", t.comment)
                    put("selectedAthleteIds", JSONArray(t.selectedAthleteIds.toList()))
                    put("excludedAthleteIds", JSONArray(t.excludedAthleteIds.toList()))
                    val lapsArr = JSONArray()
                    t.laps.forEach { lap ->
                        lapsArr.put(
                            JSONObject().apply {
                                put("number", lap.number)
                                put("cumulativeMillis", lap.cumulativeMillis)
                                put("splitMillis", lap.splitMillis)
                                put("restAfterMillis", lap.restAfterMillis)
                            }
                        )
                    }
                    put("laps", lapsArr)
                }
                arr.put(obj)
            }
            put("timers", arr)
        }

        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString("$KEY_PREFIX$key", root.toString())
            }
    }
}

private enum class TimerDensity { XL, L, M, S }
private val TimerDensity.compact get() = this == TimerDensity.M || this == TimerDensity.S
private val TimerDensity.cardPad get() = when (this) { TimerDensity.XL -> 16.dp; TimerDensity.L -> 14.dp; TimerDensity.M -> 10.dp; TimerDensity.S -> 8.dp }
private val TimerDensity.elemGap get() = when (this) { TimerDensity.XL -> 10.dp; TimerDensity.L -> 8.dp; TimerDensity.M -> 5.dp; TimerDensity.S -> 4.dp }
private val TimerDensity.labelSp get() = when (this) { TimerDensity.XL -> 12.sp; TimerDensity.L -> 10.sp; TimerDensity.M -> 8.sp; TimerDensity.S -> 7.sp }
private val TimerDensity.summarySp get() = when (this) { TimerDensity.XL -> 13.sp; TimerDensity.L -> 11.sp; TimerDensity.M -> 9.sp; TimerDensity.S -> 8.sp }
private val TimerDensity.closeBtnDp get() = when (this) { TimerDensity.XL -> 24.dp; TimerDensity.L -> 22.dp; TimerDensity.M -> 20.dp; TimerDensity.S -> 18.dp }
private val TimerDensity.closeIconDp get() = when (this) { TimerDensity.XL -> 14.dp; TimerDensity.L -> 13.dp; TimerDensity.M -> 12.dp; TimerDensity.S -> 10.dp }

private class StopwatchCardState(id: Int, initialTitle: String = "") {
    val id = id
    var elapsedMillis by mutableLongStateOf(0L)
    var lastTickMillis by mutableLongStateOf(SystemClock.elapsedRealtime())
    var restMillis by mutableLongStateOf(0L)
    var lastRestTickMillis by mutableLongStateOf(SystemClock.elapsedRealtime())
    var isRunning by mutableStateOf(false)
    var isPaused by mutableStateOf(false)
    var isResting by mutableStateOf(false)
    var targetType by mutableStateOf(TimerTargetType.Athletes)
    var selectedGroupId by mutableStateOf("")
    var selectedSubGroupId by mutableStateOf("")
    var targetExpanded by mutableStateOf(false)
    var swimExpanded by mutableStateOf(false)
    var style by mutableStateOf(timerStyles.first())
    var distance by mutableStateOf("")
    var title by mutableStateOf(initialTitle)
    var comment by mutableStateOf("")
    val selectedAthleteIds = mutableStateListOf<String>()
    val excludedAthleteIds = mutableStateListOf<String>()
    val laps = mutableStateListOf<LapRecord>()
}

// ── Controls card ──────────────────────────────────────────────────────────────

@Composable
private fun TimerControlsCard(
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
    onStartAll: () -> Unit,
    onStopAll: () -> Unit,
    onViewLog: () -> Unit,
    onResetAll: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(Color.White.copy(alpha = 0.86f))
            .padding(vertical = 8.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TimerRoundButton(Icons.Filled.Add, "Adicionar", Color(0xFFD72638), TimerDensity.L, onAdd, Modifier.weight(1f))
        TimerRoundButton(Icons.Filled.PlayArrow, "Iniciar todos", Color(0xFF2C1A1D), TimerDensity.L, onStartAll, Modifier.weight(1f))
        TimerRoundButton(Icons.Filled.Stop, "Parar todos", Color(0xFF7A4A2D), TimerDensity.L, onStopAll, Modifier.weight(1f))
        TimerRoundButton(Icons.Filled.Flag, "Histórico", Color(0xFF2C1A1D), TimerDensity.L, onViewLog, Modifier.weight(1f))
        TimerRoundButton(Icons.Filled.Refresh, "Repor", Color(0xFFD72638), TimerDensity.L, onResetAll, Modifier.weight(1f))
    }
}

// ── Stopwatch card ─────────────────────────────────────────────────────────────

@Composable
private fun StopwatchCard(
    timer: StopwatchCardState,
    index: Int,
    totalLanes: Int,
    individualSwim: Boolean,
    athletes: List<AuthRepository.AthleteProfile>,
    groups: List<AuthRepository.TrainingGroup>,
    selectableAthletes: List<AuthRepository.AthleteProfile>,
    selectableGroups: List<AuthRepository.TrainingGroup>,
    isLoadingTargets: Boolean,
    otherLaneAthleteIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
    onStartStop: () -> Unit,
    onSave: () -> Unit,
    onLap: () -> Unit,
    onRest: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    onOpenAthleteRecord: (String, String, Int) -> Unit,
    onConfigChanged: () -> Unit = {}
) {
    val density = when {
        totalLanes <= 1 -> TimerDensity.XL
        totalLanes == 2 -> TimerDensity.L
        totalLanes <= 4 -> TimerDensity.M
        else -> TimerDensity.S
    }
    var showTargetPicker by remember { mutableStateOf(false) }
    var showSwimPicker by remember { mutableStateOf(false) }
    val canConfigure = !timer.isRunning && !timer.isPaused
    if (showTargetPicker) AlertDialog(
        onDismissRequest = { showTargetPicker = false; onConfigChanged() },
        containerColor = Color(0xFFFFF9F4), shape = RoundedCornerShape(24.dp),
        title = { Text("Selecionar atletas", fontWeight = FontWeight.Bold) },
        text = { Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            TimerTargetPicker(timer, selectableAthletes, selectableGroups, isLoadingTargets, otherLaneAthleteIds)
        } },
        confirmButton = {
            TextButton(onClick = {
                showTargetPicker = false
                onConfigChanged()
            }) {
                Text("Concluir", color = Color(0xFFD72638))
            }
        }
    )
    if (showSwimPicker && individualSwim) TimerSwimDialog(
        title = "Estilo e distância", initialStyle = timer.style, initialDistance = timer.distance,
        onDismiss = { showSwimPicker = false }, onSave = { style, distance -> timer.style = style; timer.distance = distance; showSwimPicker = false; onConfigChanged() }
    )
    val dense = density.compact
    val timeSize = when (density) {
        TimerDensity.XL -> if (timer.isRunning) 72.sp else if (timer.isPaused) 64.sp else 56.sp
        TimerDensity.L  -> if (timer.isRunning) 48.sp else if (timer.isPaused) 42.sp else 36.sp
        TimerDensity.M  -> if (timer.isRunning) 30.sp else if (timer.isPaused) 27.sp else 24.sp
        TimerDensity.S  -> if (timer.isRunning) 22.sp else if (timer.isPaused) 20.sp else 18.sp
    }
    val associatedAthlete = resolvedTargetAthleteIds(timer, groups).distinct().singleOrNull()
        ?.let { id -> athletes.firstOrNull { it.id == id } }
    val personalBest = remember(associatedAthlete, timer.style, timer.distance) {
        associatedAthlete?.personalBestMillis(timer.style, timerDistanceMeters(timer.distance))
    }
    val associatedAthleteName = associatedAthlete?.name
        ?.takeIf { it.isNotBlank() }
    val laneLabel = associatedAthleteName ?: "Pista $index"
    val gap = density.elemGap

    val stripColor = when {
        timer.isRunning -> Color(0xFFD72638)
        timer.isResting -> Color(0xFF7A4A2D).copy(alpha = 0.65f)
        timer.isPaused -> Color(0xFFFF6B00)
        else -> Color.Transparent
    }
    val stateLabel = when {
        timer.isRunning -> "RUN"
        timer.isResting -> "REST"
        timer.isPaused -> "PAUSE"
        else -> "STOP"
    }
    val stateColor = when {
        timer.isRunning -> Color(0xFFD72638)
        timer.isResting -> Color(0xFF7A4A2D)
        timer.isPaused -> Color(0xFFFF6B00)
        else -> Color(0xFF2C1A1D).copy(alpha = 0.30f)
    }

    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(Color.White),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // ── State strip ──
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(stripColor))

        Column(
            modifier = Modifier.padding(density.cardPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

        // ── Header ──
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).clickable(enabled = canConfigure) { showTargetPicker = true }) {
                val hasConflict = otherLaneAthleteIds.isNotEmpty() && timer.targetType == TimerTargetType.Athletes &&
                    timer.selectedAthleteIds.any { it in otherLaneAthleteIds }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFD72638).copy(alpha = 0.10f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            buildAnnotatedString {
                                append(laneLabel)
                                if (individualSwim && (timer.isRunning || timer.isPaused)) {
                                    withStyle(SpanStyle(color = Color(0xFF2C1A1D).copy(alpha = 0.55f), fontSize = density.labelSp * 0.8f, fontWeight = FontWeight.Normal)) {
                                        append(" · ${buildSwimSummary(timer)}")
                                    }
                                }
                            },
                            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black,
                            fontSize = density.labelSp, color = Color(0xFFD72638),
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasConflict) {
                        Box(
                            modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFFF6B00).copy(alpha = 0.15f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text("! DUPLIC.", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp * 0.75f, color = Color(0xFFFF6B00))
                        }
                    }
                }
                if (!timer.isRunning && associatedAthleteName == null && hasValidTarget(timer)) {
                    Text(
                        targetSummary(timer, athletes, groups), fontFamily = FontFamily.Serif,
                        fontSize = density.summarySp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f), maxLines = 1
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(6.dp))
                        .background(stateColor.copy(alpha = 0.10f))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Text(stateLabel, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp, color = stateColor)
                }
                if (totalLanes > 1) {
                    Box(
                        modifier = Modifier
                            .size(density.closeBtnDp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFEFE4))
                            .clickable { onDelete() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, null, tint = Color(0xFFD72638), modifier = Modifier.size(density.closeIconDp))
                    }
                }
            }
        }

        Spacer(Modifier.height(if (density == TimerDensity.XL) 8.dp else 4.dp))

        // ── Main time display ──
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TimerReadout(
                time = formatStopwatch(timer.elapsedMillis),
                preferredSize = timeSize,
                modifier = Modifier.weight(1f)
            )
            if (personalBest != null && associatedAthlete != null) {
                Text(
                    formatStopwatch(personalBest),
                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = "Abrir este tempo no perfil do atleta") {
                            onOpenAthleteRecord(associatedAthlete.id, timer.style, timerDistanceMeters(timer.distance))
                        }
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    color = Color(0xFFC65365),
                    fontSize = density.summarySp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
        if (!timer.isRunning && density != TimerDensity.S && (timer.isResting || timer.restMillis > 0L)) {
            RestTimeBadge(timer.restMillis)
        }

        // Show pace immediately on Pause or Stop all, even before saving.
        if (!timer.isRunning && timer.elapsedMillis > 0L) {
            Spacer(Modifier.height(6.dp))
            CompletionBadge(timer.style, normalizeDistance(timer.distance), swimPace(timer.elapsedMillis, timer.distance), showSwim = individualSwim)
        }

        if (canConfigure) {
            if (!hasValidTarget(timer)) {
                Spacer(Modifier.height(gap))
                TimerSettingChip("Escolher atletas", Modifier.fillMaxWidth()) { showTargetPicker = true }
            }
            if (individualSwim) {
                Spacer(Modifier.height(gap))
                TimerSettingChip(buildSwimSummary(timer), Modifier.fillMaxWidth(), true) { showSwimPicker = true }
            }
        }

        // ── Live lap badge (while running — shows LAP 1 from start, then last lap + current lap) ──
        if (timer.isRunning && timer.elapsedMillis > 0L) {
            Spacer(Modifier.height(gap))
            val lastLap = timer.laps.lastOrNull()
            LiveLapBadge(lastLap, timer.elapsedMillis - (lastLap?.cumulativeMillis ?: 0L), density)
        }

        // ── Splits display (paused / stopped — always shows at least Lap 1) ──
        if (!timer.isRunning && timer.elapsedMillis > 0L) {
            Spacer(Modifier.height(gap))
            val lastCumulative = timer.laps.lastOrNull()?.cumulativeMillis ?: 0L
            val displayLaps = when {
                timer.laps.isEmpty() -> listOf(LapRecord(1, timer.elapsedMillis, timer.elapsedMillis))
                timer.elapsedMillis > lastCumulative ->
                    timer.laps.toList() + LapRecord(timer.laps.size + 1, timer.elapsedMillis, timer.elapsedMillis - lastCumulative)
                else -> timer.laps.toList()
            }
            LapsDisplay(
                laps = displayLaps,
                totalDistanceMeters = timerDistanceMeters(timer.distance),
                density = density
            )
        }

        // ── Buttons ──
        Spacer(Modifier.height(gap))
        Row(
            horizontalArrangement = Arrangement.spacedBy(
                when (density) { TimerDensity.XL -> 14.dp; TimerDensity.L -> 10.dp; TimerDensity.M -> 7.dp; TimerDensity.S -> 5.dp }
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                timer.isRunning -> {
                    TimerRoundButton(Icons.Filled.Pause, "Pause", Color(0xFFD72638), density, onStartStop)
                    TimerRoundButton(Icons.Filled.Flag, "Lap", Color(0xFF2C1A1D), density, onLap)
                    TimerRoundButton(Icons.Filled.Timer, "Rest", Color(0xFF7A4A2D), density, onRest)
                }
                timer.isPaused -> {
                    TimerRoundButton(Icons.Filled.PlayArrow, "Resume", Color(0xFF2E7D32), density, onStartStop)
                    TimerRoundButton(Icons.Filled.Done, "Save", Color(0xFFD72638), density, onSave)
                    TimerRoundButton(Icons.Filled.Refresh, "Reset", Color(0xFF7A4A2D), density, onReset)
                }
                else -> {
                    TimerRoundButton(Icons.Filled.PlayArrow, "Start", Color(0xFFD72638), density, onStartStop)
                }
            }
        }

        } // end inner content Column
    }   // end outer card Column
}

// ── Live lap badge (shown during running) ──────────────────────────────────────

@Composable
private fun LiveLapBadge(lastLap: LapRecord?, currentLapMillis: Long, density: TimerDensity) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFFFEFE4))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (lastLap == null) {
            Text("LAP 1", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
            Text(formatStopwatch(currentLapMillis), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.summarySp, color = Color(0xFFD72638))
        } else {
            Column {
                Text("LAP ${lastLap.number}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                Text(formatStopwatch(lastLap.splitMillis), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.summarySp, color = Color(0xFFD72638))
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("LAP ${lastLap.number + 1}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                Text(formatStopwatch(currentLapMillis), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.summarySp, color = Color(0xFF2C1A1D).copy(alpha = 0.7f))
            }
        }
    }
}

// ── Splits detail (stopped, single mode) ──────────────────────────────────────

@Composable
private fun LapsDisplay(
    laps: List<LapRecord>,
    totalDistanceMeters: Int,
    density: TimerDensity
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("SPLITS", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp, color = Color(0xFF2C1A1D).copy(alpha = 0.40f))

        laps.forEachIndexed { i, lap ->
            val estimatedMeters: Int = if (totalDistanceMeters > 0)
                ((totalDistanceMeters.toDouble() * lap.number) / laps.size).roundToInt() else 0
            val delta = if (i > 0) lap.splitMillis - laps[i - 1].splitMillis else null

            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFFEFE4))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        if (estimatedMeters > 0) "≈${estimatedMeters}m" else "LAP ${lap.number}",
                        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black,
                        fontSize = density.labelSp * 0.75f, color = Color(0xFF2C1A1D).copy(alpha = 0.42f)
                    )
                    if (density != TimerDensity.S) {
                        val restInfo = if (lap.restAfterMillis > 0L) " · rest ${formatStopwatch(lap.restAfterMillis)}" else ""
                        Text(
                            "${formatStopwatch(lap.cumulativeMillis)}$restInfo",
                            fontFamily = FontFamily.Serif, fontSize = density.labelSp * 0.85f, color = Color(0xFF2C1A1D).copy(alpha = 0.68f)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (delta != null && density != TimerDensity.S) {
                        val faster = delta < 0
                        Text(
                            "${if (faster) "−" else "+"}${formatSplitDelta(abs(delta))}",
                            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp,
                            color = if (faster) Color(0xFF2E7D32) else Color(0xFFD72638)
                        )
                    }
                    Text(
                        formatStopwatch(lap.splitMillis),
                        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black,
                        fontSize = density.summarySp, color = Color(0xFF2C1A1D)
                    )
                }
            }
        }

        if (laps.size >= 2) SplitAnalysisBadge(laps)
    }
}

// ── First-half vs second-half analysis ────────────────────────────────────────

@Composable
private fun SplitAnalysisBadge(laps: List<LapRecord>) {
    val half = laps.size / 2
    val outMillis = laps[half - 1].cumulativeMillis
    val inMillis = laps.last().cumulativeMillis - outMillis
    val delta = inMillis - outMillis          // negative = faster second half
    val isNegSplit = delta < 0               // negative split = swimmer accelerated
    val accent = if (isNegSplit) Color(0xFF2E7D32) else Color(0xFF7A4A2D)

    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2C1A1D).copy(alpha = 0.05f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                if (isNegSplit) "NEGATIVE SPLIT" else "POSITIVE SPLIT",
                fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 7.sp, color = accent
            )
            Text(
                "OUT ${formatStopwatch(outMillis)}  ·  IN ${formatStopwatch(inMillis)}",
                fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp,
                color = Color(0xFF2C1A1D).copy(alpha = 0.60f)
            )
        }
        Text(
            "${if (isNegSplit) "−" else "+"}${formatSplitDelta(abs(delta))}",
            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 16.sp, color = accent
        )
    }
}

// ── Target picker ─────────────────────────────────────────────────────────────

@Composable
private fun TimerTargetPicker(
    timer: StopwatchCardState,
    athletes: List<AuthRepository.AthleteProfile>,
    groups: List<AuthRepository.TrainingGroup>,
    isLoadingTargets: Boolean,
    otherLaneAthleteIds: Set<String> = emptySet()
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filteredAthletes = remember(athletes, query) {
        athletes.filter { it.name.contains(query.trim(), ignoreCase = true) }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        TargetTypeSegmented(timer.targetType) { type ->
            when (type) {
                TimerTargetType.Athletes -> { timer.targetType = type; timer.selectedGroupId = ""; timer.selectedSubGroupId = ""; timer.excludedAthleteIds.clear() }
                TimerTargetType.Group    -> { timer.targetType = type; timer.selectedAthleteIds.clear(); timer.selectedSubGroupId = ""; timer.excludedAthleteIds.clear() }
                TimerTargetType.SubGroup -> { timer.targetType = type; timer.selectedAthleteIds.clear(); timer.selectedGroupId = ""; timer.excludedAthleteIds.clear() }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (timer.targetType == TimerTargetType.Athletes && athletes.isNotEmpty()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Pesquisar atleta") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        androidx.compose.material3.IconButton(onClick = { query = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Limpar pesquisa")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
        }
        SelectionCanvas(vertical = timer.targetType == TimerTargetType.Athletes) {
            when {
                isLoadingTargets -> ChoiceChip("A carregar…", false) {}
                timer.targetType == TimerTargetType.Athletes && athletes.isEmpty() -> ChoiceChip("Sem atletas", false) {}
                timer.targetType == TimerTargetType.Group && groups.isEmpty() -> ChoiceChip("Sem grupos", false) {}
                timer.targetType == TimerTargetType.SubGroup && groups.flatMap { it.subGroups }.isEmpty() -> ChoiceChip("Sem subgrupos", false) {}
                timer.targetType == TimerTargetType.Athletes && filteredAthletes.isEmpty() -> Text("Sem resultados", Modifier.padding(8.dp))
                timer.targetType == TimerTargetType.Athletes -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredAthletes.chunked(2).forEach { pair ->
                            Row(
                                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { athlete ->
                                    val selected = athlete.id in timer.selectedAthleteIds
                                    val enabled = selected || athlete.id !in otherLaneAthleteIds
                                    Box(
                                        modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) Color(0xFFFBE0E4) else Color.White)
                                            .selectable(selected = selected, enabled = enabled) {
                                                toggleTimerAthlete(timer, athlete.id, athletes)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            athlete.name,
                                            color = when {
                                                selected -> Color(0xFFA81629)
                                                enabled -> Color(0xFF2C1A1D)
                                                else -> Color(0xFF8B7D7F)
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            lineHeight = 15.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                timer.targetType == TimerTargetType.Group -> groups.forEach { g ->
                    ChoiceChip("${g.name.uppercase()} (${g.athleteIds.size})", timer.selectedGroupId == g.id) {
                        if (timer.selectedGroupId != g.id) timer.excludedAthleteIds.clear()
                        timer.selectedGroupId = g.id
                    }
                }
                else -> groups.forEach { g ->
                    g.subGroups.forEach { sg ->
                        val id = "${g.id}::${sg.id}"
                        ChoiceChip("${g.name.uppercase()} / ${sg.name.uppercase()}", timer.selectedSubGroupId == id) {
                            if (timer.selectedSubGroupId != id) timer.excludedAthleteIds.clear()
                            timer.selectedSubGroupId = id
                        }
                    }
                }
            }
        }
    }
}

private fun hasValidTarget(timer: StopwatchCardState): Boolean = when (timer.targetType) {
    TimerTargetType.Athletes -> timer.selectedAthleteIds.isNotEmpty()
    TimerTargetType.Group -> timer.selectedGroupId.isNotBlank()
    TimerTargetType.SubGroup -> timer.selectedSubGroupId.isNotBlank()
}

// Group and subgroup times are saved only to the group's own history, never to individual athletes.
private fun resolvedTargetAthleteIds(timer: StopwatchCardState, groups: List<AuthRepository.TrainingGroup>): List<String> =
    when (timer.targetType) {
        TimerTargetType.Athletes -> timer.selectedAthleteIds.toList().filter { it !in timer.excludedAthleteIds }
        TimerTargetType.Group, TimerTargetType.SubGroup -> emptyList()
    }

private fun targetSummary(timer: StopwatchCardState, athletes: List<AuthRepository.AthleteProfile>, groups: List<AuthRepository.TrainingGroup>): String =
    when (timer.targetType) {
        TimerTargetType.Athletes -> athletes.filter { it.id in timer.selectedAthleteIds }.map { it.name }.let { if (it.isEmpty()) "No athletes selected" else it.joinToString(", ") }
        TimerTargetType.Group -> groups.firstOrNull { it.id == timer.selectedGroupId }?.name ?: "No group selected"
        TimerTargetType.SubGroup -> groups.firstNotNullOfOrNull { g -> g.subGroups.firstOrNull { "${g.id}::${it.id}" == timer.selectedSubGroupId }?.let { "${g.name} / ${it.name}" } } ?: "No subgroup selected"
    }

private fun buildSwimSummary(timer: StopwatchCardState): String =
    "${timer.style} ${normalizeDistance(timer.distance).ifBlank { "–" }}"

// ── Small reusable composables ────────────────────────────────────────────────

@Composable
private fun TargetTypeSegmented(
    selected: TimerTargetType,
    onSelect: (TimerTargetType) -> Unit
) {
    val options = listOf(
        TimerTargetType.Athletes to "Atletas",
        TimerTargetType.Group    to "Grupo",
        TimerTargetType.SubGroup to "Subgrupo"
    )
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF2C1A1D).copy(alpha = 0.07f))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEach { (type, label) ->
            Box(
                modifier = Modifier.weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected == type) Color.White else Color.Transparent)
                    .clickable { onSelect(type) }
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label.uppercase(),
                    fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp,
                    color = if (selected == type) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.40f)
                )
            }
        }
    }
}

@Composable
private fun SelectionCanvas(vertical: Boolean, content: @Composable () -> Unit) {
    val modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
        .background(Color(0xFFFFF7F1))
    if (vertical) {
        Column(modifier.padding(horizontal = 5.dp)) { content() }
    } else {
        Row(
            modifier = modifier.horizontalScroll(rememberScrollState()).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) { content() }
    }
}


@Composable
private fun CompactAccordion(title: String, summary: String, expanded: Boolean, onToggle: () -> Unit, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFEFE4))) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onToggle() }.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (expanded) title else summary.ifBlank { "–" },
                fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black,
                fontSize = 9.sp, color = Color(0xFF2C1A1D), maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (expanded) Color(0xFF2C1A1D) else Color(0xFFD72638).copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (expanded) "−" else "+",
                    fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp,
                    color = if (expanded) Color.White else Color(0xFFD72638),
                    lineHeight = 13.sp
                )
            }
        }
        if (expanded) Column(modifier = Modifier.padding(horizontal = 8.dp).padding(bottom = 7.dp)) { content() }
    }
}

@Composable
private fun TimerStylePicker(selected: String, onSelect: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        timerStyles.forEach { s -> ChoiceChip(s.uppercase(), selected == s) { onSelect(s) } }
    }
}

@Composable
private fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0xFFD72638) else Color(0xFFFFEFE4))
            .clickable { onClick() }.padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp, color = if (selected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.66f), maxLines = 1)
    }
}

@Composable
private fun AthleteAttendanceChip(name: String, isAbsent: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(16.dp))
            .background(if (isAbsent) Color(0xFF2C1A1D).copy(alpha = 0.10f) else Color(0xFF2E7D32).copy(alpha = 0.13f))
            .clickable { onClick() }.padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isAbsent) "✗ $name" else "✓ $name",
            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp,
            color = if (isAbsent) Color(0xFF2C1A1D).copy(alpha = 0.38f) else Color(0xFF2E7D32),
            maxLines = 1
        )
    }
}

@Composable
private fun RestTimeBadge(restMillis: Long) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF7A4A2D).copy(alpha = 0.09f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("REST", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 7.sp, color = Color(0xFF7A4A2D).copy(alpha = 0.65f))
        Text(formatStopwatch(restMillis), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF7A4A2D))
    }
}

@Composable
private fun CompletionBadge(style: String, distance: String, pace: String, showSwim: Boolean = true) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFD72638).copy(alpha = 0.07f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        if (showSwim) Text(
            "${style.uppercase()} · ${distance.ifBlank { "–" }}",
            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black,
            fontSize = 9.sp, color = Color(0xFFD72638)
        )
        Text("PACE MÉDIO", fontFamily = FontFamily.SansSerif, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
        if (pace != "–") {
            Text("$pace min/100 m", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF2C1A1D))
        } else {
            Text("Define a distância para calcular o pace.", fontFamily = FontFamily.SansSerif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
        }
    }
}

@Composable
private fun TimerRoundButton(
    icon: ImageVector,
    label: String,
    color: Color,
    density: TimerDensity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonSize = when (density) { TimerDensity.XL -> 58.dp; TimerDensity.L -> 46.dp; TimerDensity.M -> 38.dp; TimerDensity.S -> 32.dp }
    val iconSize   = when (density) { TimerDensity.XL -> 30.dp; TimerDensity.L -> 23.dp; TimerDensity.M -> 19.dp; TimerDensity.S -> 16.dp }
    val colWidth   = when (density) { TimerDensity.XL -> 72.dp; TimerDensity.L -> 58.dp; TimerDensity.M -> 46.dp; TimerDensity.S -> 38.dp }
    val showLabel  = density != TimerDensity.S
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.width(colWidth)) {
        Box(modifier = Modifier.size(buttonSize).clip(CircleShape).background(color).clickable { onClick() }, contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(iconSize))
        }
        if (showLabel) {
            Spacer(Modifier.height(3.dp))
            Text(label.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = density.labelSp * 0.65f, color = Color(0xFF2C1A1D).copy(alpha = 0.55f), textAlign = TextAlign.Center, lineHeight = density.labelSp * 0.8f, maxLines = 2)
        }
    }
}

// ── Save-with-target sheet ────────────────────────────────────────────────────

@Composable
private fun SaveTargetSheet(
    allowIndividualSwim: Boolean,
    timer: StopwatchCardState,
    athletes: List<AuthRepository.AthleteProfile>,
    groups: List<AuthRepository.TrainingGroup>,
    isLoadingTargets: Boolean,
    otherLaneAthleteIds: Set<String>,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    TimeSheetOverlay(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.88f).align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFFFFF9F4)).clickable { }
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            // Header
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("GUARDAR TEMPO", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                    Text("Confirma os detalhes", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFF2C1A1D).copy(alpha = 0.08f)).clickable { onDismiss() }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("CANCELAR", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                }
            }
            Spacer(Modifier.height(16.dp))

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {

                if (allowIndividualSwim) {
                // ── Estilo ──
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ESTILO", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF2C1A1D).copy(alpha = 0.07f))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        timerStyles.forEach { s ->
                            Box(
                                modifier = Modifier.weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (timer.style == s) Color.White else Color.Transparent)
                                    .clickable { timer.style = s }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    s.take(4).uppercase(),
                                    fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp,
                                    color = if (timer.style == s) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.40f)
                                )
                            }
                        }
                    }
                }

                // ── Distância ──
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("DISTÂNCIA", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                    TimerDistancePicker(timer.distance) { timer.distance = it }
                }

                }
                TimeNotesFields(timer.title, { timer.title = it }, timer.comment, { timer.comment = it })

                // ── Atletas ──
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ATLETAS", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))

                    TimerTargetPicker(timer, athletes, groups, isLoadingTargets, otherLaneAthleteIds)
                }
            }

            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFD72638)).clickable { onConfirm() }
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("GUARDAR", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White)
            }
        }
    }
}

// ── Training log sheet ────────────────────────────────────────────────────────

@Composable
private fun TrainingLogSheet(
    sessions: List<AuthRepository.TimerTrainingSession>,
    onDismiss: () -> Unit,
    onDelete: (AuthRepository.TimerTrainingSession) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)).clickable { onDismiss() }) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.82f).align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFFFFF9F4)).clickable { }.padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("TRAINING LOG", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                    Text("TIMER SESSIONS", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0xFFD72638)).clickable { onDismiss() }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text("CLOSE", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color.White)
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                TrainingSessionList(sessions = sessions, emptyText = "Ainda não há registos.", onDelete = onDelete)
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun swimPace(elapsedMillis: Long, distanceStr: String): String {
    val meters = timerDistanceMeters(distanceStr)
    if (meters <= 0 || elapsedMillis <= 0L) return "–"
    val paceSeconds = ((elapsedMillis * 100.0 / meters) / 1000.0).roundToInt()
    val minutes = paceSeconds / 60
    val seconds = paceSeconds % 60
    return "${minutes}:%02d".format(seconds)
}

private fun formatStopwatch(totalMillis: Long): String {
    val safe = totalMillis.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    return "%02d:%02d.%02d".format(totalSec / 60L, totalSec % 60L, (safe % 1000L) / 10L)
}

private fun formatSplitDelta(absMillis: Long): String {
    val sec = absMillis / 1000L
    val cs = (absMillis % 1000L) / 10L
    return "${sec}.%02ds".format(cs)
}

private fun normalizeDistance(value: String): String {
    val clean = value.trim()
    return if (clean.isBlank() || clean.any { it.isLetter() }) clean else "${clean}m"
}

private fun timerDistanceMeters(value: String): Int = value.filter { it.isDigit() }.toIntOrNull() ?: 0


@Composable
private fun TimerReadout(time: String, preferredSize: TextUnit, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val displayDensity = LocalDensity.current
    BoxWithConstraints(modifier) {
        val widthPx = with(displayDensity) { maxWidth.toPx() }
        // Measure a stable template so the font size does not change on each tick.
        // Tabular figures keep all digits equally wide, including longer minute counts.
        val reference = "8".repeat(time.substringBefore(":").length) + ":88.88"
        val baseStyle = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = preferredSize,
            fontFeatureSettings = "tnum",
            color = Color(0xFF2C1A1D)
        )
        val fittedSize = remember(reference, preferredSize, widthPx, displayDensity, textMeasurer) {
            val measuredWidth = textMeasurer.measure(reference, style = baseStyle, softWrap = false).size.width
            preferredSize * (widthPx / measuredWidth.coerceAtLeast(1)).coerceIn(0.01f, 1f)
        }
        Text(
            text = time,
            modifier = Modifier.fillMaxWidth(),
            style = baseStyle.copy(fontSize = fittedSize, lineHeight = fittedSize * 1.15f),
            maxLines = 1,
            softWrap = false
        )
    }
}


private fun toggleTimerAthlete(timer: StopwatchCardState, athleteId: String, available: List<AuthRepository.AthleteProfile>) {
    timer.selectedAthleteIds.retainAll(available.map { it.id }.toSet())
    if (athleteId in timer.selectedAthleteIds) timer.selectedAthleteIds.remove(athleteId)
    else timer.selectedAthleteIds.add(athleteId)
}

@Composable
private fun WorkingGroupPicker(
    groups: List<AuthRepository.TrainingGroup>,
    selectedGroupId: String?,
    isLoading: Boolean,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = groups.firstOrNull { it.id == selectedGroupId }?.name
    Box(modifier) {
        Row(
            modifier = Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.85f))
                .clickable(enabled = !isLoading) { expanded = true }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f, fill = false)) {
                Text(if (isLoading) "A carregar…" else selectedName ?: if (selectedGroupId == null) "Todas" else "Turma indisponível",
                    fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    color = Color(0xFF2C1A1D), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = "Escolher turma", tint = Color(0xFFD72638), modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Todas as turmas") }, onClick = { onSelect(null); expanded = false })
            groups.forEach { group ->
                DropdownMenuItem(
                    text = { Text(group.name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                    onClick = { onSelect(group.id); expanded = false },
                    trailingIcon = if (group.id == selectedGroupId) { { Icon(Icons.Filled.Check, contentDescription = "Selecionada") } } else null
                )
            }
            if (groups.isEmpty()) DropdownMenuItem(text = { Text("Ainda não há turmas") }, onClick = {}, enabled = false)
        }
    }
}

@Composable
private fun TimerDistancePicker(value: String, onValueChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    val digits = value.filter { it in '0'..'9' }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AuthTextField(
            value = digits,
            onValueChange = { onValueChange(it.filter { char -> char in '0'..'9' }) },
            label = "Distância (m)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            errorText = if (digits.isNotBlank() && (digits.toIntOrNull() ?: 0) <= 0) "Indica uma distância maior que zero" else null
        )
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(25, 50, 100, 200).forEach { meters ->
                ChoiceChip("${meters}m", digits.toIntOrNull() == meters) {
                    onValueChange(meters.toString())
                    focusManager.clearFocus()
                }
            }
        }
    }
}

@Composable
private fun TimerSettingChip(
    label: String,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    description: String = label,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0xFFFFE4DC) else Color.White.copy(alpha = if (enabled) 0.85f else 0.55f))
            .semantics { contentDescription = description }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
            fontSize = if (label == "≠") 22.sp else 10.sp,
            color = Color(0xFF2C1A1D).copy(alpha = if (enabled) 1f else 0.4f),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TimerNoteDialog(title: String, initialValue: String, multiline: Boolean = false, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var draft by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color(0xFFFFF9F4), shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(value = draft, onValueChange = { draft = it },
                modifier = Modifier.fillMaxWidth(), singleLine = !multiline, minLines = if (multiline) 3 else 1, maxLines = if (multiline) 6 else 1,
                placeholder = { Text("Para todos os atletas", fontSize = 13.sp) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFD72638), cursorColor = Color(0xFFD72638)))
        },
        confirmButton = { Button(onClick = { onSave(draft.trim()) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD72638))) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Color(0xFF2C1A1D)) } }
    )
}

@Composable
private fun TimerSwimDialog(title: String, initialStyle: String, initialDistance: String, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var style by remember { mutableStateOf(initialStyle) }
    var distance by remember { mutableStateOf(initialDistance) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = Color(0xFFFFF9F4), shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TimerStylePicker(style) { style = it }
                TimerDistancePicker(distance) { distance = it }
            }
        },
        confirmButton = { Button(enabled = timerDistanceMeters(distance) > 0, onClick = { onSave(style, distance) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD72638))) { Text("Aplicar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Color(0xFF2C1A1D)) } }
    )
}
