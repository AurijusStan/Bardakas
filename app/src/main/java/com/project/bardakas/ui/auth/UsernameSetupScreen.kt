package com.project.bardakas.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.project.bardakas.navigation.Screen

@Composable
fun UsernameSetupScreen(
    navController: NavHostController,
    viewModel: AuthViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var username by remember{mutableStateOf("")}

    LaunchedEffect(state){
        if (state is AuthViewModel.AuthState.Success){
            navController.navigate(Screen.Parties.route){
                popUpTo(0) {inclusive = true}
            }
            viewModel.resetState()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Choose your username", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "This is how other party members will see you.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = username,
            onValueChange = {username = it},
            label = {Text("Username")},
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(8.dp))
        if (state is AuthViewModel.AuthState.Error) {
            Text(
                text = (state as AuthViewModel.AuthState.Error).message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = {viewModel.saveUsername(username.trim())},
            modifier = Modifier.fillMaxWidth(),
            enabled = username.isNotBlank() && state !is AuthViewModel.AuthState.Loading
        ) {
            if (state is AuthViewModel.AuthState.Loading){
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else{
                Text("Continue")
            }
        }
    }
}