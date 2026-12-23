package app.reclaim.focus.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import app.reclaim.focus.R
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reclaim.focus.data.MascotMood
import app.reclaim.focus.data.NavTab
import app.reclaim.focus.data.UsageSummary
import app.reclaim.focus.theme.ReClaimColors
import app.reclaim.focus.theme.ReClaimRadius
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean placeholder slot for the custom ReClaim mascot we will design next.
 * Swap the body of this composable later with zero changes to screen layouts.
 */
/**
 * True floating transparent 3D sprout mascot (no circle frame, no cream box, no angry face!).
 * Soft breathing squash-and-stretch + gentle sway + bouncy tap-to-pop!
 */
@Composable
fun ReClaimMascotSlot(
    mood: MascotMood = MascotMood.IDLE,
    sizeDp: Dp = 76.dp,
    modifier: Modifier = Modifier,
    useSleepy: Boolean = false
) {
    val resId = when {
        useSleepy -> R.drawable.mascot_sleepy
        mood == MascotMood.IDLE -> R.drawable.mascot_hero
        mood == MascotMood.FOCUS -> R.drawable.mascot_calm
        mood == MascotMood.CHEER -> R.drawable.mascot_happy
        else -> R.drawable.mascot_calm
    }

    val infinite = rememberInfiniteTransition(label = "mascot_life")
    val swayPeriod = if (mood == MascotMood.CHEER) 850 else 2100
    val sway by infinite.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(swayPeriod, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sway"
    )
    val bob by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (useSleepy) -2f else -7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val breathe by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    var popped by remember { mutableStateOf(false) }
    LaunchedEffect(popped) {
        if (popped) {
            delay(220L)
            popped = false
        }
    }
    val popScale by animateFloatAsState(
        targetValue = if (popped) 1.20f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pop"
    )

    Box(
        modifier = modifier
            .size(sizeDp)
            .graphicsLayer {
                translationY = bob
                rotationZ = sway
                scaleX = popScale * breathe
                scaleY = popScale * (2f - breathe) * 0.99f + 0.01f
            }
            .clickable { popped = true },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = resId),
            contentDescription = "ReClaim sprout mascot (${mood.name.lowercase()})",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Official-style multi-color Google "G" pill button (clean vector, zero external images).
 */
@Composable
fun GoogleSignInButton(
    text: String = "Continue with Google",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(ReClaimRadius.Pill))
            .background(Color.White)
            .border(1.dp, Color(0xFFDADCE0), RoundedCornerShape(ReClaimRadius.Pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(22.dp)) {
            val stroke = size.width * 0.21f
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)
            // Red top arc
            drawArc(Color(0xFFEA4335), startAngle = -140f, sweepAngle = 95f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            // Yellow left arc
            drawArc(Color(0xFFFBBC05), startAngle = 140f, sweepAngle = 82f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            // Green bottom arc
            drawArc(Color(0xFF34A853), startAngle = 45f, sweepAngle = 95f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            // Blue right arc
            drawArc(Color(0xFF4285F4), startAngle = -45f, sweepAngle = 92f, useCenter = false, topLeft = topLeft, size = arcSize, style = Stroke(stroke))
            // Blue horizontal crossbar
            drawRect(
                color = Color(0xFF4285F4),
                topLeft = Offset(size.width * 0.5f, size.height * 0.41f),
                size = Size(size.width * 0.48f, size.height * 0.19f)
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            color = Color(0xFF1F1F1F),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Playful Regain-style mascot + speech bubble buddy card.
 * Tap anywhere on the buddy to cycle friendly encouragement lines!
 */
@Composable
fun MascotBuddyBanner(
    mood: MascotMood,
    messages: List<String>,
    useSleepy: Boolean = false,
    modifier: Modifier = Modifier
) {
    var msgIdx by remember(messages) { mutableIntStateOf(0) }
    val currentMsg = messages.getOrElse(msgIdx % messages.size.coerceAtLeast(1)) { "Let's focus together!" }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { msgIdx = (msgIdx + 1) % messages.size.coerceAtLeast(1) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ReClaimMascotSlot(mood = mood, sizeDp = 64.dp, useSleepy = useSleepy)
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp))
                .background(ReClaimColors.Surface)
                .border(
                    1.dp,
                    ReClaimColors.Accent.copy(alpha = 0.32f),
                    RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = currentMsg,
                color = ReClaimColors.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 54.dp,
    isPrimary: Boolean = true,
    enabled: Boolean = true
) {
    val bg = when {
        !enabled -> ReClaimColors.SurfaceElevated
        isPrimary -> ReClaimColors.CtaBg
        else -> ReClaimColors.Surface
    }
    val fg = when {
        !enabled -> ReClaimColors.TextMuted
        isPrimary -> ReClaimColors.CtaText
        else -> ReClaimColors.Text
    }
    val borderMod = if (!isPrimary) {
        Modifier.border(1.dp, ReClaimColors.Border, RoundedCornerShape(ReClaimRadius.Pill))
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(ReClaimRadius.Pill))
            .background(bg)
            .then(borderMod)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun ProBadge(text: String = "PRO") {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(ReClaimRadius.Pill))
            .background(ReClaimColors.ProBg)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = ReClaimColors.ProText,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ReClaimRadius.Md))
            .background(ReClaimColors.Surface)
            .border(1.dp, ReClaimColors.Border, RoundedCornerShape(ReClaimRadius.Md))
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun DashedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ReClaimRadius.Md))
            .background(ReClaimColors.Bg)
            .drawBehind {
                drawRoundRect(
                    color = ReClaimColors.BorderDashed,
                    cornerRadius = CornerRadius(ReClaimRadius.Md.toPx()),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
            }
            .then(clickMod)
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
fun ReClaimToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = ReClaimColors.OnAccent,
            checkedTrackColor = ReClaimColors.Accent,
            uncheckedThumbColor = ReClaimColors.TextMuted,
            uncheckedTrackColor = ReClaimColors.SurfaceElevated,
            uncheckedBorderColor = ReClaimColors.BorderInput
        )
    )
}

@Composable
fun FocusProgressRing(
    focusedMinutes: Int,
    goalHours: Int,
    centerLabel: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 216.dp,
    progressOverride: Float? = null
) {
    val targetMinutes = (goalHours * 60).coerceAtLeast(1)
    val rawProgress = progressOverride ?: (focusedMinutes.toFloat() / targetMinutes.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 500),
        label = "focus_ring"
    )

    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 24.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Background track
            drawArc(
                color = ReClaimColors.UsageTrack,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Progress arc
            if (animatedProgress > 0.005f) {
                drawArc(
                    color = ReClaimColors.Accent,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }

            // Knob indicator at progress tip (starts at 12 o'clock)
            val angleRad = Math.toRadians((-90f + animatedProgress * 360f).toDouble())
            val radius = (size.width - stroke) / 2f
            val cx = size.width / 2f + (radius * cos(angleRad)).toFloat()
            val cy = size.height / 2f + (radius * sin(angleRad)).toFloat()
            drawCircle(
                color = ReClaimColors.Accent,
                radius = stroke * 0.56f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = ReClaimColors.OnAccent,
                radius = stroke * 0.22f,
                center = Offset(cx, cy)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerLabel,
                color = ReClaimColors.Text,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = ReClaimColors.TextMuted,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun SegmentedUsageBar(
    usage: UsageSummary,
    onClick: () -> Unit
) {
    SectionCard(
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (usage.hasPermission) formatMinutes(usage.totalMinutes) else "Enable access",
                        color = ReClaimColors.Text,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (usage.hasPermission) "Screen Time today" else "Tap to track real Screen Time",
                        color = ReClaimColors.TextMuted,
                        fontSize = 13.sp
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Open screen time settings",
                    tint = ReClaimColors.TextMuted
                )
            }
            Spacer(Modifier.height(12.dp))
            val denom = usage.totalMinutes.coerceAtLeast(180).toFloat()
            val prodFrac = if (usage.hasPermission) (usage.productiveMinutes / denom).coerceIn(0f, 1f) else 0.14f
            val distFrac = if (usage.hasPermission) (usage.distractingMinutes / denom).coerceIn(0f, 1f - prodFrac) else 0.42f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(ReClaimRadius.Pill))
                    .background(ReClaimColors.UsageTrack),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (prodFrac > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(prodFrac)
                            .height(8.dp)
                            .clip(RoundedCornerShape(ReClaimRadius.Pill))
                            .background(ReClaimColors.UsageProductive)
                    )
                }
                if (distFrac > 0.01f) {
                    Box(
                        modifier = Modifier
                            .weight(distFrac)
                            .height(8.dp)
                            .clip(RoundedCornerShape(ReClaimRadius.Pill))
                            .background(ReClaimColors.UsageDistracting)
                    )
                }
                val rem = (1f - prodFrac - distFrac).coerceAtLeast(0.01f)
                Spacer(modifier = Modifier.weight(rem))
            }
        }
    }
}

