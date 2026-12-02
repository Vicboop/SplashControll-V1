package com.example.splashcontrollv001.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Pool
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.example.splashcontrollv001.auth.AuthRepository
import com.example.splashcontrollv001.auth.AuthViewModel
import com.example.splashcontrollv001.auth.parseSwimTimeMillis
import com.example.splashcontrollv001.auth.distanceMeters
import com.example.splashcontrollv001.auth.recordStyles
import com.example.splashcontrollv001.auth.swimEntries
import java.text.Normalizer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.IconButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.rotate
import kotlin.math.roundToInt
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.min

@Composable
fun HomeScreen(
    viewModel: AuthViewModel,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    showGroups: Boolean,
    onShowGroupsChange: (Boolean) -> Unit,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToMfaSetup: () -> Unit,
    onNavigateToCreateAthlete: () -> Unit,
    onNavigateToCreateGroup: () -> Unit,
    onNavigateToAthleteDetails: (String) -> Unit,
    onNavigateToAthleteRecord: (String, String, Int) -> Unit,
    onNavigateToAthleteRecords: (String) -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToTeamShare: () -> Unit,
    onLogout: () -> Unit
) {
    val user = viewModel.currentUser

    // ── Hoisted data — loaded once, shared across all tabs ────────────────
    var athletes by remember { mutableStateOf<List<AuthRepository.AthleteProfile>>(emptyList()) }
    var groups by remember { mutableStateOf<List<AuthRepository.TrainingGroup>>(emptyList()) }
    var sessions by remember { mutableStateOf<List<AuthRepository.TimerTrainingSession>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(user?.id) {
        isLoading = true
        coroutineScope {
            val athletesDeferred = async { viewModel.getMyAthletes() }
            val groupsDeferred = async { viewModel.getMyGroups() }
            val sessionsDeferred = async { viewModel.getRecentTimerTrainingSessions() }
            athletes = athletesDeferred.await()
            groups = groupsDeferred.await()
            sessions = sessionsDeferred.await()
        }
        isLoading = false
        com.example.splashcontrollv001.auth.TeamShareRepository.requestSync()
    }

    DashboardBackground {
        Box(Modifier.fillMaxSize()) {
            when (selectedTab) {
                0 -> HomeDashboardTab(user, viewModel, athletes, groups, sessions, onNavigateToAthleteDetails)
                1 -> CalendarTab(viewModel, athletes, groups)
                2 -> Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Box(Modifier.weight(1f)) {
                        TimerScreen(
                            viewModel = viewModel,
                            initialAthletes = athletes,
                            initialGroups = groups,
                            initialSessions = sessions,
                            isLoadingTargets = isLoading,
                            onAthletesUpdated = { athletes = it },
                            onOpenAthleteRecord = onNavigateToAthleteRecord
                        )
                    }
                    CustomBottomNavBar(selectedTab = selectedTab, onTabSelected = onTabSelected)
                }
                3 -> AthletesTab(viewModel, user, athletes, groups, onNavigateToCreateAthlete, onNavigateToCreateGroup, onNavigateToAthleteDetails, onNavigateToAthleteRecords, showGroups, onShowGroupsChange, onAthletesChanged = { athletes = it }, onGroupsChanged = { groups = it })
                else -> SettingsTab(
                    user = user,
                    viewModel = viewModel,
                    onNavigateToChangePassword = onNavigateToChangePassword,
                    onNavigateToMfaSetup = onNavigateToMfaSetup,
                    onNavigateToCreateAthlete = onNavigateToCreateAthlete,
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToTeamShare = onNavigateToTeamShare,
                    onLogout = onLogout
                )
            }
            if (selectedTab != 2) {
                CustomBottomNavBar(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            // Full-screen loading overlay — fades out once all data is ready
            AnimatedVisibility(
                visible = isLoading,
                enter = EnterTransition.None,
                exit = fadeOut(animationSpec = tween(400))
            ) {
                HomeLoadingOverlay()
            }
        }
    }
}

@Composable
private fun HomeDashboardTab(
    user: AuthRepository.User?,
    viewModel: AuthViewModel,
    athletes: List<AuthRepository.AthleteProfile>,
    groups: List<AuthRepository.TrainingGroup>,
    sessions: List<AuthRepository.TimerTrainingSession>,
    onNavigateToAthleteDetails: (String) -> Unit
) {
    val now = remember { Calendar.getInstance() }
    val hour = now.get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 12 -> "BOM DIA"
        hour < 18 -> "BOA TARDE"
        else -> "BOA NOITE"
    }
    val firstName = user?.name?.split(" ")?.firstOrNull()?.uppercase() ?: "COACH"
    val todayDate = remember {
        SimpleDateFormat("dd MMM", Locale("pt", "PT")).format(now.time).uppercase()
    }
    val todayDayName = remember {
        arrayOf("Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday")[now.get(Calendar.DAY_OF_WEEK) - 1]
    }
    val todayGroups = remember(groups) {
        groups.filter { g -> g.schedule.any { it.day.equals(todayDayName, ignoreCase = true) } }
    }
    val trainingEvents = remember(athletes) {
        athletes
            .flatMap { it.trainingHistory }
            .distinctBy { "${it.date}|${it.style.lowercase().trim()}|${it.distance.trim()}|${it.time.trim()}" }
    }
    val trainingSdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val lastDayEvents = remember(trainingEvents) {
        if (trainingEvents.isEmpty()) emptyList()
        else {
            val latestDate = trainingEvents
                .maxByOrNull { runCatching { trainingSdf.parse(it.date)?.time }.getOrNull() ?: 0L }
                ?.date ?: return@remember emptyList<AuthRepository.TrainingHistoryEntry>()
            trainingEvents.filter { it.date == latestDate }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 100.dp)
    ) {
        // ── Header — sits on RED gradient, so all text/avatar must be white ──
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(greeting, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color.White.copy(alpha = 0.72f))
                Spacer(Modifier.height(2.dp))
                Text(firstName, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 30.sp, color = Color.White)
                Spacer(Modifier.height(2.dp))
                Text(todayDate, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color.White.copy(alpha = 0.58f))
            }
            Spacer(Modifier.width(12.dp))
            CoachAvatar(photoBase64 = user?.photoBase64 ?: "", name = user?.name ?: "", size = 54)
        }
        Spacer(Modifier.height(20.dp))

        // ── Stat chips ──────────────────────────────────────────────────────
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HomeStatCard(Modifier.weight(1f), Icons.Default.People, athletes.size.toString(), "ATLETAS")
            HomeStatCard(Modifier.weight(1f), Icons.Default.Group, groups.size.toString(), "GRUPOS")
            HomeStatCard(Modifier.weight(1f), Icons.Default.Timer, if (trainingEvents.size > 999) "999+" else trainingEvents.size.toString(), "SESSÕES")
        }
        Spacer(Modifier.height(18.dp))

        // ── Content ──────────────────────────────────────────────────────────
        run {
            val hasAnything = athletes.isNotEmpty() || groups.isNotEmpty() || sessions.isNotEmpty()

            // Fresh coach — nothing registered yet
            if (!hasAnything) {
                HomeOnboardingCard()
            } else {
                // Charts — only when there are coach-recorded training events
                if (trainingEvents.isNotEmpty()) {
                    WeeklyActivityCard(trainingEvents = trainingEvents)
                    Spacer(Modifier.height(12.dp))
                    FourWeekTrendCard(trainingEvents = trainingEvents)
                    Spacer(Modifier.height(12.dp))
                    StyleDistributionCard(trainingEvents = trainingEvents)
                    Spacer(Modifier.height(12.dp))
                }

                // Today's schedule — only when groups are scheduled today
                if (todayGroups.isNotEmpty()) {
                    TodayScheduleCard(groups = todayGroups)
                    Spacer(Modifier.height(12.dp))
                }

                // Last session
                HomeSectionHeader("ÚLTIMO TREINO", Icons.Default.Timer)
                Spacer(Modifier.height(8.dp))
                if (lastDayEvents.isEmpty()) {
                    HomeEmptyCard("Nenhum treino guardado ainda.\nUsa o cronómetro para registar o primeiro.")
                } else {
                    LastTrainingDayCard(events = lastDayEvents)
                }
                Spacer(Modifier.height(20.dp))

                // Athletes
                if (athletes.isNotEmpty()) {
                    HomeSectionHeader("ATLETAS", Icons.Default.Pool)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        athletes.take(10).forEach { athlete ->
                            AthleteHomeCard(athlete = athlete, onClick = { onNavigateToAthleteDetails(athlete.id) })
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }

                // Groups
                if (groups.isNotEmpty()) {
                    HomeSectionHeader("GRUPOS", Icons.Default.Group)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        groups.forEach { group -> GroupHomeCard(group = group, athletes = athletes) }
                    }
                }
            }
        }
    }
}

// ─── Weekly Bar Chart ────────────────────────────────────────────────────────

@Composable
private fun WeeklyActivityCard(trainingEvents: List<AuthRepository.TrainingHistoryEntry>) {
    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val dayCounts = remember(trainingEvents) {
        val counts = IntArray(7)
        val cal = Calendar.getInstance()
        trainingEvents.forEach { s ->
            runCatching {
                val d = sdf.parse(s.date) ?: return@runCatching
                cal.time = d
                val dow = (cal.get(Calendar.DAY_OF_WEEK) - 2 + 7) % 7
                counts[dow]++
            }
        }
        counts.toList()
    }
    val maxCount = dayCounts.max().coerceAtLeast(1)
    val todayDow = remember { (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 2 + 7) % 7 }
    val dayLabels = listOf("S", "T", "Q", "Q", "S", "S", "D")
    val chartBarH = 56.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("ATIVIDADE SEMANAL", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.38f))
                    Spacer(Modifier.height(1.dp))
                    Text("${trainingEvents.size} treinos", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color(0xFF2C1A1D))
                }
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFD72638).copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                dayCounts.forEachIndexed { idx, count ->
                    val isToday = idx == todayDow
                    val barColor = when {
                        isToday && count > 0 -> Color(0xFFD72638)
                        count > 0 -> Color(0xFFD72638).copy(alpha = 0.40f)
                        else -> Color(0xFF2C1A1D).copy(alpha = 0.08f)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.height(14.dp), contentAlignment = Alignment.Center) {
                            if (count > 0) {
                                Text(count.toString(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp,
                                    color = if (isToday) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.45f))
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(modifier = Modifier.height(chartBarH).width(24.dp), contentAlignment = Alignment.BottomCenter) {
                            val frac = (count.toFloat() / maxCount).coerceAtLeast(if (count == 0) 0.06f else 0.10f)
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .background(barColor)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(dayLabels[idx], fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp,
                            color = if (isToday) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.28f))
                        if (isToday) {
                            Spacer(Modifier.height(3.dp))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(Color(0xFFD72638)))
                        }
                    }
                }
            }
        }
    }
}

// ─── Four-Week Trend ─────────────────────────────────────────────────────────

