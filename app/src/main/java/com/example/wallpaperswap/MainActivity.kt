package com.example.wallpaperswap

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.result.contract.ActivityResultContracts
import org.json.JSONArray

class MainActivity : AppCompatActivity() {

    private val prefs by lazy { getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }

    private val pickImages = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            saveUris(uris)
            Toast.makeText(
                this,
                "${uris.size} photos saved. Now add the widget to your home screen.",
                Toast.LENGTH_LONG
            ).show()
            requestPinWidget()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.pickButton).setOnClickListener {
            pickImages.launch(arrayOf("image/*"))
        }

        findViewById<Button>(R.id.addWidgetButton).setOnClickListener {
            requestPinWidget()
        }
    }

    private fun saveUris(uris: List<Uri>) {
        val arr = JSONArray()
        uris.forEach { arr.put(it.toString()) }
        prefs.edit()
            .putString(KEY_URIS, arr.toString())
            .putInt(KEY_INDEX, 0)
            .apply()
    }

    private fun requestPinWidget() {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val myProvider = ComponentName(this, WallpaperWidgetProvider::class.java)
        if (appWidgetManager.isRequestPinAppWidgetSupported) {
            appWidgetManager.requestPinAppWidget(myProvider, null, null)
        } else {
            Toast.makeText(
                this,
                "Long-press your home screen, find Wallpaper Swap, and add the widget.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        const val PREFS_NAME = "wallpaper_swap_prefs"
        const val KEY_URIS = "uris"
        const val KEY_INDEX = "index"
    }
}
