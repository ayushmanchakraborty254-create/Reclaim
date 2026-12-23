package app.reclaim.focus.data

import androidx.compose.ui.graphics.Color

enum class NavTab(val label: String) {
    FOCUS("Focus"),
    SCHEDULE("Schedule"),
    GROUPS("Groups"),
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
    LOFI_BEATS("Lofi Beats", "Warm chords & soft vinyl crackle"),
    CAFE_JAZZ("Cafe Jazz", "Rhodes harmony & cozy room murmur"),
    RAIN("Rain Focus Ambience", "Layered stereo rainfall & breeze"),
    OCEAN_WAVES("Ocean Waves", "Slow rolling coastal surf"),
    FIREPLACE("Cozy Fireplace", "Warm rumble & crackling embers"),
    DEEP_FOCUS("Deep Focus Ambience", "Low harmonic breath drone"),
    WHITE_NOISE("White Noise", "Crisp background mask"),
    PINK_NOISE("Pink Noise", "Balanced soft waterfall"),
    BROWN_NOISE("Brown Noise", "Deep cozy rumble"),
    BINAURAL_GAMMA("Gamma 40Hz", "Peak focus beat (headphones)"),
    BINAURAL_ALPHA("Alpha 10Hz", "Calm alert study (headphones)"),
    BINAURAL_THETA("Theta 6Hz", "Deep creative flow (headphones)")
}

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
    val usageSummary: UsageSummary = UsageSummary(false, 0, 0, 0),
    val permissions: PermissionStatus = PermissionStatus(),
    val activeSession: ActiveSession? = null
)
