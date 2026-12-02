package com.example.splashcontrollv001.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.*

@Composable
fun AthleteRecordsScreen(
    athleteId: String,
    viewModel: AuthViewModel,
    recordStyle: String = "",
    recordMeters: Int = 0,
    onBack: () -> Unit
) {
    var athlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var exportOpen by remember { mutableStateOf(false) }
    if (exportOpen) RecordsExportDialog(athleteId = athleteId, onDismiss = { exportOpen = false })
    var race by rememberSaveable { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var style by rememberSaveable { mutableStateOf("Freestyle") }
    var distance by rememberSaveable { mutableIntStateOf(25) }
    var editing by remember { mutableStateOf<Pair<String, AuthRepository.PerformanceEntry>?>(null) }
    suspend fun reload() {
        athlete = viewModel.getMyAthletes().firstOrNull { it.id == athleteId }
        loading = false
    }
    val focusedRecord = remember(athlete, recordStyle, recordMeters) {
        athlete?.takeIf { recordStyle in recordStyles && recordMeters > 0 }?.let { profile ->
            bestSwimEntry(profile.swimEntries(recordStyle), recordMeters)?.let { entry ->
                (entry in profile.recordEntries(recordStyle, race = true)) to entry
            }
        }
    }
    LaunchedEffect(athleteId) {
        reload()
        if (recordStyle in recordStyles && recordMeters > 0) {
            val profile = athlete
            if (profile != null) {
                val entry = bestSwimEntry(profile.swimEntries(recordStyle), recordMeters)
                race = entry != null && entry in profile.recordEntries(recordStyle, race = true)
                val options = recordDistances(recordStyle, race)
                if (options.isNotEmpty()) {
                    style = recordStyle
                    distance = options.firstOrNull { it == recordMeters } ?: options.first()
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFFFF9F4)).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") }
            Column(Modifier.weight(1f)) {
                Text("RECORDES", fontSize = 28.sp, fontWeight = FontWeight.Black)
                Text(athlete?.name.orEmpty())
            }
            IconButton(enabled = !loading && athlete != null, onClick = { exportOpen = true }) {
                Icon(Icons.Filled.Share, "Partilhar melhores tempos", tint = Color(0xFFD72638))
            }
        }
        focusedRecord?.let { (isRace, entry) ->
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFBE7EA))) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${recordStyleLabel(recordStyle)} · $recordMeters m · ${if (isRace) "Prova" else "Treino"}")
                    Text(entry.time, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFFAD2C43))
                    if (entry.date.isNotBlank()) Text(entry.date, fontSize = 12.sp)
                    TimeNotesText(entry.title, entry.comment)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilterChip(selected = !race, onClick = { race = false; if (style == "Open Water") { style = "Freestyle"; distance = 25 } }, label = { Text("Treino") })
            FilterChip(selected = race, onClick = { race = true }, label = { Text("Prova") })
        }
        when {
            loading -> CircularProgressIndicator()
            athlete == null -> Text("Atleta não encontrado.")
            else -> {
                Text("Registar tempo", fontWeight = FontWeight.Bold)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recordStyles.filter { recordDistances(it, race).isNotEmpty() }.forEach { option ->
                        FilterChip(selected = style == option, onClick = { style = option; if (distance !in recordDistances(option, race)) distance = recordDistances(option, race).first() }, label = { Text(if (option == "Open Water") "Águas abertas" else option) })
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    recordDistances(style, race).forEach { meters ->
                        FilterChip(selected = distance == meters, onClick = { distance = meters }, label = { Text("$meters m") })
                    }
                }
                Button(onClick = { adding = true }) { Text("Adicionar tempo") }
                if (race) {
                    RaceSeasonResults(athlete!!) { recordStyle, entry -> editing = recordStyle to entry }
                } else {
                    val groups = recordStyles.map { it to bestRecords(athlete!!.recordEntries(it, false), it, false) }.filter { it.second.isNotEmpty() }
                    if (groups.isEmpty()) Text("Ainda não há recordes de treino nas distâncias indicadas.")
                    groups.forEach { (recordStyle, records) ->
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(if (recordStyle == "Open Water") "Águas abertas" else recordStyle, fontWeight = FontWeight.Bold, color = Color(0xFFD72638))
                                records.forEach { (meters, entry) ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("$meters m · ${entry.time}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                            if (entry.date.isNotBlank()) Text(entry.date, fontSize = 12.sp)
                                            TimeNotesText(entry.title, entry.comment)
                                        }
                                        TextButton(onClick = { editing = recordStyle to entry }) { Text("Editar") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (adding) TimeEntryEditor(
        label = "$style · $distance m · ${if (race) "Prova" else "Treino"}", initialTime = "", initialTitle = "", initialComment = "", onDismiss = { adding = false },
        onSave = { time, title, comment ->
            val result = if (race) viewModel.saveRaceTime(athleteId, style, distance.toString(), time, title, comment)
            else viewModel.saveTrainingTime(listOf(athleteId), style, distance.toString(), time, title = title, comment = comment)
            if (result is AuthRepository.AuthResult.Success) reload()
            result
        }
    )
    editing?.let { (entryStyle, entry) ->
        TimeEntryEditor(label = "$entryStyle · ${entry.distance}", initialTime = entry.time, initialTitle = entry.title, initialComment = entry.comment, onDismiss = { editing = null }, onSave = { time, title, comment ->
            val result = viewModel.editTrainingEntry(athleteId, entryStyle, entry.distance, time, title, comment, race, originalEntry = entry)
            if (result is AuthRepository.AuthResult.Success) reload()
            result
        })
    }
}

@Composable
internal fun RaceSeasonResults(
    athlete: AuthRepository.AthleteProfile,
    onEdit: (String, AuthRepository.PerformanceEntry) -> Unit
) {
    val seasons = remember(athlete) { athlete.raceResultsBySeason() }
    if (seasons.isEmpty()) Text("Ainda não há resultados de prova.")
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        seasons.forEach { (season, styles) ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        if (season == "Sem época") season else "Época $season",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C1A1D)
                    )
                    styles.forEach { (style, results) ->
                        Text(recordStyleLabel(style), fontWeight = FontWeight.Bold, color = Color(0xFFD72638))
                        results.forEach { entry ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    val meters = entry.distance.trim().removeSuffix("m").trim()
                                    Text("$meters m · ${entry.time}", fontWeight = FontWeight.SemiBold)
                                    if (entry.date.isNotBlank()) Text(entry.date, fontSize = 12.sp)
                                    TimeNotesText(entry.title, entry.comment)
                                }
                                TextButton(onClick = { onEdit(style, entry) }) { Text("Editar") }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun recordStyleLabel(style: String): String = when (style) {
    "Freestyle" -> "Livres"
    "Backstroke" -> "Costas"
    "Breaststroke" -> "Bruços"
    "Butterfly" -> "Mariposa"
    "Medley" -> "Estilos"
    else -> "Águas abertas"
}
