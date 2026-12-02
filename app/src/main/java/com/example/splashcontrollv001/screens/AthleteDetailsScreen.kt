package com.example.splashcontrollv001.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun AthleteDetailsScreen(
    onRecords: () -> Unit,
    athleteId: String,
    viewModel: AuthViewModel,
    onBack: () -> Unit
) {
    var athlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var exportOpen by remember { mutableStateOf(false) }
    if (exportOpen) RecordsExportDialog(athleteId = athleteId, onDismiss = { exportOpen = false })
    var editOpen by remember { mutableStateOf(false) }
    var raceOpen by remember { mutableStateOf(false) }
    var goalOpen by remember { mutableStateOf(false) }
    var oldTimeOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    suspend fun reload() {
        athlete = viewModel.getMyAthletes().firstOrNull { it.id == athleteId }
        isLoading = false
    }

    var editingRecord by remember { mutableStateOf<Triple<Boolean, String, AuthRepository.PerformanceEntry>?>(null) }
    var pendingHistoryDelete by remember { mutableStateOf<AuthRepository.TrainingHistoryEntry?>(null) }

    val isAnySheetOpen = editOpen || raceOpen || goalOpen || oldTimeOpen || editingRecord != null || pendingHistoryDelete != null
    BackHandler(enabled = isAnySheetOpen) {
        pendingHistoryDelete = null
        editOpen = false
        raceOpen = false
        goalOpen = false
        oldTimeOpen = false
        editingRecord = null
    }

    LaunchedEffect(athleteId) { reload() }

    AthleteDetailsBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(top = 18.dp, bottom = 42.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF2C1A1D))
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    AuthTitle("ATHLETE\nDETAILS")
                    AuthSubtitle("Structured profile, results, goals and training history.")
                }
            }

            Spacer(Modifier.height(16.dp))

            val current = athlete
            when {
                isLoading -> Text("Loading athlete...", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.62f))
                current == null -> Text("Athlete not found.", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.62f))
                else -> {
                    AthleteHeader(current)
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DetailAction("RECORDES", Icons.Filled.Pool, onRecords)
                        DetailAction("PARTILHAR", Icons.Filled.Share) { exportOpen = true }
                        DetailAction("EDIT", Icons.Filled.Edit) { editOpen = true }
                        DetailAction("ADD RACE", Icons.Filled.Pool) { raceOpen = true }
                        DetailAction("ADD GOAL", Icons.Filled.CheckCircle) { goalOpen = true }
                        DetailAction("OLD TIME", Icons.Filled.AccessTime) { oldTimeOpen = true }
                    }
                    Spacer(Modifier.height(12.dp))
                    DetailSection("PROFILE") {
                        DetailRow("Email", current.email)
                        DetailRow("Gender", current.gender.ifBlank { "-" })
                        DetailRow("Birth date", current.birthDate.ifBlank { "-" })
                        DetailRow("Height", current.height.ifBlank { "-" })
                        DetailRow("Weight", current.weight.ifBlank { "-" })
                        DetailRow("Max BPM", current.bpm.ifBlank { "-" })
                        DetailRow("Main style", current.mainStyle.ifBlank { "-" })
                    }
                    DetailSection("BEST / LAST") {
                        DetailRow("Best race", current.bestTimeLabel)
                        DetailRow("Last training", current.lastTrainingDate.ifBlank { "-" })
                    }
                    DetailSection("RESULTADOS DE PROVA") { RaceSeasonResults(current, onEdit = { style, entry ->
                        editingRecord = Triple(true, style, entry)
                    }) }
                    DetailSection("TRAINING TIMES") { PerformanceBlocks(current, race = false, onEdit = { style, entry ->
                        editingRecord = Triple(false, style, entry)
                    }) }
                    DetailSection("GOALS") { GoalBlocks(current.goals) }
                    DetailSection("TRAINING HISTORY") { HistoryBlocks(current.trainingHistory, onDelete = { pendingHistoryDelete = it }) }
                }
            }
        }
    }

    athlete?.let { current ->
        pendingHistoryDelete?.let { entry ->
            AlertDialog(
                onDismissRequest = { pendingHistoryDelete = null },
                containerColor = Color(0xFFFFF9F4),
                title = { Text("Apagar resultado?", fontWeight = FontWeight.Bold) },
                text = { Text("${entry.date} · ${entry.style} ${entry.distance} · ${entry.time}") },
                confirmButton = {
                    TextButton(onClick = {
                        pendingHistoryDelete = null
                        scope.launch {
                            viewModel.deleteHistoryEntry(current.id, entry)
                            reload()
                        }
                    }) { Text("Apagar", color = Color(0xFFD72638)) }
                },
                dismissButton = { TextButton(onClick = { pendingHistoryDelete = null }) { Text("Cancelar") } }
            )
        }
        editingRecord?.let { (race, style, entry) ->
            TimeEntryEditor(
                label = "$style · ${entry.distance}",
                initialTime = entry.time,
                initialTitle = entry.title,
                initialComment = entry.comment,
                onDismiss = { editingRecord = null },
                onSave = { time, entryTitle, comment ->
                    val result = viewModel.editTrainingEntry(current.id, style, entry.distance, time, entryTitle, comment, race, originalEntry = entry)
                    if (result is AuthRepository.AuthResult.Success) reload()
                    result
                }
            )
        }
        if (editOpen) {
            AthleteInfoSheet(
                athlete = current,
                onDismiss = { editOpen = false },
                onSave = { name, birthDate, height, weight, bpm, gender, mainStyle, photo ->
                    val result = viewModel.updateAthleteInfo(current.id, name, birthDate, height, weight, bpm, gender, mainStyle, photo)
                    if (result is AuthRepository.AuthResult.Success) {
                        reload()
                        editOpen = false
                    }
                    result
                }
            )
        }
        if (raceOpen) {
            RaceGoalSheet(
                title = "ADD RACE",
                subtitle = current.name,
                button = "Save race",
                showNotes = true,
                onDismiss = { raceOpen = false },
                onSave = { style, distance, time, entryTitle, comment ->
                    scope.launch {
                        viewModel.saveRaceTime(current.id, style, distance, time, entryTitle, comment)
                        reload()
                        raceOpen = false
                    }
                }
            )
        }
        if (goalOpen) {
            RaceGoalSheet(
                title = "ADD GOAL",
                subtitle = current.name,
                button = "Save goal",
                onDismiss = { goalOpen = false },
                onSave = { style, distance, time, _, _ ->
                    scope.launch {
                        viewModel.addAthleteGoal(current.id, style, distance, time)
                        reload()
                        goalOpen = false
                    }
                }
            )
        }
        if (oldTimeOpen) {
            OldTimeSheet(
                subtitle = current.name,
                onDismiss = { oldTimeOpen = false },
                onSave = { style, distance, time, date, entryTitle, comment ->
                    scope.launch {
                        viewModel.saveTrainingTime(listOf(current.id), style, distance, time, date, entryTitle, comment)
                        reload()
                        oldTimeOpen = false
                    }
                }
            )
        }
    }
}

