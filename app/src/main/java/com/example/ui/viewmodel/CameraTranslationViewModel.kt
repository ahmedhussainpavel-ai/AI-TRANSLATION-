package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.GeminiTranslatorClient
import com.example.data.api.TranslationResult
import com.example.data.db.AppDatabase
import com.example.data.model.Language
import com.example.data.model.Translation
import com.example.data.repository.TranslationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.InputStream

class CameraTranslationViewModel(application: Application) : AndroidViewModel(application) {

    private val tag = "CameraTranslationViewModel"
    private val database = AppDatabase.getDatabase(application)
    private val repository = TranslationRepository(database.translationDao())
    private val geminiClient = GeminiTranslatorClient()

    private val _uiState = MutableStateFlow<CameraUiState>(CameraUiState.Idle)
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _targetLang = MutableStateFlow(Language("English (US)", "en-US", "en_US", "🇺🇸"))
    val targetLang: StateFlow<Language> = _targetLang.asStateFlow()

    private val _capturedImageUri = MutableStateFlow<Uri?>(null)
    val capturedImageUri: StateFlow<Uri?> = _capturedImageUri.asStateFlow()

    private val _ocrBitmap = MutableStateFlow<Bitmap?>(null)
    val ocrBitmap: StateFlow<Bitmap?> = _ocrBitmap.asStateFlow()

    fun selectTargetLanguage(lang: Language) {
        _targetLang.value = lang
    }

    fun setCapturedImage(uri: Uri?) {
        _capturedImageUri.value = uri
        if (uri != null) {
            loadBitmapFromUri(uri)
        } else {
            _ocrBitmap.value = null
            _uiState.value = CameraUiState.Idle
        }
    }

    private fun loadBitmapFromUri(uri: Uri) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>().applicationContext
                val bitmap = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BitmapFactory.decodeStream(inputStream)
                }
                
                if (bitmap != null) {
                    _ocrBitmap.value = scaleBitmapDown(bitmap, 1024) // Resize smoothly to save tokens
                    _uiState.value = CameraUiState.ImageLoaded
                } else {
                    _uiState.value = CameraUiState.Error("Could not decode image content.")
                }
            } catch (e: Exception) {
                Log.e(tag, "Failed to load bitmap image", e)
                _uiState.value = CameraUiState.Error("Failed to open image file: ${e.localizedMessage}")
            }
        }
    }

    fun performCameraTranslation() {
        val bitmap = _ocrBitmap.value
        if (bitmap == null) {
            _uiState.value = CameraUiState.Error("Please load an image first.")
            return
        }

        _uiState.value = CameraUiState.Translating
        viewModelScope.launch {
            val result = geminiClient.translateImage(bitmap, _targetLang.value.name)
            when (result) {
                is TranslationResult.Success -> {
                    _uiState.value = CameraUiState.Success(result)
                    saveToHistory(result)
                }
                is TranslationResult.Error -> {
                    _uiState.value = CameraUiState.Error(result.errorMessage)
                }
            }
        }
    }

    private fun saveToHistory(result: TranslationResult.Success) {
        viewModelScope.launch {
            try {
                val dbTranslation = Translation(
                    sourceText = result.originalText,
                    translatedText = result.translatedText,
                    sourceLanguage = result.detectedLanguage,
                    targetLanguage = _targetLang.value.name,
                    translationMode = "camera",
                    category = "Visual OCR Document"
                )
                repository.insertTranslation(dbTranslation)
            } catch (e: Exception) {
                Log.e(tag, "Failed to save camera translation in DB", e)
            }
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val originalWidth = bitmap.width
        val originalHeight = bitmap.height
        var newWidth = originalWidth
        var newHeight = originalHeight

        if (originalWidth > maxDimension || originalHeight > maxDimension) {
            if (originalWidth > originalHeight) {
                newWidth = maxDimension
                newHeight = (newWidth * originalHeight) / originalWidth
            } else if (originalHeight > originalWidth) {
                newHeight = maxDimension
                newWidth = (newHeight * originalWidth) / originalHeight
            } else {
                newWidth = maxDimension
                newHeight = maxDimension
            }
        }
        
        if (newWidth == originalWidth && newHeight == originalHeight) {
            return bitmap
        }
        
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    fun reset() {
        _capturedImageUri.value = null
        _ocrBitmap.value = null
        _uiState.value = CameraUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        _ocrBitmap.value = null
    }
}

sealed class CameraUiState {
    object Idle : CameraUiState()
    object ImageLoaded : CameraUiState()
    object Translating : CameraUiState()
    data class Success(val result: TranslationResult.Success) : CameraUiState()
    data class Error(val message: String) : CameraUiState()
}
