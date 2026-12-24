package app.reclaim.focus.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reclaim.focus.data.AppLimitRule
import app.reclaim.focus.data.FocusSchedule
import app.reclaim.focus.data.InstalledAppInfo
import app.reclaim.focus.data.ReClaimState
import app.reclaim.focus.data.YouTubeStudyOption
import app.reclaim.focus.theme.ReClaimColors
import app.reclaim.focus.theme.ReClaimRadius
import app.reclaim.focus.ui.components.DashedCard
import app.reclaim.focus.ui.components.PillButton
import app.reclaim.focus.ui.components.ProBadge
import app.reclaim.focus.ui.components.ReClaimToggle
import app.reclaim.focus.ui.components.SectionCard
import app.reclaim.focus.ui.components.formatMinutes

@Composable
fun ScheduleScreen(
    state: ReClaimState,
    onToggleSchedule: (String, Boolean) -> Unit,
    onAddSuggested: (FocusSchedule) -> Unit,
    onCreateSchedule: (name: String, start: String, end: String, daysLabel: String) -> Unit,
    onExportBackup: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showProgressDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ReClaimColors.BgAmbientTop, ReClaimColors.Bg, ReClaimColors.Bg)
                )
            )
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Focus Schedules", color = ReClaimColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            PillButton(
                text = "Progress",
                onClick = { showProgressDialog = true },
                height = 36.dp,
                isPrimary = false
            )
        }
        Spacer(Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.schedules, key = { it.id }) { sched ->
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${sched.emoji}  ${sched.name}",
                                color = ReClaimColors.Text,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${sched.startTime} - ${sched.endTime}  ·  ${sched.daysLabel}",
                                color = ReClaimColors.TextMuted,
                                fontSize = 13.sp
                            )
                        }
                        ReClaimToggle(
                            checked = sched.isEnabled,
                            onCheckedChange = { onToggleSchedule(sched.id, it) }
                        )
                    }
                }
            }

            if (state.suggestedSchedules.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Suggested schedules",
                        color = ReClaimColors.TextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.suggestedSchedules, key = { it.id }) { sug ->
                            Row(
                                modifier = Modifier
                                    .width(260.dp)
                                    .clip(RoundedCornerShape(ReClaimRadius.Md))
                                    .background(ReClaimColors.Surface)
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sug.name, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${sug.startTime} - ${sug.endTime}", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                                    Text(sug.daysLabel, color = ReClaimColors.TextMuted, fontSize = 11.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(ReClaimColors.CtaBg)
                                        .clickable { onAddSuggested(sug) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Add, "Add schedule", tint = ReClaimColors.CtaText, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            PillButton(
                text = "Create Schedule",
                onClick = { showCreateDialog = true }
            )
        }
    }

    if (showCreateDialog) {
        val context = LocalContext.current
        var name by remember { mutableStateOf("Afternoon Focus") }
        var start by remember { mutableStateOf("02:00 PM") }
        var end by remember { mutableStateOf("04:00 PM") }
        val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        var selectedDays by remember { mutableStateOf(dayLabels.toSet()) }

        fun pickTime(onPicked: (String) -> Unit) {
            TimePickerDialog(
                context,
                { _, h, m ->
                    val ampm = if (h >= 12) "PM" else "AM"
                    val h12 = when {
                        h == 0 -> 12
                        h > 12 -> h - 12
                        else -> h
                    }
                    onPicked("%02d:%02d %s".format(h12, m, ampm))
                },
                14,
                0,
                false
            ).show()
        }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = ReClaimColors.SurfaceElevated,
            title = { Text("New Focus Schedule", color = ReClaimColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(text = "Start: $start", onClick = { pickTime { start = it } }, height = 40.dp, isPrimary = false, modifier = Modifier.weight(1f))
                        PillButton(text = "End: $end", onClick = { pickTime { end = it } }, height = 40.dp, isPrimary = false, modifier = Modifier.weight(1f))
                    }
                    Text("Repeat days", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(dayLabels) { d ->
                            val on = d in selectedDays
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ReClaimRadius.Pill))
                                    .background(if (on) ReClaimColors.Accent else ReClaimColors.Surface)
                                    .clickable {
                                        selectedDays = if (on && selectedDays.size > 1) selectedDays - d else selectedDays + d
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(d, color = if (on) ReClaimColors.OnAccent else ReClaimColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val daysText = if (selectedDays.size == 7) "Daily" else dayLabels.filter { it in selectedDays }.joinToString(", ")
                    if (name.isNotBlank()) onCreateSchedule(name.trim(), start, end, daysText)
                    showCreateDialog = false
                }) {
                    Text("Save", color = ReClaimColors.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = ReClaimColors.TextMuted)
                }
            }
        )
    }

    if (showProgressDialog) {
        AlertDialog(
            onDismissRequest = { showProgressDialog = false },
            containerColor = ReClaimColors.SurfaceElevated,
            title = { Text("Focus Progress & Backup", color = ReClaimColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Focused today: ${formatMinutes(state.focusedMinutesToday)} / ${state.dailyGoalHours}h goal", color = ReClaimColors.Accent, fontWeight = FontWeight.SemiBold)
                    Text("Current streak: ${state.streakDays} day(s)", color = ReClaimColors.Text)
                    Text("Active schedules: ${state.schedules.count { it.isEnabled }}", color = ReClaimColors.TextMuted)
                    Text("Blocked apps selected: ${state.selectedPackages.size}", color = ReClaimColors.TextMuted)
                    Text("Active tag: ${state.focusTag}", color = ReClaimColors.TextMuted)
                    Text("Blocked domains: ${state.blockedDomains.size}", color = ReClaimColors.TextMuted)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showProgressDialog = false
                    onExportBackup()
                }) {
                    Text("Export JSON", color = ReClaimColors.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProgressDialog = false }) {
                    Text("Close", color = ReClaimColors.TextMuted)
                }
            }
        )
    }
}