@Composable
private fun AthleteDetailsBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFFF7A3D),
                        Color(0xFFFFF3EA),
                        Color(0xFFFFF9F4)
                    )
                )
            )
    ) {
        content()
    }
}

@Composable
private fun AthleteHeader(athlete: AuthRepository.AthleteProfile) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(58.dp).clip(CircleShape).background(Color(0xFFD72638).copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            val avatarBitmap = rememberBase64ImageBitmap(athlete.photoBase64)
            if (avatarBitmap != null) {
                Image(bitmap = avatarBitmap, contentDescription = athlete.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
            } else {
                Text(athlete.name.take(1).uppercase().ifBlank { "A" }, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color(0xFFD72638), fontSize = 20.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(athlete.name.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color(0xFF2C1A1D), fontSize = 18.sp)
            Text(athlete.bestTimeLabel, fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.62f))
        }
    }
}

@Composable
private fun DetailAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFF2C1A1D))
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(12.dp)
    ) {
        Text(title, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
        Text(value, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF2C1A1D))
    }
}

@Composable
private fun PerformanceBlocks(athlete: AuthRepository.AthleteProfile, race: Boolean, onEdit: (String, AuthRepository.PerformanceEntry) -> Unit) {
    val nonEmptyData = remember(athlete, race) {
        val raw = if (race) {
            listOf(
                "Freestyle" to athlete.raceFreestyle,
                "Backstroke" to athlete.raceBackstroke,
                "Breaststroke" to athlete.raceBreaststroke,
                "Butterfly" to athlete.raceButterfly,
                "Medley" to athlete.raceMedley
            )
        } else {
            listOf(
                "Freestyle" to athlete.trainingFreestyle,
                "Backstroke" to athlete.trainingBackstroke,
                "Breaststroke" to athlete.trainingBreaststroke,
                "Butterfly" to athlete.trainingButterfly,
                "Medley" to athlete.trainingMedley
            )
        }
        raw.mapNotNull { (style, entries) ->
            if (entries.isEmpty()) null
            else style to entries.sortedBy { it.distance.filter(Char::isDigit).toIntOrNull() ?: 0 }
        }
    }
    if (nonEmptyData.isEmpty()) {
        Text("No times recorded.", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.58f))
        return
    }
    nonEmptyData.forEach { (style, entries) ->
        Text(style.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.52f))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 4.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            entries.forEach { entry ->
                Column(modifier = Modifier.widthIn(max = 240.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFEFE4)).padding(horizontal = 10.dp, vertical = 7.dp)) {
                    Text(entry.distance.ifBlank { "-" }, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFFD72638))
                    Text(entry.time.ifBlank { "-" }, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2C1A1D))
                    TimeNotesText(entry.title, entry.comment)
                    TextButton(onClick = { onEdit(style, entry) }) { Text("Editar") }
                    if (!race && entry.date.isNotBlank()) {
                        Text(entry.date, fontFamily = FontFamily.SansSerif, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalBlocks(goals: List<Map<String, String>>) {
    if (goals.isEmpty()) {
        Text("No goals yet.", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.58f))
        return
    }
    goals.forEach { goal ->
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFFFEFE4)).padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${goal["style"].orEmpty()} ${goal["distance"].orEmpty()}".uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFF2C1A1D))
            Text(goal["time"].orEmpty(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFFD72638))
        }
    }
}