@Composable
private fun FourWeekTrendCard(trainingEvents: List<AuthRepository.TrainingHistoryEntry>) {
    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val msPerWeek = 7L * 24L * 60L * 60L * 1000L
    val nowMs = remember { System.currentTimeMillis() }

    // weekCounts[0] = 3 weeks ago … [3] = this week
    val weekCounts = remember(trainingEvents) {
        val counts = IntArray(4)
        trainingEvents.forEach { s ->
            runCatching {
                val d = sdf.parse(s.date) ?: return@runCatching
                val diffWeeks = ((nowMs - d.time) / msPerWeek).toInt()
                if (diffWeeks in 0..3) counts[3 - diffWeeks]++
            }
        }
        counts.toList()
    }

    val totalVolume = remember(trainingEvents) {
        trainingEvents.sumOf { distanceMeters(it.distance) }
    }

    val thisWeek = weekCounts[3]
    val lastWeek = weekCounts[2]
    val trend = thisWeek - lastWeek
    val maxCount = weekCounts.max().coerceAtLeast(1)
    val weekLabels = listOf("−3S", "−2S", "−1S", "ESTA")
    val chartH = 44.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column {
                    Text("TENDÊNCIA MENSAL", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.38f))
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val trendColor = when {
                            trend > 0 -> Color(0xFF00B490)
                            trend < 0 -> Color(0xFFD72638)
                            else -> Color(0xFF2C1A1D).copy(alpha = 0.45f)
                        }
                        val trendLabel = when {
                            trend > 0 -> "↑ +$trend vs semana passada"
                            trend < 0 -> "↓ $trend vs semana passada"
                            else -> "= igual à semana passada"
                        }
                        Text(trendLabel, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = trendColor)
                    }
                }
                if (totalVolume > 0) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("VOLUME TOTAL", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.35f))
                        Text("${totalVolume}m", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                weekCounts.forEachIndexed { i, count ->
                    val isThis = i == 3
                    val barColor = when {
                        isThis && count > 0 -> Color(0xFFD72638)
                        count > 0 -> Color(0xFF2C1A1D).copy(alpha = 0.25f)
                        else -> Color(0xFF2C1A1D).copy(alpha = 0.08f)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(modifier = Modifier.height(14.dp), contentAlignment = Alignment.Center) {
                            if (count > 0) Text(count.toString(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = if (isThis) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.45f))
                        }
                        Spacer(Modifier.height(3.dp))
                        Box(modifier = Modifier.height(chartH).width(36.dp), contentAlignment = Alignment.BottomCenter) {
                            Box(
                                modifier = Modifier.width(36.dp).fillMaxHeight((count.toFloat() / maxCount).coerceAtLeast(0.06f))
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                                    .background(barColor)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(weekLabels[i], fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp, color = if (isThis) Color(0xFFD72638) else Color(0xFF2C1A1D).copy(alpha = 0.28f))
                    }
                }
            }
        }
    }
}

// ─── Style Donut ─────────────────────────────────────────────────────────────

@Composable
private fun StyleDistributionCard(trainingEvents: List<AuthRepository.TrainingHistoryEntry>) {
    val palette = listOf(
        Color(0xFFD72638), Color(0xFF2C7BE5), Color(0xFF00B490), Color(0xFFFF9500), Color(0xFF9B59B6)
    )
    val displayNames = mapOf(
        "freestyle" to "Livres", "livre" to "Livres", "crol" to "Livres",
        "backstroke" to "Costas", "costas" to "Costas",
        "breaststroke" to "Bruços", "bruços" to "Bruços",
        "butterfly" to "Mariposa", "mariposa" to "Mariposa",
        "medley" to "Medley", "estilos" to "Medley"
    )
    val groups = remember(trainingEvents) {
        trainingEvents.groupBy { it.style.lowercase().trim() }
            .mapValues { it.value.size }
            .entries.sortedByDescending { it.value }.take(5)
    }
    val total = groups.sumOf { it.value }.coerceAtLeast(1)
    val topStyle = groups.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column {
            Text("ESTILOS DE NADO", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.38f))
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                // Donut canvas
                Box(modifier = Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(92.dp)) {
                        val strokePx = 15.dp.toPx()
                        val inset = strokePx / 2f
                        val diam = min(size.width, size.height) - strokePx
                        val arcSize = Size(diam, diam)
                        val topLeft = Offset(inset, inset)
                        var startAngle = -90f
                        groups.forEachIndexed { i, (_, count) ->
                            val sweep = count.toFloat() / total * 360f
                            drawArc(
                                color = palette.getOrElse(i) { Color.LightGray },
                                startAngle = startAngle,
                                sweepAngle = sweep - 3f,
                                useCenter = false,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round),
                                size = arcSize,
                                topLeft = topLeft
                            )
                            startAngle += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${groups.size}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color(0xFF2C1A1D))
                        Text("estilos", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 8.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.4f))
                    }
                }
                // Legend
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    groups.forEachIndexed { i, (style, count) ->
                        val pct = (count.toFloat() / total * 100).roundToInt()
                        val name = displayNames[style] ?: style.replaceFirstChar { it.uppercase() }.ifBlank { "—" }
                        val color = palette.getOrElse(i) { Color.LightGray }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
                            Spacer(Modifier.width(7.dp))
                            Text(name, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF2C1A1D), modifier = Modifier.weight(1f))
                            Text("$pct%", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = color)
                        }
                    }
                }
            }
            if (topStyle != null) {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF2C1A1D).copy(alpha = 0.08f), thickness = 1.dp)
                Spacer(Modifier.height(10.dp))
                val topName = displayNames[topStyle.key] ?: topStyle.key.replaceFirstChar { it.uppercase() }.ifBlank { "—" }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Estilo dominante: ", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                    Text(topName, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF2C1A1D))
                    Text(" · ${topStyle.value} treinos", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                }
            }
        }
    }
}

// ─── Today's Schedule ────────────────────────────────────────────────────────

@Composable
private fun TodayScheduleCard(groups: List<AuthRepository.TrainingGroup>) {
    val todayDayName = remember {
        arrayOf("Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday")[Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1]
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFD72638), Color(0xFF8C1520))))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = Color.White.copy(alpha = 0.75f), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("HOJE", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color.White.copy(alpha = 0.65f))
            }
            Spacer(Modifier.height(3.dp))
            Text(
                "${groups.size} grupo${if (groups.size > 1) "s" else ""} agendado${if (groups.size > 1) "s" else ""}",
                fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 20.sp, color = Color.White
            )
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.18f), thickness = 1.dp)
            Spacer(Modifier.height(10.dp))
            groups.forEach { group ->
                val slot = group.schedule.firstOrNull { it.day.equals(todayDayName, ignoreCase = true) }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                        Spacer(Modifier.width(10.dp))
                        Text(group.name, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color.White)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!slot?.time.isNullOrBlank()) {
                            Text(slot!!.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                        }
                        Text("${group.athleteIds.size} atletas", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 10.sp, color = Color.White.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

// ─── Coach Avatar ─────────────────────────────────────────────────────────────

@Composable
private fun CoachAvatar(photoBase64: String, name: String, size: Int = 48) {
    val avatarBitmap = rememberBase64ImageBitmap(photoBase64)
    val initials = remember(name) {
        name.split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.take(1).uppercase() }.ifBlank { "?" }
    }

    // Avatar is always on the RED top gradient → use white
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        if (avatarBitmap != null) {
            Image(
                bitmap = avatarBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
        } else {
            Text(
                initials,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = (size * 0.35f).sp,
                color = Color.White
            )
        }
    }
}

// ─── Onboarding (empty state) ─────────────────────────────────────────────────

@Composable
private fun HomeOnboardingCard() {
    val steps = listOf(
        Icons.Default.PersonAdd  to "Cria os teus atletas no separador Atletas",
        Icons.Default.Group      to "Organiza-os em grupos de treino",
        Icons.Default.Timer      to "Usa o cronómetro para registar tempos"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF2C1A1D), Color(0xFF4A2028))))
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Pool, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("COMEÇA AQUI", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
            }
            Spacer(Modifier.height(8.dp))
            Text("Bem-vindo ao\nSplash Controll", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text("Ainda não tens dados registados. Segue os passos abaixo para começar.", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = Color.White.copy(alpha = 0.55f))
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.12f), thickness = 1.dp)
            Spacer(Modifier.height(16.dp))
            steps.forEachIndexed { i, (icon, label) ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 5.dp)) {
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).background(Color(0xFFD72638).copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${i + 1}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFFD72638))
                    }
                    Spacer(Modifier.width(12.dp))
                    Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.60f), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = Color.White.copy(alpha = 0.80f))
                }
            }
        }
    }
}

// ─── Section Header ───────────────────────────────────────────────────────────

@Composable
private fun HomeSectionHeader(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(title, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
    }
}

@Composable
private fun HomeStatCard(modifier: Modifier = Modifier, icon: ImageVector, value: String, label: String) {
    // Sits on RED gradient → frosted white glass
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.20f))
            .padding(vertical = 14.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(value, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color.White)
        Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp, color = Color.White.copy(alpha = 0.62f))
    }
}

@Composable
private fun HomeEmptyCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.72f))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(message, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.42f))
    }
}

