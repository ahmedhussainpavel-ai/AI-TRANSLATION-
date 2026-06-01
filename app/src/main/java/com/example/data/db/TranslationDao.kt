package com.example.data.db

import androidx.room.*
import com.example.data.model.Translation
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationDao {
    @Query("SELECT * FROM translations ORDER BY timestamp DESC")
    fun getAllTranslations(): Flow<List<Translation>>

    @Query("SELECT * FROM translations ORDER BY timestamp DESC")
    suspend fun getAllTranslationsList(): List<Translation>

    @Query("SELECT * FROM translations WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteTranslations(): Flow<List<Translation>>

    @Query("SELECT * FROM translations WHERE translationMode = :mode ORDER BY timestamp DESC")
    fun getTranslationsByMode(mode: String): Flow<List<Translation>>

    @Query("SELECT * FROM translations WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getConversationSession(conversationId: String): Flow<List<Translation>>

    @Query("SELECT * FROM translations WHERE sourceText LIKE :query OR translatedText LIKE :query ORDER BY timestamp DESC")
    fun searchTranslations(query: String): Flow<List<Translation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslation(translation: Translation): Long

    @Update
    suspend fun updateTranslation(translation: Translation)

    @Delete
    suspend fun deleteTranslation(translation: Translation)

    @Query("DELETE FROM translations")
    suspend fun clearAllHistory()

    @Query("SELECT DISTINCT sourceLanguage FROM translations")
    suspend fun getUsedLanguages(): List<String>
}
