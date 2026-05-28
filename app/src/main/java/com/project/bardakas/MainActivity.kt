package com.project.bardakas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.rememberNavController
import com.google.firebase.auth.FirebaseAuth
import com.project.bardakas.navigation.NavGraph
import com.project.bardakas.ui.theme.BardakasTheme

class MainActivity : ComponentActivity(){
    override fun onCreate(savedInstanceState: Bundle?){
        super.onCreate(savedInstanceState)
        setContent{
            BardakasTheme{
                val navController = rememberNavController()
                NavGraph(navController)
            }
        }
    }
}
