package com.example.splashcontrollv001.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.ui.theme.TextBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val ALL_DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
private val DAY_ABBREV = mapOf(
    "Monday" to "Mon", "Tuesday" to "Tue", "Wednesday" to "Wed",
    "Thursday" to "Thu", "Friday" to "Fri", "Saturday" to "Sat", "Sunday" to "Sun"
)

// One confirmed session = one day + one time
private data class SessionEntry(val id: Int, val day: String, val time: String)

private data class SubGroupState(
    val id: Int,
    val name: String = "",
    val selectedAthleteIds: Set<String> = emptySet()
)

private fun formatTimeInput(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == ':' }
    if (filtered.contains(":")) {
        val parts = filtered.split(":")
        val h = parts[0].take(2)
        val m = parts.getOrNull(1)?.take(2) ?: ""
        return if (parts.size > 1) "$h:$m" else "$h:"
    }
    val digits = filtered.take(4)
    return when {
        digits.length <= 2 -> digits
        else -> "${digits.take(2)}:${digits.substring(2)}"
    }
}

private fun normalizeTime(v: String): String? {
    val trimmed = v.trim()
    if (trimmed.isBlank()) return null
    if (trimmed.contains(":")) {
        val parts = trimmed.split(":")
        if (parts.size == 2) {
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (h in 0..23 && m in 0..59 && parts[1].length == 2) {
                return "${parts[0].padStart(2, '0')}:${parts[1]}"
            }
        }
    } else {
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length == 3) {
            val h = digits.substring(0, 1).toIntOrNull() ?: return null
            val m = digits.substring(1).toIntOrNull() ?: return null
            if (h in 0..23 && m in 0..59) {
                return "0$h:${digits.substring(1)}"
            }
        } else if (digits.length == 4) {
            val h = digits.substring(0, 2).toIntOrNull() ?: return null
            val m = digits.substring(2).toIntOrNull() ?: return null
            if (h in 0..23 && m in 0..59) {
                return "${digits.substring(0, 2)}:${digits.substring(2)}"
            }
        }
    }
    return null
}

private fun isValidTime(v: String): Boolean {
    return normalizeTime(v) != null
}

