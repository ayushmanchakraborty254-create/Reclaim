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
     * Checks whether an accessibility click event targeted the bottom Shorts navigation tab.
     */
    fun isShortsTabClick(node: AccessibilityNodeInfo?): Boolean {
        var cur = node
        var depth = 0
        while (cur != null && depth < 4) {
            val id = cur.viewIdResourceName ?: ""
            val desc = cur.contentDescription?.toString() ?: ""
            if (SHORTS_TAB_IDS.any { id.contains(it, ignoreCase = true) } ||
                desc.equals("Shorts", ignoreCase = true)
            ) {
                return true
            }
            cur = cur.parent
            depth++
        }
        return false
    }

    /**
     * Stable creator @handle inside the Shorts player.
     * Deliberately ignores captions, subtitles, timestamps, and counters so playback
     * animations NEVER trigger a false "next Short" block.
     */
    fun extractShortsHandle(root: AccessibilityNodeInfo): String? {
        val byHandle = walk(root, maxNodes = 120) { node ->
            val t = node.text?.toString()?.trim().orEmpty()
            t.startsWith("@") && t.length in 3..45 && !t.contains(" ") && !t.contains("\n")
        }
        if (byHandle != null) return byHandle.text?.toString()?.trim()

        // Fallback: check contentDescription of creator handle nodes
        val byDesc = walk(root, maxNodes = 120) { node ->
            val d = node.contentDescription?.toString()?.trim().orEmpty()
            d.startsWith("@") && d.length in 3..45 && !d.contains(" ") && !d.contains("\n")
        }
        return byDesc?.contentDescription?.toString()?.trim()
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
