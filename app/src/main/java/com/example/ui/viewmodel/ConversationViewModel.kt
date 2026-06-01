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
import java.util.UUID

class ConversationViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {

    private val tag = "ConversationViewModel"
    private val database = AppDatabase.getDatabase(application)
    private val repository = TranslationRepository(database.translationDao())
    private val geminiClient = GeminiTranslatorClient()

    // Interactive properties
    private val _currentConversationId = MutableStateFlow(UUID.randomUUID().toString())
    val currentConversationId: StateFlow<String> = _currentConversationId.asStateFlow()

    private val _speakerALang = MutableStateFlow(Language("English (US)", "en-US", "en_US", "🇺🇸"))
    val speakerALang: StateFlow<Language> = _speakerALang.asStateFlow()

    private val _speakerBLang = MutableStateFlow(Language("Spanish (Spain)", "es-ES", "es", "🇪🇸"))
    val speakerBLang: StateFlow<Language> = _speakerBLang.asStateFlow()

    // Dialog messages flow
    private val _conversationTranscript = MutableStateFlow<List<ConversationBubble>>(emptyList())
    val conversationTranscript: StateFlow<List<ConversationBubble>> = _conversationTranscript.asStateFlow()

    private val _activeSpeakerRecording = MutableStateFlow<ActiveSpeaker?>(null) // null, A, or B
    val activeSpeakerRecording: StateFlow<ActiveSpeaker?> = _activeSpeakerRecording.asStateFlow()

    private val _loadingTranslation = MutableStateFlow(false)
    val loadingTranslation: StateFlow<Boolean> = _loadingTranslation.asStateFlow()

    private val _serviceError = MutableStateFlow<String?>(null)
    val serviceError: StateFlow<String?> = _serviceError.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var textToSpeech: TextToSpeech? = null
    private var isTtsReady = false

    init {
        // No heavy TTS initialization on startup to prevent concurrent binder deadlocks
    }

    private fun initializeSpeech() {
        try {
            textToSpeech = TextToSpeech(getApplication(), this)
        } catch (e: Throwable) {
            Log.e(tag, "Failed to initialize TextToSpeech safely", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
        }
    }

    fun selectSpeakerALanguage(language: Language) {
        _speakerALang.value = language
    }

    fun selectSpeakerBLanguage(language: Language) {
        _speakerBLang.value = language
    }

    fun clearTranscript() {
        _conversationTranscript.value = emptyList()
        _currentConversationId.value = UUID.randomUUID().toString()
        _serviceError.value = null
    }

    fun dismissError() {
        _serviceError.value = null
    }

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

    // Trigger microphone translation for Speaker A or Speaker B
    fun triggerMic(speaker: ActiveSpeaker, preferOffline: Boolean = true) {
        stopSpeaking()
        
        // If already recording the requested speaker, stop recording
        if (_activeSpeakerRecording.value == speaker) {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.e(tag, "Failed to stop speech recognizer safely", e)
            }
            _activeSpeakerRecording.value = null
            return
        }

        // Decoupled clean reset of any existing recognizers to prevent service/binder crashes
        safeReleaseRecognizer()

        // Initialize on demand if not already created
        try {
            if (SpeechRecognizer.isRecognitionAvailable(getApplication())) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(getApplication())
            } else {
                _serviceError.value = "Speech recognition is not available on this device."
                return
            }
        } catch (e: Throwable) {
            Log.e(tag, "Failed to initialize new SpeechRecognizer", e)
            _serviceError.value = "Failed to launch speech system: ${e.localizedMessage}"
            return
        }

        _activeSpeakerRecording.value = speaker
        _serviceError.value = null

