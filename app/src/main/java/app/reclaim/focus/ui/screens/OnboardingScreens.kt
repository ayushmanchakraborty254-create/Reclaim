package app.reclaim.focus.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reclaim.focus.data.MascotMood
import app.reclaim.focus.theme.ReClaimColors
import app.reclaim.focus.ui.components.PillButton
import app.reclaim.focus.ui.components.ReClaimMascotSlot

@Composable
fun IntroScreen(onGetStarted: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "radar")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ReClaimColors.BgAmbientTop, ReClaimColors.Bg, ReClaimColors.Bg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(16.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = ReClaimColors.Accent, fontWeight = FontWeight.Bold)) {
                    append("Reclaim your time")
                }
                append(" and\nfocus deeper every day")
            },
            color = ReClaimColors.Text,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        // Animated radar with placeholder mascot slot at center
        Box(
            modifier = Modifier.size(300.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(color = ReClaimColors.Surface, radius = r, center = center)
                listOf(0.32f, 0.56f, 0.8f, 1f).forEach { frac ->
                    drawCircle(
                        color = ReClaimColors.Border,
                        radius = r * frac,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                drawLine(ReClaimColors.Border.copy(alpha = 0.5f), Offset(0f, center.y), Offset(size.width, center.y))
                drawLine(ReClaimColors.Border.copy(alpha = 0.5f), Offset(center.x, 0f), Offset(center.x, size.height))

                drawArc(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.82f to Color.Transparent,
                        1f to ReClaimColors.Accent.copy(alpha = 0.35f),
                        center = center
                    ),
                    startAngle = sweep,
                    sweepAngle = 68f,
                    useCenter = true
                )
            }
            ReClaimMascotSlot(mood = MascotMood.FOCUS, sizeDp = 76.dp)
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PillButton(
                text = "Get Started",
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "ReClaim · Mascot coming soon",
                color = ReClaimColors.TextMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun GoalSetupScreen(
    goalHours: Int,
    onChangeGoal: (Int) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ReClaimColors.BgAmbientTop, ReClaimColors.Bg, ReClaimColors.Bg)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ReClaimMascotSlot(mood = MascotMood.ENCOURAGE, sizeDp = 72.dp)
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Set daily focus goal",
                color = ReClaimColors.Text,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(24.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ReClaimColors.SurfaceElevated)
                        .clickable { if (goalHours > 1) onChangeGoal(goalHours - 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease goal",
                        tint = if (goalHours > 1) ReClaimColors.Text else ReClaimColors.TextMuted
                    )
                }

                Text(
                    text = "${goalHours}h",
                    color = ReClaimColors.Text,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(ReClaimColors.SurfaceElevated)
                        .clickable { if (goalHours < 12) onChangeGoal(goalHours + 1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase goal",
                        tint = if (goalHours < 12) ReClaimColors.Text else ReClaimColors.TextMuted
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "You can adjust this anytime in Focus.",
                color = ReClaimColors.TextMuted,
                fontSize = 13.sp
            )
        }

        PillButton(
            text = "Save",
            onClick = onSave,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
