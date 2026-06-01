package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Translation
import com.example.data.repository.TranslationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val tag = "DashboardViewModel"
    private val database = AppDatabase.getDatabase(application)
    private val repository = TranslationRepository(database.translationDao())

    // All active histories
    val translationHistory: StateFlow<List<Translation>> = repository.allTranslations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoritesList: StateFlow<List<Translation>> = repository.favoriteTranslations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Combined filtered list based on search query
    val filteredHistory: StateFlow<List<Translation>> = combine(
        translationHistory,
        _searchQuery
    ) { history, query ->
        if (query.isBlank()) {
            history
        } else {
            history.filter {
                it.sourceText.contains(query, ignoreCase = true) ||
                it.translatedText.contains(query, ignoreCase = true) ||
                it.sourceLanguage.contains(query, ignoreCase = true) ||
                it.targetLanguage.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Analytically processed Dashboard Stat
    val dashboardStats: StateFlow<DashboardStats> = translationHistory
        .map { list -> calculateStats(list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(translation: Translation) {
        viewModelScope.launch {
            try {
                val updated = translation.copy(isFavorite = !translation.isFavorite)
                repository.updateTranslation(updated)
            } catch (e: Exception) {
                Log.e(tag, "Failed to toggle star symbol", e)
            }
        }
    }

    fun deleteItem(translation: Translation) {
        viewModelScope.launch {
            try {
                repository.deleteTranslation(translation)
            } catch (e: Exception) {
                Log.e(tag, "Failed to delete history row", e)
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            try {
                repository.clearHistory()
            } catch (e: Exception) {
                Log.e(tag, "Failed to clear SQLite tables", e)
            }
        }
    }

    private fun calculateStats(list: List<Translation>): DashboardStats {
        if (list.isEmpty()) {
            return DashboardStats()
        }

        val total = list.size
        val voiceCount = list.count { it.translationMode == "voice" }
        val convoCount = list.count { it.translationMode == "conversation" }
        val cameraCount = list.count { it.translationMode == "camera" }
        val textCount = list.count { it.translationMode == "text" }

        // Top spoken/input language ratios
        val langMap = list.groupBy { it.targetLanguage }
            .mapValues { it.value.size }
            .toList()
            .sortedByDescending { it.second }
            .take(3)

        val topLanguages = langMap.map { (lang, count) ->
            LanguageUsage(lang, count, count.toFloat() / total)
        }

        return DashboardStats(
            totalCount = total,
            voiceTranslations = voiceCount,
            conversationTranslations = convoCount,
            cameraTranslations = cameraCount,
            textTranslations = textCount,
            favoriteCount = list.count { it.isFavorite },
            topLanguages = topLanguages
        )
    }
}

data class DashboardStats(
    val totalCount: Int = 0,
    val voiceTranslations: Int = 0,
    val conversationTranslations: Int = 0,
    val cameraTranslations: Int = 0,
    val textTranslations: Int = 0,
    val favoriteCount: Int = 0,
    val topLanguages: List<LanguageUsage> = emptyList()
)

data class LanguageUsage(
    val languageName: String,
    val frequency: Int,
    val percentage: Float
)