@Composable
private fun HistoryBlocks(
    entries: List<AuthRepository.TrainingHistoryEntry>,
    onDelete: (AuthRepository.TrainingHistoryEntry) -> Unit
) {
    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    // Group by date → within each date group by (style|distance) to detect repetitions
    val byDate = remember(entries) {
        entries
            .groupBy { it.date.ifBlank { "No date" } }
            .entries
            .sortedByDescending { (date, _) ->
                runCatching { sdf.parse(date)?.time }.getOrNull() ?: 0L
            }
            .map { (date, dayEntries) ->
                val blocks = dayEntries
                    .groupBy { "${it.style.trim().lowercase()}|${it.distance.trim().lowercase()}" }
                    .entries.map { it.key to it.value }
                Triple(date, dayEntries, blocks)
            }
    }

    var expandedDate by remember { mutableStateOf(byDate.firstOrNull()?.first) }

    if (byDate.isEmpty()) {
        Text("No training history yet.", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.58f))
        return
    }

    byDate.forEach { (date, dayEntries, blocks) ->
        val totalMeters = dayEntries.sumOf { it.distance.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val expanded = expandedDate == date

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFFEFE4))
                .clickable { expandedDate = if (expanded) null else date }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            // Session header
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        date.uppercase(),
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = Color(0xFF2C1A1D)
                    )
                    Text(
                        "${blocks.size} ${if (blocks.size == 1) "bloco" else "blocos"} · ${totalMeters}m",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 9.sp,
                        color = Color(0xFF2C1A1D).copy(alpha = 0.55f)
                    )
                }
                Text(
                    if (expanded) "▾" else "▸",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = Color(0xFFD72638)
                )
            }

            // Training blocks (expanded)
            if (expanded) {
                Spacer(Modifier.height(10.dp))
                blocks.forEach { (key, repEntries) ->
                    val parts = key.split("|")
                    val style = parts.getOrElse(0) { "" }.replaceFirstChar { it.uppercase() }
                    val distance = parts.getOrElse(1) { "" }.uppercase()
                    val reps = repEntries.size

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.72f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        // Block label: "4× 100M  Freestyle"
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFD72638))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "${reps}×",
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 9.sp,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "$distance  $style",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                color = Color(0xFF2C1A1D)
                            )
                        }
                        Spacer(Modifier.height(7.dp))
                        // Times as scrollable chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            repEntries.forEach { entry ->
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = 240.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFFEFE4))
                                        .padding(horizontal = 7.dp, vertical = 4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            entry.time,
                                            fontFamily = FontFamily.SansSerif,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp,
                                            color = Color(0xFF2C1A1D)
                                        )
                                        IconButton(onClick = { onDelete(entry) }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Apagar", tint = Color(0xFFD72638).copy(alpha = 0.6f), modifier = Modifier.size(13.dp))
                                        }
                                    }
                                    TimeNotesText(entry.title, entry.comment)
                                    LapsText(entry.laps)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AthleteInfoSheet(
    athlete: AuthRepository.AthleteProfile,
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String, String, String, String, String, String) -> AuthRepository.AuthResult
) {
    var name by remember { mutableStateOf(athlete.name) }
    var birthDate by remember { mutableStateOf(athlete.birthDate) }
    var height by remember { mutableStateOf(athlete.height) }
    var weight by remember { mutableStateOf(athlete.weight) }
    var bpm by remember { mutableStateOf(athlete.bpm) }
    var gender by remember { mutableStateOf(athlete.gender) }
    var mainStyle by remember { mutableStateOf(athlete.mainStyle) }
    var photo by remember { mutableStateOf(athlete.photoBase64) }
    var photoLoading by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf("") }
    val saveScope = rememberCoroutineScope()
    var showGenderError by remember { mutableStateOf(false) }

    DetailSheet(title = "EDIT ATHLETE", subtitle = athlete.name, onDismiss = onDismiss) {
        AthletePhotoEditor(photo, enabled = !saving, onLoadingChange = { photoLoading = it }, onPhotoChange = { photo = it })
        Spacer(Modifier.height(14.dp))
        AuthTextField(name, { name = it }, "Name")
        Spacer(Modifier.height(10.dp))
        AuthTextField(gender, { gender = it; showGenderError = false }, "Gender")
        if (showGenderError) {
            Spacer(Modifier.height(4.dp))
            Text("Gender is required.", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFD72638))
        }
        Spacer(Modifier.height(10.dp))
        AuthDateField(birthDate, { birthDate = it }, "Data de nascimento (DD/MM/AAAA)", allowYearOnly = true)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuthTextField(height, { height = it }, "Height", modifier = Modifier.weight(1f))
            AuthTextField(weight, { weight = it }, "Weight", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuthTextField(bpm, { bpm = it }, "BPM", modifier = Modifier.weight(1f))
            AuthTextField(mainStyle, { mainStyle = it }, "Main style", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        if (saveError.isNotBlank()) Text(saveError, color = Color(0xFFD72638), fontSize = 12.sp)
        AuthButton("Save athlete", isLoading = saving, enabled = !photoLoading && (birthDate.isBlank() || com.example.splashcontrollv001.auth.isValidCalendarInput(birthDate, allowYearOnly = true)), onClick = {
            if (gender.isBlank()) {
                showGenderError = true
            } else {
                saveScope.launch {
                    saving = true
                    saveError = ""
                    val result = onSave(name, birthDate, height, weight, bpm, gender, mainStyle, photo)
                    if (result is AuthRepository.AuthResult.Error) saveError = result.message
                    saving = false
                }
            }
        })
    }
}

