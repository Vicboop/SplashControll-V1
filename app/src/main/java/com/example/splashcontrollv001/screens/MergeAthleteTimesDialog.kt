package com.example.splashcontrollv001.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.splashcontrollv001.auth.AuthRepository.AthleteProfile
import com.example.splashcontrollv001.auth.AuthRepository.AuthResult
import kotlinx.coroutines.launch

@Composable
internal fun MergeAthleteTimesDialog(
    athletes: List<AthleteProfile>,
    onDismiss: () -> Unit,
    onMerge: suspend (sourceId: String, targetId: String) -> AuthResult,
    onMerged: suspend (AthleteProfile) -> Unit
) {
    var target by remember { mutableStateOf<AthleteProfile?>(null) }
    var selected by remember { mutableStateOf<AthleteProfile?>(null) }
    var merging by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val destination = target

    AlertDialog(
        onDismissRequest = { if (!merging) onDismiss() },
        title = { Text("Unir atletas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (destination == null) "Seleciona o perfil que deve receber os tempos."
                    else "Seleciona o perfil duplicado. Os tempos e os grupos passam para ${destination.name}. O perfil duplicado será removido da lista."
                )
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(athletes.filter { it.id != destination?.id }, key = { it.id }) { athlete ->
                        val isSelected = selected?.id == athlete.id
                        ListItem(
                            headlineContent = { Text(athlete.name) },
                            supportingContent = {
                                Text(
                                    listOf(athlete.email, athlete.birthDate).filter { it.isNotBlank() }
                                        .joinToString(" · ").ifBlank { "Perfil ${athlete.id.takeLast(8)}" }
                                )
                            },
                            leadingContent = { RadioButton(selected = isSelected, onClick = null) },
                            modifier = Modifier.fillMaxWidth().selectable(
                                selected = isSelected,
                                enabled = !merging,
                                role = Role.RadioButton,
                                onClick = {
                                    selected = athlete
                                    error = null
                                }
                            )
                        )
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = selected != null && !merging,
                onClick = {
                    val athlete = selected ?: return@TextButton
                    if (destination == null) {
                        target = athlete
                        selected = null
                    } else {
                        merging = true
                        scope.launch {
                            try {
                                when (val result = onMerge(athlete.id, destination.id)) {
                                    AuthResult.Success -> onMerged(destination)
                                    is AuthResult.Error -> error = result.message
                                }
                            } finally {
                                merging = false
                            }
                        }
                    }
                }
            ) { Text(if (merging) "A unir…" else if (destination == null) "Seguinte" else "Unir e remover duplicado") }
        },
        dismissButton = {
            TextButton(
                enabled = !merging,
                onClick = {
                    if (destination == null) onDismiss()
                    else {
                        target = null
                        selected = destination
                        error = null
                    }
                }
            ) { Text(if (destination == null) "Cancelar" else "Voltar") }
        }
    )
}
