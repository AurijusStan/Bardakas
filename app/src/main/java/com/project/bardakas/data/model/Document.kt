package com.project.bardakas.data.model

data class Document(
    val id: String = "",
    val authorId: String = "",
    val title: String = "",
    val type: String = "note",
    val visibility: String = "private",
    val folderId: String? = null,
    val content: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)