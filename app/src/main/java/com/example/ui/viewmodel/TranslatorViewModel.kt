package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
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
import java.util.Locale

class TranslatorViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val tag = "TranslatorViewModel"
    private val database = AppDatabase.getDatabase(application)
    private val repository = TranslationRepository(database.translationDao())
    private val geminiClient = GeminiTranslatorClient()

    // UI States
    private val _uiState = MutableStateFlow<TranslatorUiState>(TranslatorUiState.Idle)
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    private val _sourceText = MutableStateFlow("")
    val sourceText: StateFlow<String> = _sourceText.asStateFlow()

    private val _translatedResult = MutableStateFlow<TranslationResult.Success?>(null)
    val translatedResult: StateFlow<TranslationResult.Success?> = _translatedResult.asStateFlow()

    private val _sourceLang = MutableStateFlow(Language("English (US)", "en-US", "en_US", "🇺🇸"))
    val sourceLang: StateFlow<Language> = _sourceLang.asStateFlow()

    private val _targetLang = MutableStateFlow(Language("Bengali (Bangladesh)", "bn-BD", "bn", "🇧🇩"))
    val targetLang: StateFlow<Language> = _targetLang.asStateFlow()

    private val _selectedDialect = MutableStateFlow("Standard")
    val selectedDialect: StateFlow<String> = _selectedDialect.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    // Speech-To-Text Recognizer
    private var speechRecognizer: SpeechRecognizer? = null

    // Text-To-Speech Playback
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false

    // TTS configurations
    private var ttsPitch = 1.0f
    private var ttsSpeed = 1.0f

    init {
        // No heavy TTS initialization on startup to prevent concurrent binder deadlocks
    }

    private fun initializeTts() {
        try {
            textToSpeech = TextToSpeech(getApplication(), this)
        } catch (e: Throwable) {
            Log.e(tag, "Failed to initialize TextToSpeech safely", e)
        }
    }

    private fun initializeStt() {
        try {
            if (SpeechRecognizer.isRecognitionAvailable(getApplication())) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(getApplication())
            } else {
                Log.w(tag, "Speech recognizer is not available on this Android device.")
            }
        } catch (e: Throwable) {
            Log.e(tag, "Failed to initialize SpeechRecognizer", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            setTtsLanguage()
        } else {
            Log.e(tag, "Failed to initialize Text-To-Speech engine.")
        }
    }

    private fun setTtsLanguage() {
        if (!isTtsReady || textToSpeech == null) return
        try {
            val targetLocaleCode = _targetLang.value.ttsLocale
            val locale = if (targetLocaleCode.contains("_")) {
                val parts = targetLocaleCode.split("_")
                Locale(parts[0], parts[1])
            } else {
                Locale(targetLocaleCode)
            }
            val result = textToSpeech?.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                textToSpeech?.setLanguage(Locale.US) // Fallback
            }
            textToSpeech?.setPitch(ttsPitch)
            textToSpeech?.setSpeechRate(ttsSpeed)
        } catch (e: Exception) {
            Log.e(tag, "Error setting TTS language", e)
        }
    }

    fun setSourceText(text: String) {
        _sourceText.value = text
    }

    fun selectSourceLanguage(lang: Language) {
        _sourceLang.value = lang
    }

    fun selectTargetLanguage(lang: Language) {
        _targetLang.value = lang
        setTtsLanguage()
    }

    fun setDialect(dialectName: String) {
        _selectedDialect.value = dialectName
    }

    fun swapLanguages() {
        val temp = _sourceLang.value
        // Don't swap if source is auto detect
        if (temp.code != "auto") {
            _sourceLang.value = _targetLang.value
            _targetLang.value = temp
            setTtsLanguage()
        }
    }

    fun speakTranslation() {
        val text = _translatedResult.value?.translatedText ?: return
        if (text.isEmpty()) return
        
        if (textToSpeech == null) {
            initializeTts()
        }
        
        if (isTtsReady) {
            try {
                textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "TranslationSpeak")
            } catch (t: Throwable) {
                Log.e(tag, "Failed to speak translation", t)
            }
        } else {
            Log.d(tag, "TTS engine is currently initializing. Speech will output on subsequent plays.")
        }
    }

    fun stopSpeaking() {
        try {
            textToSpeech?.stop()
        } catch (t: Throwable) {
            Log.e(tag, "Failed to stop speaking", t)
        }
    }

    fun getTtsActive(): Boolean {
        return try {
            textToSpeech?.isSpeaking ?: false
        } catch (t: Throwable) {
            Log.e(tag, "Failed to query speaking state", t)
            false
        }
    }

    fun translateInput() {
        val query = _sourceText.value.trim()
        if (query.isEmpty()) return

        _uiState.value = TranslatorUiState.Translating
        viewModelScope.launch {
            val dialectOverride = if (_selectedDialect.value == "Standard") null else _selectedDialect.value
            val result = geminiClient.translate(
                text = query,
                sourceLanguage = _sourceLang.value.name,
                targetLanguage = _targetLang.value.name,
                sourceDialect = dialectOverride
            )

            when (result) {
                is TranslationResult.Success -> {
                    _translatedResult.value = result
                    _uiState.value = TranslatorUiState.Success
                    // Instantly trigger voice synthesis if configured/requested
                    speakTranslation()
                    // Save to Room database
                    saveToHistory(query, result)
                }
                is TranslationResult.Error -> {
                    _uiState.value = TranslatorUiState.Error(result.errorMessage)
                }
            }
        }
    }

    private fun saveToHistory(text: String, result: TranslationResult.Success) {
        viewModelScope.launch {
            try {
                val translation = Translation(
                    sourceText = text,
                    translatedText = result.translatedText,
                    sourceLanguage = result.detectedLanguage,
                    targetLanguage = _targetLang.value.name,
                    sourceDialect = if (_selectedDialect.value == "Standard") null else _selectedDialect.value,
                    translationMode = "voice",
                    category = "Voice Text"
                )
                repository.insertTranslation(translation)
            } catch (e: Exception) {
                Log.e(tag, "Failed to persist translation context in DB", e)
            }
        }
    }

    // --- Speech-To-Text Controls ---
    
    private var isRetryingOnline = false

    private fun safeReleaseRecognizer() {
        val recognizer = speechRecognizer ?: return
        speechRecognizer = null
        Handler(Looper.getMainLooper()).post {
            try {
                recognizer.setRecognitionListener(null)
                recognizer.cancel()
                recognizer.destroy()
            } catch (e: Throwable) {
                Log.e(tag, "Failed to destroy SpeechRecognizer safely on helper", e)
            }
        }
    }

    fun startListening(preferOffline: Boolean = true) {
        stopSpeaking()
        
        // Decoupled clean reset of any existing recognizers to prevent service/binder crashes
        safeReleaseRecognizer()

        // Initialize on demand if not already created
        try {
            if (SpeechRecognizer.isRecognitionAvailable(getApplication())) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(getApplication())
            } else {
                _uiState.value = TranslatorUiState.Error("Speech recognition is not available on this device.")
                return
            }
        } catch (e: Throwable) {
            Log.e(tag, "Failed to initialize new SpeechRecognizer", e)
            _uiState.value = TranslatorUiState.Error("Speech system initialisation error: ${e.localizedMessage}")
            return
        }

        _isRecording.value = true
        _sourceText.value = "Listening..."

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, _sourceLang.value.code)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isRetryingOnline = false
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            
            override fun onEndOfSpeech() {
                _isRecording.value = false
            }

            override fun onError(error: Int) {
                _isRecording.value = false
                
                // Fallback to online Speech Recognition if offline package is missing/unavailable
                if (preferOffline && (error == 13 || error == 12 || error == 5) && !isRetryingOnline) {
                    isRetryingOnline = true
                    Log.i(tag, "Offline speech recognition not available (code $error). Self-healing with online fallback...")
                    safeReleaseRecognizer()
                    viewModelScope.launch {
                        kotlinx.coroutines.delay(150)
                        startListening(preferOffline = false)
                    }
                    return
                }
                
                val errorMsg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client-side error occurred"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Record Audio permission required"
                    SpeechRecognizer.ERROR_NETWORK -> "Network issue: verify connection"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network speed translation timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Try speaking closer to mic."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Mic system is busy. Please try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Recording expired, no sound captured."
                    12 -> "Language is not supported for offline recognition on this device."
                    13 -> "Language pack offline resources are unavailable."
                    else -> "Speech system transient error code: $error"
                }
                _sourceText.value = ""
                _uiState.value = TranslatorUiState.Error(errorMsg)
                safeReleaseRecognizer()
            }

            override fun onResults(results: Bundle?) {
                _isRecording.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val spokenText = matches[0]
                    _sourceText.value = spokenText
                    translateInput()
                }
                safeReleaseRecognizer()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    _sourceText.value = matches[0]
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _isRecording.value = false
            _sourceText.value = ""
            Log.e(tag, "Failed to start speech recognizer", e)
            _uiState.value = TranslatorUiState.Error("Speech recognition failed to start: ${e.localizedMessage}")
            safeReleaseRecognizer()
        }
    }

    fun stopListening() {
        if (speechRecognizer != null && _isRecording.value) {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.e(tag, "Failed to stop speech recognizer safely", e)
            }
            _isRecording.value = false
        }
    }

    fun updateTtsPreferences(pitch: Float, speed: Float) {
        this.ttsPitch = pitch
        this.ttsSpeed = speed
        setTtsLanguage()
    }

    override fun onCleared() {
        safeReleaseRecognizer()
        try {
            textToSpeech?.shutdown()
        } catch (e: Throwable) {
            Log.e(tag, "Failed to shut down TextToSpeech safely", e)
        }
        super.onCleared()
    }
}

sealed class TranslatorUiState {
    object Idle : TranslatorUiState()
    object Translating : TranslatorUiState()
    object Success : TranslatorUiState()
    data class Error(val message: String) : TranslatorUiState()
}
