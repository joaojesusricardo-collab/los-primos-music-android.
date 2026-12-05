package com.losprimos.music.access

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.losprimos.music.BuildConfig
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Revalidates the device token every 24 h; the outcome lands in [AccessRepository.state]. */
@HiltWorker
class AccessValidationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: AccessRepository,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (repository.hasToken()) repository.validateNow(BuildConfig.VERSION_NAME)
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "access_validation"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AccessValidationWorker>(24, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
