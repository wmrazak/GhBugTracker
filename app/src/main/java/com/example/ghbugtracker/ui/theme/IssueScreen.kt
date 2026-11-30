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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ghbugtracker.data.local.Issue
import com.example.ghbugtracker.data.repository.IssueRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DarkBlue = Color(0xFF132C4E)
private val SuccessGreen = Color(0xFF27864B)
private val PendingOrange = Color(0xFFB7791F)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IssueScreen(
    repository: IssueRepository,
    formViewModel: IssueViewModel = viewModel()
) {

    val issues by repository.allIssues.collectAsState(
        initial = emptyList()
    )

    val scope = rememberCoroutineScope()

    var showForm by formViewModel.showForm
    var editingId by formViewModel.editingId
    var title by formViewModel.title
    var description by formViewModel.description
    var priority by formViewModel.priority
    var status by formViewModel.status

    var errorMessage by rememberSaveable {
        mutableStateOf("")
    }

    var deleteId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    var isSaving by remember {
        mutableStateOf(false)
    }

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    Scaffold(

        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },

        topBar = {

            TopAppBar(

                title = {

                    Column {

                        Text(
                            text = "GhBug Tracker",
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "Tamale Development Team",
                            fontSize = 12.sp
                        )
                    }
                },

                colors = TopAppBarDefaults
                    .topAppBarColors(
                        containerColor = DarkBlue,
                        titleContentColor = Color.White
                    )
            )
        },

        floatingActionButton = {

            ExtendedFloatingActionButton(

                onClick = {

                    formViewModel.clearDraft()

                    errorMessage = ""
                    editingId = null
                    title = ""
                    description = ""
                    priority = "Medium"
                    status = "Open"
                    showForm = true

                    formViewModel.saveDraft()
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
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)

        ) {

            Text(
                text = "Issue Dashboard",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = DarkBlue
            )

            Text(
                text = "Offline-first storage enabled",
                color = Color.Gray,
                fontSize = 13.sp
            )

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            Row(

                modifier = Modifier.fillMaxWidth(),

                verticalAlignment =
                    Alignment.CenterVertically,

                horizontalArrangement =
                    Arrangement.SpaceBetween

            ) {

                Text(

                    text = "Pending: ${
                        issues.count { it.pendingSync }
                    }",

                    fontSize = 13.sp,

                    color = if (
                        issues.any { it.pendingSync }
                    )
                        PendingOrange
                    else
                        SuccessGreen
                )

                OutlinedButton(

                    onClick = {

                        repository.requestSync()

                        scope.launch {

                            snackbarHostState
                                .showSnackbar(
                                    "Synchronization requested"
                                )
                        }
                    }

                ) {

                    Text("Sync Now")
                }
            }

            Spacer(
                modifier = Modifier.height(12.dp)
            )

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

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            Text(
                text = "Reported Issues",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(
                modifier = Modifier.height(8.dp)
            )

            if (issues.isEmpty()) {

                Text(
                    text = "No issues reported yet.",
                    color = Color.Gray
                )

            } else {

                LazyColumn(

                    modifier = Modifier.weight(1f),

                    verticalArrangement =
                        Arrangement.spacedBy(10.dp),

                    contentPadding =
                        PaddingValues(bottom = 80.dp)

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
                                description =
                                    issue.description

                                priority = issue.priority
                                status = issue.status

                                errorMessage = ""
                                showForm = true

                                formViewModel.saveDraft()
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

    // CREATE AND EDIT ISSUE DIALOG

    if (showForm) {

        AlertDialog(

            onDismissRequest = {

                // Preserve unfinished drafts.
                // The user must save or cancel explicitly.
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

                    modifier = Modifier
                        .verticalScroll(
                            rememberScrollState()
                        ),

                    verticalArrangement =
                        Arrangement.spacedBy(10.dp)

                ) {

                    Text(

                        text =
                            "Your draft is saved automatically.",

                        fontSize = 12.sp,

                        color = SuccessGreen
                    )

                    OutlinedTextField(

                        value = title,

                        onValueChange = {

                            title = it

                            formViewModel.saveDraft()
                        },

                        label = {
                            Text("Issue Title")
                        },

                        modifier =
                            Modifier.fillMaxWidth(),

                        singleLine = true,

                        enabled = !isSaving
                    )

                    OutlinedTextField(

                        value = description,

                        onValueChange = {

                            description = it

                            formViewModel.saveDraft()
                        },

                        label = {
                            Text("Description")
                        },

                        modifier =
                            Modifier.fillMaxWidth(),

                        minLines = 3,

                        enabled = !isSaving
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

                        enabled = !isSaving,

                        onSelected = {

                            priority = it

                            formViewModel.saveDraft()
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

                        enabled = !isSaving,

                        onSelected = {

                            status = it

                            formViewModel.saveDraft()
                        }
                    )

                    if (errorMessage.isNotBlank()) {

                        Text(

                            text = errorMessage,

                            color = MaterialTheme
                                .colorScheme.error,

                            fontSize = 13.sp
                        )
                    }
                }
            },

            confirmButton = {

                TextButton(

                    enabled = !isSaving,

                    onClick = {

                        if (title.isBlank()) {

                            errorMessage =
                                "Issue title is required."

                        } else if (description.isBlank()) {

                            errorMessage =
                                "Issue description is required."

                        } else {

                            isSaving = true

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

                                        val existing =
                                            repository.getIssue(id)

                                        if (existing == null ||
                                            existing.isDeleted
                                        ) {

                                            errorMessage =
                                                "Issue no longer exists."

                                            return@launch
                                        }

                                        repository.updateIssue(

                                            existing,

                                            title,

                                            description,

                                            priority,

                                            status
                                        )
                                    }

                                    formViewModel.clearDraft()

                                    errorMessage = ""

                                    snackbarHostState
                                        .showSnackbar(
                                            "Issue saved successfully"
                                        )

                                } catch (
                                    e: CancellationException
                                ) {

                                    throw e

                                } catch (e: Exception) {

                                    errorMessage =
                                        "Unable to save issue."

                                } finally {

                                    isSaving = false
                                }
                            }
                        }
                    }

                ) {

                    Text(

                        if (isSaving)
                            "Saving..."
                        else
                            "Save Issue"
                    )
                }
            },

            dismissButton = {

                TextButton(

                    enabled = !isSaving,

                    onClick = {

                        formViewModel.clearDraft()

                        errorMessage = ""
                    }

                ) {

                    Text("Cancel")
                }
            }
        )
    }

    // DELETE CONFIRMATION DIALOG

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

                        deleteId = null

                        scope.launch {

                            try {

                                if (id != null) {

                                    repository.getIssue(id)
                                        ?.let { issue ->

                                            repository.deleteIssue(
                                                issue
                                            )

                                            snackbarHostState
                                                .showSnackbar(
                                                    "Issue deleted successfully"
                                                )
                                        }
                                }

                            } catch (
                                e: CancellationException
                            ) {

                                throw e

                            } catch (e: Exception) {

                                snackbarHostState
                                    .showSnackbar(
                                        "Unable to delete issue"
                                    )
                            }
                        }
                    }

                ) {

                    Text(

                        text = "Delete",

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


// DASHBOARD SUMMARY CARD

@Composable
private fun SummaryCard(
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

                fontSize = 26.sp,

                fontWeight = FontWeight.Bold,

                color = DarkBlue
            )

            Text(

                text = label,

                color = DarkBlue,

                fontSize = 13.sp
            )
        }
    }
}


