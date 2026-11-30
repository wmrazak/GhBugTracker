package com.example.ghbugtracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ghbugtracker.data.local.Issue
import com.example.ghbugtracker.data.repository.IssueRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DarkBlue = Color(0xFF132C4E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueScreen(repository: IssueRepository) {

    val issues by repository.allIssues.collectAsState(
        initial = emptyList()
    )

    val scope = rememberCoroutineScope()

    var showForm by rememberSaveable {
        mutableStateOf(false)
    }

    var editingId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var title by rememberSaveable {
        mutableStateOf("")
    }

    var description by rememberSaveable {
        mutableStateOf("")
    }

    var priority by rememberSaveable {
        mutableStateOf("Medium")
    }

    var status by rememberSaveable {
        mutableStateOf("Open")
    }

    var errorMessage by rememberSaveable {
        mutableStateOf("")
    }

    var deleteId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "GhBug Tracker",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            "Tamale Development Team",
                            fontSize = 12.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBlue,
                    titleContentColor = Color.White
                )
            )
        },

        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingId = null
                    title = ""
                    description = ""
                    priority = "Medium"
                    status = "Open"
                    errorMessage = ""
                    showForm = true
                },
                containerColor = DarkBlue,
                contentColor = Color.White
            ) {
                Text("+ Create Issue")
            }
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {

            Text(
                text = "Issue Dashboard",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Offline-first storage enabled",
                color = Color.Gray,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = "Pending: ${
                        issues.count { it.pendingSync }
                    }",
                    fontSize = 13.sp,
                    color = Color(0xFFB7791F)
                )

                OutlinedButton(
                    onClick = {
                        repository.requestSync()
                    }
                ) {
                    Text("Sync Now")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                SummaryCard(
                    label = "Total Issues",
                    value = issues.size,
                    modifier = Modifier.weight(1f)
                )

                SummaryCard(
                    label = "Resolved",
                    value = issues.count {
                        it.status == "Resolved"
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Reported Issues",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (issues.isEmpty()) {

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No issues reported yet.")
                }

            } else {

                LazyColumn(
                    verticalArrangement =
                        Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(
                        bottom = 90.dp
                    )
                ) {

                    items(
                        items = issues,
                        key = { it.id }
                    ) { issue ->

                        IssueCard(
                            issue = issue,

                            onEdit = {
                                editingId = issue.id
                                title = issue.title
                                description = issue.description
                                priority = issue.priority
                                status = issue.status
                                errorMessage = ""
                                showForm = true
                            },

                            onDelete = {
                                deleteId = issue.id
                            }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {

        AlertDialog(
            onDismissRequest = {
                showForm = false
            },

            title = {
                Text(
                    if (editingId == null)
                        "Create Issue"
                    else
                        "Edit Issue"
                )
            },

            text = {

                Column(
                    modifier = Modifier.verticalScroll(
                        rememberScrollState()
                    ),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {

                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            errorMessage = ""
                        },
                        label = {
                            Text("Issue Title")
                        },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = description,
                        onValueChange = {
                            description = it
                        },
                        label = {
                            Text("Description")
                        },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    SelectionField(
                        label = "Priority",
                        selected = priority,
                        options = listOf(
                            "Low",
                            "Medium",
                            "High",
                            "Critical"
                        ),
                        onSelected = {
                            priority = it
                        }
                    )

                    SelectionField(
                        label = "Status",
                        selected = status,
                        options = listOf(
                            "Open",
                            "In Progress",
                            "Resolved"
                        ),
                        onSelected = {
                            status = it
                        }
                    )

                    if (errorMessage.isNotEmpty()) {
                        Text(
                            errorMessage,
                            color = Color.Red
                        )
                    }
                }
            },

            confirmButton = {

                Button(
                    onClick = {

                        if (title.isBlank()) {

                            errorMessage =
                                "Please enter an issue title."

                        } else {

                            scope.launch {

                                try {

                                    val id = editingId

                                    if (id == null) {

                                        repository.createIssue(
                                            title,
                                            description,
                                            priority,
                                            status
                                        )

                                    } else {

                                        val issue =
                                            repository.getIssue(id)

                                        if (issue != null) {

                                            repository.updateIssue(
                                                issue,
                                                title,
                                                description,
                                                priority,
                                                status
                                            )
                                        }
                                    }

                                    showForm = false

                                } catch (e: Exception) {

                                    errorMessage =
                                        "Unable to save issue."
                                }
                            }
                        }
                    }
                ) {
                    Text("Save Issue")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        showForm = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (deleteId != null) {

        AlertDialog(

            onDismissRequest = {
                deleteId = null
            },

            title = {
                Text("Delete Issue")
            },

            text = {
                Text(
                    "Are you sure you want to delete this issue?"
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {

                        val id = deleteId

                        scope.launch {

                            if (id != null) {

                                repository.getIssue(id)?.let {
                                    repository.deleteIssue(it)
                                }
                            }

                            deleteId = null
                        }
                    }
                ) {
                    Text(
                        "Delete",
                        color = Color.Red
                    )
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        deleteId = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SummaryCard(
    label: String,
    value: Int,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFE4EDF8)
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = value.toString(),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = DarkBlue
            )

            Text(
                text = label,
                color = DarkBlue
            )
        }
    }
}

@Composable
fun IssueCard(
    issue: Issue,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {

    val date = SimpleDateFormat(
        "dd MMM yyyy",
        Locale.getDefault()
    ).format(Date(issue.createdAt))

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Text(
                text = issue.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(issue.description)

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Priority: ${issue.priority}"
            )

            Text(
                text = "Status: ${issue.status}"
            )

            Text(
                text = "Created: $date",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Text(
                text = if (issue.pendingSync)
                    "Pending synchronization"
                else
                    "Synchronized",
                color = if (issue.pendingSync)
                    Color(0xFFB7791F)
                else
                    Color(0xFF27864B),
                fontSize = 12.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {

                TextButton(onClick = onEdit) {
                    Text("Edit")
                }

                TextButton(onClick = onDelete) {
                    Text(
                        "Delete",
                        color = Color.Red
                    )
                }
            }
        }
    }
}

@Composable
fun SelectionField(
    label: String,
    selected: String,
    options: List<String>,
    onSelected: (String) -> Unit
) {

    var expanded by remember {
        mutableStateOf(false)
    }

    Column {

        Text(
            text = label,
            fontWeight = FontWeight.Medium
        )

        Box {

            OutlinedButton(
                onClick = {
                    expanded = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("$selected ▼")
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                }
            ) {

                options.forEach { option ->

                    DropdownMenuItem(
                        text = {
                            Text(option)
                        },

                        onClick = {
                            onSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}