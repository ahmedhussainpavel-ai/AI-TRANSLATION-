package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "translations",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["isFavorite"]),
        Index(value = ["translationMode"]),
        Index(value = ["conversationId"])
    ]
)
data class Translation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: String,
    val targetLanguage: String,
    val sourceDialect: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val translationMode: String, // "voice", "conversation", "camera", "text"
    val speakerLabel: String? = null, // "Speaker A", "Speaker B", etc
    val conversationId: String? = null, // To group multiple speech lines in conversation mode
    val category: String = "General" // optional category tagging e.g. "Travel", "Business"
)
