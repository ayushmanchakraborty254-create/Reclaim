package app.reclaim.focus

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reclaim.focus.data.MascotMood
import app.reclaim.focus.theme.ReClaimColors
import app.reclaim.focus.theme.ReClaimTheme
import app.reclaim.focus.ui.components.PillButton
import app.reclaim.focus.ui.components.ReClaimMascotSlot

class BlockerOverlayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val title = intent.getStringExtra(EXTRA_TITLE) ?: "App Paused"
        val reason = intent.getStringExtra(EXTRA_REASON) ?: "Stay focused — you got this!"

        setContent {
            ReClaimTheme {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(ReClaimColors.BgAmbientTop, ReClaimColors.Bg, ReClaimColors.Bg)
                            )
                        )
                        .padding(horizontal = 28.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ReClaimMascotSlot(mood = MascotMood.FOCUS, sizeDp = 92.dp)
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = title,
                        color = ReClaimColors.Accent,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = reason,
                        color = ReClaimColors.TextMuted,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(36.dp))
                    PillButton(
                        text = "Back to ReClaim",
                        onClick = {
                            startActivity(Intent(this@BlockerOverlayActivity, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            })
                            finish()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_PKG = "extra_pkg"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_REASON = "extra_reason"
    }
}
