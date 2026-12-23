package app.reclaim.focus.service

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Isolated YouTube view-ID & content selectors verified live against the user's YouTube build.
 * Zero reliance on nonexistent IDs — combines real resource IDs (from live dump) with visible
 * creator handle (@name) & description text fallbacks.
 */
object YouTubeSelectors {
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"

    // Verified live IDs present in yt_shorts_dump.xml
    val SHORTS_RECYCLER_IDS = listOf(
        "reel_recycler"
    )

    val SHORTS_PLAYER_IDS = listOf(
        "reel_player_page_container",
        "reel_player_overlay_root",
        "reel_player_overlay_container",
        "reel_watch_fragment_root",
        "reel_watch_player"
    )

    val SHORTS_TAB_IDS = listOf(
        "pivot_shorts",
        "bottom_bar_shorts"
    )

    val CHANNEL_NAME_IDS = listOf(
        "channel_name",
        "owner_name",
        "byline",
        "video_owner"
    )

    fun isShortsTabSelected(root: AccessibilityNodeInfo): Boolean {
        return walk(root, maxNodes = 90) { node ->
            val id = node.viewIdResourceName ?: ""
            val desc = node.contentDescription?.toString() ?: ""
            val isTabMatch = SHORTS_TAB_IDS.any { id.contains(it, ignoreCase = true) } ||
                (desc.equals("Shorts", ignoreCase = true) && node.isClickable)
            isTabMatch && node.isSelected
        } != null
    }

    fun isInShortsPlayer(root: AccessibilityNodeInfo): Boolean {
        return walk(root, maxNodes = 90) { node ->
            val id = node.viewIdResourceName ?: ""
            SHORTS_PLAYER_IDS.any { id.contains(it, ignoreCase = true) }
        } != null
    }

    /**
     * Real Shorts video fingerprint using ACTUAL visible text inside the Shorts player:
     * prioritizes @creator handles + first meaningful caption/title line (ignoring UI counts
     * like "34k", "1,130", "Subscribe", "Share", "Remix").
     */
    fun extractShortsFingerprint(root: AccessibilityNodeInfo): String? {
        val ignored = setOf(
            "subscribe", "subscribed", "share", "remix", "shorts", "home",
            "create", "subscriptions", "you", "pause", "play", "like", "dislike", "comment"
        )
        var handle: String? = null
        var titleLine: String? = null

        walkCollect(root, maxNodes = 120) { node ->
            val t = node.text?.toString()?.trim().orEmpty()
            val d = node.contentDescription?.toString()?.trim().orEmpty()
            val candidate = if (t.isNotEmpty()) t else d
            if (candidate.length < 3 || candidate.length > 140) return@walkCollect
            val lower = candidate.lowercase()
            if (lower in ignored) return@walkCollect
            if (lower.matches(Regex("""[\d.,]+[kKmMbB]?"""))) return@walkCollect

            if (handle == null && candidate.startsWith("@") && !candidate.contains(" ")) {
                handle = candidate
            } else if (
                titleLine == null &&
                candidate.length >= 10 &&
                !lower.startsWith("search ") &&
                !lower.contains("like this video") &&
                !lower.contains("open comments")
            ) {
                titleLine = candidate.take(48)
            }
        }

        return when {
            handle != null && titleLine != null -> "$handle|$titleLine"
            handle != null -> handle
            titleLine != null -> titleLine
            else -> null
        }
    }

    fun extractChannelName(root: AccessibilityNodeInfo): String? {
        val byId = walk(root, maxNodes = 100) { node ->
            val id = node.viewIdResourceName ?: ""
            val text = node.text?.toString()?.trim().orEmpty()
            text.length in 2..60 && CHANNEL_NAME_IDS.any { id.contains(it, ignoreCase = true) }
        }
        if (byId != null) return byId.text?.toString()?.trim()

        // Fallback: look for @handle creator text on watch page
        val byHandle = walk(root, maxNodes = 110) { node ->
            val text = node.text?.toString()?.trim().orEmpty()
            text.startsWith("@") && text.length in 3..45 && !text.contains(" ")
        }
        return byHandle?.text?.toString()?.trim()
    }

    private fun walk(
        node: AccessibilityNodeInfo,
        maxNodes: Int,
        predicate: (AccessibilityNodeInfo) -> Boolean
    ): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(node)
        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val current = queue.removeFirst()
            visited++
            if (predicate(current)) return current
            for (i in 0 until current.childCount.coerceAtMost(16)) {
                current.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun walkCollect(
        node: AccessibilityNodeInfo,
        maxNodes: Int,
        action: (AccessibilityNodeInfo) -> Unit
    ) {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(node)
        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val current = queue.removeFirst()
            visited++
            action(current)
            for (i in 0 until current.childCount.coerceAtMost(16)) {
                current.getChild(i)?.let { queue.add(it) }
            }
        }
    }
}
