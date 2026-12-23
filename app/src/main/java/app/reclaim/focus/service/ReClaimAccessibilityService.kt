package app.reclaim.focus.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import app.reclaim.focus.BlockerOverlayActivity
import app.reclaim.focus.data.ReClaimRepository

/**
 * Real-time clean-room Accessibility enforcement engine for ReClaim:
 * - Blocks selected apps during active focus sessions or schedules
 * - YouTube Study Mode:
 *   1. SCHOOL_COLLEGE -> allow only whitelisted educational channels
 *   2. FOCUS_MODE -> disable bottom Shorts tab, allow ONE chosen Short, block scrolling to next
 * - Instagram Reels blocker
 * - Daily App Limits via UsageStatsManager
 * - Ultra Focus "Block home screen"
 */
class ReClaimAccessibilityService : AccessibilityService() {

    private var lastBlockedAtMs = 0L
    private var lockedShortFingerprint: String? = null
    private lateinit var repo: ReClaimRepository

    override fun onServiceConnected() {
        super.onServiceConnected()
        repo = ReClaimRepository(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (!::repo.isInitialized) repo = ReClaimRepository(this)

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == "com.android.settings") return

        // Reset locked Short fingerprint once user leaves YouTube
        if (pkg != YouTubeSelectors.YOUTUBE_PACKAGE) {
            lockedShortFingerprint = null
        }

        val now = System.currentTimeMillis()
        if (now - lastBlockedAtMs < 1100L) return

        val prefs = getSharedPreferences("reclaim_local_store", Context.MODE_PRIVATE)
        val sessionActive = prefs.getBoolean("session_active_flag", false)
        val sessionPaused = prefs.getBoolean("session_paused_flag", false)
        val scheduleActive = prefs.getBoolean("schedule_active_flag", false)
        val blockHomeScreen = prefs.getBoolean("ultra_block_home", false)
        val blockShorts = prefs.getBoolean("block_shorts", false)
        val blockReels = prefs.getBoolean("block_reels", false)
        val blockWebsites = prefs.getBoolean("block_websites", false)
        val blockedDomains = prefs.getStringSet("blocked_domains", emptySet()) ?: emptySet()
        val strictSplitScreen = prefs.getBoolean("strict_split_screen", false)
        val strictFloating = prefs.getBoolean("strict_floating_window", false)
        val selectedPackages = prefs.getStringSet("selected_packages", emptySet()) ?: emptySet()
        val ytMode = prefs.getString("youtube_mode", "BLOCK") ?: "BLOCK"
        val ytStudyOption = prefs.getString("youtube_study_option", "OFF") ?: "OFF"
        val allowedChannels = prefs.getStringSet("allowed_study_channels", emptySet()) ?: emptySet()

        val isEnforcing = (sessionActive && !sessionPaused) || scheduleActive

        // 1. Block home launcher escape if Ultra Focus "Block home screen" is enabled
        if (isEnforcing && blockHomeScreen && pkg.contains("launcher", ignoreCase = true)) {
            triggerBlock(pkg, "Focus Lock Active", "Home screen is locked until your session ends.")
            return
        }

        // 2. Block selected apps during active focus session
        if (isEnforcing && pkg in selectedPackages) {
            triggerBlock(pkg, "Paused for Focus", "Stay locked in — this app is paused during your session.")
            return
        }

        // 3. YouTube rules
        if (pkg == YouTubeSelectors.YOUTUBE_PACKAGE) {
            // Completely block YouTube only when BLOCK mode is active during a focus session
            if (isEnforcing && ytMode == "BLOCK" && ytStudyOption == "OFF") {
                triggerBlock(pkg, "YouTube Paused", "YouTube is blocked until your focus session completes.")
                return
            }

            val root = rootInActiveWindow
            if (root != null) {
                // 3a. YouTube Focus Mode: disable Shorts tab + allow ONE Short, block scrolling to next
                if (ytStudyOption == "FOCUS_MODE") {
                    if (YouTubeSelectors.isShortsTabSelected(root)) {
                        lockedShortFingerprint = null
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerBlock(pkg, "Shorts Tab Disabled", "Open one specific Short instead of browsing the Shorts tab.")
                        return
                    }
                    if (YouTubeSelectors.isInShortsPlayer(root)) {
                        val fp = YouTubeSelectors.extractShortsFingerprint(root)
                        if (fp != null) {
                            val locked = lockedShortFingerprint
                            if (locked == null) {
                                lockedShortFingerprint = fp
                            } else if (locked != fp) {
                                lockedShortFingerprint = null
                                performGlobalAction(GLOBAL_ACTION_BACK)
                                triggerBlock(pkg, "No Scrolling Next Short", "Focus Mode lets you watch one chosen Short and leave.")
                                return
                            }
                        }
                    } else {
                        lockedShortFingerprint = null
                    }
                }

                // 3b. YouTube For School/College: allow only whitelisted study channels
                if (ytStudyOption == "SCHOOL_COLLEGE" && allowedChannels.isNotEmpty()) {
                    val channel = YouTubeSelectors.extractChannelName(root)
                    if (channel != null) {
                        val isAllowed = allowedChannels.any { allowed ->
                            channel.contains(allowed, ignoreCase = true) || allowed.contains(channel, ignoreCase = true)
                        }
                        if (!isAllowed) {
                            performGlobalAction(GLOBAL_ACTION_BACK)
                            triggerBlock(
                                pkg,
                                "Study Mode: Channel Paused",
                                "\"$channel\" is not in your For School/College list."
                            )
                            return
                        }
                    }
                }

                // 3c. Full Shorts Blocker toggle in Blocks tab
                if (blockShorts && (YouTubeSelectors.isShortsTabSelected(root) || YouTubeSelectors.isInShortsPlayer(root))) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    triggerBlock(pkg, "Shorts Blocked", "ReClaim paused YouTube Shorts to protect your focus.")
                    return
                }
            }
        }

