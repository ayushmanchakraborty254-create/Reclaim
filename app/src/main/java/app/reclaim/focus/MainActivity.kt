package app.reclaim.focus

import android.Manifest
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.reclaim.focus.auth.AuthSession
import app.reclaim.focus.auth.SupabaseAuthManager
import app.reclaim.focus.data.MascotMood
import app.reclaim.focus.theme.ReClaimRadius
import app.reclaim.focus.ui.components.GoogleSignInButton
import app.reclaim.focus.ui.components.PillButton
import app.reclaim.focus.ui.components.ReClaimMascotSlot
import app.reclaim.focus.updater.ReClaimUpdateInfo
import app.reclaim.focus.utils.StreakIconSwitcher
import app.reclaim.focus.utils.StreakIconVariant
import app.reclaim.focus.updater.ReClaimUpdateManager
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import app.reclaim.focus.audio.AmbientSoundEngine
import app.reclaim.focus.data.ActiveSession
import app.reclaim.focus.data.AmbientSound
import app.reclaim.focus.data.FocusGroup
import app.reclaim.focus.data.FocusSchedule
import app.reclaim.focus.data.NavTab
import app.reclaim.focus.data.ReClaimRepository
import app.reclaim.focus.data.ReClaimState
import app.reclaim.focus.data.YouTubeStudyOption
import app.reclaim.focus.receiver.ReClaimDeviceAdminReceiver
import app.reclaim.focus.receiver.ScheduleAlarmReceiver
import app.reclaim.focus.service.FocusTimerService
import app.reclaim.focus.widget.ReClaimFocusWidget
import app.reclaim.focus.theme.ReClaimColors
import app.reclaim.focus.theme.ReClaimTheme
import app.reclaim.focus.ui.components.SplitFloatingNavBar
import app.reclaim.focus.ui.components.formatSeconds
import app.reclaim.focus.ui.screens.ActiveTimerScreen
import app.reclaim.focus.ui.screens.BlocksScreen
import app.reclaim.focus.ui.screens.CompareReportsScreen
import app.reclaim.focus.ui.screens.FocusHomeScreen
import app.reclaim.focus.ui.screens.GoalSetupScreen
import app.reclaim.focus.ui.screens.GroupsScreen
import app.reclaim.focus.ui.screens.IntroScreen
import app.reclaim.focus.ui.screens.ScheduleScreen
import app.reclaim.focus.ui.screens.SelectAppsTimerSheet
import kotlinx.coroutines.delay
import java.util.UUID

class MainActivity : ComponentActivity() {

    private lateinit var repo: ReClaimRepository
    private lateinit var soundEngine: AmbientSoundEngine
    private val stateHolder = mutableStateOf(ReClaimState())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repo = ReClaimRepository(this)
        soundEngine = AmbientSoundEngine(this)
        stateHolder.value = repo.loadState()

