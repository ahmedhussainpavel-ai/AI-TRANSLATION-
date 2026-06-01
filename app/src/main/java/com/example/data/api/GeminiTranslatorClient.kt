package com.example.data.api

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

class GeminiTranslatorClient {

    private val apiKey: String = BuildConfig.GEMINI_API_KEY
    private val modelName = "gemini-3.5-flash"
    private val tag = "GeminiTranslatorClient"

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .certificatePinner(com.example.security.EnterpriseSecurityGateway.getSecureCertificatePinner())
        .build()

    private val mediaTypeJson = "application/json; charset=utf-8".toMediaType()

    class TransientApiException(message: String) : java.io.IOException(message)

    init {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.e(tag, "Gemini API key is not configured or holds default placeholder! Make sure it is entered in the AI Studio Secrets Panel.")
        }
    }

    private suspend fun <T> runWithRetry(
        maxAttempts: Int = 3,
        initialDelayMs: Long = 1000L,
        factor: Double = 2.0,
        shouldRetry: (Throwable) -> Boolean = { it is java.io.IOException || it is TransientApiException },
        block: suspend () -> T
    ): T {
        var currentDelay = initialDelayMs
        for (attempt in 1..maxAttempts) {
            try {
                return block()
            } catch (t: Throwable) {
                if (attempt == maxAttempts || !shouldRetry(t)) {
                    throw t
                }
                Log.w(tag, "Attempt $attempt failed with: ${t.localizedMessage ?: t.message}. Retrying in ${currentDelay}ms...", t)
                delay(currentDelay)
                currentDelay = (currentDelay * factor).toLong()
            }
        }
        throw RuntimeException("All retries exhausted")
    }

    /**
     * Translates input text from any source language (with optional custom dialects)
     * to a target language with high contextual accuracy, slang preservation, and idiom support.
     */
    suspend fun translate(
        text: String,
        sourceLanguage: String,
        targetLanguage: String,
        sourceDialect: String? = null
    ): TranslationResult = withContext(Dispatchers.IO) {
        if (!com.example.security.EnterpriseSecurityGateway.validateGatewayPayload(text)) {
            return@withContext TranslationResult.Error("Request blocked by enterprise security gateway constraints.")
        }

        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext TranslationResult.Error("API Key is missing. Please add your GEMINI_API_KEY in the AI Studio Secrets panel.")
        }

        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"

            // Detailed translation guidelines in System Instruction
            val systemInstructionText = """
                You are Global AI Voice's core, an enterprise-grade translation specialist. 
                Your task is to translate the source text from '$sourceLanguage' ${if (sourceDialect != null) "(specifically using '$sourceDialect' dialect/accent regional features)" else ""} to '$targetLanguage'.
                
                Adhere to these developer-grade constraints:
                1. Context and Slang: Retain informal meaning, cultural idioms, street slang, and natural phrasing. Do not translate wood-for-word if it breaks localized fluency.
                2. Intonation and Dialects: If regional Bangla dialects (like Sylheti, Noakhali, Chittagonian) or Arabic / Hindi / English regional accents are involved, adapt the phonetic inaccuracies of transcribers into correct, beautifully phrased target translations.
                3. Respond with a direct, single JSON format matching this SCHEMA:
                   {
                     "detectedLanguage": "The language detected, format: English Name",
                     "translatedText": "The fully translated content only",
                     "explanation": "Brief context-aware grammar/slang tip (1 sentence) or empty",
                     "confidence": 0.95
                   }
                4. Do NOT include markdown wrap (like ```json ... ```) or external text, just the valid raw JSON string.
            """.trimIndent()

            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", "Translate this text: \"$text\"")
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstructionText)
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.3)
                })
            }

            val requestBody = requestJson.toString().toRequestBody(mediaTypeJson)
            val request = Request.Builder()
                .url(endpoint)
                .post(requestBody)
                .build()

            runWithRetry {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val code = response.code
                        val errMsg = "HTTP Error: Code $code, Message: ${response.message}"
                        Log.e(tag, errMsg)
                        if (code == 429 || code >= 500) {
                            throw TransientApiException(errMsg)
                        }
                        return@runWithRetry TranslationResult.Error(errMsg)
                    }

                    val bodyString = response.body?.string() ?: return@runWithRetry TranslationResult.Error("Empty API response body.")
                    val responseJson = JSONObject(bodyString)
                    val candidates = responseJson.optJSONArray("candidates")
                    if (candidates == null || candidates.length() == 0) {
                        return@runWithRetry TranslationResult.Error("No translation candidates returned from Gemini.")
                    }

                    val content = candidates.getJSONObject(0).getJSONObject("content")
                    val textPart = content.getJSONArray("parts").getJSONObject(0).getString("text")

                    // Parse the internal structured JSON payload
                    val parsedPayload = JSONObject(textPart)
                    val detected = parsedPayload.optString("detectedLanguage", sourceLanguage)
                    val translated = parsedPayload.getString("translatedText")
                    val exp = parsedPayload.optString("explanation", "")
                    val conf = parsedPayload.optDouble("confidence", 1.0)

                    TranslationResult.Success(
                        originalText = text,
                        translatedText = translated,
                        detectedLanguage = detected,
                        contextNote = exp,
                        confidence = conf
                    )
                }
            }
        } catch (e: java.net.UnknownHostException) {
            Log.e(tag, "DNS Lookup failed / Offline mode detected", e)
            com.example.security.TelemetryDiagnostics.reportException(e, "DNS_Lookup_Failed")
            TranslationResult.Error("Network unreachable. Please check your internet connection and try again.")
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(tag, "Server connection timed out", e)
            com.example.security.TelemetryDiagnostics.reportException(e, "Socket_Timeout")
            TranslationResult.Error("Request timed out. Please check your network speed or try again.")
        } catch (e: Exception) {
            Log.e(tag, "Translation triggered an exception", e)
            com.example.security.TelemetryDiagnostics.reportException(e, "Translation_Exception_General")
            TranslationResult.Error(e.localizeOrMessage())
        }
    }

    /**
     * Camera OCR and Image translator. Translates text identified in a photo bitmap.
     */
    suspend fun translateImage(
        bitmap: Bitmap,
        targetLanguage: String
    ): TranslationResult = withContext(Dispatchers.IO) {
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext TranslationResult.Error("API Key missing. Enter key in Secrets panel.")
        }

        try {
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"
            val base64Image = bitmap.toBase64()

            val systemInstructionText = """
                You are a multimodal OCR and real-time document/image translation agent.
                Read the image provided, recognize the language and text from the image, and translate it to '$targetLanguage'.
                
                Respond with a direct raw JSON output matching this strict SCHEMA:
                {
                  "detectedLanguage": "The language detected in the image",
                  "originalText": "The exact OCR text transcribed from the image",
                  "translatedText": "The document translation in the target language keeping structure",
                  "contextNote": "A short sentence highlighting context/slang or layout tips",
                  "confidence": 0.95
                }
                Do not include markdown wraps or external text.
            """.trimIndent()

            val requestJson = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", "Transcribe and translate everything to '$targetLanguage'")
                            })
                            put(JSONObject().apply {
                                put("inlineData", JSONObject().apply {
                                    put("mimeType", "image/jpeg")
                                    put("data", base64Image)
                                })
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemInstructionText)
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.2)
                })
            }

            val requestBody = requestJson.toString().toRequestBody(mediaTypeJson)
            val request = Request.Builder()
                .url(endpoint)
                .post(requestBody)
                .build()

            runWithRetry {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val code = response.code
                        val errMsg = "OCR API Http failed: code $code, message: ${response.message}"
                        Log.e(tag, errMsg)
                        if (code == 429 || code >= 500) {
                            throw TransientApiException(errMsg)
                        }
                        return@runWithRetry TranslationResult.Error("OCR API failed: code ${response.code}")
                    }

                    val bodyString = response.body?.string() ?: return@runWithRetry TranslationResult.Error("OCR Response is empty.")
                    val responseJson = JSONObject(bodyString)
                    val candidates = responseJson.optJSONArray("candidates")
                    if (candidates == null || candidates.length() == 0) {
                        return@runWithRetry TranslationResult.Error("No multimodal candidates generated.")
                    }

                    val textPart = candidates.getJSONObject(0).getJSONObject("content")
                        .getJSONArray("parts").getJSONObject(0).getString("text")

                    val parsedPayload = JSONObject(textPart)
                    val originalText = parsedPayload.optString("originalText", "")
                    val translatedText = parsedPayload.optString("translatedText", "")
                    val detectedLanguage = parsedPayload.optString("detectedLanguage", "Unknown")
                    val contextNote = parsedPayload.optString("contextNote", "")
                    val confidence = parsedPayload.optDouble("confidence", 0.9)

                    TranslationResult.Success(
                        originalText = originalText,
                        translatedText = translatedText,
                        detectedLanguage = detectedLanguage,
                        contextNote = contextNote,
                        confidence = confidence
                    )
                }
            }
        } catch (e: java.net.UnknownHostException) {
            Log.e(tag, "DNS Lookup failed / Offline mode detected during OCR", e)
            com.example.security.TelemetryDiagnostics.reportException(e, "OCR_DNS_Lookup_Failed")
            TranslationResult.Error("Network unreachable. Please check your internet connection and try again.")
        } catch (e: java.net.SocketTimeoutException) {
            Log.e(tag, "Server connection timed out during OCR", e)
            com.example.security.TelemetryDiagnostics.reportException(e, "OCR_Socket_Timeout")
            TranslationResult.Error("Request timed out. Please check your connection speed or try again.")
        } catch (e: Exception) {
            Log.e(tag, "Multimodal OCR translation exception", e)
            com.example.security.TelemetryDiagnostics.reportException(e, "OCR_Translation_Exception_General")
            TranslationResult.Error("OCR Error: " + e.localizeOrMessage())
        }
    }

    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        this.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }

    private fun Throwable.localizeOrMessage(): String {
        return this.localizedMessage ?: this.message ?: "Unknown socket error"
    }
}

sealed class TranslationResult {
    data class Success(
        val originalText: String,
        val translatedText: String,
        val detectedLanguage: String,
        val contextNote: String = "",
        val confidence: Double = 0.95
    ) : TranslationResult()

    data class Error(val errorMessage: String) : TranslationResult()
}
