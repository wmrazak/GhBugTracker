package com.example.ghbugtracker.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "issues")
data class Issue(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    val title: String,
    val description: String,
    val priority: String = "Medium",
    val status: String = "Open",

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),

    val pendingSync: Boolean = true,
    val isDeleted: Boolean = false,
    val revision: Long = 1
)