package com.example.wallpaperswap

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews
import android.widget.Toast

class WallpaperWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        DailyWallpaperWorker.schedule(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action == ACTION_SWAP || action == ACTION_NEXT) {
            val pending = goAsync()
            Thread {
                val err = if (action == ACTION_NEXT) WallpaperHelper.next(context)
                else WallpaperHelper.toggle(context)
                if (err != null) {
                    Handler(Looper.getMainLooper()).post {
                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                    }
                }
                WallpaperHelper.refreshWidgets(context)
                pending.finish()
            }.start()
        }
    }

    companion object {
        const val ACTION_SWAP = "com.example.wallpaperswap.ACTION_SWAP"
        const val ACTION_NEXT = "com.example.wallpaperswap.ACTION_NEXT"

        private fun pi(context: Context, action: String, code: Int): PendingIntent {
            val intent = Intent(context, WallpaperWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            val label = if (WallpaperHelper.mode(context) == WallpaperHelper.MODE_CUTE)
                "🌸 Cute" else "🏠 Standard"
            views.setTextViewText(R.id.widgetSwapButton, label)
            views.setOnClickPendingIntent(R.id.widgetSwapButton, pi(context, ACTION_SWAP, 0))
            views.setOnClickPendingIntent(R.id.widgetNextButton, pi(context, ACTION_NEXT, 1))
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
