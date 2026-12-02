package com.example.splashcontrollv001.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.ui.theme.TextBlack
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class PerformanceEntryState(
    val id: Int,
    val distance: String = "",
    val time: String = "",
    val lactate: String = "",
    val bpmAvg: String = "",
    val bpmMax: String = ""
)
private data class GoalEntry(val id: Int, val style: String = "", val distance: String = "", val time: String = "")

private val SWIM_STYLES = listOf("Freestyle", "Backstroke", "Breaststroke", "Butterfly", "Medley")

// ─── Field Validators ─────────────────────────────────────────────────────────

private fun isValidSwimTime(v: String): Boolean {
    if (v.isBlank()) return true
    // Accepts: SS.ss  /  M:SS.ss  /  MM:SS.ss  (hundredths optional)
    val regex = Regex("""^(\d+:)?\d{1,2}(\.\d{1,2})?$""")
    if (!regex.matches(v)) return false
    val parts = v.split(":")
    val secStr = (if (parts.size == 2) parts[1] else parts[0]).split(".")[0]
    return (secStr.toIntOrNull() ?: 60) < 60
}

private fun validateBirthDate(v: String): String? {
    if (v.isBlank()) return null
    if (Regex("""^\d{4}$""").matches(v)) {
        val y = v.toIntOrNull() ?: return "Invalid year."
        return if (y in 1900..2099) null else "Year must be 1900–2099."
    }
    val m = Regex("""^(\d{2})/(\d{2})/(\d{4})$""").matchEntire(v)
        ?: return "Use DD/MM/YYYY or just the year (e.g. 2008)."
    val (d, mo, y) = m.destructured
    if (mo.toInt() !in 1..12) return "Invalid month (01–12)."
    if (d.toInt() !in 1..31) return "Invalid day (01–31)."
    if (y.toInt() !in 1900..2099) return "Year must be 1900–2099."
    if (!com.example.splashcontrollv001.auth.isValidCalendarInput(v)) return "Data inválida."
    return null
}

private fun validateHeight(v: String): String? {
    if (v.isBlank()) return null
    val n = v.toFloatOrNull() ?: return "Enter a number in cm (e.g. 175)."
    return if (n < 50 || n > 300) "Height must be 50–300 cm." else null
}

private fun validateWeight(v: String): String? {
    if (v.isBlank()) return null
    val n = v.toFloatOrNull() ?: return "Enter a number in kg (e.g. 70)."
    return if (n < 10 || n > 300) "Weight must be 10–300 kg." else null
}

private fun validateBpm(v: String): String? {
    if (v.isBlank()) return null
    val n = v.toIntOrNull() ?: return "Enter a whole number (e.g. 185)."
    return if (n < 100 || n > 280) "Max BPM must be 100–280." else null
}

private fun validateDistance(v: String): String? {
    if (v.isBlank()) return null
    return if (v.any { it.isDigit() }) null else "Enter a distance with a number (e.g. 100m)."
}