@Composable
fun StartTimerBar(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(ReClaimRadius.Pill))
            .background(ReClaimColors.CtaBg)
            .clickable(onClick = onClick)
            .padding(start = 24.dp, end = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = ReClaimColors.CtaText,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFA7F188), ReClaimColors.Accent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = label,
                tint = ReClaimColors.OnAccent,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun SplitFloatingNavBar(
    activeTab: NavTab,
    onSelect: (NavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left pill: Focus | Schedule | Groups
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .clip(RoundedCornerShape(ReClaimRadius.Pill))
                .background(ReClaimColors.SurfacePill)
                .border(1.dp, ReClaimColors.Border, RoundedCornerShape(ReClaimRadius.Pill))
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavPillItem(NavTab.FOCUS, Icons.Rounded.HourglassBottom, activeTab == NavTab.FOCUS, onSelect)
            NavPillItem(NavTab.SCHEDULE, Icons.Rounded.CalendarMonth, activeTab == NavTab.SCHEDULE, onSelect)
            NavPillItem(NavTab.GROUPS, Icons.Rounded.Groups, activeTab == NavTab.GROUPS, onSelect)
        }

        // Detached right pill: Blocks
        Box(
            modifier = Modifier
                .width(86.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(ReClaimRadius.Pill))
                .background(ReClaimColors.SurfacePill)
                .border(1.dp, ReClaimColors.Border, RoundedCornerShape(ReClaimRadius.Pill)),
            contentAlignment = Alignment.Center
        ) {
            NavPillItem(NavTab.BLOCKS, Icons.Rounded.Block, activeTab == NavTab.BLOCKS, onSelect)
        }
    }
}

@Composable
private fun NavPillItem(
    tab: NavTab,
    icon: ImageVector,
    selected: Boolean,
    onSelect: (NavTab) -> Unit
) {
    val tint = if (selected) ReClaimColors.Accent else ReClaimColors.Text
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(ReClaimRadius.Pill))
            .clickable { onSelect(tab) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tab.label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            color = if (selected) ReClaimColors.Accent else ReClaimColors.TextMuted,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

fun formatMinutes(minutes: Int): String {
    if (minutes <= 0) return "0m"
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

fun formatSeconds(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val mins = s / 60
    val secs = s % 60
    return "%02d:%02d".format(mins, secs)
}