@Composable
fun GroupsScreen(
    state: ReClaimState,
    onCreateGroup: (String) -> Unit,
    onToggleJoinGroup: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val myGroups = state.groups.filter { it.isMine || it.isJoined }
    val suggested = state.groups.filterNot { it.isMine || it.isJoined }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ReClaimColors.Bg)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        Text("Focus Groups", color = ReClaimColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(18.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your groups", color = ReClaimColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "+ Create Group",
                        color = ReClaimColors.Accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable { showCreateDialog = true }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            if (myGroups.isEmpty()) {
                item {
                    DashedCard(onClick = { showCreateDialog = true }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(ReClaimColors.AccentMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, "Create group", tint = ReClaimColors.Accent)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Create a study group!", color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text("Stay accountable with friends (local preview)", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                items(myGroups, key = { it.id }) { grp ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(ReClaimColors.AccentMuted),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Groups, null, tint = ReClaimColors.Accent)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(grp.name, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(grp.memberCount, color = ReClaimColors.TextMuted, fontSize = 12.sp)
                                }
                            }
                            PillButton(
                                text = "Joined",
                                onClick = { onToggleJoinGroup(grp.id) },
                                height = 34.dp,
                                isPrimary = false
                            )
                        }
                    }
                }
            }

            if (suggested.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    Text("Suggested rooms", color = ReClaimColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                }
                items(suggested, key = { it.id }) { grp ->
                    SectionCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(grp.name, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(grp.memberCount, color = ReClaimColors.TextMuted, fontSize = 12.sp)
                            }
                            PillButton(
                                text = "Join",
                                onClick = { onToggleJoinGroup(grp.id) },
                                height = 36.dp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = ReClaimColors.SurfaceElevated,
            title = { Text("Create Focus Group", color = ReClaimColors.Text) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onCreateGroup(name.trim())
                    showCreateDialog = false
                }) {
                    Text("Create", color = ReClaimColors.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = ReClaimColors.TextMuted)
                }
            }
        )
    }
}

