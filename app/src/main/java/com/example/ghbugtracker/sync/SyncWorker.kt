package com.example.ghbugtracker.sync

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.ghbugtracker.data.local.IssueDatabase
import com.example.ghbugtracker.data.remote.RetrofitClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException

class SyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private val syncMutex = Mutex()
    }

    override suspend fun doWork(): Result {

        return syncMutex.withLock {

            try {

                val database = IssueDatabase.getDatabase(
                    applicationContext
                )

                val dao = database.issueDao()
                val api = RetrofitClient.api

                Log.i(
                    "GhBugSync",
                    "Synchronization started. Attempt: ${
                        runAttemptCount + 1
                    }"
                )

                val pendingIssues =
                    dao.getPendingIssues()

                var permanentError = false

                // Upload locally created, updated
                // and deleted issues.

                for (issue in pendingIssues) {

                    try {

                        if (issue.isDeleted) {

                            val response =
                                api.deleteIssue(issue.id)

                            if (!response.isSuccessful &&
                                response.code() != 404
                            ) {
                                throw HttpException(response)
                            }

                        } else {

                            val exists = try {

                                api.getIssue(issue.id)
                                true

                            } catch (e: HttpException) {

                                if (e.code() == 404) {
                                    false
                                } else {
                                    throw e
                                }
                            }

                            if (exists) {

                                api.updateIssue(
                                    issue.id,
                                    issue
                                )

                            } else {

                                api.createIssue(issue)
                            }
                        }

                        dao.markSynced(
                            issue.id,
                            issue.revision
                        )

                        Log.i(
                            "GhBugSync",
                            "Uploaded: ${issue.title}"
                        )

                    } catch (e: HttpException) {

                        if (e.code() in 400..499 &&
                            e.code() != 408 &&
                            e.code() != 429
                        ) {

                            permanentError = true

                            Log.e(
                                "GhBugSync",
                                "Issue rejected: ${
                                    issue.title
                                }, HTTP ${e.code()}"
                            )

                        } else {

                            throw e
                        }
                    }
                }

                // Download remote issue records.

                val remoteIssues = api.getIssues()

                database.withTransaction {

                    for (remoteIssue in remoteIssues) {

                        val localIssue =
                            dao.getIssue(remoteIssue.id)

                        // Do not overwrite changes
                        // that are still pending locally.

                        if (localIssue == null ||
                            !localIssue.pendingSync
                        ) {

                            dao.insert(
                                remoteIssue.copy(
                                    pendingSync = false
                                )
                            )
                        }
                    }
                }

                if (permanentError) {

                    Result.failure(
                        workDataOf(
                            "error" to
                                    "Some issues require correction"
                        )
                    )

                } else {

                    Log.i(
                        "GhBugSync",
                        "Synchronization successful"
                    )

                    Result.success()
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: IOException) {

                Log.e(
                    "GhBugSync",
                    "Connection failed. Retry scheduled.",
                    e
                )

                Result.retry()

            } catch (e: HttpException) {

                if (e.code() >= 500 ||
                    e.code() == 408 ||
                    e.code() == 429
                ) {

                    Log.e(
                        "GhBugSync",
                        "Server unavailable. Retry scheduled."
                    )

                    Result.retry()

                } else {

                    Log.e(
                        "GhBugSync",
                        "HTTP error: ${e.code()}"
                    )

                    Result.failure(
                        workDataOf(
                            "error" to "HTTP ${e.code()}"
                        )
                    )
                }

            } catch (e: Exception) {

                Log.e(
                    "GhBugSync",
                    "Synchronization error",
                    e
                )

                Result.failure(
                    workDataOf(
                        "error" to
                                (e.message ?: "Unknown error")
                    )
                )
            }
        }
    }
}