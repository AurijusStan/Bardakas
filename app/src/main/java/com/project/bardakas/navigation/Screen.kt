package com.project.bardakas.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object UsernameSetup : Screen("username_setup")
    object Profile : Screen("profile")
    object Parties : Screen("parties")
    object Party : Screen("party/{partyId}") {
        fun createRoute(partyId: String) = "party/$partyId"
    }
    object Members : Screen("party/{partyId}/members") {
        fun createRoute(partyId: String) = "party/$partyId/members"
    }
    object NoteEditor : Screen("party/{partyId}/note/{documentId}") {
        fun createRoute(partyId: String, documentId: String) = "party/$partyId/note/$documentId"
    }
    object PdfUpload : Screen("party/{partyId}/pdf/upload") {
        fun createRoute(partyId: String) = "party/$partyId/pdf/upload"
    }
    object PdfForm : Screen("party/{partyId}/pdf/{documentId}") {
        fun createRoute(partyId: String, documentId: String) = "party/$partyId/pdf/$documentId"
    }
    object FieldRemap : Screen("party/{partyId}/pdf/{documentId}/remap") {
        fun createRoute(partyId: String, documentId: String) = "party/$partyId/pdf/$documentId/remap"
    }
}