@Composable
private fun LastSessionCard(session: AuthRepository.TimerTrainingSession, athletes: List<AuthRepository.AthleteProfile>) {
    val nameText = when {
        session.targetLabel.isNotBlank() -> session.targetLabel
        session.athleteIds.isNotEmpty() -> {
            val names = session.athleteIds.take(3).mapNotNull { id -> athletes.find { it.id == id }?.name?.split(" ")?.firstOrNull() }
            names.joinToString(", ") + if (session.athleteIds.size > 3) " +${session.athleteIds.size - 3}" else ""
        }
        else -> "—"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(colors = listOf(Color(0xFF2C1A1D), Color(0xFF5A2430))))
            .padding(20.dp)
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(session.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 32.sp, color = Color.White)
                    Text(
                        "${session.style.uppercase()} · ${session.distance.uppercase()}",
                        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(session.date, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color.White.copy(alpha = 0.7f))
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(imageVector = Icons.Default.People, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(nameText, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White.copy(alpha = 0.75f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (session.restTime.isNotBlank()) {
                    Text("Descanso ${session.restTime}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 9.sp, color = Color.White.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
private fun LastTrainingDayCard(events: List<AuthRepository.TrainingHistoryEntry>) {
    val date = events.firstOrNull()?.date ?: return
    val blocks = remember(events) {
        events.groupBy { "${it.style.lowercase().trim()}|${it.distance.lowercase().trim()}" }
    }
    val totalMeters = remember(events) {
        events.sumOf { it.distance.filter(Char::isDigit).toIntOrNull() ?: 0 }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(colors = listOf(Color(0xFF2C1A1D), Color(0xFF5A2430))))
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${totalMeters}m",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 32.sp,
                        color = Color.White
                    )
                    Text(
                        "${blocks.size} ${if (blocks.size == 1) "BLOCO" else "BLOCOS"} · ${events.size} ${if (events.size == 1) "SÉRIE" else "SÉRIES"}",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        color = Color(0xFFD72638)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        date,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
            Spacer(Modifier.height(12.dp))
            blocks.entries.forEach { block ->
                val parts = block.key.split("|")
                val style = parts.getOrElse(0) { "" }.replaceFirstChar { it.uppercase() }
                val distance = parts.getOrElse(1) { "" }.uppercase()
                val reps = block.value.size
                val bestTime = block.value.minByOrNull { e ->
                    e.time.split(":").let { p ->
                        val mins = p.getOrNull(0)?.toLongOrNull() ?: 0L
                        val secs = p.getOrElse(1) { p[0] }.replace(".", "").toLongOrNull() ?: 0L
                        mins * 10000L + secs
                    }
                }?.time ?: block.value.first().time

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFD72638).copy(alpha = 0.80f))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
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
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        bestTime,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AthleteHomeCard(athlete: AuthRepository.AthleteProfile, onClick: () -> Unit) {
    val avatarBitmap = rememberBase64ImageBitmap(athlete.photoBase64)

    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .clickable { onClick() }
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFD72638).copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(bitmap = avatarBitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Text(athlete.name.take(1).uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFFD72638))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            athlete.name.split(" ").firstOrNull() ?: athlete.name,
            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp,
            color = Color(0xFF2C1A1D), maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        if (athlete.mainStyle.isNotBlank()) {
            Text(athlete.mainStyle.take(4).uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 8.sp, color = Color(0xFFD72638).copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun GroupHomeCard(group: AuthRepository.TrainingGroup, athletes: List<AuthRepository.AthleteProfile>) {
    val scheduleText = group.schedule.firstOrNull()?.let { "${it.day} · ${it.time}" } ?: "Sem horário definido"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFD72638).copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = Icons.Default.Group, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(group.name, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF2C1A1D))
            Text(scheduleText, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 10.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
        }
        Text("${group.athleteIds.size} atletas", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFFD72638))
    }
}

@Composable
private fun ComingSoonTab(title: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(title, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color(0xFF2C1A1D))
    }
}

@Composable
private fun CalendarTab(
    viewModel: AuthViewModel,
    athletes: List<AuthRepository.AthleteProfile>,
    groups: List<AuthRepository.TrainingGroup>
) {
    val javaToday = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(javaToday.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(javaToday.get(Calendar.MONTH)) }
    var selectedDate by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }

    val datePattern = remember { Regex("\\d{2}/\\d{2}/\\d{4}") }
    val trainingByDate: Map<String, List<Pair<String, AuthRepository.TrainingHistoryEntry>>> = remember(athletes) {
        buildMap<String, MutableList<Pair<String, AuthRepository.TrainingHistoryEntry>>> {
            athletes.forEach { athlete ->
                athlete.trainingHistory.forEach { entry ->
                    val cleanDate = entry.date.trim()
                    if (cleanDate.matches(datePattern)) {
                        getOrPut(cleanDate) { mutableListOf() }.add(athlete.name to entry)
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 100.dp)
    ) {
        Text(
            "CALENDAR",
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 12.sp,
            color = Color(0xFFD72638)
        )
        Spacer(Modifier.height(4.dp))
        AuthTitle("YOUR\nSCHEDULE")
        Spacer(Modifier.height(6.dp))
        AuthSubtitle("Tap a day to see the training summary.")
        Spacer(Modifier.height(20.dp))

        MonthCalendar(
            modifier = Modifier.weight(1f),
            year = displayYear,
            month = displayMonth,
            today = javaToday,
            activeDates = trainingByDate.keys.toSet(),
            onPrev = {
                if (displayMonth == 0) { displayMonth = 11; displayYear-- }
                else displayMonth--
            },
            onNext = {
                if (displayMonth == 11) { displayMonth = 0; displayYear++ }
                else displayMonth++
            },
            onDayClick = { day -> selectedDate = Triple(displayYear, displayMonth, day) }
        )
    }

    selectedDate?.let { (year, month, day) ->
        val dateKey = String.format("%02d/%02d/%04d", day, month + 1, year)
        val dayEntries = trainingByDate[dateKey] ?: emptyList()
        val cal = Calendar.getInstance().apply { set(year, month, day) }
        val dayOfWeekName = arrayOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val scheduledGroups = groups.filter { group ->
            group.schedule.any { it.day.equals(dayOfWeekName, ignoreCase = true) }
        }
        DaySummarySheet(
            dateKey = dateKey,
            dayOfWeek = dayOfWeekName,
            trainingEntries = dayEntries,
            scheduledGroups = scheduledGroups,
            athletes = athletes,
            onDismiss = { selectedDate = null }
        )
    }
}

@Composable
private fun MonthCalendar(
    modifier: Modifier = Modifier,
    year: Int,
    month: Int,
    today: Calendar,
    activeDates: Set<String>,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onDayClick: (Int) -> Unit
) {
    val monthNames = arrayOf(
        "JANUARY", "FEBRUARY", "MARCH", "APRIL", "MAY", "JUNE",
        "JULY", "AUGUST", "SEPTEMBER", "OCTOBER", "NOVEMBER", "DECEMBER"
    )
    val cal = Calendar.getInstance().apply { set(year, month, 1) }
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val offset = (firstDayOfWeek + 5) % 7

    val isCurrentMonth = today.get(Calendar.YEAR) == year && today.get(Calendar.MONTH) == month
    val todayDay = today.get(Calendar.DAY_OF_MONTH)

    val totalCells = offset + daysInMonth
    val rows = (totalCells + 6) / 7

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Month navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFFFEFE4))
                    .clickable { onPrev() }
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month", tint = Color(0xFFD72638), modifier = Modifier.size(20.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    monthNames[month],
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Color(0xFF2C1A1D)
                )
                Text(
                    year.toString(),
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    color = Color(0xFF2C1A1D).copy(alpha = 0.45f)
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFFFEFE4))
                    .clickable { onNext() }
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Next month", tint = Color(0xFFD72638), modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        // Day-of-week headers
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { label ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        color = Color(0xFF2C1A1D).copy(alpha = 0.35f)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Day grid — each row takes equal share of remaining height
        Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
            for (row in 0 until rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNumber = cellIndex - offset + 1
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (dayNumber in 1..daysInMonth) {
                                val dateKey = String.format("%02d/%02d/%04d", dayNumber, month + 1, year)
                                val hasActivity = dateKey in activeDates
                                val isToday = isCurrentMonth && dayNumber == todayDay

                                val bgColor = when {
                                    isToday -> Color(0xFFD72638)
                                    hasActivity -> Color(0xFFFFEFE4)
                                    else -> Color.Transparent
                                }
                                val textColor = when {
                                    isToday -> Color.White
                                    hasActivity -> Color(0xFFD72638)
                                    else -> Color(0xFF2C1A1D)
                                }

                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(bgColor)
                                        .clickable { onDayClick(dayNumber) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        dayNumber.toString(),
                                        fontFamily = FontFamily.SansSerif,
                                        fontWeight = if (isToday || hasActivity) FontWeight.Black else FontWeight.Normal,
                                        fontSize = 14.sp,
                                        color = textColor
                                    )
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
private fun DaySummarySheet(
    dateKey: String,
    dayOfWeek: String,
    trainingEntries: List<Pair<String, AuthRepository.TrainingHistoryEntry>>,
    scheduledGroups: List<AuthRepository.TrainingGroup>,
    athletes: List<AuthRepository.AthleteProfile>,
    onDismiss: () -> Unit
) {
    // State lives here so remember is at consistent call-site depth
    var expandedCalGroups by remember { mutableStateOf(emptySet<String>()) }

    SheetShell(title = dayOfWeek.uppercase(), subtitle = dateKey, onDismiss = onDismiss) {
        if (trainingEntries.isEmpty() && scheduledGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF2C1A1D).copy(alpha = 0.05f))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Sem dados de treino para este dia.", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.50f))
            }
        }

        if (trainingEntries.isNotEmpty()) {
            // ── Totals summary bar ────────────────────────────────────────
            val totalMeters = trainingEntries.sumOf { (_, e) -> distanceMeters(e.distance) }
            val styleDistGroups = trainingEntries
                .groupBy { (_, e) -> "${e.style.uppercase()}|${e.distance.uppercase()}" }
                .toList()

            // Compact summary line: "3× 100M LIVRES  ·  2× 50M COSTAS  …"
            val summaryLine = styleDistGroups.joinToString("  ·  ") { (_, pairs) ->
                val first = pairs.first().second
                "${pairs.size}× ${first.distance.uppercase()} ${first.style.uppercase()}"
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF2C1A1D), Color(0xFF4A2028))))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("TREINO DO DIA", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color.White.copy(alpha = 0.55f))
                        if (totalMeters > 0) {
                            Text("${totalMeters}M TOTAL", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFFD72638))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(summaryLine, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Grouped entries ────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                styleDistGroups.forEach { (groupKey, groupPairs) ->
                    val first = groupPairs.first().second
                    val groupExpanded = groupKey in expandedCalGroups
                    val groupMeters = distanceMeters(first.distance) * groupPairs.size

                    if (groupPairs.size == 1) {
                        val (athleteName, entry) = groupPairs.first()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFEFE4))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.style} · ${entry.distance}".uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFF2C1A1D))
                                Text(athleteName, fontFamily = FontFamily.Serif, fontSize = 10.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.52f))
                            }
                            Text(entry.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 17.sp, color = Color(0xFFD72638))
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFEFE4))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedCalGroups = if (groupExpanded) expandedCalGroups - groupKey else expandedCalGroups + groupKey }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${groupPairs.size}× ${first.distance}".uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFFD72638))
                                    Text(first.style.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.42f))
                                }
                                if (groupMeters > 0) {
                                    Text("${groupMeters}m", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.38f))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Box(
                                    modifier = Modifier.size(24.dp).clip(CircleShape)
                                        .background(if (groupExpanded) Color(0xFF2C1A1D) else Color(0xFFD72638).copy(alpha = 0.13f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (groupExpanded) "−" else "+", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 14.sp, color = if (groupExpanded) Color.White else Color(0xFFD72638), lineHeight = 14.sp)
                                }
                            }

                            if (groupExpanded) {
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .background(Color(0xFF2C1A1D).copy(alpha = 0.04f))
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    groupPairs.forEachIndexed { i, (athleteName, entry) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("#${i + 1}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.30f), modifier = Modifier.width(26.dp))
                                            Text(athleteName, fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.65f), modifier = Modifier.weight(1f))
                                            Text(entry.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF2C1A1D))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (scheduledGroups.isNotEmpty()) {
            if (trainingEntries.isNotEmpty()) Spacer(Modifier.height(20.dp))
            Text(
                "GRUPOS AGENDADOS",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = Color(0xFF2C1A1D).copy(alpha = 0.48f)
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                scheduledGroups.forEach { group ->
                    val slots = group.schedule.filter { it.day.equals(dayOfWeek, ignoreCase = true) }
                    val groupAthletes = athletes.filter { it.id in group.athleteIds }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFEFE4))
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFD72638).copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Group, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(group.name.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF2C1A1D))
                            Text("${groupAthletes.size} atleta${if (groupAthletes.size != 1) "s" else ""}", fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                        }
                        slots.filter { it.time.isNotBlank() }.forEach { slot ->
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0xFFD72638).copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(slot.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AthletesTab(
    viewModel: AuthViewModel,
    user: AuthRepository.User?,
    externalAthletes: List<AuthRepository.AthleteProfile>,
    externalGroups: List<AuthRepository.TrainingGroup>,
    onNavigateToCreateAthlete: () -> Unit,
    onNavigateToCreateGroup: () -> Unit,
    onNavigateToAthleteDetails: (String) -> Unit,
    onNavigateToAthleteRecords: (String) -> Unit,
    showGroups: Boolean,
    onShowGroupsChange: (Boolean) -> Unit,
    onAthletesChanged: (List<AuthRepository.AthleteProfile>) -> Unit,
    onGroupsChanged: (List<AuthRepository.TrainingGroup>) -> Unit
) {
    // Local mutable copies — initialised from parent's pre-loaded data,
    // kept in sync and updated after mutations (edit, delete, add old time…)
    var athletes by remember { mutableStateOf(externalAthletes) }
    var groups by remember { mutableStateOf(externalGroups) }
    LaunchedEffect(externalAthletes) { athletes = externalAthletes }
    LaunchedEffect(externalGroups) { groups = externalGroups }

    var query by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf("ALL") }
    var selectedMeters by remember { mutableStateOf<Int?>(null) }
    var distanceMenuOpen by remember { mutableStateOf(false) }
    var hasTimesFilter by remember { mutableStateOf(false) }
    var sortByBestTime by remember { mutableStateOf(false) }
    var pickerGroup by remember { mutableStateOf<AuthRepository.TrainingGroup?>(null) }
    var editingAthlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var historyAthlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var historyGroup by remember { mutableStateOf<AuthRepository.TrainingGroup?>(null) }
    var oldTimeAthlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var oldTimeGroup by remember { mutableStateOf<AuthRepository.TrainingGroup?>(null) }
    var raceAthlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var goalAthlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var bestRecordsAthlete by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var athleteToRemove by remember { mutableStateOf<AuthRepository.AthleteProfile?>(null) }
    var removingAthlete by remember { mutableStateOf(false) }
    var removalError by remember { mutableStateOf("") }
    var showMergeTimes by remember { mutableStateOf(false) }
    var mergeMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val isAnyOverlayOpen = pickerGroup != null || editingAthlete != null ||
        historyAthlete != null || historyGroup != null ||
        oldTimeAthlete != null || oldTimeGroup != null ||
        raceAthlete != null || goalAthlete != null || bestRecordsAthlete != null

    BackHandler(enabled = isAnyOverlayOpen) {
        pickerGroup = null
        editingAthlete = null
        historyAthlete = null
        historyGroup = null
        oldTimeAthlete = null
        oldTimeGroup = null
        raceAthlete = null
        goalAthlete = null
        bestRecordsAthlete = null
    }

    val styles = remember {
        listOf(
            "ALL" to "Todos", "Butterfly" to "Mariposa", "Backstroke" to "Costas",
            "Breaststroke" to "Bruços", "Freestyle" to "Livres", "Medley" to "Estilos", "Open Water" to "Águas abertas"
        )
    }
    val availableMeters = remember(athletes) {
        athletes.asSequence()
            .flatMap { athlete -> recordStyles.asSequence().flatMap { athlete.swimEntries(it).asSequence() } }
            .filter { (parseSwimTimeMillis(it.time) ?: 0L) > 0L }
            .mapNotNull { it.distanceMeters() }
            .distinct()
            .sorted()
            .toList()
    }
    fun clearAthleteFilters() {
        query = ""
        selectedStyle = "ALL"
        selectedMeters = null
        hasTimesFilter = false
        sortByBestTime = false
    }

    val filteredAthletes = remember(athletes, query, selectedStyle, selectedMeters, hasTimesFilter, sortByBestTime) {
        val search = athleteSearchText(query)
        val searchedStyles = if (search.length < 3) emptyList() else styles
            .filter { (style, label) ->
                style != "ALL" && (athleteSearchText(style).contains(search) || athleteSearchText(label).contains(search))
            }.map { it.first }
        val filteredStyles = if (selectedStyle == "ALL") recordStyles else listOf(selectedStyle)

        athletes.mapNotNull { athlete ->
            val bestTime = filteredStyles.asSequence().flatMap { style ->
                athlete.swimEntries(style).asSequence()
                    .filter { selectedMeters == null || it.distanceMeters() == selectedMeters }
                    .mapNotNull { entry ->
                    parseSwimTimeMillis(entry.time)?.takeIf { it > 0L }?.let {
                        AthleteListTime(style, entry, it)
                    }
                }
            }.minByOrNull { it.millis }
            val matchesQuery = search.isEmpty() ||
                listOf(athlete.name, athlete.email, athlete.mainStyle).any { athleteSearchText(it).contains(search) } ||
                searchedStyles.any { style -> athlete.swimEntries(style).any { (parseSwimTimeMillis(it.time) ?: 0L) > 0L } }
            val needsTime = hasTimesFilter || selectedStyle != "ALL" || selectedMeters != null
            if (matchesQuery && (!needsTime || bestTime != null)) athlete to bestTime else null
        }.let { results ->
            if (sortByBestTime) results.sortedBy { it.second?.millis ?: Long.MAX_VALUE } else results
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(showGroups) {
        listState.scrollToItem(0)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    AuthTitle(if (showGroups) "Grupos" else "Atletas")
                    if (user?.accountType == AuthRepository.ACCOUNT_TYPE_COACH) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color(0xFFD72638))
                                .clickable { if (showGroups) onNavigateToCreateGroup() else onNavigateToCreateAthlete() }
                                .padding(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = if (showGroups) "Adicionar grupo" else "Adicionar atleta", tint = Color.White)
                        }
                    }
                }

                if (!showGroups && user?.accountType == AuthRepository.ACCOUNT_TYPE_COACH) {
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (athletes.size >= 2) {
                                mergeMessage = null
                                showMergeTimes = true
                            } else {
                                mergeMessage = "São necessários pelo menos dois atletas para unir tempos."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD72638))
                    ) {
                        Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unir atletas")
                    }
                    mergeMessage?.let { Text(it, fontSize = 13.sp, color = Color(0xFF2C1A1D)) }
                }

                Spacer(Modifier.height(16.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !showGroups,
                        onClick = { onShowGroupsChange(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) { Text("Atletas") }
                    SegmentedButton(
                        selected = showGroups,
                        onClick = { onShowGroupsChange(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) { Text("Grupos") }
                }
            }
        }

        if (!showGroups) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AuthTextField(value = query, onValueChange = { query = it }, label = "Pesquisar nome ou estilo")
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Color.White).padding(12.dp)
                    ) {
                        val chipColors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFFBE4E8),
                            selectedLabelColor = Color(0xFFA81629)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            styles.forEach { (style, label) ->
                                FilterChip(
                                    selected = selectedStyle == style,
                                    onClick = { selectedStyle = style },
                                    label = { Text(label) },
                                    shape = RoundedCornerShape(20.dp),
                                    colors = chipColors
                                )
                            }
                        }
                        HorizontalDivider(color = Color(0xFFF0E8E9))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.weight(1f)) {
                                OutlinedButton(
                                    onClick = { distanceMenuOpen = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Text(selectedMeters?.let { "$it m" } ?: "Distância", maxLines = 1)
                                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = distanceMenuOpen, onDismissRequest = { distanceMenuOpen = false }) {
                                    DropdownMenuItem(text = { Text("Todas as distâncias") }, onClick = {
                                        selectedMeters = null
                                        distanceMenuOpen = false
                                    })
                                    availableMeters.forEach { meters ->
                                        DropdownMenuItem(text = { Text("$meters m") }, onClick = {
                                            selectedMeters = meters
                                            distanceMenuOpen = false
                                        })
                                    }
                                }
                            }
                            if (query.isNotBlank() || selectedStyle != "ALL" || selectedMeters != null || hasTimesFilter || sortByBestTime) {
                                TextButton(onClick = ::clearAthleteFilters) { Text("Limpar filtros") }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = hasTimesFilter,
                                onClick = { hasTimesFilter = !hasTimesFilter },
                                label = { Text("Com tempos") },
                                colors = chipColors,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = sortByBestTime,
                                onClick = { sortByBestTime = !sortByBestTime },
                                label = { Text("Melhor tempo") },
                                colors = chipColors,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            when {
                athletes.isEmpty() -> item { EmptyAthletesState(onNavigateToCreateAthlete) }
                filteredAthletes.isEmpty() -> item {
                    Column {
                        SummaryCard("Sem resultados", "Experimenta outro nome ou limpa os filtros.")
                        TextButton(onClick = ::clearAthleteFilters) { Text("Limpar pesquisa e filtros") }
                    }
                }
                else -> items(filteredAthletes, key = { it.first.id }) { (athlete, matchingTime) ->
                    AthleteCard(
                        athlete = athlete,
                        matchingTime = matchingTime,
                        onDetails = { onNavigateToAthleteDetails(athlete.id) },
                        onEdit = { editingAthlete = athlete },
                        onHistory = { historyAthlete = athlete },
                        onAddOldTime = { oldTimeAthlete = athlete },
                        onAddRace = { raceAthlete = athlete },
                        onAddGoal = { goalAthlete = athlete },
                        onBestRecords = { onNavigateToAthleteRecords(athlete.id) },
                        onRemove = {
                            removalError = ""
                            athleteToRemove = athlete
                        }
                    )
                }
            }
        } else {
            if (groups.isEmpty()) {
                item { EmptyGroupsState(onNavigateToCreateGroup) }
            } else {
                items(groups, key = { it.id }) { group ->
                    TrainingGroupCard(
                        group = group,
                        athletes = athletes,
                        onAddAthletes = { pickerGroup = group },
                        onHistory = { historyGroup = group },
                        onAddOldTime = { oldTimeGroup = group }
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    athleteToRemove?.let { athlete ->
        AlertDialog(
            onDismissRequest = { if (!removingAthlete) athleteToRemove = null },
            title = { Text("Remover atleta?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${athlete.name} será arquivado e retirado da lista e dos grupos.")
                    if (removalError.isNotBlank()) Text(removalError, color = Color(0xFFD72638))
                }
            },
            confirmButton = {
                TextButton(enabled = !removingAthlete, onClick = {
                    removingAthlete = true
                    scope.launch {
                        try {
                            when (val result = viewModel.archiveAthlete(athlete.id)) {
                                AuthRepository.AuthResult.Success -> {
                                    athletes = athletes.filterNot { it.id == athlete.id }
                                    onAthletesChanged(athletes)
                                    groups = viewModel.getMyGroups()
                                    onGroupsChanged(groups)
                                    athleteToRemove = null
                                }
                                is AuthRepository.AuthResult.Error -> removalError = result.message
                            }
                        } finally {
                            removingAthlete = false
                        }
                    }
                }) { Text("Remover", color = Color(0xFFD72638)) }
            },
            dismissButton = {
                TextButton(enabled = !removingAthlete, onClick = { athleteToRemove = null }) { Text("Cancelar") }
            }
        )
    }

    if (showMergeTimes) {
        MergeAthleteTimesDialog(
            athletes = athletes,
            onDismiss = { showMergeTimes = false },
            onMerge = viewModel::mergeAthleteTimes,
            onMerged = { target ->
                athletes = viewModel.getMyAthletes()
                onAthletesChanged(athletes)
                groups = viewModel.getMyGroups()
                onGroupsChanged(groups)
                mergeMessage = "Tempos reunidos em ${target.name}. Perfil duplicado removido."
                showMergeTimes = false
            }
        )
    }

    pickerGroup?.let { group ->
        AthletePickerSheet(
            title = group.name,
            athletes = athletes,
            initialSelected = group.athleteIds.toSet(),
            onDismiss = { pickerGroup = null },
            onConfirm = { newIds ->
                groups = groups.map { if (it.id == group.id) it.copy(athleteIds = newIds.toList()) else it }
                pickerGroup = null
                scope.launch { viewModel.updateGroupAthletes(group.id, newIds.toList()) }
            }
        )
    }

    editingAthlete?.let { athlete ->
        EditAthleteInfoSheet(
            athlete = athlete,
            onDismiss = { editingAthlete = null },
            onSave = { name, birthDate, height, weight, bpm, gender, mainStyle, photo ->
                val result = viewModel.updateAthleteInfo(athlete.id, name, birthDate, height, weight, bpm, gender, mainStyle, photo)
                if (result is AuthRepository.AuthResult.Success) {
                    athletes = viewModel.getMyAthletes()
                    editingAthlete = null
                }
                result
            }
        )
    }

    historyAthlete?.let { athlete ->
        HistorySheet(
            title = athlete.name,
            entries = athlete.trainingHistory,
            onDismiss = { historyAthlete = null },
            onDeleteEntry = { entry ->
                scope.launch {
                    viewModel.deleteHistoryEntry(athlete.id, entry)
                    athletes = viewModel.getMyAthletes()
                    historyAthlete = athletes.firstOrNull { it.id == athlete.id }
                }
            },
            onEditEntry = { entry, newTime, entryTitle, comment ->
                val result = viewModel.editHistoryEntry(athlete.id, entry, newTime, entryTitle, comment)
                if (result is AuthRepository.AuthResult.Success) {
                    athletes = viewModel.getMyAthletes()
                    historyAthlete = athletes.firstOrNull { it.id == athlete.id }
                }
                result
            }
        )
    }

    historyGroup?.let { group ->
        GroupSessionsSheet(
            group = group,
            viewModel = viewModel,
            onDismiss = { historyGroup = null },
            onAthletesChanged = { scope.launch { athletes = viewModel.getMyAthletes() } }
        )
    }

    oldTimeAthlete?.let { athlete ->
        OldTrainingTimeSheet(
            title = athlete.name,
            onDismiss = { oldTimeAthlete = null },
            onSave = { style, distance, time, date, entryTitle, comment ->
                scope.launch {
                    viewModel.saveTrainingTime(listOf(athlete.id), style, distance, time, date, entryTitle, comment)
                    athletes = viewModel.getMyAthletes()
                    oldTimeAthlete = null
                }
            }
        )
    }

    raceAthlete?.let { athlete ->
        RaceTimeSheet(
            title = athlete.name,
            onDismiss = { raceAthlete = null },
            onSave = { style, distance, time, entryTitle, comment ->
                scope.launch {
                    viewModel.saveRaceTime(athlete.id, style, distance, time, entryTitle, comment)
                    athletes = viewModel.getMyAthletes()
                    raceAthlete = null
                }
            }
        )
    }

    goalAthlete?.let { athlete ->
        GoalSheet(
            title = athlete.name,
            onDismiss = { goalAthlete = null },
            onSave = { style, distance, time ->
                scope.launch {
                    viewModel.addAthleteGoal(athlete.id, style, distance, time)
                    athletes = viewModel.getMyAthletes()
                    goalAthlete = null
                }
            }
        )
    }

    oldTimeGroup?.let { group ->
        OldTrainingTimeSheet(
            title = group.name,
            onDismiss = { oldTimeGroup = null },
            onSave = { style, distance, time, date, entryTitle, comment ->
                scope.launch {
                    // Group times are kept strictly in the group's own history (never written to individual athletes)
                    viewModel.saveTimerTrainingSession(
                        AuthRepository.TimerTrainingSession(
                            date = date.trim(),
                            targetLabel = group.name,
                            targetType = "Group",
                            athleteIds = emptyList(),
                            style = style,
                            distance = distance.trim(),
                            time = time.trim(),
                            title = entryTitle.trim(),
                            comment = comment.trim(),
                            groupId = group.id
                        )
                    )
                    oldTimeGroup = null
                }
            }
        )
    }

    bestRecordsAthlete?.let { athlete ->
        BestRecordsSheet(
            athlete = athlete,
            onDismiss = { bestRecordsAthlete = null },
            onDeleteEntry = { style, distance ->
                scope.launch {
                    viewModel.deleteTrainingEntry(athlete.id, style, distance)
                    athletes = viewModel.getMyAthletes()
                    bestRecordsAthlete = athletes.firstOrNull { it.id == athlete.id }
                }
            },
            onEditEntry = { style, distance, newTime, entryTitle, comment ->
                val result = viewModel.editTrainingEntry(athlete.id, style, distance, newTime, entryTitle, comment)
                if (result is AuthRepository.AuthResult.Success) {
                    athletes = viewModel.getMyAthletes()
                    bestRecordsAthlete = athletes.firstOrNull { it.id == athlete.id }
                }
                result
            }
        )
    }
}

@Composable
private fun EmptyAthletesState(onNavigateToCreateAthlete: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Pool, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(12.dp))
        Text("No athletes yet", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
        Spacer(Modifier.height(6.dp))
        Text("Create your first swimmer to start tracking real records, training, goals and competition results.", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.66f))
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFD72638))
                .clickable { onNavigateToCreateAthlete() }
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text("CREATE ATHLETE", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
private fun EmptyGroupsState(onNavigateToCreateGroup: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Group, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(42.dp))
        Spacer(Modifier.height(12.dp))
        Text("No groups yet", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
        Spacer(Modifier.height(6.dp))
        Text("Create your first training group to organize swimmers by schedule and skill level.", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.66f))
        Spacer(Modifier.height(18.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFFD72638))
                .clickable { onNavigateToCreateGroup() }
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text("CREATE GROUP", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TrainingGroupCard(
    group: AuthRepository.TrainingGroup,
    athletes: List<AuthRepository.AthleteProfile>,
    onAddAthletes: () -> Unit = {},
    onHistory: () -> Unit = {},
    onAddOldTime: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    val groupAthletes = remember(athletes, group.athleteIds) {
        val idSet = group.athleteIds.toSet()
        athletes.filter { it.id in idSet }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFD72638).copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Group, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(group.name.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color(0xFF2C1A1D), fontSize = 16.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${group.athleteIds.size} athlete${if (group.athleteIds.size != 1) "s" else ""}",
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        color = Color(0xFF2C1A1D).copy(alpha = 0.62f)
                    )
                    if (group.subGroups.isNotEmpty()) {
                        Text("Â·", fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.4f))
                        Text(
                            "${group.subGroups.size} sub-group${if (group.subGroups.size != 1) "s" else ""}",
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            color = Color(0xFF2C1A1D).copy(alpha = 0.62f)
                        )
                    }
                }
            }
            IconButton(onClick = onAddAthletes) {
                Icon(Icons.Filled.PersonAdd, contentDescription = "Add athletes", tint = Color(0xFFD72638), modifier = Modifier.size(22.dp))
            }
            Box {
                IconButton(onClick = { menuOpen = !menuOpen }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Group actions", tint = Color(0xFF2C1A1D).copy(alpha = 0.62f))
                }
                ActionMenu(
                    expanded = menuOpen,
                    items = listOf(
                        "View history" to Icons.Filled.History,
                        "Add old time" to Icons.Filled.AccessTime
                    ),
                    onDismiss = { menuOpen = false },
                    onClick = { label ->
                        menuOpen = false
                        if (label == "View history") onHistory() else onAddOldTime()
                    }
                )
            }
            Icon(
                if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = Color(0xFFD72638)
            )
        }

        // Schedule chips
        if (group.schedule.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                group.schedule.forEach { slot ->
                    val label = if (slot.time.isNotBlank()) {
                        "${slot.day.take(3)}  Â·  ${slot.time}"
                    } else {
                        slot.day.take(3)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFFFEFE4))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(label, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                    }
                }
            }
        }

        // Expanded details
        if (expanded) {
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFF2C1A1D).copy(alpha = 0.1f))
            Spacer(Modifier.height(12.dp))

            if (groupAthletes.isNotEmpty()) {
                Text("ATHLETES", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.48f))
                Spacer(Modifier.height(8.dp))
                groupAthletes.forEach { athlete ->
                    Row(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD72638).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            val avatarBitmap = rememberBase64ImageBitmap(athlete.photoBase64)
                            if (avatarBitmap != null) {
                                Image(
                                    bitmap = avatarBitmap,
                                    contentDescription = athlete.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            } else {
                                Text(athlete.name.take(1).uppercase().ifBlank { "A" }, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color(0xFFD72638), fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(athlete.name, fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D), fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (group.subGroups.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text("SUB-GROUPS", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.48f))
                Spacer(Modifier.height(8.dp))
                group.subGroups.forEach { sg ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFEFE4))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(sg.name.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF2C1A1D))
                            if (sg.skillLevel.isNotBlank()) {
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFD72638).copy(alpha = 0.12f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(sg.skillLevel, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFFD72638))
                                }
                            }
                        }
                        if (sg.athleteIds.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            val sgAthleteNames = athletes.filter { it.id in sg.athleteIds }.map { it.name }
                            Text(sgAthleteNames.joinToString(", ").ifBlank { "${sg.athleteIds.size} athletes" }, fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.66f))
                        }
                    }
                }
            }
        }
    }
}

