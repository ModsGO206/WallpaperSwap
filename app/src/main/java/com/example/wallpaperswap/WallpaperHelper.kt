package com.example.wallpaperswap

import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.time.LocalDate

object WallpaperHelper {
    const val PREFS = "wallpaper_swap_prefs"
    const val KEY_FOLDER = "cute_folder"
    const val KEY_STANDARD = "standard_uri"
    const val KEY_MODE = "mode"
    const val MODE_CUTE = "cute"
    const val MODE_STANDARD = "standard"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun mode(c: Context): String = prefs(c).getString(KEY_MODE, MODE_CUTE) ?: MODE_CUTE

    /** Flips Cute <-> Standard and applies it. Returns an error message, or null on success. */
    fun toggle(context: Context): String? {
        val old = mode(context)
        val new = if (old == MODE_CUTE) MODE_STANDARD else MODE_CUTE
        prefs(context).edit().putString(KEY_MODE, new).apply()
        val err = applyCurrent(context)
        if (err != null) prefs(context).edit().putString(KEY_MODE, old).apply()
        return err
    }

    /** Sets the system wallpaper for the current mode. Returns an error message, or null on success. */
    fun applyCurrent(context: Context): String? {
        val uri: Uri = if (mode(context) == MODE_STANDARD) {
            val s = prefs(context).getString(KEY_STANDARD, null)
                ?: return "Pick a standard wallpaper in the app first"
            Uri.parse(s)
        } else {
            todaysCuteUri(context) ?: return "Pick your cute folder in the app first"
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use {
                WallpaperManager.getInstance(context).setStream(it, null, true, WallpaperManager.FLAG_SYSTEM)
            }
            null
        } catch (e: Exception) {
            "Couldn't set wallpaper: ${e.message}"
        }
    }

    /** One image per day, cycling through the folder in filename order. */
    private fun todaysCuteUri(context: Context): Uri? {
        val folder = prefs(context).getString(KEY_FOLDER, null) ?: return null
        val dir = DocumentFile.fromTreeUri(context, Uri.parse(folder)) ?: return null
        val images = dir.listFiles()
            .filter { it.isFile && it.type?.startsWith("image/") == true }
            .sortedBy { it.name }
        if (images.isEmpty()) return null
        val idx = (LocalDate.now().toEpochDay() % images.size).toInt()
        return images[idx].uri
    }

    fun refreshWidgets(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, WallpaperWidgetProvider::class.java))
        ids.forEach { WallpaperWidgetProvider.updateWidget(context, mgr, it) }
    }
}
