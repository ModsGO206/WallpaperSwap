package com.example.wallpaperswap

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences(WallpaperHelper.PREFS, MODE_PRIVATE) }

    private val pickFolder = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.edit()
                .putString(WallpaperHelper.KEY_FOLDER, uri.toString())
                .putString(WallpaperHelper.KEY_MODE, WallpaperHelper.MODE_CUTE)
                .apply()
            DailyWallpaperWorker.schedule(this)
            applyNow()
        }
    }

    private val pickStandard = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.edit().putString(WallpaperHelper.KEY_STANDARD, uri.toString()).apply()
            Toast.makeText(this, "Standard wallpaper saved", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.pickFolderButton).setOnClickListener {
            pickFolder.launch(null)
        }
        findViewById<Button>(R.id.pickStandardButton).setOnClickListener {
            pickStandard.launch(arrayOf("image/*"))
        }
        findViewById<Button>(R.id.addWidgetButton).setOnClickListener {
            requestPinWidget()
        }
    }

    private fun applyNow() {
        Thread {
            val err = WallpaperHelper.applyCurrent(this)
            WallpaperHelper.refreshWidgets(this)
            runOnUiThread {
                Toast.makeText(this, err ?: "Cute folder set. Today's wallpaper applied.", Toast.LENGTH_LONG).show()
            }
        }.start()
    }

    private fun requestPinWidget() {
        val mgr = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, WallpaperWidgetProvider::class.java)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(provider, null, null)
        } else {
            Toast.makeText(
                this,
                "Long-press your home screen, find Wallpaper Swap, and add the widget.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
