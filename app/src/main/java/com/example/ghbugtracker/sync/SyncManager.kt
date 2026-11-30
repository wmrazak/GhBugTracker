package com.example.ghbugtracker.sync

import android.content.Context
import android.util.Log
import androidx.work.*
import java.util.concurrent.TimeUnit

object SyncManager {

    private fun networkConstraints(): Constraints {

        return Constraints.Builder()
            .setRequiredNetworkType(
                NetworkType.CONNECTED
            )
            .build()
    }

    fun syncNow(context: Context) {

        Log.i(
            "GhBugSync",
            "Sync request received"
        )

        val request =
            OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(networkConstraints())
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30,
                    TimeUnit.SECONDS
                )
                .addTag("ghbug_sync")
                .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                "ghbug_immediate_sync",
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request
            )

        Log.i(
            "GhBugSync",
            "Synchronization task submitted"
        )
    }

    fun schedulePeriodicSync(context: Context) {

        val request =
            PeriodicWorkRequestBuilder<SyncWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(networkConstraints())
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30,
                    TimeUnit.SECONDS
                )
                .addTag("ghbug_sync")
                .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                "ghbug_periodic_sync",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }
}