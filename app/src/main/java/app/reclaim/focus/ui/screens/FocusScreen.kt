package app.reclaim.focus.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reclaim.focus.data.ActiveSession
import app.reclaim.focus.data.AmbientSound
import app.reclaim.focus.data.AppBlockMode
import app.reclaim.focus.data.FocusTheme
import app.reclaim.focus.data.InstalledAppInfo
import app.reclaim.focus.data.MascotMood
import app.reclaim.focus.data.ReClaimState
import app.reclaim.focus.data.YouTubeStudyOption
import app.reclaim.focus.ui.components.MascotBuddyBanner
import app.reclaim.focus.ui.components.ReClaimMascotSlot
import app.reclaim.focus.theme.ReClaimColors
import app.reclaim.focus.theme.ReClaimRadius
import app.reclaim.focus.ui.components.FocusProgressRing
import app.reclaim.focus.ui.components.FocusThemeBackground
import app.reclaim.focus.ui.components.PillButton
import app.reclaim.focus.ui.components.ProBadge
import app.reclaim.focus.ui.components.ReClaimToggle
import app.reclaim.focus.ui.components.SectionCard
import app.reclaim.focus.ui.components.SegmentedUsageBar
import app.reclaim.focus.ui.components.StartTimerBar
import app.reclaim.focus.ui.components.formatMinutes
import app.reclaim.focus.ui.components.formatSeconds

