package fr.atable.menus.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import fr.atable.menus.domain.SwitchTimes
import fr.atable.menus.domain.nextSwitch
import java.time.ZonedDateTime

/** A short delay after the change, so that the clock is surely past it when the widgets are redrawn. */
private const val MARGIN_MILLIS = 5_000L

/**
 * How late Android may deliver the alarm. A window, not an exact alarm: no special permission.
 * Ten minutes is the shortest window Android grants; a shorter one is silently raised to it.
 */
private const val WINDOW_MILLIS = 10 * 60_000L

/** When the widgets must next be redrawn, in milliseconds since the epoch. */
fun nextAlarmAt(now: ZonedDateTime, times: SwitchTimes): Long =
    nextSwitch(now, times).toInstant().toEpochMilli() + MARGIN_MILLIS

object SwitchAlarm {
    const val ACTION_SWITCH = "fr.atable.menus.action.MEAL_SWITCH"

    /** Plans the redraw for the next change of meal, replacing the one planned before. */
    fun schedule(context: Context, times: SwitchTimes, now: ZonedDateTime = ZonedDateTime.now()) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, SystemEventsReceiver::class.java).setAction(ACTION_SWITCH)
        val pending = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarms.setWindow(AlarmManager.RTC, nextAlarmAt(now, times), WINDOW_MILLIS, pending)
    }
}
