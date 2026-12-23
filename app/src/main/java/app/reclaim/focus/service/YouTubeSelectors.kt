package app.reclaim.focus.service

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Isolated YouTube view-ID & label selectors for easy 2-minute maintenance
 * if YouTube renames internal IDs in future app updates.
 */
object YouTubeSelectors {
    const val YOUTUBE_PACKAGE = "com.google.android.youtube"

    // Bottom navigation "Shorts" tab markers
    val SHORTS_TAB_IDS = listOf(
        "pivot_shorts",
        "bottom_bar_shorts"
    )

    // Shorts vertical player markers
    val SHORTS_PLAYER_IDS = listOf(
        "reel_player_page_container",
        "reel_player_overlay_root",
        "reel_progress_bar",
        "shorts_player"
    )

    // Watch-page channel / creator name markers
    val CHANNEL_NAME_IDS = listOf(
        "channel_name",
        "owner_name",
        "byline",
        "video_owner"
    )

    // Shorts title / fingerprint markers (used to detect scrolling to the NEXT Short)
    val SHORTS_TITLE_IDS = listOf(
        "reel_player_title",
        "reel_main_title",
        "reel_channel_name",
        "video_title"
    )

    fun isShortsTabSelected(root: AccessibilityNodeInfo): Boolean {
        return walk(root, maxNodes = 80) { node ->
            val id = node.viewIdResourceName ?: ""
            val desc = node.contentDescription?.toString() ?: ""
            val isTabMatch = SHORTS_TAB_IDS.any { id.contains(it, ignoreCase = true) } ||
                (desc.equals("Shorts", ignoreCase = true) && node.isClickable)
            isTabMatch && node.isSelected
        } != null
    }

    fun isInShortsPlayer(root: AccessibilityNodeInfo): Boolean {
        return walk(root, maxNodes = 80) { node ->
            val id = node.viewIdResourceName ?: ""
            SHORTS_PLAYER_IDS.any { id.contains(it, ignoreCase = true) }
        } != null
    }

    fun extractShortsFingerprint(root: AccessibilityNodeInfo): String? {
        val parts = mutableListOf<String>()
        walkCollect(root, maxNodes = 90) { node ->
            val id = node.viewIdResourceName ?: ""
            val text = node.text?.toString()?.trim().orEmpty()
            if (text.length in 3..80 && SHORTS_TITLE_IDS.any { id.contains(it, ignoreCase = true) }) {
                parts.add(text)
            }
        }
        return if (parts.isEmpty()) null else parts.distinct().take(2).joinToString("|")
    }

    fun extractChannelName(root: AccessibilityNodeInfo): String? {
        val match = walk(root, maxNodes = 100) { node ->
            val id = node.viewIdResourceName ?: ""
            val text = node.text?.toString()?.trim().orEmpty()
            text.length in 2..60 && CHANNEL_NAME_IDS.any { id.contains(it, ignoreCase = true) }
        }
        return match?.text?.toString()?.trim()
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
            for (i in 0 until current.childCount.coerceAtMost(15)) {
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
            for (i in 0 until current.childCount.coerceAtMost(15)) {
                current.getChild(i)?.let { queue.add(it) }
            }
        }
    }
}
