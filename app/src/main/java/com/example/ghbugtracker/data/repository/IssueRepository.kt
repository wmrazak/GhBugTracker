package com.example.ghbugtracker.data.repository

import com.example.ghbugtracker.data.local.Issue
import com.example.ghbugtracker.data.local.IssueDao

class IssueRepository(private val issueDao: IssueDao) {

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
        val currentIssue = issueDao.getIssue(issue.id) ?: return

        val updatedIssue = currentIssue.copy(
            title = title.trim(),
            description = description.trim(),
            priority = priority,
            status = status,
            updatedAt = System.currentTimeMillis(),
            pendingSync = true,
            revision = currentIssue.revision + 1
        )

        issueDao.update(updatedIssue)
    }

    suspend fun deleteIssue(issue: Issue) {
        issueDao.deleteIssue(
            issue.id,
            System.currentTimeMillis()
        )
    }
}