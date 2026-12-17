package fr.atable.menus.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Redraws the widgets when the meal changes and when the phone restarts, the app is updated, or
 * the clock, the time zone or the language changes.
 */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED) return
        // Keeps the process alive until the widgets are drawn and the next alarm is planned.
        val pending = goAsync()
        WidgetUpdater.updateAll(context) { pending.finish() }
    }

    private companion object {
        val HANDLED = setOf(
            SwitchAlarm.ACTION_SWITCH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
        )
    }
}
