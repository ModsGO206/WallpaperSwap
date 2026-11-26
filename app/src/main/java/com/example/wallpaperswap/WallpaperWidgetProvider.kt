package com.example.wallpaperswap

import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.Toast
import org.json.JSONArray

class WallpaperWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SWAP) {
            swapWallpaper(context)
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(
                ComponentName(context, WallpaperWidgetProvider::class.java)
            )
            ids.forEach { id -> updateWidget(context, appWidgetManager, id) }
        }
    }

    private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.widget_layout)
        val intent = Intent(context, WallpaperWidgetProvider::class.java).apply {
            action = ACTION_SWAP
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widgetSwapButton, pendingIntent)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun swapWallpaper(context: Context) {
        val prefs = context.getSharedPreferences(MainActivity.PREFS_NAME, Context.MODE_PRIVATE)
        val urisJson = prefs.getString(MainActivity.KEY_URIS, null)
        if (urisJson == null) {
            Toast.makeText(context, "Open the app and pick photos first", Toast.LENGTH_SHORT).show()
            return
        }
        val arr = JSONArray(urisJson)
        if (arr.length() == 0) return

        var index = prefs.getInt(MainActivity.KEY_INDEX, 0)
        index = (index + 1) % arr.length()

        val uri = Uri.parse(arr.getString(index))
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                WallpaperManager.getInstance(context).setStream(stream)
            }
            prefs.edit().putInt(MainActivity.KEY_INDEX, index).apply()
        } catch (e: Exception) {
            Toast.makeText(context, "Couldn't set wallpaper: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        const val ACTION_SWAP = "com.example.wallpaperswap.ACTION_SWAP"
    }
}
