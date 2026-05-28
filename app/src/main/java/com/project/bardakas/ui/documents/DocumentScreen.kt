package com.project.bardakas.ui.documents

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.project.bardakas.data.model.Document
import com.project.bardakas.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsScreen(
    partyId: String,
    navController: NavHostController,
    viewModel: DocumentsViewModel = viewModel(
        key = partyId,
        factory = DocumentsViewModelFactory(partyId)
    )
) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val currentUserId = viewModel.currentUserId
    var documentToDelete by remember { mutableStateOf<Document?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Documents") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        navController.navigate(Screen.Members.createRoute(partyId))
                    }) {
                        Icon(Icons.Default.Group, contentDescription = "Members")
                    }
                    IconButton(onClick = {
                        viewModel.setSortOrder(
                            if (sortOrder is DocumentsViewModel.SortOrder.ByDate)
                                DocumentsViewModel.SortOrder.ByName
                            else DocumentsViewModel.SortOrder.ByDate
                        )
                    }) {
                        Icon(
                            imageVector = if (sortOrder is DocumentsViewModel.SortOrder.ByDate)
                                Icons.AutoMirrored.Filled.List else Icons.Default.DateRange,
                            contentDescription = "Toggle sort"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End) {
                SmallFloatingActionButton(onClick = {
                    navController.navigate(Screen.PdfUpload.createRoute(partyId))
                }) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = "Upload PDF")
                }
                Spacer(Modifier.height(8.dp))
                FloatingActionButton(onClick = {
                    navController.navigate(Screen.NoteEditor.createRoute(partyId, "new"))
                }) {
                    Icon(Icons.Default.Add, contentDescription = "New Note")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (documents.isEmpty()) {
                Text(
                    "Empty",
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(documents, key = { it.id }) { doc ->
                        DocumentItem(
                            document = doc,
                            isOwner = doc.authorId == currentUserId,
                            onClick = {
                                if (doc.type == "pdf") {
                                    navController.navigate(Screen.PdfForm.createRoute(partyId, doc.id))
                                } else {
                                    navController.navigate(Screen.NoteEditor.createRoute(partyId, doc.id))
                                }
                            },
                            onDelete = { documentToDelete = doc },
                            onToggleVisibility = { viewModel.toggleVisibility(doc) }
                        )
                        HorizontalDivider()
                    }
                }
            }
            error?.let {
                Snackbar(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) { Text("Dismiss") }
                    }
                ) { Text(it) }
            }
        }
    }

    documentToDelete?.let { doc ->
        AlertDialog(
            onDismissRequest = { documentToDelete = null },
            title = { Text("Delete \"${doc.title}\"?") },
            text = { Text("This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteDocument(doc.id)
                    documentToDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { documentToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DocumentItem(
    document: Document,
    isOwner: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onToggleVisibility: () -> Unit
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = {
            Icon(
                imageVector = if (document.type == "pdf")
                    Icons.Default.PictureAsPdf else Icons.Default.Notes,
                contentDescription = null,
                tint = if (document.type == "pdf")
                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        },
        headlineContent = { Text(document.title, fontWeight = FontWeight.Medium) },
        supportingContent = {
            val typeLabel = if (document.type == "pdf") "PDF" else "Note"
            val visLabel = if (document.visibility == "party") "Party" else "Private"
            Text("$visLabel · $typeLabel")
        },
        trailingContent = {
            Row {
                if (isOwner) {
                    IconButton(onClick = onToggleVisibility) {
                        Icon(
                            imageVector = if (document.visibility == "private")
                                Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Toggle visibility"
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            }
        }
    )
}