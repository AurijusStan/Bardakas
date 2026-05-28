package com.project.bardakas.ui.pdf

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.project.bardakas.data.model.PdfField
import com.project.bardakas.data.model.PdfGroup
import com.project.bardakas.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FieldRemapScreen(
    partyId: String,
    documentId: String,
    navController: NavHostController,
    viewModel: FieldRemapViewModel = viewModel(
        key = "$partyId-$documentId-remap",
        factory = FieldRemapViewModelFactory(partyId, documentId)
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val movingField by viewModel.movingField.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        if (state is FieldRemapViewModel.RemapState.Saved) {
            navController.navigate(Screen.PdfForm.createRoute(partyId, documentId)) {
                popUpTo(Screen.FieldRemap.createRoute(partyId, documentId)) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Organise Fields") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.addGroup() }) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = "Add group")
                    }
                    IconButton(
                        onClick = { viewModel.save() },
                        enabled = state !is FieldRemapViewModel.RemapState.Loading
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Save")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (groups.isEmpty()) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (movingField != null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        "Move field to:",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    groups.forEach { group ->
                                        TextButton(
                                            onClick = { viewModel.moveFieldToGroup(group.id) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text(group.name) }
                                    }
                                    TextButton(
                                        onClick = { viewModel.cancelMove() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Cancel",
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    groups.forEach { group ->
                        item {
                            RemapGroupCard(
                                group = group,
                                isMovingField = movingField != null,
                                onRenameGroup = { viewModel.renameGroup(group.id, it) },
                                onRenameField = { fieldId, label ->
                                    viewModel.renameField(group.id, fieldId, label)
                                },
                                onMoveField = { fieldId ->
                                    viewModel.startMovingField(group.id, fieldId)
                                },
                                onDeleteField = { fieldId ->
                                    viewModel.deleteField(group.id, fieldId)
                                }
                            )
                        }
                    }
                }
            }

            if (state is FieldRemapViewModel.RemapState.Error) {
                Snackbar(modifier = Modifier.align(Alignment.BottomCenter)) {
                    Text((state as FieldRemapViewModel.RemapState.Error).message)
                }
            }
        }
    }
}

@Composable
fun RemapGroupCard(
    group: PdfGroup,
    isMovingField: Boolean,
    onRenameGroup: (String) -> Unit,
    onRenameField: (String, String) -> Unit,
    onMoveField: (String) -> Unit,
    onDeleteField: (String) -> Unit
) {
    var editingGroupName by remember(group.id) { mutableStateOf(false) }
    var groupNameInput by remember(group.name) { mutableStateOf(group.name) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (editingGroupName) {
                    OutlinedTextField(
                        value = groupNameInput,
                        onValueChange = { groupNameInput = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    IconButton(onClick = {
                        onRenameGroup(groupNameInput)
                        editingGroupName = false
                    }) {
                        Icon(Icons.Default.Check, contentDescription = "Confirm")
                    }
                } else {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { editingGroupName = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Rename group")
                    }
                }
            }
            if (group.fields.isEmpty()) {
                Text(
                    "No fields",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                Spacer(Modifier.height(8.dp))
                group.fields.forEach { field ->
                    RemapFieldRow(
                        field = field,
                        isMovingField = isMovingField,
                        onRename = { onRenameField(field.id, it) },
                        onMove = { onMoveField(field.id) },
                        onDelete = { onDeleteField(field.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun RemapFieldRow(
    field: PdfField,
    isMovingField: Boolean,
    onRename: (String) -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit
) {
    var editing by remember(field.id) { mutableStateOf(false) }
    var labelInput by remember(field.label) { mutableStateOf(field.label) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        if (editing) {
            OutlinedTextField(
                value = labelInput,
                onValueChange = { labelInput = it },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            IconButton(onClick = {
                onRename(labelInput)
                editing = false
            }) {
                Icon(Icons.Default.Check, contentDescription = "Confirm")
            }
        } else {
            Column(modifier = Modifier.weight(1f)) {
                Text(field.label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    field.pdfFieldName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isMovingField) {
                IconButton(onClick = { editing = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Rename field")
                }
                IconButton(onClick = onMove) {
                    Icon(Icons.Default.DriveFileMove, contentDescription = "Move field")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Delete field",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
    HorizontalDivider()
}