@Composable
fun FocusHomeScreen(
    state: ReClaimState,
    avatarBitmap: android.graphics.Bitmap? = null,
    hasUpdateAvailable: Boolean = false,
    onOpenTimerSheet: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenSchedules: () -> Unit,
    onCheckUpdates: () -> Unit = {},
    onOpenAccount: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ReClaimColors.BgAmbientTop, ReClaimColors.Bg, ReClaimColors.Bg)
                )
            )
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD6C2F5))
                    .clickable(onClick = onOpenAccount),
                contentAlignment = Alignment.Center
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap.asImageBitmap(),
                        contentDescription = "Google profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = state.userName.firstOrNull()?.uppercase() ?: "R",
                        color = Color(0xFF281A45),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ReClaimColors.SurfaceElevated)
                            .border(
                                1.dp,
                                if (hasUpdateAvailable) Color(0xFFFF453A).copy(alpha = 0.55f) else ReClaimColors.Border,
                                CircleShape
                            )
                            .clickable(onClick = onCheckUpdates),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.SystemUpdate,
                            "Check for updates",
                            tint = ReClaimColors.Accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (hasUpdateAvailable) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF453A))
                                .border(1.5.dp, ReClaimColors.Bg, CircleShape)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ReClaimRadius.Pill))
                        .background(ReClaimColors.PromoSurface)
                        .border(1.dp, ReClaimColors.ProBg.copy(alpha = 0.35f), RoundedCornerShape(ReClaimRadius.Pill))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.HourglassBottom, "Streak", tint = ReClaimColors.ProBg, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${state.streakDays}d streak", color = ReClaimColors.PromoText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        FocusProgressRing(
            focusedMinutes = state.focusedMinutesToday,
            goalHours = state.dailyGoalHours,
            centerLabel = formatMinutes(state.focusedMinutesToday),
            subtitle = "Focus goal ${state.dailyGoalHours}h",
            sizeDp = 196.dp
        )
        Spacer(Modifier.height(14.dp))
        val goalDone = state.focusedMinutesToday >= state.dailyGoalHours * 60
        val buddyMood = when {
            goalDone -> MascotMood.CHEER
            state.focusedMinutesToday > 0 -> MascotMood.FOCUS
            else -> MascotMood.IDLE
        }
        val buddyLines = when {
            goalDone -> listOf(
                "Goal crushed! So proud of you! 🎉",
                "You nailed all ${state.dailyGoalHours}h today! Take a happy stretch!"
            )
            state.focusedMinutesToday > 0 -> listOf(
                "Nice flow — ${formatMinutes(state.focusedMinutesToday)} locked in today!",
                "Keep going! Small sprints build big streaks."
            )
            else -> listOf(
                "Hey ${state.userName}! Ready for a quick 25m sprint?",
                "Tap Start below and I'll guard your focus apps!",
                "One distraction-free session beats 3 noisy hours."
            )
        }
        MascotBuddyBanner(mood = buddyMood, messages = buddyLines)
        Spacer(Modifier.height(14.dp))
        SegmentedUsageBar(usage = state.usageSummary, onClick = onOpenUsageSettings)
        Spacer(Modifier.height(20.dp))

        val upcoming = state.schedules.firstOrNull { it.isEnabled }
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Upcoming schedule", color = ReClaimColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            SectionCard(modifier = Modifier.clickable(onClick = onOpenSchedules)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(upcoming?.emoji ?: "📅", fontSize = 24.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(upcoming?.name ?: "No active schedule", color = ReClaimColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (upcoming != null) "${upcoming.startTime} - ${upcoming.endTime}" else "Tap to add one",
                                color = ReClaimColors.TextMuted,
                                fontSize = 13.sp
                            )
                        }
                    }
                    if (upcoming != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ReClaimRadius.Pill))
                                .background(ReClaimColors.SurfaceElevated)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(upcoming.daysLabel, color = ReClaimColors.TextMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        StartTimerBar(label = "Start focus timer", onClick = onOpenTimerSheet)
        Spacer(Modifier.height(10.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectAppsTimerSheet(
    installedApps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    youtubeMode: AppBlockMode,
    browserMode: AppBlockMode,
    onTogglePackage: (String) -> Unit,
    onYoutubeModeChange: (AppBlockMode) -> Unit,
    onBrowserModeChange: (AppBlockMode) -> Unit,
    onStartSession: (durationMinutes: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var durationMinutes by remember { mutableIntStateOf(25) }
    val durations = listOf(15, 25, 45, 60, 90)
    val filtered = remember(installedApps, query) {
        if (query.isBlank()) installedApps
        else installedApps.filter { it.label.contains(query, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ReClaimColors.SurfaceElevated,
        contentColor = ReClaimColors.Text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Select apps to pause during focus", color = ReClaimColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            Text("Session length", color = ReClaimColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(durations) { mins ->
                    val selected = mins == durationMinutes
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ReClaimRadius.Pill))
                            .background(if (selected) ReClaimColors.Accent else ReClaimColors.Surface)
                            .clickable { durationMinutes = mins }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("${mins}m", color = if (selected) ReClaimColors.OnAccent else ReClaimColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search apps", color = ReClaimColors.TextMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = ReClaimColors.TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(ReClaimRadius.Md),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ReClaimColors.Accent,
                    unfocusedBorderColor = ReClaimColors.Border,
                    focusedTextColor = ReClaimColors.Text,
                    unfocusedTextColor = ReClaimColors.Text,
                    focusedContainerColor = ReClaimColors.Surface,
                    unfocusedContainerColor = ReClaimColors.Surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            if (selectedPackages.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    items(selectedPackages.toList()) { pkg ->
                        val label = installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg.substringAfterLast(".")
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ReClaimRadius.Pill))
                                .background(ReClaimColors.AccentMuted)
                                .clickable { onTogglePackage(pkg) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, color = ReClaimColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.Close, "Remove", tint = ReClaimColors.Accent, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    SpecialModeCard("YouTube", youtubeMode, onYoutubeModeChange)
                    Spacer(Modifier.height(8.dp))
                    SpecialModeCard("Browser apps", browserMode, onBrowserModeChange)
                    Spacer(Modifier.height(12.dp))
                    Text("Installed apps (${filtered.size})", color = ReClaimColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                }
                items(filtered.take(50), key = { it.packageName }) { app ->
                    val checked = selectedPackages.contains(app.packageName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ReClaimRadius.Sm))
                            .background(if (checked) ReClaimColors.AccentMuted else ReClaimColors.Surface)
                            .clickable { onTogglePackage(app.packageName) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(app.label, color = ReClaimColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        RadioButton(
                            selected = checked,
                            onClick = { onTogglePackage(app.packageName) },
                            colors = RadioButtonDefaults.colors(selectedColor = ReClaimColors.Accent, unselectedColor = ReClaimColors.TextMuted)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            PillButton(
                text = "Start ${durationMinutes}m Focus",
                onClick = { onStartSession(durationMinutes) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SpecialModeCard(title: String, selected: AppBlockMode, onSelect: (AppBlockMode) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ReClaimRadius.Md))
            .background(ReClaimColors.Surface)
            .padding(12.dp)
    ) {
        Text(title, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        AppBlockMode.entries.forEach { mode ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(mode) }.padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(mode.label, color = ReClaimColors.Text, fontSize = 13.sp)
                }
                RadioButton(
                    selected = selected == mode,
                    onClick = { onSelect(mode) },
                    colors = RadioButtonDefaults.colors(selectedColor = ReClaimColors.Accent, unselectedColor = ReClaimColors.TextMuted)
                )
            }
        }
    }
}

private enum class FocusSheetType { NONE, MENU, MUSIC, THEMES, BLOCKED_APPS, ULTRA_LOCK, TAGS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveTimerScreen(
    state: ReClaimState,
    session: ActiveSession,
    installedApps: List<InstalledAppInfo>,
    onTogglePause: () -> Unit,
    onTakeBreak: () -> Unit,
    onStopSession: () -> Unit,
    onSelectMusic: (AmbientSound) -> Unit,
    onSelectTheme: (FocusTheme) -> Unit,
    onSelectTag: (String) -> Unit,
    onTogglePackage: (String) -> Unit,
    onToggleUltraSetting: (String, Boolean) -> Unit,
    onSelectYouTubeStudyOption: (YouTubeStudyOption) -> Unit = {}
) {
    var activeSheet by remember { mutableStateOf(FocusSheetType.NONE) }
    val theme = state.focusTheme
    val progress = if (session.totalSeconds > 0) {
        (session.totalSeconds - session.remainingSeconds).toFloat() / session.totalSeconds.toFloat()
    } else 0f

    Box(modifier = Modifier.fillMaxSize()) {
        FocusThemeBackground(theme = theme)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top animated sprout companion pill during active focus / break
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReClaimMascotSlot(
                    mood = if (session.isOnBreak || session.isPaused) MascotMood.ENCOURAGE else MascotMood.FOCUS,
                    sizeDp = 42.dp,
                    useSleepy = session.isOnBreak || session.isPaused
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ReClaimRadius.Pill))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(ReClaimRadius.Pill))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            session.isOnBreak -> "Taking a breather..."
                            state.ambientSound == AmbientSound.OFF -> "${state.selectedPackages.size} apps paused"
                            else -> state.ambientSound.label
                        },
                        color = ReClaimColors.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Center dark circle matching Regain S13
            Box(
                modifier = Modifier
                    .size(286.dp)
                    .clip(CircleShape)
                    .background(Color(0xCC1E201E))
                    .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Tag selector pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ReClaimRadius.Pill))
                            .clickable { activeSheet = FocusSheetType.TAGS }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(state.focusTag, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Icon(Icons.Rounded.KeyboardArrowDown, "Pick tag", tint = ReClaimColors.Text, modifier = Modifier.size(18.dp))
                    }

                    Text(
                        text = if (session.isOnBreak) "Break" else "Timer",
                        color = ReClaimColors.TextMuted,
                        fontSize = 13.sp
                    )

                    Text(
                        text = formatSeconds(session.remainingSeconds),
                        color = ReClaimColors.Text,
                        fontSize = 52.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Take a break pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ReClaimRadius.Pill))
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable(onClick = onTakeBreak)
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = if (session.isOnBreak) "Back to focus" else "Take a break",
                            color = ReClaimColors.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Bottom corner controls + Dual action pills
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Menu button (Music / Themes / Blocked Apps)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .clickable { activeSheet = FocusSheetType.MENU },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Menu, "Focus menu", tint = ReClaimColors.Text)
                    }

                    // Gold Lock button (Ultra Focus Settings)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(ReClaimColors.PromoSurface)
                            .border(1.dp, ReClaimColors.ProBg.copy(alpha = 0.65f), CircleShape)
                            .clickable { activeSheet = FocusSheetType.ULTRA_LOCK },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, "Ultra Focus Settings", tint = ReClaimColors.ProBg)
                    }
                }

                Spacer(Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Stop Focus (locked when Ultra Strict Mode is ON)
                    PillButton(
                        text = if (state.ultraStrictMode) "Locked" else "Stop Focus",
                        onClick = onStopSession,
                        isPrimary = false,
                        enabled = !state.ultraStrictMode,
                        modifier = Modifier.weight(1f)
                    )
                    // Pause / Resume
                    PillButton(
                        text = if (session.isPaused) "Resume" else "Pause",
                        onClick = onTogglePause,
                        isPrimary = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    // Bottom Sheets
    if (activeSheet != FocusSheetType.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = FocusSheetType.NONE },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ReClaimColors.SurfaceElevated,
            contentColor = ReClaimColors.Text
        ) {
            when (activeSheet) {
                FocusSheetType.MENU -> Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MenuRow(Icons.Rounded.MusicNote, "Music", if (state.ambientSound == AmbientSound.OFF) "Off" else state.ambientSound.label) {
                        activeSheet = FocusSheetType.MUSIC
                    }
                    MenuRow(Icons.Rounded.Palette, "Themes", state.focusTheme.label) {
                        activeSheet = FocusSheetType.THEMES
                    }
                    MenuRow(Icons.Rounded.Block, "Blocked Apps", "${state.selectedPackages.size} Apps") {
                        activeSheet = FocusSheetType.BLOCKED_APPS
                    }
                }

                FocusSheetType.MUSIC -> Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Focus Music", color = ReClaimColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    // Section 1: Curated Musical Tracks (zero harsh noise!)
                    val curated = listOf(
                        AmbientSound.OFF,
                        AmbientSound.LOFI_BEATS,
                        AmbientSound.DEEP_FOCUS,
                        AmbientSound.CAFE_JAZZ,
                        AmbientSound.MIDNIGHT_PIANO
                    )
                    curated.forEach { sound ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ReClaimRadius.Md))
                                .background(if (state.ambientSound == sound) ReClaimColors.AccentMuted else ReClaimColors.Surface)
                                .clickable { onSelectMusic(sound) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sound.label, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(sound.subtitle, color = ReClaimColors.TextMuted, fontSize = 12.sp)
                            }
                            RadioButton(
                                selected = state.ambientSound == sound,
                                onClick = { onSelectMusic(sound) },
                                colors = RadioButtonDefaults.colors(selectedColor = ReClaimColors.Accent, unselectedColor = ReClaimColors.TextMuted)
                            )
                        }
                    }

                    // Section 2: Harmonics & Pure Binaural Carousel (ALL FREE!)
                    Spacer(Modifier.height(4.dp))
                    Text("Ambient Harmonics & Binaural · FREE", color = ReClaimColors.ProBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    val soundscapes = listOf(
                        AmbientSound.ZEN_BOWLS,
                        AmbientSound.AMBIENT_PAD,
                        AmbientSound.CALM_GUITAR,
                        AmbientSound.SOFT_BREEZE,
                        AmbientSound.BINAURAL_GAMMA,
                        AmbientSound.BINAURAL_ALPHA,
                        AmbientSound.BINAURAL_THETA
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(soundscapes) { sound ->
                            val selected = state.ambientSound == sound
                            Column(
                                modifier = Modifier
                                    .width(156.dp)
                                    .clip(RoundedCornerShape(ReClaimRadius.Md))
                                    .background(if (selected) ReClaimColors.AccentMuted else ReClaimColors.PromoSurface)
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) ReClaimColors.Accent else ReClaimColors.ProBg.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(ReClaimRadius.Md)
                                    )
                                    .clickable { onSelectMusic(sound) }
                                    .padding(12.dp)
                            ) {
                                Text(sound.label, color = if (selected) ReClaimColors.Accent else ReClaimColors.PromoText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(2.dp))
                                Text(sound.subtitle, color = ReClaimColors.TextMuted, fontSize = 11.sp, maxLines = 2)
                            }
                        }
                    }
                }

                FocusSheetType.THEMES -> Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Focus Themes", color = ReClaimColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("7 photorealistic wallpapers · ALL FREE & offline", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(FocusTheme.entries) { item ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(ReClaimRadius.Md))
                                    .border(
                                        width = if (state.focusTheme == item) 2.dp else 1.dp,
                                        color = if (state.focusTheme == item) item.accent else ReClaimColors.Border,
                                        shape = RoundedCornerShape(ReClaimRadius.Md)
                                    )
                                    .clickable { onSelectTheme(item) }
                            ) {
                                FocusThemeBackground(theme = item)
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.25f))
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                    if (state.focusTheme == item) {
                                        Text("Active", color = item.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                FocusSheetType.BLOCKED_APPS -> Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)
                ) {
                    Text("Blocked Apps (${state.selectedPackages.size})", color = ReClaimColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(installedApps.take(50), key = { it.packageName }) { app ->
                            val checked = app.packageName in state.selectedPackages
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ReClaimRadius.Sm))
                                    .background(if (checked) ReClaimColors.AccentMuted else ReClaimColors.Surface)
                                    .clickable { if (!state.ultraStrictMode) onTogglePackage(app.packageName) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.label, color = ReClaimColors.Text, fontSize = 14.sp)
                                ReClaimToggle(
                                    checked = checked,
                                    onCheckedChange = { if (!state.ultraStrictMode) onTogglePackage(app.packageName) }
                                )
                            }
                        }
                    }
                }

                FocusSheetType.ULTRA_LOCK -> Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Ultra Focus Settings", color = ReClaimColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    UltraSwitchRow(Icons.Rounded.Bolt, "Strict mode", "You cannot quit till timer ends", state.ultraStrictMode) {
                        onToggleUltraSetting("ultra_strict_mode", it)
                    }

                    // Redesigned YouTube Study Mode (2 clear options, 100% Free!)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ReClaimRadius.Md))
                            .background(ReClaimColors.Surface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayCircleOutline, null, tint = ReClaimColors.Accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("YouTube Study Mode", color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        }
                        listOf(
                            YouTubeStudyOption.OFF,
                            YouTubeStudyOption.SCHOOL_COLLEGE,
                            YouTubeStudyOption.FOCUS_MODE
                        ).forEach { opt ->
                            val selected = state.youtubeStudyOption == opt
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ReClaimRadius.Sm))
                                    .background(if (selected) ReClaimColors.AccentMuted else ReClaimColors.SurfaceElevated)
                                    .clickable { onSelectYouTubeStudyOption(opt) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = opt.label,
                                        color = if (selected) ReClaimColors.Accent else ReClaimColors.Text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onSelectYouTubeStudyOption(opt) },
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = ReClaimColors.Accent,
                                            unselectedColor = ReClaimColors.TextMuted
                                        )
                                    )
                                }
                                if (selected && opt != YouTubeStudyOption.OFF) {
                                    Text(
                                        text = opt.description,
                                        color = ReClaimColors.TextMuted,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    UltraSwitchRow(Icons.Rounded.DeleteOutline, "Uninstall Protection", "Cannot uninstall ReClaim (Device Admin)", state.ultraUninstallProtection) {
                        onToggleUltraSetting("ultra_uninstall_protection", it)
                    }
                    UltraSwitchRow(Icons.Rounded.NotificationsOff, "Block Notifications", "Silence distracting notifications (Off by default)", state.ultraBlockNotifications) {
                        onToggleUltraSetting("ultra_block_notifications", it)
                    }
                    UltraSwitchRow(Icons.Rounded.Home, "Block home screen", "Stay locked inside ReClaim", state.ultraBlockHome) {
                        onToggleUltraSetting("ultra_block_home", it)
                    }
                }

                FocusSheetType.TAGS -> Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Choose Session Tag", color = ReClaimColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    val tags = listOf("Untagged", "Study", "Coding", "Reading", "Exam Prep", "Deep Work")
                    tags.forEach { tag ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ReClaimRadius.Md))
                                .background(if (state.focusTag == tag) ReClaimColors.AccentMuted else ReClaimColors.Surface)
                                .clickable {
                                    onSelectTag(tag)
                                    activeSheet = FocusSheetType.NONE
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tag, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            if (state.focusTag == tag) {
                                Text("Selected", color = ReClaimColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                FocusSheetType.NONE -> Unit
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ReClaimRadius.Md))
            .background(ReClaimColors.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = ReClaimColors.TextMuted, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, color = ReClaimColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, color = ReClaimColors.TextMuted, fontSize = 14.sp)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.ChevronRight, null, tint = ReClaimColors.TextMuted)
        }
    }
}

@Composable
private fun UltraSwitchRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ReClaimRadius.Md))
            .background(ReClaimColors.Surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(modifier = Modifier.weight(1f).padding(end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = ReClaimColors.TextMuted, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = ReClaimColors.TextMuted, fontSize = 12.sp)
            }
        }
        ReClaimToggle(checked = checked, onCheckedChange = onChange)
    }
}
