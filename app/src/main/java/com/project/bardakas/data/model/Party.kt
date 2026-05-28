package com.project.bardakas.data.model

data class Party(
    val id: String = "",
    val name: String = "",
    val dmId: String = "",
    val code: String = "",
    val members: List<String> = emptyList()
)