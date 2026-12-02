package com.example.splashcontrollv001.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthRepository

private val Ink = Color(0xFF2C1A1D)
private val Accent = Color(0xFFD72638)

/** Compact list of lap strings saved with a time ("Lap 1: split 00:32.10 @ 00:32.10"). */
@Composable
fun LapsText(laps: List<String>) {
    if (laps.isEmpty()) return
    Column(
        modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(6.dp))
            .background(Ink.copy(alpha = 0.04f)).padding(horizontal = 6.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        laps.forEach { lap ->
            Text(lap, fontFamily = FontFamily.SansSerif, fontSize = 9.sp, color = Ink.copy(alpha = 0.6f))
        }
    }
}

/** Timer results grouped by day (newest first). [onDelete] null hides the delete button. */
@Composable
fun TrainingSessionList(
    sessions: List<AuthRepository.TimerTrainingSession>,
    emptyText: String,
    onDelete: ((AuthRepository.TimerTrainingSession) -> Unit)? = null
) {
    if (sessions.isEmpty()) {
        Text(emptyText, fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Ink.copy(alpha = 0.62f))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sessions.groupBy { it.date.ifBlank { "Sem data" } }.forEach { (date, daySessions) ->
            val totalMeters = daySessions.sumOf { sessionMeters(it.distance) * it.athleteIds.size.coerceAtLeast(1) }
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(date.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Ink)
                        Text(
                            "${daySessions.size} registo${if (daySessions.size != 1) "s" else ""} · ${totalMeters}m total",
                            fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Ink.copy(alpha = 0.58f)
                        )
                    }
                    Text("${totalMeters}M", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Accent)
                }
                Spacer(Modifier.height(8.dp))
                daySessions.forEach { session ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            TimeNotesText(session.title, session.comment)
                            Text(session.targetLabel.ifBlank { session.targetType }.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Ink)
                            val countPart = if (session.athleteIds.isEmpty()) "" else " · ${session.athleteIds.size} atleta${if (session.athleteIds.size != 1) "s" else ""}"
                            val restPart = if (session.restTime.isNotBlank()) " · descanso ${session.restTime}" else ""
                            Text(
                                "${session.style} ${session.distance}$countPart$restPart",
                                fontFamily = FontFamily.Serif, fontSize = 10.sp, color = Ink.copy(alpha = 0.62f)
                            )
                            LapsText(session.laps)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(session.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Accent)
                        if (onDelete != null) {
                            IconButton(onClick = { onDelete(session) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Filled.Delete, contentDescription = "Apagar resultado", tint = Accent.copy(alpha = 0.65f), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Confirms deleting a timer result. [onConfirm] receives whether to also remove it from the athletes' history. */
@Composable
fun DeleteSessionDialog(
    session: AuthRepository.TimerTrainingSession,
    onDismiss: () -> Unit,
    onConfirm: (removeFromAthletes: Boolean) -> Unit
) {
    val hasAthletes = session.athleteIds.isNotEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFFF9F4),
        shape = RoundedCornerShape(24.dp),
        title = { Text("Apagar resultado?", fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Text(
                "${session.style} ${session.distance} · ${session.time}\n${session.targetLabel}" +
                    if (hasAthletes) "\n\nPodes apagar só do registo ou também do histórico dos atletas." else "",
                fontSize = 13.sp, color = Ink.copy(alpha = 0.7f)
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hasAthletes) },
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) {
                Text(if (hasAthletes) "Apagar tudo" else "Apagar")
            }
        },
        dismissButton = {
            Row {
                if (hasAthletes) {
                    TextButton(onClick = { onConfirm(false) }) { Text("Só do registo", color = Accent) }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar", color = Ink) }
            }
        }
    )
}

private fun sessionMeters(value: String): Int = value.filter { it.isDigit() }.toIntOrNull() ?: 0
