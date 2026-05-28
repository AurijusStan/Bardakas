package com.project.bardakas.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.*
import androidx.navigation.compose.*
import com.google.firebase.auth.FirebaseAuth
import com.project.bardakas.ui.auth.LoginScreen
import com.project.bardakas.ui.auth.UsernameSetupScreen
import com.project.bardakas.ui.documents.DocumentsScreen
import com.project.bardakas.ui.documents.NoteEditorScreen
import com.project.bardakas.ui.parties.PartiesScreen
import com.project.bardakas.ui.pdf.PdfUploadScreen
import com.project.bardakas.ui.pdf.PdfFormScreen
import com.project.bardakas.ui.profile.ProfileScreen
import com.project.bardakas.ui.members.MembersScreen
import com.project.bardakas.ui.pdf.FieldRemapScreen

@Composable
fun NavGraph(navController: NavHostController){
    val startDestination = if (FirebaseAuth.getInstance().currentUser != null)
        Screen.Parties.route else Screen.Login.route

    NavHost(navController = navController, startDestination = startDestination){
        composable(Screen.Login.route){
            LoginScreen(navController)
        }
        composable(Screen.UsernameSetup.route){
            UsernameSetupScreen(navController)
        }
        composable(Screen.Profile.route) {
            ProfileScreen(navController)
        }
        composable(Screen.Parties.route){
            PartiesScreen(navController)
        }
        composable(
            route = Screen.Party.route,
            arguments = listOf(navArgument("partyId"){type = NavType.StringType})
        ){backStackEntry->
            val partyId = backStackEntry.arguments?.getString("partyId") ?: return@composable
            DocumentsScreen(partyId = partyId, navController = navController)
        }
        composable(
            route = Screen.NoteEditor.route,
            arguments = listOf(
                navArgument("partyId"){type = NavType.StringType},
                navArgument("documentId"){type = NavType.StringType}
            )
        ){backStackEntry->
            val partyId = backStackEntry.arguments?.getString("partyId") ?: return@composable
            val documentId = backStackEntry.arguments?.getString("documentId")
            NoteEditorScreen(partyId = partyId, documentId = documentId, navController = navController)
        }
        composable(
            route = Screen.PdfUpload.route,
            arguments = listOf(navArgument("partyId") { type = NavType.StringType })
        ) { backStackEntry ->
            val partyId = backStackEntry.arguments?.getString("partyId") ?: return@composable
            PdfUploadScreen(partyId = partyId, navController = navController)
        }
        composable(
            route = Screen.PdfForm.route,
            arguments = listOf(
                navArgument("partyId") { type = NavType.StringType },
                navArgument("documentId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val partyId = backStackEntry.arguments?.getString("partyId") ?: return@composable
            val documentId = backStackEntry.arguments?.getString("documentId") ?: return@composable
            PdfFormScreen(partyId = partyId, documentId = documentId, navController = navController)
        }
        composable(
            route = Screen.Members.route,
            arguments = listOf(navArgument("partyId") { type = NavType.StringType })
        ) { backStackEntry ->
            val partyId = backStackEntry.arguments?.getString("partyId") ?: return@composable
            MembersScreen(partyId = partyId, navController = navController)
        }
        composable(
            route = Screen.FieldRemap.route,
            arguments = listOf(
                navArgument("partyId") { type = NavType.StringType },
                navArgument("documentId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val partyId = backStackEntry.arguments?.getString("partyId") ?: return@composable
            val documentId = backStackEntry.arguments?.getString("documentId") ?: return@composable
            FieldRemapScreen(partyId = partyId, documentId = documentId, navController = navController)
        }
    }
}