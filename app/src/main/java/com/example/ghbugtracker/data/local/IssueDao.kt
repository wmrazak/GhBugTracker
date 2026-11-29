package com.example.ghbugtracker.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface IssueDao {

    @Query("""
        SELECT * FROM issues
        WHERE isDeleted = 0
        ORDER BY createdAt DESC
    """)
    fun getAllIssues(): Flow<List<Issue>>

    @Query("SELECT * FROM issues WHERE id = :id")
    suspend fun getIssue(id: String): Issue?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(issue: Issue)

    @Update
    suspend fun update(issue: Issue)

    @Query("""
        UPDATE issues
        SET isDeleted = 1,
            pendingSync = 1,
            updatedAt = :time,
            revision = revision + 1
        WHERE id = :id
    """)
    suspend fun deleteIssue(id: String, time: Long)

    @Query("""
        SELECT * FROM issues
        WHERE pendingSync = 1
    """)
    suspend fun getPendingIssues(): List<Issue>

    @Query("""
        UPDATE issues
        SET pendingSync = 0
        WHERE id = :id AND revision = :revision
    """)
    suspend fun markSynced(id: String, revision: Long)
}