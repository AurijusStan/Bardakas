package com.project.bardakas.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.project.bardakas.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavHostController,
    viewModel: ProfileViewModel = viewModel()
){
    val state by viewModel.state.collectAsStateWithLifecycle()
    val username by viewModel.username.collectAsStateWithLifecycle()
    val email by viewModel.email.collectAsStateWithLifecycle()
    var showSignOutDialog by remember {mutableStateOf(false)}

    LaunchedEffect(state){
        if (state is ProfileViewModel.ProfileState.SignedOut){
            navController.navigate(Screen.Login.route){
                popUpTo(0){inclusive = true}
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {Text("Profile")},
                navigationIcon = {
                    IconButton(onClick={navController.popBackStack()}){
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ){ padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ){
            Text("Account", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = email,
                onValueChange = {},
                label = {Text("Email")},
                modifier = Modifier.fillMaxWidth(),
                readOnly = true,
                enabled = false
            )
            OutlinedTextField(
                value = username,
                onValueChange = {viewModel.username.value = it},
                label = {Text("Username")},
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            if (state is ProfileViewModel.ProfileState.Error){
                Text(
                    (state as ProfileViewModel.ProfileState.Error).message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (state is ProfileViewModel.ProfileState.Saved){
                Text("Username updated!", color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = {viewModel.saveUsername()},
                modifier = Modifier.fillMaxWidth(),
                enabled = username.isNotBlank() && state !is ProfileViewModel.ProfileState.Loading
            ){
                if (state is ProfileViewModel.ProfileState.Loading){
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                }else{
                    Text("Save Username")
                }
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = {showSignOutDialog = true},
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ){
                Icon(Icons.Default.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = {showSignOutDialog = false},
            title = {Text("Sign out?")},
            text = {Text("You will be returned to the login screen.")},
            confirmButton = {
                TextButton(onClick = {viewModel.signOut()}){
                    Text("Sign out", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = {showSignOutDialog = false}) {Text("Cancel")}
            }
        )
    }
}