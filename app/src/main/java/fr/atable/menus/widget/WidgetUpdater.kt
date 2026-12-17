package fr.atable.menus.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import fr.atable.menus.ATableApp
import fr.atable.menus.domain.WidgetFormat
import fr.atable.menus.domain.currentMeal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime

object WidgetUpdater {
    /** Redraws every widget on the home screen, in the background. [onDone] runs when it is over. */
    fun updateAll(context: Context, onDone: () -> Unit = {}) {
        val app = context.applicationContext as ATableApp
        app.scope.launch {
            try {
                update(app)
            } finally {
                onDone()
            }
        }
    }

    private suspend fun update(app: ATableApp) {
        val manager = AppWidgetManager.getInstance(app) ?: return
        val placed = WidgetFormat.entries.associateWith { manager.getAppWidgetIds(ComponentName(app, it.provider)) }
        // No widget, no alarm: the chain starts again when one is placed.
        if (placed.values.all { it.isEmpty() }) return

        val times = app.settings.switchTimes.first()
        // Every redraw plans the next one, so the chain keeps itself going.
        SwitchAlarm.schedule(app, times)
        if (!app.repository.loaded.value) app.repository.load()
        val menu = app.repository.menu.value?.menu
        val now = LocalDateTime.now()
        val display = currentMeal(menu, now, times)
        val texts = ResourceWidgetTexts(app)
        for ((format, ids) in placed) {
            if (ids.isEmpty()) continue
            val style = app.settings.style(format).first()
            val content = widgetContent(display, menu, now.toLocalDate(), format, style, texts, app.photos::photoFor)
            manager.updateAppWidget(ids, renderWidget(app, format, content, style))
        }
    }

    private val WidgetFormat.provider: Class<out AppWidgetProvider>
        get() = when (this) {
            WidgetFormat.LARGE -> LargeWidgetProvider::class.java
            WidgetFormat.SMALL -> SmallWidgetProvider::class.java
        }
}

/** What both widgets do when Android asks them to redraw. */
abstract class MealWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle?) =
        refresh(context)

    private fun refresh(context: Context) {
        // Keeps the process alive until the widgets are drawn.
        val pending = goAsync()
        WidgetUpdater.updateAll(context) { pending.finish() }
    }
}
