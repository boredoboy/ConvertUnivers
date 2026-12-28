package com.example.data.model

enum class ConversionCategory(val titleRu: String, val shortTitleRu: String) {
    IMAGES("Изображения", "Фото"),
    AUDIO("Аудио", "Аудио"),
    VIDEO("Видео", "Видео"),
    DOCUMENTS("Документы и субтитры", "Документы"),
    DATA("Данные и код", "Данные"),
    ARCHIVES("Архивы и сжатие", "Архивы")
}

data class ConversionSpec(
    val id: String,
    val sourceExt: String,
    val targetExt: String,
    val category: ConversionCategory,
    val titleRu: String,
    val descriptionRu: String,
    val engineLabel: String,
    val outputMime: String,
    val pickerMimeTypes: List<String>,
    val popular: Boolean = false
)