// INDIVIDUAL ISSUE CARD

@Composable
private fun IssueCard(
    issue: Issue,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {

    val date = SimpleDateFormat(

        "dd MMM yyyy",

        Locale.getDefault()

    ).format(Date(issue.createdAt))

    OutlinedCard(

        modifier = Modifier.fillMaxWidth()

    ) {

        Column(

            modifier = Modifier.padding(14.dp),

            verticalArrangement =
                Arrangement.spacedBy(5.dp)

        ) {

            Text(

                text = issue.title,

                fontSize = 17.sp,

                fontWeight = FontWeight.Bold
            )

            Text(

                text = issue.description,

                fontSize = 14.sp
            )

            Text(

                text = "Priority: ${issue.priority}",

                fontSize = 13.sp
            )

            Text(

                text = "Status: ${issue.status}",

                fontSize = 13.sp
            )

            Text(

                text = "Reported: $date",

                fontSize = 12.sp,

                color = Color.Gray
            )

            Text(

                text = if (issue.pendingSync)
                    "Pending synchronization"
                else
                    "Synchronized",

                color = if (issue.pendingSync)
                    PendingOrange
                else
                    SuccessGreen,

                fontSize = 12.sp,

                fontWeight = FontWeight.Medium
            )

            Row(

                modifier = Modifier.fillMaxWidth(),

                horizontalArrangement =
                    Arrangement.End

            ) {

                TextButton(

                    onClick = onEdit

                ) {

                    Text("Edit")
                }

                TextButton(

                    onClick = onDelete

                ) {

                    Text(

                        text = "Delete",

                        color = Color.Red
                    )
                }
            }
        }
    }
}


// PRIORITY AND STATUS DROPDOWN

@Composable
private fun SelectionField(
    label: String,
    selected: String,
    options: List<String>,
    enabled: Boolean = true,
    onSelected: (String) -> Unit
) {

    var expanded by remember {

        mutableStateOf(false)
    }

    Column {

        Text(

            text = label,

            fontSize = 13.sp
        )

        Box {

            OutlinedButton(

                onClick = {

                    expanded = true
                },

                modifier = Modifier.fillMaxWidth(),

                enabled = enabled

            ) {

                Text(selected)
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