        val inputCode = if (speaker == ActiveSpeaker.SPEAKER_A) _speakerALang.value.code else _speakerBLang.value.code
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, inputCode)
            if (preferOffline) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isRetryingOnline = false
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _activeSpeakerRecording.value = null
            }

            override fun onError(error: Int) {
                _activeSpeakerRecording.value = null
                
                // Fallback to online Speech Recognition if offline package is missing/unavailable
                if (preferOffline && (error == 13 || error == 12 || error == 5) && !isRetryingOnline) {
                    isRetryingOnline = true
                    Log.i(tag, "Offline speech recognition not available in conversation (code $error). Retrying online...")
                    safeReleaseRecognizer()
                    viewModelScope.launch {
                        kotlinx.coroutines.delay(150)
                        triggerMic(speaker, preferOffline = false)
                    }
                    return
                }

                val errorExplanation = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                    SpeechRecognizer.ERROR_CLIENT -> "Client-side error occurred"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Record Audio permission required"
                    SpeechRecognizer.ERROR_NETWORK -> "Network issue: verify connection"
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network speech translation timeout"
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech recognized. Try speaking closer."
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech system is busy. Try again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No sound captured."
                    12 -> "Language not supported offline. Verify connection or download package."
                    13 -> "Offline speaking packs missing."
                    else -> "Voice recognition error (code $error). Try speaking closer."
                }
                _serviceError.value = errorExplanation
                safeReleaseRecognizer()
            }

            override fun onResults(results: Bundle?) {
                _activeSpeakerRecording.value = null
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val phrase = matches[0]
                    processConversationSpeech(speaker, phrase)
                }
                safeReleaseRecognizer()
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        try {
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            _activeSpeakerRecording.value = null
            Log.e(tag, "Failed to start speech recognizer safely", e)
            _serviceError.value = "Speech recognition failed to start: ${e.localizedMessage}"
            safeReleaseRecognizer()
        }
    }

    private fun processConversationSpeech(speaker: ActiveSpeaker, text: String) {
        _loadingTranslation.value = true
        _serviceError.value = null

        val sourceLangName = if (speaker == ActiveSpeaker.SPEAKER_A) _speakerALang.value.name else _speakerBLang.value.name
        val targetLangName = if (speaker == ActiveSpeaker.SPEAKER_A) _speakerBLang.value.name else _speakerALang.value.name
        val targetLocaleCode = if (speaker == ActiveSpeaker.SPEAKER_A) _speakerBLang.value.ttsLocale else _speakerALang.value.ttsLocale

        viewModelScope.launch {
            val result = geminiClient.translate(
                text = text,
                sourceLanguage = sourceLangName,
                targetLanguage = targetLangName
            )

            _loadingTranslation.value = false
            when (result) {
                is TranslationResult.Success -> {
                    val bubble = ConversationBubble(
                        id = UUID.randomUUID().toString(),
                        speaker = speaker,
                        originalText = text,
                        translatedText = result.translatedText,
                        sourceLangEmoji = if (speaker == ActiveSpeaker.SPEAKER_A) _speakerALang.value.flagEmoji else _speakerBLang.value.flagEmoji,
                        targetLangEmoji = if (speaker == ActiveSpeaker.SPEAKER_A) _speakerBLang.value.flagEmoji else _speakerALang.value.flagEmoji
                    )

                    // Update local list
                    val currentList = _conversationTranscript.value.toMutableList()
                    currentList.add(bubble)
                    _conversationTranscript.value = currentList

                    // Synthesize TTS in target language voice!
                    speakInTargetVoice(result.translatedText, targetLocaleCode)

                    // Save dialogue line to database history
                    saveDialogueToDb(bubble, sourceLangName, targetLangName)
                }
                is TranslationResult.Error -> {
                    _serviceError.value = result.errorMessage
                }
            }
        }
    }

    private fun speakInTargetVoice(text: String, localeCode: String) {
        if (textToSpeech == null) {
            initializeSpeech()
        }
        if (!isTtsReady || textToSpeech == null) {
            Log.d(tag, "TTS is currently initializing.")
            return
        }
        try {
            val locale = if (localeCode.contains("_")) {
                val parts = localeCode.split("_")
                Locale(parts[0], parts[1])
            } else {
                Locale(localeCode)
            }
            textToSpeech?.setLanguage(locale)
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ConversationSpeak")
        } catch (e: Throwable) {
            Log.e(tag, "Failed to output TTS feedback", e)
        }
    }

    private fun saveDialogueToDb(bubble: ConversationBubble, source: String, target: String) {
        viewModelScope.launch {
            try {
                val dbTranslation = Translation(
                    sourceText = bubble.originalText,
                    translatedText = bubble.translatedText,
                    sourceLanguage = source,
                    targetLanguage = target,
                    translationMode = "conversation",
                    speakerLabel = if (bubble.speaker == ActiveSpeaker.SPEAKER_A) "Speaker A" else "Speaker B",
                    conversationId = _currentConversationId.value,
                    category = "Conversation Flow"
                )
                repository.insertTranslation(dbTranslation)
            } catch (e: Throwable) {
                Log.e(tag, "Failed to write dialog to database", e)
            }
        }
    }

    fun stopSpeaking() {
        try {
            textToSpeech?.stop()
        } catch (t: Throwable) {
            Log.e(tag, "Failed to stop speaking safely", t)
        }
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

enum class ActiveSpeaker {
    SPEAKER_A,
    SPEAKER_B
}

data class ConversationBubble(
    val id: String,
    val speaker: ActiveSpeaker,
    val originalText: String,
    val translatedText: String,
    val sourceLangEmoji: String,
    val targetLangEmoji: String,
    val timestamp: Long = System.currentTimeMillis()
)
