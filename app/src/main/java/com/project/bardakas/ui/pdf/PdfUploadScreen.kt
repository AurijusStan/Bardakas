package com.project.bardakas.ui.pdf

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.project.bardakas.navigation.Screen
import android.content.Intent
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfUploadScreen(
    partyId: String,
    navController: NavHostController,
    viewModel: PdfUploadViewModel = viewModel(
        key = partyId,
        factory = PdfUploadViewModelFactory(partyId)
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val title by viewModel.title.collectAsStateWithLifecycle()
    val visibility by viewModel.visibility.collectAsStateWithLifecycle()
    val characterClass by viewModel.characterClass.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var classExpanded by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            context.contentResolver.takePersistableUriPermission(
                it,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            selectedUri = it
            selectedFileName = context.contentResolver
                .query(it, null, null, null, null)
                ?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(
                        android.provider.OpenableColumns.DISPLAY_NAME
                    )
                    cursor.moveToFirst()
                    cursor.getString(nameIndex)
                } ?: "document.pdf"
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) filePicker.launch(arrayOf("application/pdf"))
    }

    LaunchedEffect(state) {
        if (state is PdfUploadViewModel.UploadState.Done) {
            val documentId = (state as PdfUploadViewModel.UploadState.Done).documentId
            navController.navigate(Screen.FieldRemap.createRoute(partyId, documentId)) {
                popUpTo(Screen.PdfUpload.createRoute(partyId)) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Upload PDF") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { viewModel.title.value = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            ExposedDropdownMenuBox(
                expanded = classExpanded,
                onExpandedChange = { classExpanded = !classExpanded }
            ) {
                OutlinedTextField(
                    value = characterClass,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Class") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(classExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = classExpanded,
                    onDismissRequest = { classExpanded = false }
                ) {
                    CharacterClassOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                viewModel.characterClass.value = option
                                classExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                            filePicker.launch(arrayOf("application/pdf"))
                        }
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
                            permissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                        else -> filePicker.launch(arrayOf("application/pdf"))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AttachFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (selectedFileName.isEmpty()) "Pick PDF file" else selectedFileName)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = visibility == "party",
                    onCheckedChange = {
                        viewModel.visibility.value = if (it) "party" else "private"
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text(if (visibility == "party") "Visible to party" else "Private")
            }

            if (state is PdfUploadViewModel.UploadState.Error) {
                Text(
                    (state as PdfUploadViewModel.UploadState.Error).message,
                    color = MaterialTheme.colorScheme.error
                )
            }

            when (state) {
                is PdfUploadViewModel.UploadState.Uploading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Uploading...")
                    }
                }
                is PdfUploadViewModel.UploadState.WaitingForExtraction -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Extracting fields...")
                    }
                }
                else -> {
                    Button(
                        onClick = {
                            selectedUri?.let { viewModel.upload(context, it, selectedFileName) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = selectedUri != null && title.isNotBlank()
                    ) {
                        Text("Upload")
                    }
                }
            }
        }
    }
}
