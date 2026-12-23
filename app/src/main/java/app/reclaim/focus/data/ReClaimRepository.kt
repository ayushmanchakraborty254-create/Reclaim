package app.reclaim.focus.data

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.view.accessibility.AccessibilityManager
import app.reclaim.focus.receiver.ReClaimDeviceAdminReceiver
import app.reclaim.focus.service.ReClaimAccessibilityService
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

class ReClaimRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("reclaim_local_store", Context.MODE_PRIVATE)

    fun loadState(): ReClaimState {
        val onboardingDone = prefs.getBoolean("onboarding_done", false)
        val goalHours = prefs.getInt("daily_goal_hours", 3).coerceIn(1, 12)
        val focusedMinutes = prefs.getInt("focused_minutes_today", 0)
        val streakDays = prefs.getInt("streak_days", 1)
        val selectedPkgs = prefs.getStringSet("selected_packages", emptySet())?.toSet() ?: emptySet()
        val ytMode = runCatching {
            AppBlockMode.valueOf(prefs.getString("youtube_mode", AppBlockMode.BLOCK.name)!!)
        }.getOrDefault(AppBlockMode.BLOCK)
        val ytStudyOption = runCatching {
            YouTubeStudyOption.valueOf(prefs.getString("youtube_study_option", YouTubeStudyOption.OFF.name)!!)
        }.getOrDefault(YouTubeStudyOption.OFF)
        val allowedChannels = prefs.getStringSet("allowed_study_channels", null)?.toSet()
            ?: defaultStudyChannels()
        val browserMode = runCatching {
            AppBlockMode.valueOf(prefs.getString("browser_mode", AppBlockMode.ALLOW.name)!!)
        }.getOrDefault(AppBlockMode.ALLOW)
        val ambientSound = runCatching {
            AmbientSound.valueOf(prefs.getString("ambient_sound", AmbientSound.OFF.name)!!)
        }.getOrDefault(AmbientSound.OFF)
        val focusTheme = runCatching {
            FocusTheme.valueOf(prefs.getString("focus_theme", FocusTheme.AURORA.name)!!)
        }.getOrDefault(FocusTheme.AURORA)

        val schedules = loadSchedules().ifEmpty { defaultSchedules() }
        val suggested = defaultSuggestedSchedules()
            .filterNot { sug -> schedules.any { it.name.equals(sug.name, ignoreCase = true) } }

        val appLimits = loadAppLimits().ifEmpty { defaultAppLimits() }
        val groups = loadGroups().ifEmpty { defaultGroups() }

        return ReClaimState(
            onboardingDone = onboardingDone,
            dailyGoalHours = goalHours,
            focusedMinutesToday = focusedMinutes,
            streakDays = streakDays,
            selectedPackages = selectedPkgs,
            youtubeMode = ytMode,
            youtubeStudyOption = ytStudyOption,
            allowedStudyChannels = allowedChannels,
            browserMode = browserMode,
            ambientSound = ambientSound,
            focusTheme = focusTheme,
            focusTag = prefs.getString("focus_tag", "Untagged") ?: "Untagged",
            ultraStrictMode = prefs.getBoolean("ultra_strict_mode", false),
            ultraYtStudyMode = prefs.getBoolean("ultra_yt_study_mode", false),
            ultraUninstallProtection = isDeviceAdminEnabled(),
            ultraBlockNotifications = prefs.getBoolean("ultra_block_notifications", false),
            ultraBlockHome = prefs.getBoolean("ultra_block_home", false),
            schedules = schedules,
            suggestedSchedules = suggested,
            appLimits = appLimits,
            blockShorts = prefs.getBoolean("block_shorts", false),
            blockReels = prefs.getBoolean("block_reels", false),
            blockWebsites = prefs.getBoolean("block_websites", false),
            blockedDomains = prefs.getStringSet("blocked_domains", null)?.toSet() ?: defaultBlockedDomains(),
            strictUninstall = isDeviceAdminEnabled(),
            strictSplitScreen = prefs.getBoolean("strict_split_screen", false),
            strictFloatingWindow = prefs.getBoolean("strict_floating_window", false),
            groups = groups,
            dailyHistory = loadDailyHistory(focusedMinutes),
            friendReports = loadFriendReports(),
            usageSummary = queryTodayUsage(),
            permissions = getPermissionStatus()
        )
    }

    fun saveState(state: ReClaimState) {
        val active = state.activeSession != null
        val paused = state.activeSession?.isPaused ?: false
        val todayKey = todayDateKey()
        val updatedHistory = state.dailyHistory.toMutableMap().apply {
            this[todayKey] = state.focusedMinutesToday
        }
        prefs.edit()
            .putBoolean("onboarding_done", state.onboardingDone)
            .putInt("daily_goal_hours", state.dailyGoalHours)
            .putInt("focused_minutes_today", state.focusedMinutesToday)
            .putInt("streak_days", state.streakDays)
            .putStringSet("selected_packages", state.selectedPackages)
            .putString("youtube_mode", state.youtubeMode.name)
            .putString("youtube_study_option", state.youtubeStudyOption.name)
            .putStringSet("allowed_study_channels", state.allowedStudyChannels)
            .putString("browser_mode", state.browserMode.name)
            .putString("ambient_sound", state.ambientSound.name)
            .putString("focus_theme", state.focusTheme.name)
            .putString("focus_tag", state.focusTag)
            .putBoolean("ultra_strict_mode", state.ultraStrictMode)
            .putBoolean("ultra_yt_study_mode", state.ultraYtStudyMode)
            .putBoolean("ultra_block_notifications", state.ultraBlockNotifications)
            .putBoolean("ultra_block_home", state.ultraBlockHome)
            .putBoolean("block_shorts", state.blockShorts)
            .putBoolean("block_reels", state.blockReels)
            .putBoolean("block_websites", state.blockWebsites)
            .putStringSet("blocked_domains", state.blockedDomains)
            .putBoolean("strict_split_screen", state.strictSplitScreen)
            .putBoolean("strict_floating_window", state.strictFloatingWindow)
            .putBoolean("session_active_flag", active)
            .putBoolean("session_paused_flag", paused)
            .apply()

        saveSchedules(state.schedules)
        saveAppLimits(state.appLimits)
        saveGroups(state.groups)
        saveDailyHistory(updatedHistory)
        saveFriendReports(state.friendReports)
    }

    private fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun saveDailyHistory(map: Map<String, Int>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("daily_history_json", obj.toString()).apply()
    }

    private fun loadDailyHistory(todayFallback: Int): Map<String, Int> {
        val raw = prefs.getString("daily_history_json", null)
        val result = mutableMapOf<String, Int>()
        if (raw != null) {
            runCatching {
                val obj = JSONObject(raw)
                obj.keys().forEach { k -> result[k] = obj.optInt(k, 0) }
            }
        }
        val todayKey = todayDateKey()
        result[todayKey] = maxOf(result[todayKey] ?: 0, todayFallback)
        return result
    }

    private fun saveFriendReports(list: List<FriendWeeklyReport>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("name", f.name)
                    .put("dailyMinutes", JSONArray(f.dailyMinutes))
                    .put("streakDays", f.streakDays)
                    .put("topTag", f.topTag)
                    .put("trendPercent", f.trendPercent)
            )
        }
        prefs.edit().putString("friend_reports_json", arr.toString()).apply()
    }

    private fun loadFriendReports(): List<FriendWeeklyReport> {
        val raw = prefs.getString("friend_reports_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val dm = o.getJSONArray("dailyMinutes")
                FriendWeeklyReport(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    dailyMinutes = (0 until dm.length()).map { dm.optInt(it, 0) },
                    streakDays = o.optInt("streakDays", 1),
                    topTag = o.optString("topTag", "Study"),
                    trendPercent = o.optInt("trendPercent", 0)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun getPermissionStatus(): PermissionStatus = PermissionStatus(
        usageAccess = hasUsagePermission(),
        accessibility = isAccessibilityEnabled(),
        deviceAdmin = isDeviceAdminEnabled()
    )

    fun hasUsagePermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityEnabled(): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val targetClass = ReClaimAccessibilityService::class.java.name
        return enabled.any {
            it.resolveInfo.serviceInfo.packageName == context.packageName &&
                it.resolveInfo.serviceInfo.name == targetClass
        }
    }

    fun isDeviceAdminEnabled(): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(context, ReClaimDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(admin)
    }

    fun queryTodayUsage(): UsageSummary {
        if (!hasUsagePermission()) {
            return UsageSummary(hasPermission = false, totalMinutes = 0, productiveMinutes = 0, distractingMinutes = 0)
        }
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = calendar.timeInMillis
        val end = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            .orEmpty()
        var totalMs = 0L
        var distractingMs = 0L
        val distractingKeywords = listOf("instagram", "youtube", "snapchat", "twitter", "facebook", "reddit", "netflix", "tiktok")
        for (item in stats) {
            val fg = item.totalTimeInForeground
            if (fg <= 0L) continue
            totalMs += fg
            if (distractingKeywords.any { item.packageName.contains(it, ignoreCase = true) }) {
                distractingMs += fg
            }
        }
        val totalMin = (totalMs / 60_000L).toInt()
        val distractingMin = (distractingMs / 60_000L).toInt().coerceAtMost(totalMin)
        val productiveMin = (totalMin - distractingMin).coerceAtLeast(0)
        return UsageSummary(
            hasPermission = true,
            totalMinutes = totalMin,
            productiveMinutes = productiveMin,
            distractingMinutes = distractingMin
        )
    }

    fun loadInstalledApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                InstalledAppInfo(pkg, label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun saveSchedules(list: List<FocusSchedule>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("emoji", it.emoji)
                    .put("startTime", it.startTime)
                    .put("endTime", it.endTime)
                    .put("daysLabel", it.daysLabel)
                    .put("isEnabled", it.isEnabled)
            )
        }
        prefs.edit().putString("schedules_json", arr.toString()).apply()
    }

    private fun loadSchedules(): List<FocusSchedule> {
        val raw = prefs.getString("schedules_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                FocusSchedule(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    emoji = o.optString("emoji", "🌙"),
                    startTime = o.getString("startTime"),
                    endTime = o.getString("endTime"),
                    daysLabel = o.optString("daysLabel", "Daily"),
                    isEnabled = o.optBoolean("isEnabled", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAppLimits(list: List<AppLimitRule>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("packageName", it.packageName)
                    .put("appName", it.appName)
                    .put("dailyLimitMinutes", it.dailyLimitMinutes)
                    .put("isAdded", it.isAdded)
            )
        }
        prefs.edit().putString("app_limits_json", arr.toString()).apply()
    }

    private fun loadAppLimits(): List<AppLimitRule> {
        val raw = prefs.getString("app_limits_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AppLimitRule(
                    packageName = o.getString("packageName"),
                    appName = o.getString("appName"),
                    dailyLimitMinutes = o.getInt("dailyLimitMinutes"),
                    isAdded = o.optBoolean("isAdded", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveGroups(list: List<FocusGroup>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("memberCount", it.memberCount)
                    .put("isJoined", it.isJoined)
                    .put("isMine", it.isMine)
            )
        }
        prefs.edit().putString("groups_json", arr.toString()).apply()
    }

    private fun loadGroups(): List<FocusGroup> {
        val raw = prefs.getString("groups_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                FocusGroup(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    memberCount = o.getString("memberCount"),
                    isJoined = o.optBoolean("isJoined", false),
                    isMine = o.optBoolean("isMine", false)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun defaultSchedules(): List<FocusSchedule> = listOf(
        FocusSchedule(
            id = UUID.randomUUID().toString(),
            name = "Evening Study",
            emoji = "🌤",
            startTime = "06:00 PM",
            endTime = "08:00 PM",
            daysLabel = "Daily",
            isEnabled = true
        )
    )

    private fun defaultSuggestedSchedules(): List<FocusSchedule> = listOf(
        FocusSchedule("sug_morning", "Morning Deep Work", "🌅", "06:00 AM", "08:00 AM", "Mon - Fri", true),
        FocusSchedule("sug_night", "Night Wind Down", "🌙", "10:00 PM", "11:30 PM", "Daily", true),
        FocusSchedule("sug_weekend", "Weekend Sprint", "⚡", "09:00 AM", "12:00 PM", "Sat - Sun", true)
    )

    private fun defaultAppLimits(): List<AppLimitRule> = listOf(
        AppLimitRule("com.google.android.youtube", "YouTube", 60, false),
        AppLimitRule("com.instagram.android", "Instagram", 30, false),
        AppLimitRule("com.whatsapp", "WhatsApp", 40, false)
    )

    private fun defaultGroups(): List<FocusGroup> = listOf(
        FocusGroup("grp_1", "Deep Work Club", "1.2k members", false),
        FocusGroup("grp_2", "Exam Prep Sprint", "3.4k members", false),
        FocusGroup("grp_3", "Early Risers 6AM", "840 members", false)
    )

    private fun defaultStudyChannels(): Set<String> = setOf(
        "Khan Academy",
        "MIT OpenCourseWare",
        "3Blue1Brown",
        "Physics Wallah",
        "The Organic Chemistry Tutor",
        "CrashCourse",
        "freeCodeCamp.org",
        "TED-Ed",
        "Veritasium",
        "Fireship"
    )

    private fun defaultBlockedDomains(): Set<String> = setOf(
        "instagram.com",
        "reddit.com",
        "x.com",
        "twitter.com",
        "facebook.com",
        "youtube.com/shorts"
    )
}