private data class AthleteListTime(
    val style: String,
    val entry: AuthRepository.PerformanceEntry,
    val millis: Long
)

@Composable
private fun AthleteCard(
    athlete: AuthRepository.AthleteProfile,
    matchingTime: AthleteListTime?,
    onDetails: () -> Unit = {},
    onEdit: () -> Unit = {},
    onHistory: () -> Unit = {},
    onAddOldTime: () -> Unit = {},
    onAddRace: () -> Unit = {},
    onAddGoal: () -> Unit = {},
    onBestRecords: () -> Unit = {},
    onRemove: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    var exportOpen by remember { mutableStateOf(false) }
    if (exportOpen) RecordsExportDialog(athleteId = athlete.id, onDismiss = { exportOpen = false })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = "Ver perfil", onClick = onDetails)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFD72638).copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                val avatarBitmap = rememberBase64ImageBitmap(athlete.photoBase64)
                if (avatarBitmap != null) {
                    Image(bitmap = avatarBitmap, contentDescription = athlete.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                } else {
                    Text(athlete.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.let { parts -> listOfNotNull(parts.firstOrNull(), parts.lastOrNull()?.takeIf { parts.size > 1 }).joinToString("") { it.take(1).uppercase() } }.ifBlank { "A" }, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, color = Color(0xFFD72638), fontSize = 16.sp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    athlete.name,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF2C1A1D),
                    fontSize = 16.sp,
                    lineHeight = 19.sp
                )
                val subtitle = matchingTime?.let { result ->
                    val distance = result.entry.distance.trim().removeSuffix("m").trim()
                    listOf(result.entry.time, recordStyleLabel(result.style), "$distance m").joinToString(" · ")
                } ?: athlete.mainStyle
                if (subtitle.isNotBlank()) {
                    Text(subtitle, fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                }
            }
            Box {
                IconButton(onClick = { menuOpen = !menuOpen }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Ações do atleta", tint = Color(0xFF2C1A1D).copy(alpha = 0.62f))
                }
                ActionMenu(
                    expanded = menuOpen,
                    items = listOf(
                        "Melhores registos" to Icons.Filled.MonitorHeart,
                        "Partilhar melhores tempos" to Icons.Filled.Share,
                        "Editar perfil" to Icons.Filled.Edit,
                        "Adicionar prova" to Icons.Filled.Pool,
                        "Adicionar objetivo" to Icons.Filled.CheckCircle,
                        "Ver histórico" to Icons.Filled.History,
                        "Adicionar tempo anterior" to Icons.Filled.AccessTime,
                        "Remover atleta" to Icons.Filled.Delete
                    ),
                    onDismiss = { menuOpen = false },
                    onClick = { label ->
                        menuOpen = false
                        when (label) {
                            "Melhores registos" -> onBestRecords()
                            "Partilhar melhores tempos" -> { exportOpen = true }
                            "Editar perfil" -> onEdit()
                            "Adicionar prova" -> onAddRace()
                            "Adicionar objetivo" -> onAddGoal()
                            "Ver histórico" -> onHistory()
                            "Adicionar tempo anterior" -> onAddOldTime()
                            "Remover atleta" -> onRemove()
                        }
                    }
                )
            }
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFD72638),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ActionMenu(
    expanded: Boolean,
    items: List<Pair<String, ImageVector>>,
    onDismiss: () -> Unit,
    onClick: (String) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .width(178.dp)
            .background(Color(0xFFFFF9F4))
            .border(1.dp, Color(0xFF2C1A1D).copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(vertical = 6.dp)
    ) {
        items.forEach { (label, icon) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClick(label) }
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(label.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFF2C1A1D))
            }
        }
    }
}

