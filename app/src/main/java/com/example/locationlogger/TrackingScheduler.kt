package com.example.locationlogger

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object TrackingScheduler {
    private const val UNIQUE_NAME = "location_tracking"

    /** 15 minutes is WorkManager's minimum periodic interval. */
    fun start(context: Context) {
        val request = PeriodicWorkRequestBuilder<LocationWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Immediate one-off save, handy for testing without waiting 15 minutes. */
    fun saveNow(context: Context) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<LocationWorker>().build())
    }
}