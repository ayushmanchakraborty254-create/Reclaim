package app.reclaim.focus.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reclaim.focus.data.FriendWeeklyReport
import app.reclaim.focus.data.MascotMood
import app.reclaim.focus.data.ReClaimState
import app.reclaim.focus.theme.ReClaimColors
import app.reclaim.focus.theme.ReClaimRadius
import app.reclaim.focus.ui.components.DashedCard
import app.reclaim.focus.ui.components.MascotBuddyBanner
import app.reclaim.focus.ui.components.PillButton
import app.reclaim.focus.ui.components.SectionCard
import app.reclaim.focus.ui.components.formatMinutes
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

/**
 * Replaces fake placeholder Groups with a REAL 7-day Weekly Focus Report,
 * personal improvement/depreciation trend graph, and Share/Import Friend comparison!
 */
@Composable
fun CompareReportsScreen(
    state: ReClaimState,
    onAddFriendReport: (FriendWeeklyReport) -> Unit,
    onRemoveFriendReport: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showImportDialog by remember { mutableStateOf(false) }

    val weekDays = listOf("M", "T", "W", "T", "F", "S", "S")
    val (thisWeekMinutes, lastWeekTotal) = remember(state.dailyHistory, state.focusedMinutesToday) {
        computeWeeklySeries(state.dailyHistory, state.focusedMinutesToday)
    }
    val thisWeekTotal = thisWeekMinutes.sum()
    val trendPercent = when {
        lastWeekTotal == 0 && thisWeekTotal > 0 -> 100
        lastWeekTotal == 0 -> 0
        else -> (((thisWeekTotal - lastWeekTotal).toFloat() / lastWeekTotal.toFloat()) * 100f).toInt()
    }
    val dailyAvg = thisWeekTotal / 7

    fun buildShareCode(): String {
        val obj = JSONObject()
            .put("n", state.userName)
            .put("d", JSONArray(thisWeekMinutes))
            .put("s", state.streakDays)
            .put("t", state.focusTag)
            .put("p", trendPercent)
        return "RECLAIM_REPORT:$obj"
    }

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
                Text("Weekly Report", color = ReClaimColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                TrendBadge(trendPercent = trendPercent, hasPrev = lastWeekTotal > 0)
            }
            Spacer(Modifier.height(10.dp))
            MascotBuddyBanner(
                mood = if (trendPercent > 0) MascotMood.CHEER else MascotMood.ENCOURAGE,
                messages = if (trendPercent > 0) {
                    listOf(
                        "You're up +$trendPercent% vs last week! Keep sprouting! 🌱",
                        "Share your report and cheer on your friends!"
                    )
                } else {
                    listOf(
                        "Fresh week ahead — even 25m today grows your bar!",
                        "Add a friend's code to stay accountable together!"
                    )
                }
            )
        }

        // Personal 7-day focus graph with improvement / depreciation indicator
        item {
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = formatMinutes(thisWeekTotal),
                                color = ReClaimColors.Text,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "This week · avg ${formatMinutes(dailyAvg)}/day · Goal ${state.dailyGoalHours}h/day",
                                color = ReClaimColors.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "${state.streakDays}d streak",
                            color = ReClaimColors.ProBg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    WeeklyBarChart(
                        values = thisWeekMinutes,
                        goalMinutes = state.dailyGoalHours * 60,
                        barColor = if (trendPercent >= 0) ReClaimColors.Accent else ReClaimColors.UsageDistracting,
                        labels = weekDays
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PillButton(
                            text = "Share My Report",
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "My ReClaim Weekly Focus Report")
                                    putExtra(Intent.EXTRA_TEXT, buildShareCode())
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Weekly Report"))
                            },
                            height = 42.dp,
                            modifier = Modifier.weight(1f)
                        )
                        PillButton(
                            text = "+ Compare",
                            onClick = { showImportDialog = true },
                            height = 42.dp,
                            isPrimary = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Side-by-side comparison section
        item {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Compare With Friends",
                color = ReClaimColors.Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Share report codes with friends to compare weekly progress side by side.",
                color = ReClaimColors.TextMuted,
                fontSize = 12.sp
            )
        }

        if (state.friendReports.isEmpty()) {
            item {
                DashedCard(onClick = { showImportDialog = true }) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("No friend reports added yet", color = ReClaimColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Tap + Compare to paste a friend's RECLAIM_REPORT code (no fake profiles — 100% real data!).", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(state.friendReports, key = { it.id }) { friend ->
                val fTotal = friend.dailyMinutes.sum()
                val diff = thisWeekTotal - fTotal
                SectionCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "You vs ${friend.name}",
                                    color = ReClaimColors.Text,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${friend.name}: ${formatMinutes(fTotal)} · ${friend.streakDays}d streak · #${friend.topTag}",
                                    color = ReClaimColors.TextMuted,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = "Remove",
                                color = ReClaimColors.Danger,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable { onRemoveFriendReport(friend.id) }
                            )
                        }

                        // Side-by-side progress bar comparison
                        val maxTotal = maxOf(thisWeekTotal, fTotal, 60).toFloat()
                        CompareBarRow("You", thisWeekTotal, maxTotal, ReClaimColors.Accent)
                        CompareBarRow(friend.name, fTotal, maxTotal, Color(0xFF6CC8F5))

                        val verdict = when {
                            diff > 0 -> "You are ahead by ${formatMinutes(diff)} this week!"
                            diff < 0 -> "${friend.name} is ahead by ${formatMinutes(-diff)} this week."
                            else -> "Tied with ${friend.name} this week!"
                        }
                        Text(verdict, color = if (diff >= 0) ReClaimColors.Accent else ReClaimColors.UsageDistracting, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showImportDialog) {
        var codeInput by remember { mutableStateOf("") }
        var errorText by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = ReClaimColors.SurfaceElevated,
            title = { Text("Import Friend Report", color = ReClaimColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste your friend's RECLAIM_REPORT code:", color = ReClaimColors.TextMuted, fontSize = 12.sp)
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it; errorText = null },
                        placeholder = { Text("RECLAIM_REPORT:{...}") },
                        maxLines = 4
                    )
                    if (errorText != null) {
                        Text(errorText.orEmpty(), color = ReClaimColors.Danger, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = parseFriendReportCode(codeInput.trim())
                    if (parsed != null) {
                        onAddFriendReport(parsed)
                        showImportDialog = false
                    } else {
                        errorText = "Invalid report code. Ask your friend to tap Share My Report."
                    }
                }) {
                    Text("Add", color = ReClaimColors.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = ReClaimColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun TrendBadge(trendPercent: Int, hasPrev: Boolean) {
    val (label, bg, fg) = when {
        !hasPrev && trendPercent == 0 -> Triple("Week 1", ReClaimColors.SurfaceElevated, ReClaimColors.TextMuted)
        trendPercent > 0 -> Triple("↑ +$trendPercent% vs last wk", ReClaimColors.AccentMuted, ReClaimColors.Accent)
        trendPercent < 0 -> Triple("↓ $trendPercent% vs last wk", Color(0xFF3A1E1A), ReClaimColors.Danger)
        else -> Triple("= Same as last wk", ReClaimColors.SurfaceElevated, ReClaimColors.TextMuted)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ReClaimRadius.Pill))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WeeklyBarChart(
    values: List<Int>,
    goalMinutes: Int,
    barColor: Color,
    labels: List<String>
) {
    val maxVal = maxOf(values.maxOrNull() ?: 60, goalMinutes, 60).toFloat()
    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val w = size.width
            val h = size.height
            val slotW = w / 7f
            val barW = slotW * 0.48f

            // Dashed daily goal line
            val goalY = h - (goalMinutes.toFloat() / maxVal) * (h - 14f)
            drawLine(
                color = Color.White.copy(alpha = 0.28f),
                start = Offset(0f, goalY),
                end = Offset(w, goalY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )

            values.forEachIndexed { idx, mins ->
                val barH = ((mins.toFloat() / maxVal) * (h - 14f)).coerceAtLeast(6f)
                val x = idx * slotW + (slotW - barW) / 2f
                drawRoundRect(
                    color = if (mins > 0) barColor else ReClaimColors.UsageTrack,
                    topLeft = Offset(x, h - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            labels.forEachIndexed { idx, lbl ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(lbl, color = ReClaimColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    Text(formatMinutes(values.getOrElse(idx) { 0 }), color = ReClaimColors.Text, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun CompareBarRow(label: String, minutes: Int, maxTotal: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = ReClaimColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(formatMinutes(minutes), color = ReClaimColors.TextMuted, fontSize = 12.sp)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(ReClaimRadius.Pill))
                .background(ReClaimColors.UsageTrack)
        ) {
            val frac = (minutes / maxTotal).coerceIn(0.03f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(8.dp)
                    .clip(RoundedCornerShape(ReClaimRadius.Pill))
                    .background(color)
            )
        }
    }
}

private fun computeWeeklySeries(history: Map<String, Int>, todayFallback: Int): Pair<List<Int>, Int> {
    val cal = Calendar.getInstance()
    val thisWeek = mutableListOf<Int>()
    for (offset in 6 downTo 0) {
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, -offset)
        val key = "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
        val value = if (offset == 0) maxOf(history[key] ?: 0, todayFallback) else (history[key] ?: 0)
        thisWeek.add(value)
    }
    var lastWeekTotal = 0
    for (offset in 13 downTo 7) {
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, -offset)
        val key = "%04d-%02d-%02d".format(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
        lastWeekTotal += history[key] ?: 0
    }
    return thisWeek to lastWeekTotal
}

private fun parseFriendReportCode(raw: String): FriendWeeklyReport? {
    val jsonText = raw.removePrefix("RECLAIM_REPORT:").trim()
    return runCatching {
        val o = JSONObject(jsonText)
        val arr = o.getJSONArray("d")
        val days = (0 until 7).map { i -> if (i < arr.length()) arr.optInt(i, 0) else 0 }
        FriendWeeklyReport(
            id = UUID.randomUUID().toString(),
            name = o.optString("n", "Friend").ifBlank { "Friend" },
            dailyMinutes = days,
            streakDays = o.optInt("s", 1),
            topTag = o.optString("t", "Study"),
            trendPercent = o.optInt("p", 0)
        )
    }.getOrNull()
}