@Composable
private fun EditAthleteInfoSheet(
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

    SheetShell(title = "EDIT ATHLETE", subtitle = athlete.email, onDismiss = onDismiss) {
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
private fun OldTrainingTimeSheet(
    title: String,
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

    SheetShell(title = "ADD OLD TIME", subtitle = title, onDismiss = onDismiss) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            styles.forEach { option ->
                val selected = style == option
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Color(0xFFD72638) else Color(0xFFFFEFE4))
                        .clickable { style = option }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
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
private fun RaceTimeSheet(
    title: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    val styles = listOf("Freestyle", "Backstroke", "Breaststroke", "Butterfly", "Medley")
    var style by remember { mutableStateOf(styles.first()) }
    var distance by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var entryTitle by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }

    SheetShell(title = "ADD RACE", subtitle = title, onDismiss = onDismiss) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            styles.forEach { option ->
                val selected = style == option
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Color(0xFFD72638) else Color(0xFFFFEFE4))
                        .clickable { style = option }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(option.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = if (selected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.62f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        AuthTextField(distance, { distance = it }, "Distance (ex: 100m)")
        Spacer(Modifier.height(10.dp))
        AuthSwimTimeField(time, { time = it }, "Race time (ex: 1:12.34)")
        Spacer(Modifier.height(10.dp))
        TimeNotesFields(entryTitle, { entryTitle = it }, comment, { comment = it })
        Spacer(Modifier.height(16.dp))
        AuthButton("Save race", onClick = { onSave(style, distance, time, entryTitle, comment) }, enabled = distance.isNotBlank() && com.example.splashcontrollv001.auth.parseSwimTimeMillis(time) != null)
    }
}

@Composable
private fun GoalSheet(
    title: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val styles = listOf("Freestyle", "Backstroke", "Breaststroke", "Butterfly", "Medley")
    var style by remember { mutableStateOf(styles.first()) }
    var distance by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }

    SheetShell(title = "ADD GOAL", subtitle = title, onDismiss = onDismiss) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            styles.forEach { option ->
                val selected = style == option
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) Color(0xFFD72638) else Color(0xFFFFEFE4))
                        .clickable { style = option }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(option.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = if (selected) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.62f))
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        AuthTextField(distance, { distance = it }, "Distance (ex: 100m)")
        Spacer(Modifier.height(10.dp))
        AuthSwimTimeField(time, { time = it }, "Target time (ex: 1:12.34)")
        Spacer(Modifier.height(16.dp))
        AuthButton("Save goal", onClick = { onSave(style, distance, time) }, enabled = distance.isNotBlank() && com.example.splashcontrollv001.auth.parseSwimTimeMillis(time) != null)
    }
}

