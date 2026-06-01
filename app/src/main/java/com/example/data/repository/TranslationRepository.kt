package com.example.data.repository

import com.example.data.db.TranslationDao
import com.example.data.model.Translation
import kotlinx.coroutines.flow.Flow

class TranslationRepository(private val translationDao: TranslationDao) {
    val allTranslations: Flow<List<Translation>> = translationDao.getAllTranslations()
    val favoriteTranslations: Flow<List<Translation>> = translationDao.getFavoriteTranslations()

    suspend fun getAllTranslationsList(): List<Translation> {
        return translationDao.getAllTranslationsList()
    }

    fun getTranslationsByMode(mode: String): Flow<List<Translation>> {
        return translationDao.getTranslationsByMode(mode)
    }

    fun getConversationSession(conversationId: String): Flow<List<Translation>> {
        return translationDao.getConversationSession(conversationId)
    }

    fun searchTranslations(query: String): Flow<List<Translation>> {
        val formatQuery = "%$query%"
        return translationDao.searchTranslations(formatQuery)
    }

    suspend fun insertTranslation(translation: Translation): Long {
        return translationDao.insertTranslation(translation)
    }

    suspend fun updateTranslation(translation: Translation) {
        translationDao.updateTranslation(translation)
    }

    suspend fun deleteTranslation(translation: Translation) {
        translationDao.deleteTranslation(translation)
    }

    suspend fun clearHistory() {
        translationDao.clearAllHistory()
    }

    suspend fun getUsedLanguages(): List<String> {
        return translationDao.getUsedLanguages()
    }
}