@Composable
fun CreateAthleteScreen(
    viewModel: AuthViewModel,
    onBack: () -> Unit,
    onSuccess: () -> Unit = onBack
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var temporaryPassword by remember { mutableStateOf("") }
    var birthDate by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var bpm by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var freestyleRace by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var freestyleTraining by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var backstrokeRace by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var backstrokeTraining by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var breaststrokeRace by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var breaststrokeTraining by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var butterflyRace by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var butterflyTraining by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var medleyRace by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var medleyTraining by remember { mutableStateOf(listOf<PerformanceEntryState>()) }
    var goalEntries by remember { mutableStateOf(listOf<GoalEntry>()) }
    var nextId by remember { mutableIntStateOf(0) }

    var raceExpanded by remember { mutableStateOf(false) }
    var trainingExpanded by remember { mutableStateOf(false) }
    var goalsExpanded by remember { mutableStateOf(false) }

    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var showSuccessOverlay by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf("") }

    LaunchedEffect(showSuccessOverlay) {
        if (showSuccessOverlay) { delay(2000); onSuccess() }
    }

    var birthDateError by remember { mutableStateOf<String?>(null) }
    var heightError by remember { mutableStateOf<String?>(null) }
    var weightError by remember { mutableStateOf<String?>(null) }
    var bpmError by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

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
                scaled.compress(Bitmap.CompressFormat.JPEG, 70, out)
                photoBase64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                photoBitmap = scaled
            }
        }
    }

    fun toPerformanceList(entries: List<PerformanceEntryState>) =
        entries
            .filter { it.distance.isNotBlank() || it.time.isNotBlank() }
            .map { com.example.splashcontrollv001.auth.AuthRepository.PerformanceEntry(it.distance, it.time, it.lactate, it.bpmAvg, it.bpmMax) }

    fun doCreate() {
        if (name.isBlank()) { error = "Athlete name is required."; return }
        if (gender.isBlank()) { error = "Gender is required."; return }
        val hasEmail = email.trim().isNotBlank()
        if (hasEmail && !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()) {
            error = "Enter a valid email address."; return
        }
        if (temporaryPassword.isNotBlank() && temporaryPassword.length < 6) {
            error = "Temporary password must be at least 6 characters."; return
        }

        birthDateError = validateBirthDate(birthDate)
        heightError = validateHeight(height)
        weightError = validateWeight(weight)
        bpmError = validateBpm(bpm)

        val allRace = freestyleRace + backstrokeRace + breaststrokeRace + butterflyRace + medleyRace
        val allTraining = freestyleTraining + backstrokeTraining + breaststrokeTraining + butterflyTraining + medleyTraining
        val allPerf = allRace + allTraining
        val hasInvalidTime = allPerf.any { it.time.isNotBlank() && !isValidSwimTime(it.time) }
            || allPerf.any { it.distance.isNotBlank() && validateDistance(it.distance) != null }
        val hasInvalidGoal = goalEntries.any { it.time.isNotBlank() && !isValidSwimTime(it.time) }
            || goalEntries.any { it.distance.isNotBlank() && validateDistance(it.distance) != null }

        if (birthDateError != null || heightError != null || weightError != null || bpmError != null
            || hasInvalidTime || hasInvalidGoal) {
            error = "Please fix the highlighted fields before saving."; return
        }

        val passwordToUse = if (hasEmail && temporaryPassword.isBlank()) {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"
            (1..10).map { chars[kotlin.random.Random.nextInt(chars.length)] }.joinToString("")
        } else temporaryPassword

        scope.launch {
            isLoading = true; error = ""
            focusManager.clearFocus()
            delay(500)
            val result = viewModel.createAthlete(
                name = name.trim(),
                email = email.trim(),
                temporaryPassword = passwordToUse,
                birthDate = birthDate.trim(),
                height = height.trim(),
                weight = weight.trim(),
                bpm = bpm.trim(),
                gender = gender,
                goals = goalEntries
                    .filter { it.style.isNotBlank() || it.distance.isNotBlank() || it.time.isNotBlank() }
                    .map { mapOf("style" to it.style, "distance" to it.distance, "time" to it.time) },
                raceFreestyle = toPerformanceList(freestyleRace),
                trainingFreestyle = toPerformanceList(freestyleTraining),
                raceBackstroke = toPerformanceList(backstrokeRace),
                trainingBackstroke = toPerformanceList(backstrokeTraining),
                raceBreaststroke = toPerformanceList(breaststrokeRace),
                trainingBreaststroke = toPerformanceList(breaststrokeTraining),
                raceButterfly = toPerformanceList(butterflyRace),
                trainingButterfly = toPerformanceList(butterflyTraining),
                raceMedley = toPerformanceList(medleyRace),
                trainingMedley = toPerformanceList(medleyTraining),
                photoBase64 = photoBase64
            )
            if (result.isSuccess) {
                successMessage = if (result.email.isNotBlank()) {
                    "Athlete created!\n${result.email}\nPassword: ${result.temporaryPassword}"
                } else {
                    "Athlete saved!"
                }
                name = ""; email = ""; temporaryPassword = ""; birthDate = ""; gender = ""; height = ""; weight = ""; bpm = ""
                photoBase64 = ""; photoBitmap = null
                birthDateError = null; heightError = null; weightError = null; bpmError = null
                freestyleRace = listOf(); freestyleTraining = listOf()
                backstrokeRace = listOf(); backstrokeTraining = listOf()
                breaststrokeRace = listOf(); breaststrokeTraining = listOf()
                butterflyRace = listOf(); butterflyTraining = listOf()
                medleyRace = listOf(); medleyTraining = listOf()
                goalEntries = listOf()
                showSuccessOverlay = true
            } else {
                error = result.error ?: "Could not create athlete account."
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
            Spacer(Modifier.height(12.dp))

            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextBlack)
            }

            Spacer(Modifier.height(8.dp))
            AuthTitle("CREATE\nATHLETE")
            Spacer(Modifier.height(12.dp))
            AuthSubtitle("Create an athlete account that can sign in immediately.")
            Spacer(Modifier.height(40.dp))
            AuthDivider()
            Spacer(Modifier.height(24.dp))

            // — Basic Information
            FormSectionHeader(Icons.Filled.Person, "Basic Information")
            Spacer(Modifier.height(16.dp))

            // Photo picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD72638).copy(alpha = 0.16f))
                        .clickable { photoPickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.Center
                ) {
                    if (photoBitmap != null) {
                        Image(
                            bitmap = photoBitmap!!.asImageBitmap(),
                            contentDescription = "Athlete photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    } else {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = "Add photo", tint = Color(0xFFD72638), modifier = Modifier.size(28.dp))
                    }
                }
                Column {
                    Text(
                        if (photoBitmap != null) "Photo selected" else "Add athlete photo",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        color = Color(0xFF2C1A1D)
                    )
                    Text(
                        "Tap the circle to pick from gallery",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 11.sp,
                        color = Color(0xFF2C1A1D).copy(alpha = 0.5f)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            AuthTextField(
                value = name, onValueChange = { name = it; error = "" },
                label = "Athlete name",
                required = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )
            Spacer(Modifier.height(16.dp))
            AuthTextField(
                value = email, onValueChange = { email = it; error = "" },
                label = "Athlete email (optional)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = error.contains("email", ignoreCase = true)
            )
            Spacer(Modifier.height(16.dp))
            AuthPasswordField(
                value = temporaryPassword, onValueChange = { temporaryPassword = it; error = "" },
                label = "Temporary password (optional)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                isError = error.contains("password", ignoreCase = true)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Only needed if you add an email. Leave blank to auto-generate.",
                fontSize = 11.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                color = Color(0xFF2C1A1D).copy(alpha = 0.5f)
            )

            Spacer(Modifier.height(28.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
            Spacer(Modifier.height(20.dp))

            // — Physical Profile
            FormSectionHeader(Icons.Filled.FitnessCenter, "Physical Profile")
            Spacer(Modifier.height(16.dp))

            AuthDateField(
                value = birthDate,
                onValueChange = { birthDate = it; birthDateError = validateBirthDate(it) },
                label = "Data de nascimento (DD/MM/AAAA)",
                allowYearOnly = true,
                errorText = birthDateError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
            )
            Spacer(Modifier.height(12.dp))

            // Gender selector
            androidx.compose.material3.Text(
                "GENDER",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = TextBlack.copy(alpha = 0.6f)
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Male", "Female", "Other").forEach { option ->
                    val isSelected = gender == option
                    Box(
                        modifier = androidx.compose.ui.Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) Color(0xFFD72638) else Color.White.copy(alpha = 0.18f))
                            .border(1.dp, if (isSelected) Color(0xFFD72638) else Color.White.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .clickable { gender = option }
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            option,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            color = if (isSelected) Color.White else TextBlack.copy(alpha = 0.7f)
                        )
                    }
                }
            }
            if (gender.isBlank()) {
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.Text(
                    "Gender is required.",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.SansSerif,
                    color = Color(0xFFD72638),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AuthTextField(
                    value = height,
                    onValueChange = { height = it; heightError = validateHeight(it) },
                    label = "Height (cm)",
                    modifier = Modifier.weight(1f),
                    errorText = heightError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                AuthTextField(
                    value = weight,
                    onValueChange = { weight = it; weightError = validateWeight(it) },
                    label = "Weight (kg)",
                    modifier = Modifier.weight(1f),
                    errorText = weightError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
                AuthTextField(
                    value = bpm,
                    onValueChange = { bpm = it; bpmError = validateBpm(it) },
                    label = "Max BPM",
                    modifier = Modifier.weight(1f),
                    errorText = bpmError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })
                )
            }

            Spacer(Modifier.height(28.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
            Spacer(Modifier.height(20.dp))

            // — Race Times Accordion
            AccordionHeader(
                icon = Icons.Filled.Timer,
                title = "Race Times (Prova)",
                isExpanded = raceExpanded,
                onClick = { raceExpanded = !raceExpanded }
            )

            AnimatedVisibility(visible = raceExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Freestyle", entries = freestyleRace,
                        onAdd = { freestyleRace = freestyleRace + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> freestyleRace = freestyleRace.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            freestyleRace = freestyleRace.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Backstroke", entries = backstrokeRace,
                        onAdd = { backstrokeRace = backstrokeRace + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> backstrokeRace = backstrokeRace.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            backstrokeRace = backstrokeRace.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Breaststroke", entries = breaststrokeRace,
                        onAdd = { breaststrokeRace = breaststrokeRace + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> breaststrokeRace = breaststrokeRace.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            breaststrokeRace = breaststrokeRace.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Butterfly", entries = butterflyRace,
                        onAdd = { butterflyRace = butterflyRace + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> butterflyRace = butterflyRace.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            butterflyRace = butterflyRace.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Medley", entries = medleyRace,
                        onAdd = { medleyRace = medleyRace + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> medleyRace = medleyRace.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            medleyRace = medleyRace.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(12.dp))

            // — Training Times Accordion
            AccordionHeader(
                icon = Icons.Filled.FitnessCenter,
                title = "Training Times (Treino)",
                isExpanded = trainingExpanded,
                onClick = { trainingExpanded = !trainingExpanded }
            )

            AnimatedVisibility(visible = trainingExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Freestyle", entries = freestyleTraining,
                        onAdd = { freestyleTraining = freestyleTraining + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> freestyleTraining = freestyleTraining.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            freestyleTraining = freestyleTraining.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Backstroke", entries = backstrokeTraining,
                        onAdd = { backstrokeTraining = backstrokeTraining + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> backstrokeTraining = backstrokeTraining.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            backstrokeTraining = backstrokeTraining.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Breaststroke", entries = breaststrokeTraining,
                        onAdd = { breaststrokeTraining = breaststrokeTraining + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> breaststrokeTraining = breaststrokeTraining.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            breaststrokeTraining = breaststrokeTraining.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Butterfly", entries = butterflyTraining,
                        onAdd = { butterflyTraining = butterflyTraining + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> butterflyTraining = butterflyTraining.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            butterflyTraining = butterflyTraining.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(16.dp))
                    StyleTimesSection(
                        styleName = "Medley", entries = medleyTraining,
                        onAdd = { medleyTraining = medleyTraining + PerformanceEntryState(nextId++) },
                        onRemove = { entry -> medleyTraining = medleyTraining.filter { it.id != entry.id } },
                        onUpdate = { entry, dist, time, lac, bAvg, bMax ->
                            medleyTraining = medleyTraining.map { if (it.id == entry.id) it.copy(distance = dist, time = time, lactate = lac, bpmAvg = bAvg, bpmMax = bMax) else it }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(28.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.22f))
            Spacer(Modifier.height(20.dp))

            // — Goals Accordion (optional)
            AccordionHeader(
                icon = Icons.Filled.Flag,
                title = "Goals & Objectives",
                isExpanded = goalsExpanded,
                badge = if (goalEntries.isNotEmpty()) "${goalEntries.size}" else null,
                onClick = { goalsExpanded = !goalsExpanded }
            )

            AnimatedVisibility(
                visible = goalsExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column {
                    Spacer(Modifier.height(16.dp))
                    goalEntries.forEach { entry ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.28f))
                                .padding(12.dp)
                        ) {
                            // Style chips
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SWIM_STYLES.forEach { style ->
                                    val isSelected = entry.style == style
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (isSelected) Color(0xFFD72638) else Color.White)
                                            .border(1.dp, if (isSelected) Color.Transparent else Color(0xFF2C1A1D).copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                                            .clickable { goalEntries = goalEntries.map { if (it.id == entry.id) it.copy(style = style) else it } }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(style, fontSize = 11.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.SansSerif, color = if (isSelected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.65f))
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            // Distance + Time + Remove
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AuthTextField(
                                    value = entry.distance,
                                    onValueChange = { newDist -> goalEntries = goalEntries.map { g -> if (g.id == entry.id) g.copy(distance = newDist) else g } },
                                    label = "Distance",
                                    modifier = Modifier.weight(0.9f),
                                    isError = entry.distance.isNotBlank() && validateDistance(entry.distance) != null,
                                    errorText = if (entry.distance.isNotBlank()) validateDistance(entry.distance) else null,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )
                                AuthSwimTimeField(
                                    value = entry.time,
                                    onValueChange = { goalEntries = goalEntries.map { g -> if (g.id == entry.id) g.copy(time = it) else g } },
                                    label = "Target (M:SS.ss)",
                                    modifier = Modifier.weight(1f),
                                    isError = entry.time.isNotBlank() && !isValidSwimTime(entry.time),
                                    errorText = if (entry.time.isNotBlank() && !isValidSwimTime(entry.time)) "Use M:SS.ss (e.g. 1:23.45)" else null,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFD72638).copy(alpha = 0.12f))
                                        .clickable { goalEntries = goalEntries.filter { it.id != entry.id } },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = Color(0xFFD72638), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    AddRowButton(label = "Add Goal") { goalEntries = goalEntries + GoalEntry(nextId++) }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(24.dp))
            ErrorMessage(error, onDismiss = { error = "" })
            Spacer(Modifier.height(16.dp))

            AuthButton(text = "Create athlete", onClick = ::doCreate, isLoading = isLoading)
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun FormSectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            title.uppercase(),
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = Color(0xFF2C1A1D).copy(alpha = 0.75f),
            letterSpacing = 1.sp
        )
    }
}

@Composable
private fun AccordionHeader(
    icon: ImageVector,
    title: String,
    isExpanded: Boolean,
    onClick: () -> Unit,
    badge: String? = null
) {
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "expand")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.22f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            title.uppercase(),
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            color = Color(0xFF2C1A1D),
            modifier = Modifier.weight(1f)
        )
        if (badge != null) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFD72638))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(badge, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Color.White, fontFamily = FontFamily.SansSerif)
            }
            Spacer(Modifier.width(6.dp))
        }
        Icon(
            Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = Color(0xFFD72638),
            modifier = Modifier.size(20.dp).rotate(rotation)
        )
    }
}

@Composable
private fun StyleTimesSection(
    styleName: String,
    entries: List<PerformanceEntryState>,
    onAdd: () -> Unit,
    onRemove: (PerformanceEntryState) -> Unit,
    onUpdate: (PerformanceEntryState, String, String, String, String, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.28f))
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Pool, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                styleName.uppercase(),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                color = Color(0xFF2C1A1D).copy(alpha = 0.75f),
                letterSpacing = 1.sp
            )
        }

        if (entries.isNotEmpty()) Spacer(Modifier.height(10.dp))

        entries.forEach { entry ->
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                // Row 1: Distance + Time + Remove
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuthTextField(
                        value = entry.distance,
                        onValueChange = { onUpdate(entry, it, entry.time, entry.lactate, entry.bpmAvg, entry.bpmMax) },
                        label = "Distance",
                        modifier = Modifier.weight(0.9f),
                        isError = entry.distance.isNotBlank() && validateDistance(entry.distance) != null,
                        errorText = if (entry.distance.isNotBlank()) validateDistance(entry.distance) else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )
                    AuthSwimTimeField(
                        value = entry.time,
                        onValueChange = { onUpdate(entry, entry.distance, it, entry.lactate, entry.bpmAvg, entry.bpmMax) },
                        label = "Time (M:SS.ss)",
                        modifier = Modifier.weight(1f),
                        isError = entry.time.isNotBlank() && !isValidSwimTime(entry.time),
                        errorText = if (entry.time.isNotBlank() && !isValidSwimTime(entry.time)) "Use M:SS.ss (e.g. 1:23.45)" else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD72638).copy(alpha = 0.12f))
                            .clickable { onRemove(entry) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = Color(0xFFD72638), modifier = Modifier.size(16.dp))
                    }
                }
                // Row 2: Lactate + Avg BPM + Max BPM
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuthTextField(
                        value = entry.lactate,
                        onValueChange = { onUpdate(entry, entry.distance, entry.time, it, entry.bpmAvg, entry.bpmMax) },
                        label = "Lactate (mmol/L)",
                        modifier = Modifier.weight(1.2f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next)
                    )
                    AuthTextField(
                        value = entry.bpmAvg,
                        onValueChange = { onUpdate(entry, entry.distance, entry.time, entry.lactate, it, entry.bpmMax) },
                        label = "Avg BPM",
                        modifier = Modifier.weight(0.8f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                    )
                    AuthTextField(
                        value = entry.bpmMax,
                        onValueChange = { onUpdate(entry, entry.distance, entry.time, entry.lactate, entry.bpmAvg, it) },
                        label = "Max BPM",
                        modifier = Modifier.weight(0.8f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        AddRowButton(label = "Add $styleName time", onClick = onAdd)
    }
}

@Composable
private fun AddRowButton(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.AddCircle, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFFD72638))
    }
}