@Composable
private fun HistorySheet(
    title: String,
    entries: List<AuthRepository.TrainingHistoryEntry>,
    onDismiss: () -> Unit,
    onDeleteEntry: ((AuthRepository.TrainingHistoryEntry) -> Unit)? = null,
    onEditEntry: (suspend (AuthRepository.TrainingHistoryEntry, String, String, String) -> AuthRepository.AuthResult)? = null
) {
    var periodFilter by remember { mutableStateOf("Todos") }
    var styleFilter by remember { mutableStateOf("Todos") }
    var editTarget by remember { mutableStateOf<AuthRepository.TrainingHistoryEntry?>(null) }

    val periods = listOf("Todos", "7D", "30D", "3M")
    val styleOptions = listOf("Todos", "Freestyle", "Backstroke", "Breaststroke", "Butterfly", "Medley")
    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    val filtered = remember(entries, periodFilter, styleFilter) {
        val nowMillis = System.currentTimeMillis()
        entries.filter { e ->
            val inPeriod = if (periodFilter == "Todos") {
                true
            } else {
                val days = when (periodFilter) { "7D" -> 7L; "30D" -> 30L; "3M" -> 90L; else -> 0L }
                if (days <= 0L) true
                else {
                    val dateStr = historyDateKey(e.date)
                    val parsed = runCatching { sdf.parse(dateStr) }.getOrNull()
                    parsed == null || parsed.time >= nowMillis - days * 24 * 3600 * 1000L
                }
            }
            inPeriod && (styleFilter == "Todos" || e.style.equals(styleFilter, ignoreCase = true))
        }
    }
    val blocks = remember(filtered) {
        filtered.groupBy { historyDateKey(it.date) }.toList().asReversed()
    }

    Box(Modifier.fillMaxSize()) {
        SheetShell(title = "HISTORY", subtitle = title, onDismiss = onDismiss) {
            // Period filter
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                periods.forEach { p ->
                    val sel = periodFilter == p
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (sel) Color(0xFFD72638) else Color(0xFFFFEFE4))
                            .clickable { periodFilter = p }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(p, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = if (sel) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.62f))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            // Style filter
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                styleOptions.forEach { s ->
                    val sel = styleFilter == s
                    Box(
                        modifier = Modifier.clip(RoundedCornerShape(16.dp))
                            .background(if (sel) Color(0xFF2C1A1D) else Color(0xFFFFEFE4))
                            .clickable { styleFilter = s }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(s.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = if (sel) Color.White else Color(0xFF2C1A1D).copy(alpha = 0.62f))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))

            if (filtered.isEmpty()) {
                Text("Sem registos para este filtro.", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.62f))
            } else {
                var expandedDate by remember(blocks) { mutableStateOf(blocks.firstOrNull()?.first) }
                var expandedGroups by remember { mutableStateOf(emptySet<String>()) }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    blocks.forEach { (date, dayEntries) ->
                        val totalMeters = dayEntries.sumOf { distanceMeters(it.distance) }
                        val dateExpanded = expandedDate == date

                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFEFE4))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            // ── Date header ──
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { expandedDate = if (dateExpanded) null else date },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(date.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF2C1A1D))
                                    Text("${dayEntries.size} registo${if (dayEntries.size != 1) "s" else ""} · ${totalMeters}m", fontFamily = FontFamily.Serif, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.58f))
                                }
                                Text("${totalMeters}M", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color(0xFFD72638))
                            }

                            // ── Grouped entries (when date expanded) ──
                            if (dateExpanded) {
                                Spacer(Modifier.height(8.dp))
                                val styleDistGroups = dayEntries.asReversed()
                                    .groupBy { "${it.style}|${it.distance}" }
                                    .toList()

                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    styleDistGroups.forEach { (groupKey, groupEntries) ->
                                        val groupId = "$date|$groupKey"
                                        val groupExpanded = groupId in expandedGroups
                                        val first = groupEntries.first()
                                        val owner = historyEntryOwner(first.date)

                                        if (groupEntries.size == 1) {
                                            // ── Single entry ──
                                            Row(
                                                modifier = Modifier.fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFFFFF7F1))
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("${first.style} ${first.distance}".uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFF2C1A1D))
                                                    TimeNotesText(first.title, first.comment)
                                                    LapsText(first.laps)
                                                    if (owner != null) Text(owner, fontFamily = FontFamily.Serif, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.52f))
                                                }
                                                Text(first.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFFD72638))
                                                if (onEditEntry != null || onDeleteEntry != null) {
                                                    Row {
                                                        if (onEditEntry != null) IconButton(onClick = { editTarget = first }, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Edit, null, tint = Color(0xFF2C1A1D).copy(alpha = 0.40f), modifier = Modifier.size(13.dp)) }
                                                        if (onDeleteEntry != null) IconButton(onClick = { onDeleteEntry(first) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Delete, null, tint = Color(0xFFD72638).copy(alpha = 0.60f), modifier = Modifier.size(13.dp)) }
                                                    }
                                                }
                                            }
                                        } else {
                                            // ── Multiple entries — grouped ──
                                            Column(
                                                modifier = Modifier.fillMaxWidth()
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFFFFF7F1))
                                            ) {
                                                // Group header
                                                Row(
                                                    modifier = Modifier.fillMaxWidth()
                                                        .clickable { expandedGroups = if (groupExpanded) expandedGroups - groupId else expandedGroups + groupId }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text("${groupEntries.size}× ${first.distance}".uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFFD72638))
                                                        Text(first.style.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                                                        if (owner != null) Text(owner, fontFamily = FontFamily.Serif, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                                                    }
                                                    Box(
                                                        modifier = Modifier.size(22.dp).clip(androidx.compose.foundation.shape.CircleShape)
                                                            .background(if (groupExpanded) Color(0xFF2C1A1D) else Color(0xFFD72638).copy(alpha = 0.13f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(if (groupExpanded) "−" else "+", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = if (groupExpanded) Color.White else Color(0xFFD72638), lineHeight = 13.sp)
                                                    }
                                                }

                                                // Individual times (when group expanded)
                                                if (groupExpanded) {
                                                    Column(
                                                        modifier = Modifier.fillMaxWidth()
                                                            .background(Color(0xFF2C1A1D).copy(alpha = 0.04f))
                                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        groupEntries.forEachIndexed { i, entry ->
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text("#${i + 1}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.35f), modifier = Modifier.width(24.dp))
                                                                Column(modifier = Modifier.weight(1f)) {
                                                                    Text(entry.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF2C1A1D))
                                                                    TimeNotesText(entry.title, entry.comment)
                                                                    LapsText(entry.laps)
                                                                }
                                                                if (onEditEntry != null || onDeleteEntry != null) {
                                                                    Row {
                                                                        if (onEditEntry != null) IconButton(onClick = { editTarget = entry }, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Edit, null, tint = Color(0xFF2C1A1D).copy(alpha = 0.40f), modifier = Modifier.size(13.dp)) }
                                                                        if (onDeleteEntry != null) IconButton(onClick = { onDeleteEntry(entry) }, modifier = Modifier.size(28.dp)) { Icon(Icons.Filled.Delete, null, tint = Color(0xFFD72638).copy(alpha = 0.60f), modifier = Modifier.size(13.dp)) }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        editTarget?.let { target ->
            TimeEntryEditor(
                label = "${target.style} · ${target.distance}",
                initialTime = target.time,
                initialTitle = target.title,
                initialComment = target.comment,
                onDismiss = { editTarget = null },
                onSave = { time, entryTitle, comment ->
                    onEditEntry?.invoke(target, time, entryTitle, comment) ?: AuthRepository.AuthResult.Error("Editing unavailable")
                }
            )
        }
    }
}

private fun historyDateKey(value: String): String = value.substringBefore(" - ").ifBlank { "No date" }

/** Times stored on the group itself (timer results / old times saved for the group), not per athlete. */
@Composable
private fun GroupSessionsSheet(
    group: AuthRepository.TrainingGroup,
    viewModel: AuthViewModel,
    onDismiss: () -> Unit,
    onAthletesChanged: () -> Unit
) {
    var sessions by remember(group.id) { mutableStateOf<List<AuthRepository.TimerTrainingSession>?>(null) }
    var pendingDelete by remember { mutableStateOf<AuthRepository.TimerTrainingSession?>(null) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(group.id) { sessions = viewModel.getGroupTimerTrainingSessions(group.id) }

    SheetShell(title = "TEMPOS DO GRUPO", subtitle = group.name, onDismiss = onDismiss) {
        if (message.isNotBlank()) {
            Text(message, fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFFD72638))
            Spacer(Modifier.height(8.dp))
        }
        val loaded = sessions
        if (loaded == null) {
            Text("A carregar…", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.62f))
        } else {
            TrainingSessionList(
                sessions = loaded,
                emptyText = "Ainda não há tempos guardados neste grupo. Cronometra com o grupo selecionado ou usa \"Old time\".",
                onDelete = { pendingDelete = it }
            )
        }
    }

    pendingDelete?.let { session ->
        DeleteSessionDialog(
            session = session,
            onDismiss = { pendingDelete = null },
            onConfirm = { removeFromAthletes ->
                pendingDelete = null
                scope.launch {
                    val result = viewModel.deleteTimerTrainingSession(session, removeFromAthletes)
                    message = (result as? AuthRepository.AuthResult.Error)?.message.orEmpty()
                    sessions = viewModel.getGroupTimerTrainingSessions(group.id)
                    if (removeFromAthletes) onAthletesChanged()
                }
            }
        )
    }
}

private fun historyEntryOwner(value: String): String? = value.substringAfter(" - ", "").takeIf { it.isNotBlank() }

private fun distanceMeters(value: String): Int = value.filter { it.isDigit() }.toIntOrNull() ?: 0

@Composable
private fun SheetShell(
    title: String,
    subtitle: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    TimeSheetOverlay(onDismiss = onDismiss) {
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
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFF2C1A1D))
                }
            }
            Spacer(Modifier.height(16.dp))
            content()
            Spacer(Modifier.height(22.dp))
        }
    }
}

