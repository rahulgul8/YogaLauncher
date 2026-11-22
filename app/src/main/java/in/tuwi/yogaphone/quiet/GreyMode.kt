package `in`.tuwi.yogaphone.quiet

import android.annotation.SuppressLint
import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import android.service.notification.ZenDeviceEffects
import androidx.annotation.RequiresApi
import `in`.tuwi.yogaphone.MainActivity

/**
 * Device-wide greyscale through Android Modes (Android 15+). Yoga owns one mode whose only effect is greyscale:
 * it lets every notification through. It needs Do Not Disturb access, which the person grants in Settings,
 * unlike the colour-correction route, which needs a permission granted from a computer.
 */
object GreyMode {
    private val CONDITION: Uri = Uri.parse("yoga://greyscale")
    private const val PREFS = "grey_mode"
    private const val RULE_ID = "rule_id"

    fun supported(): Boolean = Build.VERSION.SDK_INT >= 35

    fun hasAccess(context: Context): Boolean =
        context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

    fun available(context: Context): Boolean = supported() && hasAccess(context)

    /** Turns the mode on or off. Returns false when Modes can't be used here, so the caller can fall back. */
    fun set(context: Context, on: Boolean): Boolean {
        if (!available(context)) return false
        return runCatching { apply35(context, on); true }.getOrDefault(false)
    }

    @SuppressLint("NewApi")
    @RequiresApi(35)
    private fun apply35(context: Context, on: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stored = prefs.getString(RULE_ID, null)
        if (!on) {
            val id = stored?.takeIf { manager.getAutomaticZenRule(it) != null }
                ?: manager.automaticZenRules.entries.firstOrNull { it.value.name == NAME }?.key ?: return
            manager.setAutomaticZenRuleState(id, Condition(CONDITION, "Greyscale off", Condition.STATE_FALSE))
            return
        }
        // A fresh rule each time it turns on: re-activating an old rule doesn't always take on every phone
        // (seen in Tuwi Kids, which uses the same mode). Leftovers from a crash go too.
        (listOfNotNull(stored) + manager.automaticZenRules.filterValues { it.name == NAME }.keys).distinct()
            .forEach { runCatching { manager.removeAutomaticZenRule(it) } }
        run {
            val rule = AutomaticZenRule.Builder(NAME, CONDITION)
                .setType(AutomaticZenRule.TYPE_OTHER)
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
                .setDeviceEffects(ZenDeviceEffects.Builder().setShouldDisplayGrayscale(true).build())
                .setConfigurationActivity(ComponentName(context, MainActivity::class.java))
                .setTriggerDescription("Past your limit, during focus, or at bedtime")
                .setManualInvocationAllowed(false)
                .build()
            val id = manager.addAutomaticZenRule(rule) ?: error("Android refused the greyscale mode")
            prefs.edit().putString(RULE_ID, id).apply()
            manager.setAutomaticZenRuleState(id, Condition(CONDITION, "Greyscale on", Condition.STATE_TRUE))
        }
    }

    private const val NAME = "Yoga greyscale"
}
