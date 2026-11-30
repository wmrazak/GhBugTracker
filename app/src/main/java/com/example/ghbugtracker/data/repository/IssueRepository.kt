package com.example.ghbugtracker.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.ghbugtracker.data.local.Issue
import com.example.ghbugtracker.data.local.IssueDatabase
import com.example.ghbugtracker.sync.SyncManager

class IssueRepository(
    private val database: IssueDatabase,
    context: Context
) {

    private val issueDao = database.issueDao()

    private val appContext =
        context.applicationContext

    val allIssues = issueDao.getAllIssues()

    suspend fun createIssue(
        title: String,
        description: String,
        priority: String,
        status: String
    ) {

        val issue = Issue(
            title = title.trim(),
            description = description.trim(),
            priority = priority,
            status = status
        )

        issueDao.insert(issue)

        requestSync()
    }

    suspend fun getIssue(id: String): Issue? {

        return issueDao.getIssue(id)
    }

    suspend fun updateIssue(
        issue: Issue,
        title: String,
        description: String,
        priority: String,
        status: String
    ) {

        database.withTransaction {

            val currentIssue =
                issueDao.getIssue(issue.id)

            if (currentIssue != null &&
                !currentIssue.isDeleted
            ) {

                val updatedIssue =
                    currentIssue.copy(
                        title = title.trim(),
                        description = description.trim(),
                        priority = priority,
                        status = status,
                        updatedAt =
                            System.currentTimeMillis(),
                        pendingSync = true,
                        revision =
                            currentIssue.revision + 1
                    )

                issueDao.update(updatedIssue)
            }
        }

        requestSync()
    }

    suspend fun deleteIssue(issue: Issue) {

        issueDao.deleteIssue(
            issue.id,
            System.currentTimeMillis()
        )

        requestSync()
    }

    fun requestSync() {

        SyncManager.syncNow(appContext)
    }

    fun startPeriodicSync() {

        SyncManager.schedulePeriodicSync(appContext)
    }
}