@Composable
private fun RaceGoalSheet(
    title: String,
    subtitle: String,
    button: String,
    onDismiss: () -> Unit,
    showNotes: Boolean = false,
    onSave: (String, String, String, String, String) -> Unit
) {
    val styles = listOf("Freestyle", "Backstroke", "Breaststroke", "Butterfly", "Medley")
    var style by remember { mutableStateOf(styles.first()) }
    var distance by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var entryTitle by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }

    DetailSheet(title = title, subtitle = subtitle, onDismiss = onDismiss) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            styles.forEach { option ->
                val selected = style == option
                Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (selected) Color(0xFFD72638) else Color(0xFFFFEFE4)).clickable { style = option }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(option.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = if (selected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.62f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        AuthTextField(distance, { distance = it }, "Distance (ex: 100m)")
        Spacer(Modifier.height(10.dp))
        AuthSwimTimeField(time, { time = it }, "Time (ex: 1:12.34)")
        if (showNotes) {
            Spacer(Modifier.height(10.dp))
            TimeNotesFields(entryTitle, { entryTitle = it }, comment, { comment = it })
        }
        Spacer(Modifier.height(16.dp))
        AuthButton(button, onClick = { onSave(style, distance, time, entryTitle, comment) }, enabled = distance.isNotBlank() && com.example.splashcontrollv001.auth.parseSwimTimeMillis(time) != null)
    }
}

