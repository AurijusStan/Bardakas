package com.project.bardakas.ui.members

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
import com.project.bardakas.data.model.Member
import com.project.bardakas.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MembersScreen(
    partyId: String,
    navController: NavHostController,
    viewModel: MembersViewModel = viewModel(
        key = partyId,
        factory = MembersViewModelFactory(partyId)
    )
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val dmId by viewModel.dmId.collectAsStateWithLifecycle()
    val partyName by viewModel.partyName.collectAsStateWithLifecycle()
    val currentUserId = viewModel.currentUserId
    val isDm = currentUserId == dmId

    var memberToKick by remember { mutableStateOf<Member?>(null) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state is MembersViewModel.MembersState.Left) {
            navController.navigate(Screen.Parties.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(partyName) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isDm) {
                        IconButton(onClick = { showLeaveDialog = true }) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Leave party")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    ListItem(
                        headlineContent = { Text("Members", style = MaterialTheme.typography.titleSmall) }
                    )
                    HorizontalDivider()
                }
                items(members, key = { it.userId }) { member ->
                    ListItem(
                        headlineContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(member.username, fontWeight = FontWeight.Medium)
                                if (member.userId == dmId) {
                                    Spacer(Modifier.width(8.dp))
                                    Badge { Text("DM") }
                                }
                                if (member.userId == currentUserId) {
                                    Spacer(Modifier.width(8.dp))
                                    Text("(you)", style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        },
                        trailingContent = {
                            if (isDm && member.userId != currentUserId) {
                                IconButton(onClick = { memberToKick = member }) {
                                    Icon(
                                        Icons.Default.PersonRemove,
                                        contentDescription = "Kick",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }

            if (state is MembersViewModel.MembersState.Error) {
                Snackbar(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    action = {
                        TextButton(onClick = { viewModel.clearError() }) { Text("Dismiss") }
                    }
                ) { Text((state as MembersViewModel.MembersState.Error).message) }
            }
        }
    }

    memberToKick?.let { member ->
        AlertDialog(
            onDismissRequest = { memberToKick = null },
            title = { Text("Kick ${member.username}?") },
            text = { Text("They will be removed from the party.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.kickMember(member.userId)
                    memberToKick = null
                }) { Text("Kick", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { memberToKick = null }) { Text("Cancel") }
            }
        )
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Leave party?") },
            text = { Text("You will need the join code to rejoin.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.leaveParty()
                    showLeaveDialog = false
                }) { Text("Leave", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}