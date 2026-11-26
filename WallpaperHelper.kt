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
    const val KEY_OFFSET = "cute_offset"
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

    /** Jumps to a different random cute wallpaper (and switches to Cute mode). */
    fun next(context: Context): String? {
        val p = prefs(context)
        val oldMode = mode(context)
        val oldOffset = p.getInt(KEY_OFFSET, 0)
        val n = cuteImages(context).size
        val jump = if (n > 1) kotlin.random.Random.nextInt(1, n) else 1
        p.edit().putString(KEY_MODE, MODE_CUTE).putInt(KEY_OFFSET, oldOffset + jump).apply()
        val err = applyCurrent(context)
        if (err != null) {
            p.edit().putString(KEY_MODE, oldMode).putInt(KEY_OFFSET, oldOffset).apply()
        }
        return err
    }

    /** Sets the home screen wallpaper for the current mode. Returns an error message, or null on success. */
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

    private fun cuteImages(context: Context): List<DocumentFile> {
        val folder = prefs(context).getString(KEY_FOLDER, null) ?: return emptyList()
        val dir = DocumentFile.fromTreeUri(context, Uri.parse(folder)) ?: return emptyList()
        return dir.listFiles()
            .filter { it.isFile && it.type?.startsWith("image/") == true }
            .sortedBy { it.name }
    }

    /** One image per day, shifted by whatever "Next" jumps you've made. */
    private fun todaysCuteUri(context: Context): Uri? {
        val p = prefs(context)
        val images = cuteImages(context)
        if (images.isEmpty()) return null
        val offset = p.getInt(KEY_OFFSET, 0)
        val idx = Math.floorMod(LocalDate.now().toEpochDay() + offset, images.size.toLong()).toInt()
        return images[idx].uri
    }

    fun refreshWidgets(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, WallpaperWidgetProvider::class.java))
        ids.forEach { WallpaperWidgetProvider.updateWidget(context, mgr, it) }
    }
}