@Composable
private fun OldTimeSheet(
    subtitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit
) {
    val styles = listOf("Freestyle", "Backstroke", "Breaststroke", "Butterfly", "Medley")
    var style by remember { mutableStateOf(styles.first()) }
    var distance by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var entryTitle by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }

    DetailSheet(title = "ADD OLD TIME", subtitle = subtitle, onDismiss = onDismiss) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            styles.forEach { option ->
                val selected = style == option
                Box(modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (selected) Color(0xFFD72638) else Color(0xFFFFEFE4)).clickable { style = option }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(option.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = if (selected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.62f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        AuthTextField(distance, { distance = it }, "Distance (ex: 100m)")
        Spacer(Modifier.height(10.dp))
        AuthSwimTimeField(time, { time = it }, "Time (ex: 1:12.34)")
        Spacer(Modifier.height(10.dp))
        AuthDateField(date, { date = it }, "Date (DD/MM/YYYY)")
        Spacer(Modifier.height(10.dp))
        TimeNotesFields(entryTitle, { entryTitle = it }, comment, { comment = it })
        Spacer(Modifier.height(16.dp))
        AuthButton("Save old time", onClick = { onSave(style, distance, time, date, entryTitle, comment) }, enabled = distance.isNotBlank() && com.example.splashcontrollv001.auth.parseSwimTimeMillis(time) != null && (date.isBlank() || com.example.splashcontrollv001.auth.isValidCalendarInput(date)))
    }
}

@Composable
private fun DetailSheet(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.52f)).clickable(onClick = onDismiss)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFFFFF9F4))
                .clickable(onClick = {}, indication = null, interactionSource = remember { MutableInteractionSource() })
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                    Text(subtitle.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
                }
                Text("CLOSE", modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xFFD72638)).clickable { onDismiss() }.padding(horizontal = 12.dp, vertical = 8.dp), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color.White)
            }
            Spacer(Modifier.height(16.dp))
            content()
            Spacer(Modifier.height(22.dp))
        }
    }
}
