package com.project.bardakas.ui.parties

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.project.bardakas.data.model.Party
import com.project.bardakas.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartiesScreen(
    navController: NavHostController,
    viewModel: PartiesViewModel = viewModel()
){
    val state by viewModel.state.collectAsStateWithLifecycle()
    val parties by viewModel.parties.collectAsStateWithLifecycle()

    var showCreateDialog by remember{mutableStateOf(false)}
    var showJoinDialog by remember{mutableStateOf(false)}

    Scaffold(
        topBar={
            TopAppBar(title = {Text("My Parties")},
                actions={
                    IconButton(onClick = {navController.navigate(Screen.Profile.route)}){
                        Icon(Icons.Default.Person, contentDescription = "Profile")
                    }
                }
            )
        },
        floatingActionButton = {
            Column(horizontalAlignment = Alignment.End){
                SmallFloatingActionButton(onClick = {showJoinDialog = true }){
                    Text("Join", modifier = Modifier.padding(horizontal = 8.dp))
                }
                Spacer(Modifier.height(8.dp))
                FloatingActionButton(onClick = {showCreateDialog = true}){
                    Icon(Icons.Default.Add, contentDescription = "Create Party")
                }
            }
        }
    ){padding->
        Box(modifier = Modifier.fillMaxSize().padding(padding)){
            if (parties.isEmpty()){
                Text(
                    "No parties",
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyLarge
                )
            } else{
                LazyColumn(modifier = Modifier.fillMaxSize()){
                    items(parties){party->
                        PartyItem(
                            party = party,
                            onClick = {
                                navController.navigate(Screen.Party.createRoute(party.id))
                            }
                        )
                        HorizontalDivider()
                    }
                }
            }
            if (state is PartiesViewModel.PartiesState.Error){
                Snackbar(modifier = Modifier.align(Alignment.BottomCenter)){
                    Text((state as PartiesViewModel.PartiesState.Error).message)
                }
            }
        }
    }

    if (showCreateDialog){
        CreatePartyDialog(
            onConfirm = {name->
                viewModel.createParty(name)
                showCreateDialog = false
            },
            onDismiss = {showCreateDialog = false}
        )
    }

    if (showJoinDialog){
        JoinPartyDialog(
            onConfirm = {code->
                viewModel.joinParty(code)
                showJoinDialog = false
            },
            onDismiss = {showJoinDialog = false}
        )
    }
}

@Composable
fun PartyItem(party: Party, onClick: () -> Unit){
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        headlineContent = {Text(party.name, fontWeight = FontWeight.Medium)},
        supportingContent = {Text("${party.members.size} members · Code: ${party.code}")}
    )
}

@Composable
fun CreatePartyDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember{mutableStateOf("")}
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {Text("Create Party")},
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {name = it},
                label = {Text("Party name")},
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = {if (name.isNotBlank()) onConfirm(name.trim())},
                enabled = name.isNotBlank()
            ) {Text("Create")}
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {Text("Cancel")}
        }
    )
}

@Composable
fun JoinPartyDialog(onConfirm: (String) -> Unit, onDismiss: () -> Unit){
    var code by remember {mutableStateOf("")}
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {Text("Join Party")},
        text = {
            OutlinedTextField(
                value = code,
                onValueChange = {code = it.uppercase()},
                label = {Text("Party code")},
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = {if (code.isNotBlank()) onConfirm(code.trim())},
                enabled = code.isNotBlank()
            ) {Text("Join")}
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {Text("Cancel")}
        }
    )
}