        // 4. Instagram Reels detection
        if (blockReels && pkg == "com.instagram.android") {
            val root = rootInActiveWindow
            if (root != null && containsReelsMarker(root)) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                triggerBlock(pkg, "Reels Blocked", "ReClaim paused Instagram Reels to protect your focus.")
                return
            }
        }

        // 4b. Website Blocker (Chrome / Brave / Edge / Firefox / Opera URL bar check)
        val browserPackages = setOf(
            "com.android.chrome",
            "com.brave.browser",
            "com.microsoft.emmx",
            "org.mozilla.firefox",
            "com.opera.browser",
            "com.sec.android.app.sbrowser"
        )
        if (blockWebsites && blockedDomains.isNotEmpty() && pkg in browserPackages) {
            val root = rootInActiveWindow
            if (root != null) {
                val urlText = extractBrowserUrl(root)
                if (urlText != null) {
                    val hit = blockedDomains.firstOrNull { domain ->
                        urlText.contains(domain, ignoreCase = true)
                    }
                    if (hit != null) {
                        performGlobalAction(GLOBAL_ACTION_BACK)
                        triggerBlock(pkg, "Website Blocked", "\"$hit\" is blocked to protect your focus.")
                        return
                    }
                }
            }
        }

        // 4c. Best-effort Strict Mode Split-Screen & Floating Window guard
        if (isEnforcing && (strictSplitScreen || strictFloating) && pkg in selectedPackages) {
            val dm = resources.displayMetrics
            val winBounds = android.graphics.Rect()
            rootInActiveWindow?.getBoundsInScreen(winBounds)
            val isSplit = winBounds.height() in 100 until (dm.heightPixels * 0.78).toInt()
            val isFloating = winBounds.width() in 100 until (dm.widthPixels * 0.85).toInt()
            if ((strictSplitScreen && isSplit) || (strictFloating && isFloating)) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                triggerBlock(pkg, "Strict Mode Guard", "Split-screen and floating window bypasses are paused.")
                return
            }
        }

        // 5. Daily App Limits check via UsageStatsManager
        val rawLimits = prefs.getString("app_limits_json", null)
        if (rawLimits != null && repo.hasUsagePermission()) {
            runCatching {
                val arr = org.json.JSONArray(rawLimits)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (o.optBoolean("isAdded", false) && o.getString("packageName") == pkg) {
                        val limitMin = o.getInt("dailyLimitMinutes")
                        val usedMin = queryPackageMinutesToday(pkg)
                        if (usedMin >= limitMin) {
                            triggerBlock(pkg, "Daily Limit Reached", "You reached your ${limitMin}m daily limit for this app.")
                            return
                        }
                    }
                }
            }
        }
    }

    private fun extractBrowserUrl(node: AccessibilityNodeInfo): String? {
        val urlIds = listOf("url_bar", "address_bar", "mozac_browser_toolbar_url_view", "location_bar_edit_text")
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(node)
        var visited = 0
        while (queue.isNotEmpty() && visited < 60) {
            val cur = queue.removeFirst()
            visited++
            val id = cur.viewIdResourceName ?: ""
            val text = cur.text?.toString()?.trim().orEmpty()
            if (text.isNotBlank() && urlIds.any { id.contains(it, ignoreCase = true) }) {
                return text
            }
            for (i in 0 until cur.childCount.coerceAtMost(12)) {
                cur.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun queryPackageMinutesToday(targetPkg: String): Int {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val stats = usm.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis()).orEmpty()
        val ms = stats.filter { it.packageName == targetPkg }.sumOf { it.totalTimeInForeground }
        return (ms / 60_000L).toInt()
    }

    private fun containsReelsMarker(node: AccessibilityNodeInfo): Boolean {
        val id = node.viewIdResourceName ?: ""
        if (id.contains("clips_viewer", ignoreCase = true) || id.contains("reels_tray", ignoreCase = true)) {
            return true
        }
        val desc = node.contentDescription?.toString() ?: ""
        if (desc.equals("Reels", ignoreCase = true) && node.isSelected) {
            return true
        }
        for (i in 0 until node.childCount.coerceAtMost(20)) {
            val child = node.getChild(i) ?: continue
            if (containsReelsMarker(child)) return true
        }
        return false
    }

    private fun triggerBlock(blockedPkg: String, title: String, reason: String) {
        lastBlockedAtMs = System.currentTimeMillis()
        val intent = Intent(this, BlockerOverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockerOverlayActivity.EXTRA_PKG, blockedPkg)
            putExtra(BlockerOverlayActivity.EXTRA_TITLE, title)
            putExtra(BlockerOverlayActivity.EXTRA_REASON, reason)
        }
        startActivity(intent)
    }

    override fun onInterrupt() = Unit
}
