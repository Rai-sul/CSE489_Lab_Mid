package com.example.landmarks

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.delay
import retrofit2.HttpException
import java.io.IOException
import java.util.concurrent.TimeUnit

// ONE worker does both jobs:
//   1. sends visits that are still QUEUED (offline queue)
//   2. polls get_job_status for visits that are PENDING until they are DONE
// WorkManager only runs it when internet exists, retries with backoff, and survives app restarts.
class VisitWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as App
        try {
            var tries = 0
            while (true) {
                val open = app.dao.openVisits()
                if (open.isEmpty()) break                 // nothing left to do
                if (tries++ >= 10) return Result.retry()  // ~30 sec passed, try again later
                open.forEach { handle(app, it) }
                delay(3000)                               // wait a little before asking the server again
            }
            runCatching { app.repo.refreshLandmarks() }   // scores changed, so update the cache
            // a new visit may have been added while we were refreshing
            if (app.dao.openVisits().isNotEmpty()) return Result.retry()
            return Result.success()
        } catch (e: IOException) {
            return Result.retry()                         // no internet -> try again later
        } catch (e: HttpException) {
            return Result.retry()                         // server problem -> try again later
        }
    }

    private suspend fun handle(app: App, start: VisitEntity) {
        var visit = start
        try {
            // Step 1: not sent yet -> send it and get a job_id
            if (visit.jobId == null) {
                val job = app.repo.api.visitLandmark(
                    VisitBody(visit.landmarkId, visit.userLat, visit.userLon)
                )
                visit = visit.copy(jobId = job.jobId, status = "PENDING")
                app.dao.updateVisit(visit)
            }
            // Step 2: ask the server if the job is finished
            val jobId = visit.jobId ?: return
            val result = app.repo.api.getJobStatus(jobId)
            when (result.status) {
                "done" -> app.dao.updateVisit(visit.copy(status = "DONE", distance = result.distance))
                "failed" -> app.dao.updateVisit(visit.copy(status = "FAILED", note = result.error))
            }
        } catch (e: HttpException) {
            if (e.code() in 400..499) {
                // The server says our request is wrong -> retrying will not help
                app.dao.updateVisit(visit.copy(status = "FAILED", note = "Server error ${e.code()}"))
            } else {
                throw e
            }
        }
    }
}

fun scheduleVisitWork(context: Context) {
    val request = OneTimeWorkRequestBuilder<VisitWorker>()
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
        .build()
    WorkManager.getInstance(context).enqueueUniqueWork("visits", ExistingWorkPolicy.KEEP, request)
}
