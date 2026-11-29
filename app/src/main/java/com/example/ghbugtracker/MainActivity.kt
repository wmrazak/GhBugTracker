package com.example.ghbugtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.example.ghbugtracker.data.local.IssueDatabase
import com.example.ghbugtracker.data.repository.IssueRepository
import com.example.ghbugtracker.ui.IssueScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val database = IssueDatabase.getDatabase(
            applicationContext
        )

        val repository = IssueRepository(
            database.issueDao()
        )

        setContent {

            MaterialTheme {

                IssueScreen(repository)

            }
        }
    }
}