@Composable
fun BlocksScreen(
    state: ReClaimState,
    installedApps: List<InstalledAppInfo> = emptyList(),
    onToggleAppLimit: (String) -> Unit,
    onAddAppLimit: (AppLimitRule) -> Unit = {},
    onToggleFlag: (String, Boolean) -> Unit,
    onAddBlockedDomain: (String) -> Unit = {},
    onRemoveBlockedDomain: (String) -> Unit = {},
    onSelectYouTubeStudyOption: (YouTubeStudyOption) -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    onOpenUsageSettings: () -> Unit = {},
    onRequestDeviceAdmin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var domainInput by remember { mutableStateOf("") }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ReClaimColors.Bg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Blocks", color = ReClaimColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                PillButton(
                    text = "Help",
                    onClick = { showHelpDialog = true },
                    height = 36.dp,
                    isPrimary = false
                )
            }
            Spacer(Modifier.height(12.dp))
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Live Blocking Engine", color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    PermissionStatusRow("Accessibility Blocker", state.permissions.accessibility, onOpenAccessibilitySettings)
                    PermissionStatusRow("Usage Access", state.permissions.usageAccess, onOpenUsageSettings)
                    PermissionStatusRow("Uninstall Protection", state.permissions.deviceAdmin, onRequestDeviceAdmin)
                    Text(
                        text = "Isolated from banking, UPI & ticket apps via OS package filtering.",
                        color = ReClaimColors.Accent,
                        fontSize = 11.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(ReClaimRadius.Sm))
                            .background(ReClaimColors.SurfaceElevated)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accessibility Pause",
                                color = ReClaimColors.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (state.permissions.accessibility) {
                                    "ON (active) · Toggle OFF to pause for banking"
                                } else {
                                    "OFF (paused) · Toggle ON to open Settings"
                                },
                                color = ReClaimColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        ReClaimToggle(
                            checked = state.permissions.accessibility,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    onOpenAccessibilitySettings()
                                } else {
                                    onToggleFlag("banking_safe_pause", true)
                                }
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("App Limits", color = ReClaimColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "+ Add App",
                    color = ReClaimColors.Accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { showAddAppDialog = true }
                )
            }
        }

        items(state.appLimits, key = { it.packageName }) { rule ->
            DashedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(rule.appName, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("${formatMinutes(rule.dailyLimitMinutes)} daily limit", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                    }
                    PillButton(
                        text = if (rule.isAdded) "Active" else "+ Add",
                        onClick = { onToggleAppLimit(rule.packageName) },
                        height = 36.dp,
                        isPrimary = rule.isAdded
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Short-Form & Web Blockers", color = ReClaimColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        item {
            BlockSwitchRow("YouTube Shorts", "Pause vertical Shorts feed via Accessibility", state.blockShorts) {
                onToggleFlag("block_shorts", it)
            }
        }
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("YouTube Study Mode", color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    YouTubeStudyOption.entries.forEach { opt ->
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
                                Text(
                                    text = if (selected) "Selected" else "",
                                    color = ReClaimColors.Accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (selected && opt != YouTubeStudyOption.OFF) {
                                Spacer(Modifier.height(2.dp))
                                Text(opt.description, color = ReClaimColors.TextMuted, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
        item {
            BlockSwitchRow("Instagram Reels", "Pause Reels feed via Accessibility", state.blockReels) {
                onToggleFlag("block_reels", it)
            }
        }
        item {
            BlockSwitchRow("Block Websites", "Filter distracting domains during focus", state.blockWebsites) {
                onToggleFlag("block_websites", it)
            }
            if (state.blockWebsites) {
                Spacer(Modifier.height(8.dp))
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Blocked Domains (${state.blockedDomains.size})", color = ReClaimColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = domainInput,
                                onValueChange = { domainInput = it },
                                placeholder = { Text("e.g. tiktok.com", color = ReClaimColors.TextMuted) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            PillButton(
                                text = "Add",
                                onClick = {
                                    val clean = domainInput.trim().lowercase()
                                    if (clean.isNotBlank()) {
                                        onAddBlockedDomain(clean)
                                        domainInput = ""
                                    }
                                },
                                height = 42.dp
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(state.blockedDomains.toList()) { domain ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ReClaimRadius.Pill))
                                        .background(ReClaimColors.AccentMuted)
                                        .clickable { onRemoveBlockedDomain(domain) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("$domain  ×", color = ReClaimColors.Accent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(8.dp))
            Text("Strict Mode Protections", color = ReClaimColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
        item {
            BlockSwitchRow("Block app uninstall", "Prevent uninstall while a focus session is active", state.strictUninstall) {
                onToggleFlag("strict_uninstall", it)
            }
        }
        item {
            BlockSwitchRow("Block split screen", "Prevent bypassing blocks in split screen", state.strictSplitScreen) {
                onToggleFlag("strict_split_screen", it)
            }
        }
        item {
            BlockSwitchRow("Block floating window", "Prevent opening blocked apps in pop-up mode", state.strictFloatingWindow) {
                onToggleFlag("strict_floating_window", it)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = ReClaimColors.SurfaceElevated,
            title = { Text("How ReClaim Blocking Works", color = ReClaimColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Accessibility Blocker: Detects paused apps, Shorts, Reels, blocked websites & split-screen bypasses on-device.", color = ReClaimColors.TextMuted, fontSize = 13.sp)
                    Text("• Usage Access: Tracks daily Screen Time & enforces App Limits automatically.", color = ReClaimColors.TextMuted, fontSize = 13.sp)
                    Text("• Uninstall Protection: Uses Android Device Admin so ReClaim can't be impulsively uninstalled.", color = ReClaimColors.TextMuted, fontSize = 13.sp)
                    Text("• YouTube Study Mode: Choose For School/College (study channels only) or Focus Mode (disable Shorts tab, watch 1 Short without scrolling).", color = ReClaimColors.TextMuted, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Got it", color = ReClaimColors.Accent)
                }
            }
        )
    }

    if (showAddAppDialog) {
        var search by remember { mutableStateOf("") }
        var limitMin by remember { mutableStateOf(30) }
        val limitChoices = listOf(15, 30, 45, 60, 90, 120)
        val candidates = installedApps.filter { app ->
            (search.isBlank() || app.label.contains(search, ignoreCase = true)) &&
                state.appLimits.none { it.packageName == app.packageName }
        }.take(25)

        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            containerColor = ReClaimColors.SurfaceElevated,
            title = { Text("Add App Limit", color = ReClaimColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        placeholder = { Text("Search installed apps") },
                        singleLine = true
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(limitChoices) { mins ->
                            val sel = mins == limitMin
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ReClaimRadius.Pill))
                                    .background(if (sel) ReClaimColors.Accent else ReClaimColors.Surface)
                                    .clickable { limitMin = mins }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(formatMinutes(mins), color = if (sel) ReClaimColors.OnAccent else ReClaimColors.Text, fontSize = 12.sp)
                            }
                        }
                    }
                    LazyColumn(modifier = Modifier.height(200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(candidates, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(ReClaimRadius.Sm))
                                    .background(ReClaimColors.Surface)
                                    .clickable {
                                        onAddAppLimit(AppLimitRule(app.packageName, app.label, limitMin, true))
                                        showAddAppDialog = false
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.label, color = ReClaimColors.Text, fontSize = 14.sp)
                                Text("+ Add", color = ReClaimColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddAppDialog = false }) {
                    Text("Close", color = ReClaimColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun PermissionStatusRow(label: String, granted: Boolean, onEnable: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ReClaimColors.TextMuted, fontSize = 13.sp)
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(ReClaimRadius.Pill))
                .background(if (granted) ReClaimColors.AccentMuted else ReClaimColors.PromoSurface)
                .clickable(enabled = !granted, onClick = onEnable)
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (granted) "Active" else "Enable",
                color = if (granted) ReClaimColors.Accent else ReClaimColors.ProBg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun BlockSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = ReClaimColors.TextMuted, fontSize = 12.sp)
            }
            ReClaimToggle(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