@Composable
private fun SwimTimesGrid(athlete: AuthRepository.AthleteProfile) {
    val styleData = listOf(
        Triple("Freestyle",   athlete.raceFreestyle,   athlete.trainingFreestyle),
        Triple("Backstroke",  athlete.raceBackstroke,  athlete.trainingBackstroke),
        Triple("Breaststroke",athlete.raceBreaststroke,athlete.trainingBreaststroke),
        Triple("Butterfly",   athlete.raceButterfly,   athlete.trainingButterfly),
        Triple("Medley",      athlete.raceMedley,      athlete.trainingMedley)
    )

    val hasAny = styleData.any { it.second.isNotEmpty() || it.third.isNotEmpty() }
    if (!hasAny) {
        Text("No times recorded yet", fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.5f))
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            "RACE" to { s: Triple<String, List<AuthRepository.PerformanceEntry>, List<AuthRepository.PerformanceEntry>> -> s.second },
            "TRAINING" to { s: Triple<String, List<AuthRepository.PerformanceEntry>, List<AuthRepository.PerformanceEntry>> -> s.third }
        ).forEach { (sectionLabel, getEntries) ->
            val visible = styleData.any { getEntries(it).isNotEmpty() }
            if (visible) {
                Text(sectionLabel, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                styleData.forEach { triple ->
                    val entries = getEntries(triple)
                    if (entries.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFEFE4))
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Text(triple.first.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 8.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.52f))
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                entries.sortedBy { it.distance.filter { c -> c.isDigit() }.toIntOrNull() ?: 0 }.forEach { entry ->
                                    Column {
                                        if (entry.distance.isNotBlank()) Text(entry.distance, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFFD72638))
                                        if (entry.time.isNotBlank()) Text(entry.time, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF2C1A1D))
                                        if (sectionLabel == "TRAINING" && entry.date.isNotBlank()) Text(entry.date, fontFamily = FontFamily.SansSerif, fontSize = 8.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                                        val meta = listOfNotNull(
                                            entry.lactate.takeIf { it.isNotBlank() }?.let { "${it} mmol/L" },
                                            entry.bpmAvg.takeIf { it.isNotBlank() }?.let { "avg ${it}" },
                                            entry.bpmMax.takeIf { it.isNotBlank() }?.let { "max ${it}" }
                                        ).joinToString(" Â· ")
                                        if (meta.isNotBlank()) Text(meta, fontFamily = FontFamily.SansSerif, fontSize = 8.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                                    }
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
private fun IconMetric(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Color(0xFFD72638), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(value, fontFamily = FontFamily.Serif, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.76f))
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Column(modifier = Modifier.padding(bottom = 6.dp)) {
        Text(label.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.48f))
        Text(value, fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D))
    }
}

@Composable
private fun HomeLoadingOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFD72638), Color(0xFFFF7A2F), Color(0xFFFFF9F4),
                        Color.White, Color(0xFFFFEFE4), Color(0xFFFF7A2F), Color(0xFFD72638)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = sharedNoiseImageBitmap,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            alpha = 0.34f,
            modifier = Modifier.matchParentSize()
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = Color.White,
                modifier = Modifier.size(44.dp),
                strokeWidth = 3.dp
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "A CARREGAR",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 11.sp,
                letterSpacing = 3.sp,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun LoadingCard() {
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Color(0xFFD72638))
    }
}

@Composable
private fun SummaryCard(title: String, body: String) {
    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(18.dp)) {
        Text(title, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 14.sp, color = Color(0xFF2C1A1D))
        Spacer(Modifier.height(6.dp))
        Text(body, fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.66f))
    }
}