        setContent {
            ReClaimTheme {
                val installedApps = remember { repo.loadInstalledApps() }
                ReClaimApp(
                    state = stateHolder.value,
                    installedApps = installedApps,
                    onUpdateState = { next ->
                        stateHolder.value = next
                        repo.saveState(next)
                        next.schedules.filter { it.isEnabled }.forEach { sched ->
                            ScheduleAlarmReceiver.scheduleDaily(this, sched.id, sched.name, sched.startTime, true)
                            ScheduleAlarmReceiver.scheduleDaily(this, sched.id, sched.name, sched.endTime, false)
                        }
                        // Automatic background streak launcher icon switching (just like Regain!)
                        val autoIcon = when {
                            next.focusedMinutesToday >= next.dailyGoalHours * 60 -> StreakIconVariant.HAPPY
                            next.activeSession?.isOnBreak == true -> StreakIconVariant.SLEEPY
                            else -> StreakIconVariant.DEFAULT
                        }
                        runCatching { StreakIconSwitcher.apply(this, autoIcon) }
                        runCatching { ReClaimFocusWidget.refreshAll(this) }
                    },
                    onOpenUsageSettings = {
                        runCatching { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                    },
                    onOpenAccessibilitySettings = {
                        runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                    },
                    onRequestDeviceAdmin = {
                        runCatching {
                            val admin = ComponentName(this, ReClaimDeviceAdminReceiver::class.java)
                            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                                putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Prevents uninstalling ReClaim while Uninstall Protection is active.")
                            }
                            startActivity(intent)
                        }
                    },
                    onDisableDeviceAdmin = {
                        runCatching {
                            val dpm = getSystemService(DevicePolicyManager::class.java)
                            val admin = ComponentName(this, ReClaimDeviceAdminReceiver::class.java)
                            if (dpm != null && dpm.isAdminActive(admin)) {
                                dpm.removeActiveAdmin(admin)
                            }
                            val refreshed = repo.loadState()
                            stateHolder.value = refreshed.copy(permissions = refreshed.permissions.copy(deviceAdmin = false))
                        }
                    },
                    onPlaySound = { sound ->
                        soundEngine.play(sound)
                    },
                    onStopSound = {
                        soundEngine.stop()
                    },
                    onStartForegroundService = { label ->
                        runCatching { FocusTimerService.start(this, label) }
                    },
                    onUpdateForegroundService = { label ->
                        runCatching { FocusTimerService.update(this, label) }
                    },
                    onStopForegroundService = {
                        runCatching { FocusTimerService.stop(this) }
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::repo.isInitialized) {
            stateHolder.value = stateHolder.value.copy(
                usageSummary = repo.queryTodayUsage(),
                permissions = repo.getPermissionStatus(),
                strictUninstall = repo.isDeviceAdminEnabled(),
                ultraUninstallProtection = repo.isDeviceAdminEnabled()
            )
        }
    }

    override fun onDestroy() {
        if (::soundEngine.isInitialized) soundEngine.stop()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountBottomSheet(
    session: AuthSession?,
    authStatus: String?,
    onDismiss: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    var avatarBmp by remember(session?.avatarUrl) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(session?.avatarUrl) {
        avatarBmp = SupabaseAuthManager.loadAvatarBitmap(session?.avatarUrl)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = ReClaimColors.SurfaceElevated,
        contentColor = ReClaimColors.Text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (session != null) "Your Account" else "Welcome to ReClaim",
                color = ReClaimColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(12.dp))
            ReClaimMascotSlot(
                mood = if (session != null) MascotMood.CHEER else MascotMood.IDLE,
                sizeDp = 96.dp
            )
            Spacer(Modifier.height(16.dp))

            if (session == null) {
                Text(
                    text = "Sign in to automatically back up and restore your focus goals, streaks & reports.",
                    color = ReClaimColors.TextMuted,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(18.dp))
                GoogleSignInButton(onClick = onGoogleSignIn)
            } else {
                // Sleek rounded Google profile bar with REAL Google profile photo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ReClaimRadius.Pill))
                        .background(ReClaimColors.Surface)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val bmp = avatarBmp
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Google profile photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4285F4)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = session.displayName.firstOrNull()?.uppercase() ?: "G",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.displayName,
                            color = ReClaimColors.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = session.email,
                            color = ReClaimColors.TextMuted,
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(ReClaimColors.Accent)
                    )
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PillButton(
                        text = "Switch account",
                        isPrimary = false,
                        height = 46.dp,
                        onClick = onGoogleSignIn,
                        modifier = Modifier.weight(1f)
                    )
                    PillButton(
                        text = "Log out",
                        isPrimary = false,
                        height = 46.dp,
                        onClick = onSignOut,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (authStatus != null) {
                Spacer(Modifier.height(12.dp))
                Text(authStatus, color = ReClaimColors.Accent, fontSize = 12.sp)
            }
        }
    }
}

private enum class OnboardingStep { INTRO, GOAL }

@Composable
private fun ReClaimApp(
    state: ReClaimState,
    installedApps: List<app.reclaim.focus.data.InstalledAppInfo>,
    onUpdateState: (ReClaimState) -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestDeviceAdmin: () -> Unit,
    onDisableDeviceAdmin: () -> Unit = {},
    onPlaySound: (AmbientSound) -> Unit,
    onStopSound: () -> Unit,
    onStartForegroundService: (String) -> Unit,
    onUpdateForegroundService: (String) -> Unit,
    onStopForegroundService: () -> Unit
) {
    var onboardingStep by remember { mutableStateOf(OnboardingStep.INTRO) }
    var activeTab by remember { mutableStateOf(NavTab.FOCUS) }
    var showTimerSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showUpdateDialog by remember { mutableStateOf(false) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateErrorText by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<ReClaimUpdateInfo?>(null) }
    var latestVersionInfo by remember { mutableStateOf<ReClaimUpdateInfo?>(null) }
    var hasUpdateAvailable by remember { mutableStateOf(false) }
    var autoPopupShownForVersion by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableStateOf<Int?>(null) }
    var missingAccessibilityFeature by remember { mutableStateOf<String?>(null) }
    val currentVersionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        }.getOrDefault("1.0.0")
    }

    var showAccountDialog by remember { mutableStateOf(false) }
    var authSession by remember { mutableStateOf<AuthSession?>(SupabaseAuthManager.loadSession(context)) }
    var authStatus by remember { mutableStateOf<String?>(null) }
    var homeAvatarBmp by remember(authSession?.avatarUrl) { mutableStateOf<android.graphics.Bitmap?>(null) }
    LaunchedEffect(authSession?.avatarUrl) {
        homeAvatarBmp = SupabaseAuthManager.loadAvatarBitmap(authSession?.avatarUrl)
    }

    // First-run POST_NOTIFICATIONS runtime permission prompt (Android 13+)
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(state.onboardingDone) {
        if (state.onboardingDone && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        // Silent background update check — lights up red dot & auto-pops clean dialog once per version
        if (state.onboardingDone) {
            val res = ReClaimUpdateManager.checkForUpdates(context)
            res.onSuccess { info ->
                latestVersionInfo = info
                if (info.isNewer) {
                    availableUpdate = info
                    hasUpdateAvailable = true
                    if (autoPopupShownForVersion != info.versionName) {
                        autoPopupShownForVersion = info.versionName
                        updateErrorText = null
                        showUpdateDialog = true
                    }
                } else {
                    availableUpdate = null
                    hasUpdateAvailable = false
                }
            }
        }
    }

    val latestState by rememberUpdatedState(state)
    val latestUpdate by rememberUpdatedState(onUpdateState)
    val activeSession = state.activeSession

    LaunchedEffect(activeSession?.isPaused, activeSession != null) {
        if (activeSession != null && !activeSession.isPaused) {
            while (true) {
                delay(1000L)
                val currState = latestState
                val curr = currState.activeSession ?: break
                if (curr.isPaused) break
                val nextRem = curr.remainingSeconds - 1
                if (nextRem <= 0) {
                    val completedMinutes = (curr.totalSeconds / 60).coerceAtLeast(1)
                    onStopSound()
                    onStopForegroundService()
                    latestUpdate(
                        currState.copy(
                            focusedMinutesToday = currState.focusedMinutesToday + completedMinutes,
                            activeSession = null
                        )
                    )
                    break
                } else {
                    if (nextRem % 15 == 0) {
                        onUpdateForegroundService("${formatSeconds(nextRem)} remaining")
                    }
                    latestUpdate(currState.copy(activeSession = curr.copy(remainingSeconds = nextRem)))
                }
            }
        }
    }

    if (!state.onboardingDone) {
        when (onboardingStep) {
            OnboardingStep.INTRO -> IntroScreen(onGetStarted = { onboardingStep = OnboardingStep.GOAL })
            OnboardingStep.GOAL -> GoalSetupScreen(
                goalHours = state.dailyGoalHours,
                onChangeGoal = { onUpdateState(state.copy(dailyGoalHours = it)) },
                onSave = { onUpdateState(state.copy(onboardingDone = true)) }
            )
        }
        return
    }

    if (activeSession != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ReClaimColors.Bg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ActiveTimerScreen(
                state = state,
                session = activeSession,
                installedApps = installedApps,
                onTogglePause = {
                    val nextPaused = !activeSession.isPaused
                    if (nextPaused) onStopSound() else if (state.ambientSound != AmbientSound.OFF) onPlaySound(state.ambientSound)
                    onUpdateState(state.copy(activeSession = activeSession.copy(isPaused = nextPaused, isOnBreak = false)))
                },
                onTakeBreak = {
                    val nextBreak = !activeSession.isOnBreak
                    if (nextBreak) onStopSound() else if (state.ambientSound != AmbientSound.OFF) onPlaySound(state.ambientSound)
                    onUpdateState(state.copy(activeSession = activeSession.copy(isPaused = nextBreak, isOnBreak = nextBreak)))
                },
                onStopSession = {
                    val elapsedMinutes = ((activeSession.totalSeconds - activeSession.remainingSeconds) / 60).coerceAtLeast(0)
                    onStopSound()
                    onStopForegroundService()
                    onUpdateState(
                        state.copy(
                            focusedMinutesToday = state.focusedMinutesToday + elapsedMinutes,
                            activeSession = null
                        )
                    )
                },
                onSelectMusic = { sound ->
                    onUpdateState(state.copy(ambientSound = sound))
                    if (!activeSession.isPaused) onPlaySound(sound)
                },
                onSelectTheme = { theme ->
                    onUpdateState(state.copy(focusTheme = theme))
                },
                onSelectTag = { tag ->
                    onUpdateState(state.copy(focusTag = tag))
                },
                onTogglePackage = { pkg ->
                    val next = if (pkg in state.selectedPackages) state.selectedPackages - pkg else state.selectedPackages + pkg
                    onUpdateState(state.copy(selectedPackages = next))
                },
                onToggleUltraSetting = { key, value ->
                    when (key) {
                        "ultra_strict_mode" -> onUpdateState(state.copy(ultraStrictMode = value))
                        "ultra_yt_study_mode" -> onUpdateState(state.copy(ultraYtStudyMode = value))
                        "ultra_uninstall_protection" -> {
                            if (value) onRequestDeviceAdmin() else onDisableDeviceAdmin()
                        }
                        "ultra_block_notifications" -> onUpdateState(state.copy(ultraBlockNotifications = value))
                        "ultra_block_home" -> onUpdateState(state.copy(ultraBlockHome = value))
                    }
                },
                onSelectYouTubeStudyOption = { opt ->
                    onUpdateState(
                        state.copy(
                            youtubeStudyOption = opt,
                            ultraYtStudyMode = opt != YouTubeStudyOption.OFF
                        )
                    )
                }
            )
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ReClaimColors.Bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (activeTab) {
                NavTab.FOCUS -> FocusHomeScreen(
                    state = state,
                    avatarBitmap = homeAvatarBmp,
                    hasUpdateAvailable = hasUpdateAvailable,
                    onOpenTimerSheet = { showTimerSheet = true },
                    onOpenUsageSettings = onOpenUsageSettings,
                    onOpenSchedules = { activeTab = NavTab.SCHEDULE },
                    onOpenAccount = {
                        authStatus = null
                        showAccountDialog = true
                    },
                    onCheckUpdates = {
                        showUpdateDialog = true
                        isCheckingUpdate = true
                        updateErrorText = null
                        downloadProgress = null
                        scope.launch {
                            val res = ReClaimUpdateManager.checkForUpdates(context)
                            isCheckingUpdate = false
                            res.onSuccess { info ->
                                latestVersionInfo = info
                                if (info.isNewer) {
                                    availableUpdate = info
                                    hasUpdateAvailable = true
                                } else {
                                    availableUpdate = null
                                    hasUpdateAvailable = false
                                }
                            }.onFailure { err ->
                                updateErrorText = err.message ?: "No release published yet."
                            }
                        }
                    }
                )
                NavTab.SCHEDULE -> ScheduleScreen(
                    state = state,
                    onToggleSchedule = { id, enabled ->
                        val next = state.schedules.map { if (it.id == id) it.copy(isEnabled = enabled) else it }
                        onUpdateState(state.copy(schedules = next))
                    },
                    onAddSuggested = { sug ->
                        onUpdateState(
                            state.copy(
                                schedules = state.schedules + sug.copy(id = UUID.randomUUID().toString(), isEnabled = true),
                                suggestedSchedules = state.suggestedSchedules.filterNot { it.id == sug.id }
                            )
                        )
                    },
                    onCreateSchedule = { name, start, end, daysLabel ->
                        val created = FocusSchedule(UUID.randomUUID().toString(), name, "🎯", start, end, daysLabel, true)
                        onUpdateState(state.copy(schedules = state.schedules + created))
                    },
                    onExportBackup = {
                        val json = org.json.JSONObject()
                            .put("app", "ReClaim")
                            .put("version", "0.7.0")
                            .put("dailyGoalHours", state.dailyGoalHours)
                            .put("focusedMinutesToday", state.focusedMinutesToday)
                            .put("streakDays", state.streakDays)
                            .put("selectedPackages", org.json.JSONArray(state.selectedPackages.toList()))
                            .put("blockedDomains", org.json.JSONArray(state.blockedDomains.toList()))
                            .put("allowedStudyChannels", org.json.JSONArray(state.allowedStudyChannels.toList()))
                            .toString(2)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "ReClaim Backup")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Export ReClaim Backup"))
                    }
                )
                NavTab.GROUPS -> CompareReportsScreen(
                    state = state,
                    onAddFriendReport = { report ->
                        onUpdateState(state.copy(friendReports = listOf(report) + state.friendReports))
                    },
                    onRemoveFriendReport = { id ->
                        onUpdateState(state.copy(friendReports = state.friendReports.filterNot { it.id == id }))
                    }
                )
                NavTab.BLOCKS -> BlocksScreen(
                    state = state,
                    installedApps = installedApps,
                    onToggleAppLimit = { pkg ->
                        val next = state.appLimits.map { if (it.packageName == pkg) it.copy(isAdded = !it.isAdded) else it }
                        onUpdateState(state.copy(appLimits = next))
                    },
                    onAddAppLimit = { rule ->
                        onUpdateState(state.copy(appLimits = listOf(rule) + state.appLimits))
                    },
                    onToggleFlag = { key, value ->
                        when (key) {
                            "block_shorts" -> {
                                onUpdateState(state.copy(blockShorts = value))
                                if (value && !state.permissions.accessibility) {
                                    missingAccessibilityFeature = "YouTube Shorts Blocker"
                                }
                            }
                            "block_reels" -> {
                                onUpdateState(state.copy(blockReels = value))
                                if (value && !state.permissions.accessibility) {
                                    missingAccessibilityFeature = "Instagram Reels Blocker"
                                }
                            }
                            "block_websites" -> {
                                onUpdateState(state.copy(blockWebsites = value))
                                if (value && !state.permissions.accessibility) {
                                    missingAccessibilityFeature = "Website Blocker"
                                }
                            }
                            "strict_uninstall" -> {
                                if (value) onRequestDeviceAdmin() else onDisableDeviceAdmin()
                            }
                            "strict_split_screen" -> onUpdateState(state.copy(strictSplitScreen = value))
                            "strict_floating_window" -> onUpdateState(state.copy(strictFloatingWindow = value))
                            "banking_safe_pause" -> {
                                val paused = app.reclaim.focus.service.ReClaimAccessibilityService.pauseForBanking()
                                if (!paused) onOpenAccessibilitySettings()
                                onUpdateState(state.copy(permissions = state.permissions.copy(accessibility = false)))
                            }
                        }
                    },
                    onAddBlockedDomain = { domain ->
                        onUpdateState(state.copy(blockedDomains = state.blockedDomains + domain))
                    },
                    onRemoveBlockedDomain = { domain ->
                        onUpdateState(state.copy(blockedDomains = state.blockedDomains - domain))
                    },
                    onSelectYouTubeStudyOption = { opt ->
                        onUpdateState(
                            state.copy(
                                youtubeStudyOption = opt,
                                ultraYtStudyMode = opt != YouTubeStudyOption.OFF
                            )
                        )
                        if (opt != YouTubeStudyOption.OFF && !state.permissions.accessibility) {
                            missingAccessibilityFeature = when (opt) {
                                YouTubeStudyOption.FOCUS_MODE -> "YouTube Focus Mode"
                                YouTubeStudyOption.SCHOOL_COLLEGE -> "For School/College Mode"
                                YouTubeStudyOption.OFF -> "YouTube Study Mode"
                            }
                        }
                    },
                    onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                    onOpenUsageSettings = onOpenUsageSettings,
                    onRequestDeviceAdmin = onRequestDeviceAdmin
                )
            }
        }

        SplitFloatingNavBar(activeTab = activeTab, onSelect = { activeTab = it })
    }
    }

    if (showTimerSheet) {
        SelectAppsTimerSheet(
            installedApps = installedApps,
            selectedPackages = state.selectedPackages,
            youtubeMode = state.youtubeMode,
            browserMode = state.browserMode,
            onTogglePackage = { pkg ->
                val next = if (pkg in state.selectedPackages) state.selectedPackages - pkg else state.selectedPackages + pkg
                onUpdateState(state.copy(selectedPackages = next))
            },
            onYoutubeModeChange = { onUpdateState(state.copy(youtubeMode = it)) },
            onBrowserModeChange = { onUpdateState(state.copy(browserMode = it)) },
            onStartSession = { durationMinutes ->
                showTimerSheet = false
                val totalSec = durationMinutes * 60
                onStartForegroundService("${formatSeconds(totalSec)} remaining")
                if (state.ambientSound != AmbientSound.OFF) onPlaySound(state.ambientSound)
                onUpdateState(
                    state.copy(
                        activeSession = ActiveSession(
                            totalSeconds = totalSec,
                            remainingSeconds = totalSec,
                            blockedCount = state.selectedPackages.size,
                            isPaused = false
                        )
                    )
                )
            },
            onDismiss = { showTimerSheet = false }
        )
    }

    if (showAccountDialog) {
        AccountBottomSheet(
            session = authSession,
            authStatus = authStatus,
            onDismiss = { showAccountDialog = false },
            onGoogleSignIn = {
                authStatus = "Opening Google Sign-In..."
                scope.launch {
                    SupabaseAuthManager.signInWithGoogle(context)
                        .onSuccess { session ->
                            authSession = session
                            authStatus = "Checking cloud backup..."
                            val restored = SupabaseAuthManager.restoreProfile(session)
                            if (restored.isSuccess) {
                                val (goalH, streak) = restored.getOrThrow()
                                onUpdateState(
                                    state.copy(
                                        userName = session.displayName,
                                        dailyGoalHours = goalH,
                                        streakDays = streak
                                    )
                                )
                                authStatus = "Cloud data detected & restored!"
                            } else {
                                onUpdateState(state.copy(userName = session.displayName))
                                SupabaseAuthManager.syncProfileBackup(
                                    session,
                                    state.dailyGoalHours,
                                    state.streakDays
                                )
                                authStatus = "Synced automatically!"
                            }
                        }
                        .onFailure { err ->
                            authStatus = err.message ?: "Sign-in cancelled."
                        }
                }
            },
            onSignOut = {
                SupabaseAuthManager.signOut(context)
                authSession = null
                authStatus = "Signed out."
            }
        )
    }

    if (missingAccessibilityFeature != null) {
        AlertDialog(
            onDismissRequest = { missingAccessibilityFeature = null },
            containerColor = ReClaimColors.SurfaceElevated,
            title = {
                Text(
                    "Enable Accessibility First",
                    color = ReClaimColors.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${missingAccessibilityFeature.orEmpty()} needs ReClaim's Accessibility Service turned ON to work.",
                        color = ReClaimColors.TextMuted,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ReClaimColors.Bg,
                        border = androidx.compose.foundation.BorderStroke(1.dp, ReClaimColors.Border)
                    ) {
                        Text(
                            "Installed from GitHub/APK? First tap \"Open App Info\" → ⋮ (top-right) → Allow restricted settings.",
                            color = ReClaimColors.Accent,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        missingAccessibilityFeature = null
                        onOpenAccessibilitySettings()
                    }
                ) {
                    Text("Enable Accessibility", color = ReClaimColors.Accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            missingAccessibilityFeature = null
                            runCatching {
                                val appInfoIntent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(appInfoIntent)
                            }
                        }
                    ) {
                        Text("Open App Info", color = ReClaimColors.Text)
                    }
                    TextButton(onClick = { missingAccessibilityFeature = null }) {
                        Text("Later", color = ReClaimColors.TextMuted)
                    }
                }
            }
        )
    }

    if (showUpdateDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { if (downloadProgress == null) showUpdateDialog = false }
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
                color = ReClaimColors.SurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, ReClaimColors.Border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val info = availableUpdate
                    val pct = downloadProgress
                    val isUpToDate = !isCheckingUpdate && updateErrorText == null && info == null && latestVersionInfo != null

                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(
                                if (info != null) ReClaimColors.Accent.copy(alpha = 0.16f)
                                else ReClaimColors.Bg
                            )
                            .border(
                                1.dp,
                                if (info != null) ReClaimColors.Accent.copy(alpha = 0.45f)
                                else ReClaimColors.Border,
                                androidx.compose.foundation.shape.CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Rounded.SystemUpdate,
                            contentDescription = "Update",
                            tint = if (updateErrorText != null) androidx.compose.ui.graphics.Color(0xFFFF6B6B) else ReClaimColors.Accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = when {
                            pct != null -> "Downloading Update"
                            isCheckingUpdate -> "Checking for Updates"
                            updateErrorText != null -> "Update Check Failed"
                            info != null -> "New Update Available"
                            isUpToDate -> "You're Up to Date"
                            else -> "ReClaim Updater"
                        },
                        color = ReClaimColors.Text,
                        fontSize = 20.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )

                    Spacer(Modifier.height(10.dp))

                    // Clean version comparison pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                            color = ReClaimColors.Bg,
                            border = androidx.compose.foundation.BorderStroke(1.dp, ReClaimColors.Border)
                        ) {
                            Text(
                                text = "Current v$currentVersionName",
                                color = ReClaimColors.TextMuted,
                                fontSize = 12.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (info != null) {
                            Text("→", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                            Surface(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                                color = ReClaimColors.Accent.copy(alpha = 0.16f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, ReClaimColors.Accent.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Latest v${info.versionName}",
                                    color = ReClaimColors.Accent,
                                    fontSize = 12.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Body content box with clean spacing
                    when {
                        isCheckingUpdate -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    color = ReClaimColors.Accent,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "Contacting GitHub releases...",
                                    color = ReClaimColors.TextMuted,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        pct != null -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                LinearProgressIndicator(
                                    progress = { pct / 100f },
                                    color = ReClaimColors.Accent,
                                    trackColor = ReClaimColors.Bg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(999.dp))
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Downloading APK… $pct%",
                                    color = ReClaimColors.Accent,
                                    fontSize = 13.sp,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                )
                            }
                        }
                        updateErrorText != null -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                                color = androidx.compose.ui.graphics.Color(0xFF2B1C1C),
                                border = androidx.compose.foundation.BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFFFF6B6B).copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = updateErrorText.orEmpty(),
                                    color = androidx.compose.ui.graphics.Color(0xFFFFB4B4),
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                        info != null -> {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 190.dp),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                                color = ReClaimColors.Bg,
                                border = androidx.compose.foundation.BorderStroke(1.dp, ReClaimColors.Border)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        text = "What's New",
                                        color = ReClaimColors.Text,
                                        fontSize = 13.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = info.releaseNotes,
                                        color = ReClaimColors.TextMuted,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                        isUpToDate -> {
                            Text(
                                text = "You already have the newest version of ReClaim installed. Nice work staying updated!",
                                color = ReClaimColors.TextMuted,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    // Action buttons (clean full-width pill layout)
                    if (info != null && pct == null && !isCheckingUpdate) {
                        androidx.compose.material3.Button(
                            onClick = {
                                downloadProgress = 0
                                updateErrorText = null
                                scope.launch {
                                    val res = ReClaimUpdateManager.downloadAndInstall(context, info.apkDownloadUrl) { p ->
                                        downloadProgress = p
                                    }
                                    res.onFailure {
                                        updateErrorText = "Download failed: ${it.message}"
                                    }
                                    downloadProgress = null
                                }
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = ReClaimColors.Accent,
                                contentColor = androidx.compose.ui.graphics.Color(0xFF0E140B)
                            ),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                "Download & Install",
                                fontSize = 15.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { showUpdateDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Later", color = ReClaimColors.TextMuted, fontSize = 14.sp)
                        }
                    } else if (updateErrorText != null && !isCheckingUpdate && pct == null) {
                        androidx.compose.material3.Button(
                            onClick = {
                                isCheckingUpdate = true
                                updateErrorText = null
                                scope.launch {
                                    val res = ReClaimUpdateManager.checkForUpdates(context)
                                    isCheckingUpdate = false
                                    res.onSuccess { fetched ->
                                        latestVersionInfo = fetched
                                        if (fetched.isNewer) {
                                            availableUpdate = fetched
                                            hasUpdateAvailable = true
                                        } else {
                                            availableUpdate = null
                                            hasUpdateAvailable = false
                                        }
                                    }.onFailure { err ->
                                        updateErrorText = err.message ?: "Could not reach GitHub."
                                    }
                                }
                            },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = ReClaimColors.Accent,
                                contentColor = androidx.compose.ui.graphics.Color(0xFF0E140B)
                            ),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Text("Try Again", fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { showUpdateDialog = false }) {
                            Text("Close", color = ReClaimColors.TextMuted, fontSize = 14.sp)
                        }
                    } else {
                        TextButton(
                            onClick = { showUpdateDialog = false },
                            enabled = pct == null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (pct != null) "Please wait…" else "Close",
                                color = if (pct != null) ReClaimColors.TextMuted else ReClaimColors.Accent,
                                fontSize = 14.sp,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
