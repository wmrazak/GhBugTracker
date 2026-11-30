package com.example.ghbugtracker.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.compose.runtime.mutableStateOf

class IssueViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val preferences =
        application.getSharedPreferences(
            "ghbug_issue_draft",
            Context.MODE_PRIVATE
        )

    val showForm = mutableStateOf(
        savedStateHandle.get<Boolean>("showForm")
            ?: preferences.getBoolean("showForm", false)
    )

    val editingId = mutableStateOf<String?>(
        if (savedStateHandle.contains("editingId"))
            savedStateHandle.get<String>("editingId")
        else
            preferences.getString("editingId", null)
    )

    val title = mutableStateOf(
        savedStateHandle.get<String>("title")
            ?: preferences.getString("title", "")
            ?: ""
    )

    val description = mutableStateOf(
        savedStateHandle.get<String>("description")
            ?: preferences.getString("description", "")
            ?: ""
    )

    val priority = mutableStateOf(
        savedStateHandle.get<String>("priority")
            ?: preferences.getString("priority", "Medium")
            ?: "Medium"
    )

    val status = mutableStateOf(
        savedStateHandle.get<String>("status")
            ?: preferences.getString("status", "Open")
            ?: "Open"
    )

    fun saveDraft() {

        savedStateHandle["showForm"] = showForm.value
        savedStateHandle["editingId"] = editingId.value
        savedStateHandle["title"] = title.value
        savedStateHandle["description"] = description.value
        savedStateHandle["priority"] = priority.value
        savedStateHandle["status"] = status.value

        preferences.edit()
            .putBoolean("showForm", showForm.value)
            .putString("editingId", editingId.value)
            .putString("title", title.value)
            .putString("description", description.value)
            .putString("priority", priority.value)
            .putString("status", status.value)
            .apply()
    }

    fun clearDraft() {

        showForm.value = false
        editingId.value = null
        title.value = ""
        description.value = ""
        priority.value = "Medium"
        status.value = "Open"

        saveDraft()
    }
}