@Composable
private fun SettingsTab(
    user: AuthRepository.User?,
    viewModel: AuthViewModel,
    onNavigateToChangePassword: () -> Unit,
    onNavigateToMfaSetup: () -> Unit,
    onNavigateToCreateAthlete: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToTeamShare: () -> Unit,
    onLogout: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var showDeactivateDialog by remember { mutableStateOf(false) }
    var backupOpen by remember { mutableStateOf(false) }
    if (backupOpen) RecordsExportDialog(onDismiss = { backupOpen = false })
    var isDeactivating by remember { mutableStateOf(false) }
    var deactivateError by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 24.dp, bottom = 100.dp)
    ) {
        // ── Header ──────────────────────────────────────────────────────────
        Text(
            "DEFINIÇÕES",
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            color = Color.White.copy(alpha = 0.68f)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            "USER SETTINGS",
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Black,
            fontSize = 30.sp,
            color = Color.White
        )
        Spacer(Modifier.height(20.dp))

        // ── Profile card ─────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.White.copy(alpha = 0.18f))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CoachAvatar(photoBase64 = user?.photoBase64 ?: "", name = user?.name ?: "", size = 52)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    user?.name ?: "Coach",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = Color.White
                )
                Text(
                    user?.email ?: "",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.62f)
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFD72638).copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        if (user?.accountType == AuthRepository.ACCOUNT_TYPE_COACH) "COACH" else "ATLETA",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Black,
                        fontSize = 8.sp,
                        color = Color.White
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { onNavigateToProfile() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Editar perfil",
                    tint = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(28.dp))

        // ── CONTA ────────────────────────────────────────────────────────────
        SettingsSectionLabel("CONTA")
        Spacer(Modifier.height(8.dp))
        SettingsCard {
            SettingsItem(
                icon = Icons.Default.AccountCircle,
                label = "Perfil e foto",
                subtitle = "Edita nome, avatar e informações pessoais",
                onClick = onNavigateToProfile
            )
            SettingsRowDivider()
            SettingsItem(
                icon = Icons.Default.Lock,
                label = "Alterar palavra-passe",
                subtitle = "Muda a palavra-passe da conta",
                onClick = onNavigateToChangePassword
            )
            SettingsRowDivider()
            SettingsItem(
                icon = Icons.Default.VpnKey,
                label = if (user?.isMfaEnabled == true) "Gerir 2FA" else "Activar 2FA",
                subtitle = if (user?.isMfaEnabled == true) "Autenticação em dois fatores activa" else "Adiciona segurança extra à conta",
                badge = if (user?.isMfaEnabled == true) "ACTIVO" else null,
                onClick = onNavigateToMfaSetup
            )
        }

        // ── GESTÃO (coaches only) ────────────────────────────────────────────
        if (user?.accountType == AuthRepository.ACCOUNT_TYPE_COACH) {
            Spacer(Modifier.height(20.dp))
            SettingsSectionLabel("GESTÃO")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsItem(
                    icon = Icons.Default.PersonAdd,
                    label = "Criar atleta",
                    subtitle = "Adiciona um novo atleta à equipa",
                    onClick = onNavigateToCreateAthlete
                )
                SettingsRowDivider()
                SettingsItem(
                    icon = Icons.Default.Link,
                    label = "Link da equipa",
                    subtitle = "Partilhar tempos com palavra-passe",
                    onClick = onNavigateToTeamShare
                )
                SettingsRowDivider()
                SettingsItem(
                    icon = Icons.Default.SaveAlt,
                    label = "Backup dos recordes",
                    subtitle = "Copiar ou guardar os recordes de todos em texto",
                    onClick = { backupOpen = true }
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // ── SESSÃO ───────────────────────────────────────────────────────────
        SettingsSectionLabel("SESSÃO")
        Spacer(Modifier.height(8.dp))
        SettingsCard {
            SettingsItem(
                icon = Icons.AutoMirrored.Filled.ExitToApp,
                label = "Terminar sessão",
                subtitle = "Sair da conta actual neste dispositivo",
                tint = Color(0xFFD72638),
                onClick = onLogout
            )
        }

        Spacer(Modifier.height(20.dp))

        // ── ZONA DE PERIGO ───────────────────────────────────────────────────
        SettingsSectionLabel("ZONA DE PERIGO")
        Spacer(Modifier.height(8.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFD72638).copy(alpha = 0.10f))
                .border(1.dp, Color(0xFFD72638).copy(alpha = 0.30f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) { showDeactivateDialog = true },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD72638).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFD72638),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Desativar conta",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFFD72638)
                    )
                    Text(
                        "A conta fica inativa e perdes acesso à app.",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.sp,
                        color = Color(0xFFD72638).copy(alpha = 0.65f)
                    )
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFFD72638).copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp)
                )
            }
            if (deactivateError.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    deactivateError,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.sp,
                    color = Color(0xFFD72638)
                )
            }
        }
    }

    // ── Deactivate confirmation dialog ───────────────────────────────────────
    if (showDeactivateDialog) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { if (!isDeactivating) showDeactivateDialog = false },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFFFFF9F4))
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFD72638).copy(alpha = 0.10f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFD72638),
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Desativar conta?",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp,
                    color = Color(0xFF2C1A1D)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Esta ação vai desativar a tua conta. Os teus dados ficam guardados mas não poderás iniciar sessão até reativação pelo administrador.",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    color = Color(0xFF2C1A1D).copy(alpha = 0.60f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFFEFE4))
                            .clickable { showDeactivateDialog = false }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "CANCELAR",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = Color(0xFF2C1A1D)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFD72638))
                            .clickable(enabled = !isDeactivating) {
                                scope.launch {
                                    isDeactivating = true
                                    deactivateError = ""
                                    val result = viewModel.deactivateAccount()
                                    isDeactivating = false
                                    if (result is AuthRepository.AuthResult.Success) {
                                        showDeactivateDialog = false
                                        onLogout()
                                    } else {
                                        deactivateError = (result as? AuthRepository.AuthResult.Error)?.message
                                            ?: "Erro ao desativar. Tenta novamente."
                                    }
                                }
                            }
                            .padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (isDeactivating) "A desativar..." else "DESATIVAR",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text,
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 9.sp,
        color = Color.White.copy(alpha = 0.55f),
        letterSpacing = 1.5.sp
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .padding(horizontal = 16.dp, vertical = 4.dp),
        content = content
    )
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    label: String,
    subtitle: String,
    badge: String? = null,
    tint: Color = Color(0xFFD72638),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    label,
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF2C1A1D)
                )
                if (badge != null) {
                    Spacer(Modifier.width(7.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF00B490).copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            badge,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Black,
                            fontSize = 7.sp,
                            color = Color(0xFF00B490)
                        )
                    }
                }
            }
            Text(
                subtitle,
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Normal,
                fontSize = 11.sp,
                color = Color(0xFF2C1A1D).copy(alpha = 0.45f)
            )
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF2C1A1D).copy(alpha = 0.22f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 50.dp),
        color = Color(0xFF2C1A1D).copy(alpha = 0.07f),
        thickness = 1.dp
    )
}

@Composable
private fun CustomBottomNavBar(selectedTab: Int, onTabSelected: (Int) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = Color(0xFFFFF9F4)
    ) {
        val destinations = listOf(
            "Início" to Icons.Filled.Home,
            "Calendário" to Icons.Filled.CalendarMonth,
            "Cronómetro" to Icons.Filled.Timer,
            "Atletas" to Icons.Filled.People,
            "Definições" to Icons.Filled.Settings
        )
        destinations.forEachIndexed { index, (label, icon) ->
            NavigationBarItem(
                selected = selectedTab == index,
                onClick = { onTabSelected(index) },
                icon = { Icon(icon, contentDescription = null) },
                label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color(0xFFFFE3E7),
                    selectedIconColor = Color(0xFFB81529),
                    selectedTextColor = Color(0xFF9F1425),
                    unselectedIconColor = Color(0xFF58464A),
                    unselectedTextColor = Color(0xFF58464A)
                )
            )
        }
    }
}

@Composable
private fun BestRecordsSheet(
    athlete: AuthRepository.AthleteProfile,
    onDismiss: () -> Unit,
    onDeleteEntry: ((style: String, distance: String) -> Unit)? = null,
    onEditEntry: (suspend (style: String, distance: String, newTime: String, title: String, comment: String) -> AuthRepository.AuthResult)? = null
) {
    var editTarget by remember { mutableStateOf<Pair<String, AuthRepository.PerformanceEntry>?>(null) }

    val styleEntries = remember(athlete) {
        listOf(
            "Freestyle" to athlete.trainingFreestyle,
            "Backstroke" to athlete.trainingBackstroke,
            "Breaststroke" to athlete.trainingBreaststroke,
            "Butterfly" to athlete.trainingButterfly,
            "Medley" to athlete.trainingMedley
        ).filter { (_, entries) -> entries.isNotEmpty() }
    }

    val predicted = remember(athlete) { predictedStyleInfo(athlete) }

    TimeSheetOverlay(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(Color(0xFFFFF9F4))
                .clickable(onClick = {}, indication = null, interactionSource = remember { MutableInteractionSource() })
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("MELHORES REGISTOS", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                    Text(athlete.name.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color(0xFF2C1A1D))
                }
            }
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Previsão banner
                if (predicted != null) {
                    val paceMin = predicted.paceSeconds / 60
                    val paceSec = predicted.paceSeconds % 60
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFD72638).copy(alpha = 0.10f)).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("MELHOR PACE", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 9.sp, color = Color(0xFFD72638))
                            Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFFD72638).copy(alpha = 0.15f)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text("PREVISÃO", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 7.sp, color = Color(0xFFD72638))
                            }
                        }
                        Text("${predicted.styleName.uppercase()} · ${predicted.entry.distance}", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF2C1A1D))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(predicted.entry.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 18.sp, color = Color(0xFF2C1A1D))
                            Text("${paceMin}:%02d /100m".format(paceSec), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFFD72638))
                        }
                        Text("Sem estilo principal definido — este é o segmento com melhor pace.", fontFamily = FontFamily.Serif, fontSize = 10.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.52f))
                    }
                }

                if (styleEntries.isEmpty()) {
                    Text("Sem registos de treino ainda.", fontFamily = FontFamily.Serif, fontSize = 13.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.62f))
                } else {
                    styleEntries.forEach { (style, entries) ->
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(style.uppercase(), fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 11.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.45f))
                            entries.forEach { entry ->
                                val meters = entry.distance.filter { it.isDigit() }.toIntOrNull() ?: 0
                                val millis = swimTimeToMillis(entry.time)
                                val paceStr = if (meters > 0 && millis < Long.MAX_VALUE / 2) {
                                    val ps = ((millis * 100.0 / meters) / 1000.0).roundToInt()
                                    "${ps / 60}:%02d /100m".format(ps % 60)
                                } else "–"
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFF7F1)).padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        TimeNotesText(entry.title, entry.comment)
                                        Text(entry.distance, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 12.sp, color = Color(0xFF2C1A1D).copy(alpha = 0.55f))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(entry.time, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 15.sp, color = Color(0xFF2C1A1D))
                                        Text(paceStr, fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 10.sp, color = Color(0xFFD72638))
                                    }
                                    if (onEditEntry != null || onDeleteEntry != null) {
                                        Row {
                                            if (onEditEntry != null) {
                                                IconButton(onClick = { editTarget = style to entry }, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = Color(0xFF2C1A1D).copy(alpha = 0.45f), modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            if (onDeleteEntry != null) {
                                                IconButton(onClick = { onDeleteEntry(style, entry.distance) }, modifier = Modifier.size(28.dp)) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color(0xFFD72638).copy(alpha = 0.65f), modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        editTarget?.let { (style, entry) ->
            TimeEntryEditor(
                label = "$style · ${entry.distance}",
                initialTime = entry.time,
                initialTitle = entry.title,
                initialComment = entry.comment,
                onDismiss = { editTarget = null },
                onSave = { time, entryTitle, comment ->
                    onEditEntry?.invoke(style, entry.distance, time, entryTitle, comment) ?: AuthRepository.AuthResult.Error("Editing unavailable")
                }
            )
        }
    }
}

private fun athleteSearchText(value: String): String =
    Normalizer.normalize(value.trim().lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")

private fun swimTimeToMillis(time: String): Long {
    if (time.isBlank()) return Long.MAX_VALUE
    return try {
        val colonIdx = time.indexOf(':')
        if (colonIdx >= 0) {
            val mins = time.substring(0, colonIdx).toLong()
            val secs = time.substring(colonIdx + 1).toDouble()
            (mins * 60000 + secs * 1000).toLong()
        } else {
            (time.toDouble() * 1000).toLong()
        }
    } catch (_: Exception) { Long.MAX_VALUE }
}

private data class PredictedStyleInfo(val styleName: String, val entry: AuthRepository.PerformanceEntry, val paceSeconds: Int)

private fun predictedStyleInfo(athlete: AuthRepository.AthleteProfile): PredictedStyleInfo? {
    if (athlete.mainStyle.isNotBlank()) return null
    return listOf(
        "Freestyle" to athlete.trainingFreestyle,
        "Backstroke" to athlete.trainingBackstroke,
        "Breaststroke" to athlete.trainingBreaststroke,
        "Butterfly" to athlete.trainingButterfly,
        "Medley" to athlete.trainingMedley
    ).flatMap { (style, entries) ->
        entries.mapNotNull { e ->
            val meters = e.distance.filter { it.isDigit() }.toIntOrNull() ?: return@mapNotNull null
            val millis = swimTimeToMillis(e.time)
            if (meters <= 0 || millis >= Long.MAX_VALUE / 2) return@mapNotNull null
            PredictedStyleInfo(style, e, ((millis * 100.0 / meters) / 1000.0).roundToInt())
        }
    }.minByOrNull { it.paceSeconds }
}

@Composable
private fun DashboardBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(Color(0xFFD72638), Color(0xFFFF7A2F), Color(0xFFFFF9F4), Color.White, Color(0xFFFFEFE4), Color(0xFFFF7A2F), Color(0xFFD72638))
            )
        )
    ) {
        Image(bitmap = sharedNoiseImageBitmap, contentDescription = null, contentScale = ContentScale.FillBounds, alpha = 0.34f, modifier = Modifier.matchParentSize())
        content()
    }
}
