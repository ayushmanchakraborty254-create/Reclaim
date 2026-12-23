package app.reclaim.focus.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

enum class StreakIconVariant(val aliasClass: String, val label: String) {
    DEFAULT("app.reclaim.focus.StreakIconDefault", "Classic Hourglass"),
    HAPPY("app.reclaim.focus.StreakIconHappy", "Happy Sprout"),
    SLEEPY("app.reclaim.focus.StreakIconSleepy", "Sleepy Sprout")
}

/**
 * Dynamic streak launcher icon switcher (matches Regain's StreakIcon_* aliases!).
 */
object StreakIconSwitcher {
    fun apply(context: Context, active: StreakIconVariant) {
        val pm = context.packageManager
        StreakIconVariant.entries.forEach { variant ->
            val state = if (variant == active) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(context, variant.aliasClass),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
