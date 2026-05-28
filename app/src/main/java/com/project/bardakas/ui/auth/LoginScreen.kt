package com.project.bardakas.ui.auth

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.project.bardakas.R
import com.project.bardakas.navigation.Screen

@Composable
fun LoginScreen(
    navController: NavHostController,
    viewModel: AuthViewModel = viewModel()
){
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var email by remember{mutableStateOf("")}
    var password by remember{mutableStateOf("")}
    var isRegisterMode by remember{mutableStateOf(false)}

    val googleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ){result->
        if (result.resultCode == Activity.RESULT_OK){
            val account = runCatching {
                GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    .getResult(ApiException::class.java)
            }.getOrNull()
            account?.idToken?.let { viewModel.signInWithGoogle(it)}
        }
    }

    LaunchedEffect(state){
        when (val s = state){
            is AuthViewModel.AuthState.Success->{
                val destination = if (s.needsUsername) Screen.UsernameSetup.route
                else Screen.Parties.route
                navController.navigate(destination){
                    popUpTo(Screen.Login.route){inclusive = true}
                }
                viewModel.resetState()
            }
            else -> {}
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ){
        Text(
            text = if (isRegisterMode) "Create Account" else "Welcome Back",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = email,
            onValueChange = {email = it},
            label = {Text("Email")},
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = {password = it},
            label = {Text("Password")},
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(Modifier.height(24.dp))
        if (state is AuthViewModel.AuthState.Error){
            Text(
                text = (state as AuthViewModel.AuthState.Error).message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = {
                if (isRegisterMode) viewModel.registerWithEmail(email, password)
                else viewModel.signInWithEmail(email, password)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = email.isNotBlank() && password.isNotBlank() && state !is AuthViewModel.AuthState.Loading
        ) {
            if (state is AuthViewModel.AuthState.Loading){
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else{
                Text(if (isRegisterMode) "Register" else "Sign In")
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(context.getString(R.string.default_web_client_id))
                    .requestEmail()
                    .build()
                googleLauncher.launch(GoogleSignIn.getClient(context, gso).signInIntent)
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = state !is AuthViewModel.AuthState.Loading
        ){
            Text("Continue with Google")
        }
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = {
            isRegisterMode = !isRegisterMode
            viewModel.resetState()
        }){
            Text(if (isRegisterMode) "Already have an account? Sign in" else "No account? Register")
        }
    }
}