@Composable
fun CreateGroupScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onSuccess: () -> Unit = onBack
) {
    var groupName by remember { mutableStateOf("") }

    // Confirmed sessions: list of (day, time) pairs
    var sessions by remember { mutableStateOf(listOf<SessionEntry>()) }
    // Pending new session being built
    var pendingDay by remember { mutableStateOf("") }
    var pendingTime by remember { mutableStateOf("") }
    var pendingError by remember { mutableStateOf("") }

    var selectedAthleteIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAthletePicker by remember { mutableStateOf(false) }
    var subGroups by remember { mutableStateOf(listOf<SubGroupState>()) }
    var subGroupsExpanded by remember { mutableStateOf(false) }
    var editingSubGroupAthletesId by remember { mutableStateOf<Int?>(null) }
    var nextId by remember { mutableIntStateOf(0) }

    BackHandler(enabled = showAthletePicker || editingSubGroupAthletesId != null) {
        showAthletePicker = false
        editingSubGroupAthletesId = null
    }

    var athletes by remember { mutableStateOf<List<AuthRepository.AthleteProfile>>(emptyList()) }
    var isLoadingAthletes by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showSuccessOverlay by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("") }

    LaunchedEffect(showSuccessOverlay) {
        if (showSuccessOverlay) { delay(2000); onSuccess() }
    }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val user = viewModel.currentUser

    LaunchedEffect(user?.id) {
        isLoadingAthletes = true
        athletes = viewModel.getMyAthletes()
        isLoadingAthletes = false
    }

    LaunchedEffect(selectedAthleteIds) {
        subGroups = subGroups.map { sg ->
            sg.copy(selectedAthleteIds = sg.selectedAthleteIds.intersect(selectedAthleteIds))
        }
    }

    fun addSession() {
        pendingError = ""
        if (pendingDay.isBlank()) { pendingError = "Select a day."; return }
        val normalized = normalizeTime(pendingTime)
        if (normalized == null) { pendingError = "Enter a valid time (e.g. 06:00 or 18:30)."; return }
        sessions = sessions + SessionEntry(nextId++, pendingDay, normalized)
        pendingDay = ""
        pendingTime = ""
    }

    fun doCreate() {
        error = ""
        if (groupName.isBlank()) { error = "Group name is required."; return }
        if (sessions.isEmpty()) { error = "Add at least one training session."; return }
        if (selectedAthleteIds.isEmpty()) { error = "Select at least one athlete."; return }

        val group = AuthRepository.TrainingGroup(
            name = groupName.trim(),
            athleteIds = selectedAthleteIds.toList(),
            schedule = sessions.map { AuthRepository.ScheduleSlot(day = it.day, time = it.time) },
            subGroups = subGroups
                .filter { it.name.isNotBlank() }
                .mapIndexed { i, sg ->
                    AuthRepository.TrainingSubGroup(
                        id = "sg_$i",
                        name = sg.name.trim(),
                        athleteIds = sg.selectedAthleteIds.toList()
                    )
                }
        )

        scope.launch {
            isLoading = true
            focusManager.clearFocus()
            delay(400)
            val result = viewModel.createTrainingGroup(group)
            if (result is AuthRepository.AuthResult.Success) {
                successMessage = "Group created!\n\"${groupName.trim()}\""
                groupName = ""; sessions = listOf()
                pendingDay = ""; pendingTime = ""
                selectedAthleteIds = emptySet(); subGroups = listOf()
                showSuccessOverlay = true
            } else {
                error = (result as? AuthRepository.AuthResult.Error)?.message ?: "Could not create group."
            }
            isLoading = false
        }
    }

    if (showSuccessOverlay) {
        SuccessOverlay(successMessage)
        return
    }

    AuthBackground(compactLogo = true) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 32.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextBlack)
            }

            Spacer(Modifier.height(4.dp))
            AuthTitle("CREATE\nGROUP")
            Spacer(Modifier.height(10.dp))
            AuthSubtitle("Organize swimmers into a training group with a recurring schedule.")
            Spacer(Modifier.height(28.dp))
            AuthDivider()
            Spacer(Modifier.height(22.dp))

            // ─── 1. Group Name ───────────────────────────────────────────────
            GroupSectionHeader(Icons.Filled.Group, "Group Name")
            Spacer(Modifier.height(14.dp))
            AuthTextField(
                value = groupName,
                onValueChange = { groupName = it; error = "" },
                label = "Group name",
                required = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )

            Spacer(Modifier.height(26.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
            Spacer(Modifier.height(18.dp))

            // ─── 2. Schedule ─────────────────────────────────────────────────
            GroupSectionHeader(Icons.Filled.CalendarMonth, "Schedule")
            Spacer(Modifier.height(6.dp))
            Text(
                "Each session is one day + one time. Add as many as you need.",
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                color = Color(0xFF2C1A1D).copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(14.dp))

            // Confirmed sessions list
            if (sessions.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sessions.forEach { session ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color(0xFFD72638))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "${DAY_ABBREV[session.day] ?: session.day}  ·  ${session.time}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.SansSerif,
                                    color = Color.White
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD72638).copy(alpha = 0.12f))
                                    .clickable { sessions = sessions.filter { it.id != session.id } },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove", tint = Color(0xFFD72638), modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Add new session card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.28f))
                    .padding(12.dp)
            ) {
                Text(
                    "ADD SESSION",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.sp,
                    color = Color(0xFF2C1A1D).copy(alpha = 0.55f),
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(10.dp))

                // Day chips — single select
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ALL_DAYS.forEach { day ->
                        val isSelected = pendingDay == day
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) Color(0xFFD72638) else Color.White)
                                .border(
                                    1.dp,
                                    if (isSelected) Color.Transparent else Color(0xFF2C1A1D).copy(alpha = 0.15f),
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { pendingDay = if (pendingDay == day) "" else day; pendingError = "" }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                DAY_ABBREV[day] ?: day.take(3),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.SansSerif,
                                color = if (isSelected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.65f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Time + Add button on the same row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuthClockField(
                        value = pendingTime,
                        onValueChange = { newVal ->
                            pendingTime = formatTimeInput(newVal)
                            pendingError = ""
                        },
                        label = "Time (e.g. 06:00)",
                        modifier = Modifier.weight(1f),
                        errorText = if (pendingError.isNotBlank()) pendingError else null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addSession() })
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(52.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (pendingDay.isNotBlank() && isValidTime(pendingTime))
                                    Color(0xFFD72638)
                                else
                                    Color(0xFFD72638).copy(alpha = 0.35f)
                            )
                            .clickable { addSession() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add session", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }

            Spacer(Modifier.height(26.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
            Spacer(Modifier.height(18.dp))

            // ─── 3. Athletes ─────────────────────────────────────────────────
            Row(verticalAlignment = Alignment.CenterVertically) {
                GroupSectionHeader(Icons.Filled.People, "Athletes")
                Spacer(Modifier.width(10.dp))
                if (selectedAthleteIds.isNotEmpty()) {
                    Box(
                        modifier = Modifier.clip(CircleShape).background(Color(0xFFD72638)).padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("${selectedAthleteIds.size}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White, fontFamily = FontFamily.SansSerif)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            when {
                isLoadingAthletes -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.3f)).padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Loading athletes...", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.6f))
                    }
                }
                athletes.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.3f)).padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No athletes yet. Create athletes first.", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.6f))
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.3f))
                            .border(1.dp, if (selectedAthleteIds.isEmpty()) Color.Transparent else Color(0xFFD72638).copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .clickable { showAthletePicker = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (selectedAthleteIds.isEmpty()) "No athletes selected" else "${selectedAthleteIds.size} athlete${if (selectedAthleteIds.size != 1) "s" else ""} selected",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                color = if (selectedAthleteIds.isEmpty()) Color(0xFF2C1A1D).copy(alpha = 0.5f) else Color(0xFF2C1A1D)
                            )
                            Text(
                                "Tap to open athlete selector",
                                fontFamily = FontFamily.Serif,
                                fontSize = 11.sp,
                                color = Color(0xFF2C1A1D).copy(alpha = 0.45f)
                            )
                        }
                        Icon(
                            Icons.Filled.People,
                            contentDescription = null,
                            tint = if (selectedAthleteIds.isEmpty()) Color(0xFF2C1A1D).copy(alpha = 0.35f) else Color(0xFFD72638),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Show selected athlete avatar strip
                    if (selectedAthleteIds.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            athletes.filter { it.id in selectedAthleteIds }.forEach { athlete ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xFFD72638).copy(alpha = 0.13f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(athlete.name, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF2C1A1D))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(26.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
            Spacer(Modifier.height(18.dp))

            // ─── 4. Sub-groups (optional) ────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.22f))
                    .clickable { subGroupsExpanded = !subGroupsExpanded }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.AccountTree, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "SUB-GROUPS (OPTIONAL)",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    color = Color(0xFF2C1A1D),
                    modifier = Modifier.weight(1f)
                )
                if (subGroups.isNotEmpty()) {
                    Box(
                        modifier = Modifier.clip(CircleShape).background(Color(0xFFD72638)).padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text("${subGroups.size}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White, fontFamily = FontFamily.SansSerif)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Icon(
                    if (subGroupsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null,
                    tint = Color(0xFFD72638),
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = subGroupsExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    subGroups.forEachIndexed { index, sg ->
                        SubGroupEditor(
                            sg = sg,
                            availableAthletes = athletes.filter { it.id in selectedAthleteIds },
                            onNameChange = { name -> subGroups = subGroups.map { if (it.id == sg.id) it.copy(name = name) else it } },
                            onOpenAthletePicker = { editingSubGroupAthletesId = sg.id },
                            onRemove = { subGroups = subGroups.filter { it.id != sg.id } }
                        )
                        if (index < subGroups.lastIndex) Spacer(Modifier.height(10.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    GroupAddRowButton(label = "Create new sub-group") {
                        subGroups = subGroups + SubGroupState(id = nextId++)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(22.dp))
            ErrorMessage(error, onDismiss = { error = "" })
            Spacer(Modifier.height(14.dp))

            AuthButton(text = "Create Group", onClick = ::doCreate, isLoading = isLoading)
            Spacer(Modifier.height(40.dp))
        }
    }

    if (showAthletePicker) {
        AthletePickerSheet(
            title = groupName.ifBlank { "Group" },
            athletes = athletes,
            initialSelected = selectedAthleteIds,
            onDismiss = { showAthletePicker = false },
            onConfirm = { newIds ->
                selectedAthleteIds = newIds
                showAthletePicker = false
            }
        )
    }

    val editingSubGroup = subGroups.firstOrNull { it.id == editingSubGroupAthletesId }
    if (editingSubGroup != null) {
        AthletePickerSheet(
            title = editingSubGroup.name.ifBlank { "Sub-group" },
            athletes = athletes.filter { it.id in selectedAthleteIds },
            initialSelected = editingSubGroup.selectedAthleteIds,
            onDismiss = { editingSubGroupAthletesId = null },
            onConfirm = { newIds ->
                val allowedIds = newIds.intersect(selectedAthleteIds)
                subGroups = subGroups.map {
                    if (it.id == editingSubGroup.id) it.copy(selectedAthleteIds = allowedIds) else it
                }
                editingSubGroupAthletesId = null
            }
        )
    }
}

// ─── Private composables ─────────────────────────────────────────────────────

@Composable
private fun SubGroupEditor(
    sg: SubGroupState,
    availableAthletes: List<AuthRepository.AthleteProfile>,
    onNameChange: (String) -> Unit,
    onOpenAthletePicker: () -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.28f))
            .padding(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "NEW SUB-GROUP",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = Color(0xFFD72638),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFD72638).copy(alpha = 0.12f)).clickable { onRemove() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = Color(0xFFD72638), modifier = Modifier.size(14.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        AuthTextField(value = sg.name, onValueChange = onNameChange, label = "Sub-group name", keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))

        if (availableAthletes.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sg.selectedAthleteIds.isEmpty()) Color(0xFFD72638) else Color.White.copy(alpha = 0.42f))
                    .border(
                        1.dp,
                        if (sg.selectedAthleteIds.isEmpty()) Color.Transparent else Color(0xFFD72638).copy(alpha = 0.45f),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable { onOpenAthletePicker() }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.People,
                    contentDescription = null,
                    tint = if (sg.selectedAthleteIds.isEmpty()) Color.White else Color(0xFFD72638),
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (sg.selectedAthleteIds.isEmpty()) "Select athletes" else "${sg.selectedAthleteIds.size} athlete${if (sg.selectedAthleteIds.size != 1) "s" else ""} selected",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = if (sg.selectedAthleteIds.isEmpty()) Color.White else Color(0xFF2C1A1D)
                    )
                    Text(
                        "Add athletes to this sub-group",
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        color = if (sg.selectedAthleteIds.isEmpty()) Color.White.copy(alpha = 0.78f) else Color(0xFF2C1A1D).copy(alpha = 0.5f)
                    )
                }
            }
            if (sg.selectedAthleteIds.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableAthletes.filter { it.id in sg.selectedAthleteIds }.forEach { athlete ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0xFFD72638).copy(alpha = 0.13f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(athlete.name, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF2C1A1D))
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Text("Select athletes in the Athletes section above first.", fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun GroupSectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.75f), letterSpacing = 1.sp)
    }
}

@Composable
private fun GroupAddRowButton(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onClick() }.padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.AddCircle, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFFD72638))
    }
}
