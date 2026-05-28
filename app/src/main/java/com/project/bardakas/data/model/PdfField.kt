package com.project.bardakas.data.model

data class PdfField(
    val id: String = "",
    val pdfFieldName: String = "",
    val label: String = "",
    val type: String = "text",
    val value: String = "",
    val group: String = "other"
)

data class PdfGroup(
    val id: String = "",
    val name: String = "",
    val fields: List<PdfField> = emptyList()
)
