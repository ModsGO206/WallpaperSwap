package com.example.wallpaperswap

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class DailyWallpaperWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        if (WallpaperHelper.mode(applicationContext) == WallpaperHelper.MODE_CUTE) {
            WallpaperHelper.applyCurrent(applicationContext)
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            // First run shortly after midnight, then every 24h.
            val now = LocalDateTime.now()
            val next = now.toLocalDate().plusDays(1).atTime(0, 5)
            val delay = Duration.between(now, next).toMillis()
            val req = PeriodicWorkRequestBuilder<DailyWallpaperWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "daily_wallpaper", ExistingPeriodicWorkPolicy.KEEP, req
            )
        }
    }
}
