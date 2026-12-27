package io.github.robertflorin15.altius.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import io.github.robertflorin15.altius.MainActivity
import io.github.robertflorin15.altius.R
import io.github.robertflorin15.altius.altius
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The system asks for a redraw when a widget is added or resized, and every 30 minutes. */
abstract class AltiusWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = redraw(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        redraw(context)

    private fun redraw(context: Context) {
        val result = goAsync()
        context.altius.scope.launch {
            try {
                updateWidgets(context.applicationContext)
            } finally {
                result.finish()
            }
        }
    }
}

class HeatmapWidget : AltiusWidget()

class UsedTodayWidget : AltiusWidget()

class ClosedWidget : AltiusWidget()

private val providers = mapOf(
    WidgetKind.HEATMAP to HeatmapWidget::class.java,
    WidgetKind.USED_TODAY to UsedTodayWidget::class.java,
    WidgetKind.CLOSED to ClosedWidget::class.java,
)

private val drawing = Mutex()
private var requested: Job? = null

/** Redraws soon. Several calls close together draw once. */
@Synchronized
fun requestWidgetUpdate(context: Context) {
    val app = context.altius
    requested?.cancel()
    requested = app.scope.launch {
        // Android writes the usage log a moment after an app leaves the screen.
        delay(500)
        updateWidgets(app)
    }
}

private suspend fun updateWidgets(context: Context) = drawing.withLock {
    val manager = AppWidgetManager.getInstance(context)
    val placed = providers.flatMap { (kind, provider) ->
        manager.getAppWidgetIds(ComponentName(context, provider)).map { kind to it }
    }
    // Without widgets on the home screen there is nothing to read.
    if (placed.isEmpty()) return@withLock
    val data = loadWidgetData(context)
    placed.forEach { (kind, id) ->
        val views = sizes(manager.getAppWidgetOptions(id)).associateWith { render(context, kind, data, it) }
        manager.updateAppWidget(id, RemoteViews(views))
    }
}

/** The sizes the launcher may show the widget at (portrait, landscape), in dp. */
private fun sizes(options: Bundle): List<SizeF> =
    options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
        ?.takeIf { it.isNotEmpty() }
        ?: listOf(
            SizeF(
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 160).toFloat(),
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 160).toFloat(),
            ),
        )

private fun render(context: Context, kind: WidgetKind, data: WidgetData, size: SizeF): RemoteViews =
    RemoteViews(context.packageName, R.layout.widget).apply {
        setImageViewBitmap(R.id.widget_image, WidgetPainter(context, size.width, size.height).paint(kind, data))
        setContentDescription(R.id.widget_image, describe(context, kind, data))
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        setOnClickPendingIntent(android.R.id.background, open)
    }

private fun describe(context: Context, kind: WidgetKind, data: WidgetData): String = when (kind) {
    WidgetKind.HEATMAP -> context.getString(R.string.today_heatmap)
    WidgetKind.USED_TODAY -> data.usedMin?.let { context.getString(R.string.widget_used_spoken, it) }
        ?: context.getString(R.string.widget_no_access)
    WidgetKind.CLOSED -> context.getString(R.string.widget_closed_spoken, data.closed, data.opens)
}
