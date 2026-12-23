package app.reclaim.focus.data

import androidx.compose.ui.graphics.Color

enum class NavTab(val label: String) {
    FOCUS("Focus"),
    SCHEDULE("Schedule"),
    GROUPS("Compare"),
    BLOCKS("Blocks")
}

enum class AppBlockMode(val label: String, val subtitle: String? = null) {
    BLOCK("Block completely"),
    ALLOW("Allow completely"),
    STUDY("Study Mode", "Choose School/College or Focus Mode")
}

enum class YouTubeStudyOption(val label: String, val description: String) {
    OFF("Off", "No YouTube Study filtering"),
    SCHOOL_COLLEGE(
        "For School/College",
        "Allow only educational and study channels on YouTube."
    ),
    FOCUS_MODE(
        "Focus Mode",
        "Watch one chosen Short without scrolling to the next, and disable the Shorts tab."
    )
}

enum class MascotMood {
    IDLE,
    FOCUS,
    CHEER,
    ENCOURAGE
}

enum class AmbientSound(val label: String, val subtitle: String) {
    OFF("No music", "Silent focus"),
    LOFI_BEATS("Lofi Beats", "Warm Rhodes chords & soft heartbeat kick"),
    DEEP_FOCUS("Deep Focus Ambience", "Velvet cello drone with stereo swell"),
    CAFE_JAZZ("Cafe Jazz", "Clean electric piano & upright bass"),
    MIDNIGHT_PIANO("Midnight Piano", "Soft felt-piano pentatonic arpeggios"),
    ZEN_BOWLS("Zen Singing Bowls", "Resonant Tibetan bowl harmonics"),
    AMBIENT_PAD("Ambient Synth Pad", "Floating space-ambient chords"),
    CALM_GUITAR("Calm Guitar", "Warm plucked acoustic harmonics"),
    SOFT_BREEZE("Warm Low Drone", "Deep ultra-soft harmonic swell"),
    BINAURAL_GAMMA("Gamma 40Hz", "Pure sine focus beat (headphones)"),
    BINAURAL_ALPHA("Alpha 10Hz", "Pure sine calm study (headphones)"),
    BINAURAL_THETA("Theta 6Hz", "Pure sine deep flow (headphones)")
}

data class FriendWeeklyReport(
    val id: String,
    val name: String,
    val dailyMinutes: List<Int>, // 7 entries Mon..Sun
    val streakDays: Int,
    val topTag: String,
    val trendPercent: Int // positive = improved, negative = dipped
)

enum class FocusTheme(
    val label: String,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val accent: Color
) {
    AURORA("Aurora", Color(0xFF0A2416), Color(0xFF135C36), Color(0xFF060E0A), Color(0xFF8CE06C)),
    MIDNIGHT_FOREST("Midnight Forest", Color(0xFF121C11), Color(0xFF0B120B), Color(0xFF050705), Color(0xFF8CE06C)),
    DEEP_OCEAN("Deep Ocean", Color(0xFF071B2E), Color(0xFF0E3A5E), Color(0xFF040B12), Color(0xFF6CC8F5)),
    RAINY_WINDOW("Rainy Window", Color(0xFF121821), Color(0xFF1C2330), Color(0xFF080A0E), Color(0xFFF5C078)),
    COSMIC_NEBULA("Cosmic Nebula", Color(0xFF0F0B1F), Color(0xFF1F163D), Color(0xFF05040A), Color(0xFFA78BFA)),
    WARM_EMBER("Warm Ember", Color(0xFF2B130B), Color(0xFF4A2012), Color(0xFF0D0604), Color(0xFFF5A962)),
    OLED_MINIMAL("OLED Minimal", Color(0xFF060806), Color(0xFF060806), Color(0xFF060806), Color(0xFF8CE06C))
}

data class PermissionStatus(
    val usageAccess: Boolean = false,
    val accessibility: Boolean = false,
    val deviceAdmin: Boolean = false
)

data class FocusSchedule(
    val id: String,
    val name: String,
    val emoji: String,
    val startTime: String,
    val endTime: String,
    val daysLabel: String,
    val isEnabled: Boolean
)

data class AppLimitRule(
    val packageName: String,
    val appName: String,
    val dailyLimitMinutes: Int,
    val isAdded: Boolean
)

data class FocusGroup(
    val id: String,
    val name: String,
    val memberCount: String,
    val isJoined: Boolean,
    val isMine: Boolean = false
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

data class UsageSummary(
    val hasPermission: Boolean,
    val totalMinutes: Int,
    val productiveMinutes: Int,
    val distractingMinutes: Int
)

data class ActiveSession(
    val totalSeconds: Int,
    val remainingSeconds: Int,
    val blockedCount: Int,
    val isPaused: Boolean,
    val isOnBreak: Boolean = false
)

data class ReClaimState(
    val onboardingDone: Boolean = false,
    val userName: String = "Ayush",
    val dailyGoalHours: Int = 3,
    val focusedMinutesToday: Int = 0,
    val streakDays: Int = 1,
    val selectedPackages: Set<String> = emptySet(),
    val youtubeMode: AppBlockMode = AppBlockMode.BLOCK,
    val youtubeStudyOption: YouTubeStudyOption = YouTubeStudyOption.OFF,
    val allowedStudyChannels: Set<String> = emptySet(),
    val browserMode: AppBlockMode = AppBlockMode.ALLOW,
    val ambientSound: AmbientSound = AmbientSound.OFF,
    val focusTheme: FocusTheme = FocusTheme.AURORA,
    val focusTag: String = "Untagged",
    val ultraStrictMode: Boolean = false,
    val ultraYtStudyMode: Boolean = false,
    val ultraUninstallProtection: Boolean = false,
    val ultraBlockNotifications: Boolean = false,
    val ultraBlockHome: Boolean = false,
    val schedules: List<FocusSchedule> = emptyList(),
    val suggestedSchedules: List<FocusSchedule> = emptyList(),
    val appLimits: List<AppLimitRule> = emptyList(),
    val blockShorts: Boolean = false,
    val blockReels: Boolean = false,
    val blockWebsites: Boolean = false,
    val blockedDomains: Set<String> = emptySet(),
    val strictUninstall: Boolean = false,
    val strictSplitScreen: Boolean = false,
    val strictFloatingWindow: Boolean = false,
    val groups: List<FocusGroup> = emptyList(),
    val dailyHistory: Map<String, Int> = emptyMap(), // "YYYY-MM-DD" -> minutes
    val friendReports: List<FriendWeeklyReport> = emptyList(),
    val usageSummary: UsageSummary = UsageSummary(false, 0, 0, 0),
    val permissions: PermissionStatus = PermissionStatus(),
    val activeSession: ActiveSession? = null
)
