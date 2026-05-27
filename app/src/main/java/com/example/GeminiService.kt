package com.example

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log

// --- Common Data Classes ---

@Serializable
data class GenerateContentRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null,
    val tools: List<JsonObject>? = null,
    val systemInstruction: Content? = null
)

@Serializable
data class Content(
    val parts: List<Part>
)

@Serializable
data class Part(
    val text: String? = null
)

@Serializable
data class ResponseFormat(
    val text: ResponseFormatText? = null
)

@Serializable
data class ResponseFormatText(
    val mimeType: String,
    val schema: JsonObject? = null
)

@Serializable
data class GenerationConfig(
    val responseFormat: ResponseFormat? = null,
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null
)

@Serializable
data class GenerateContentResponse(
    val candidates: List<Candidate>
)

@Serializable
data class Candidate(
    val content: Content
)

@Serializable
data class WidgetSchema(
    val initialState: Map<String, String> = emptyMap(),
    val ui: UIElement
)

@Serializable
data class UIElement(
    val type: String, // "Column", "Row", "Text", "Button"
    val text: String? = null,
    val bindText: String? = null,
    val action: String? = null, // e.g. "APPEND:display:7"
    val children: List<UIElement>? = null,
    val weight: Float? = null,
    val backgroundColor: String? = null,
    val textColor: String? = null,
    val fontSize: Int? = null,
    val padding: Int? = null,
    val cornerRadius: Int? = null,
    val fillMaxWidth: Boolean? = null,
    val fillMaxHeight: Boolean? = null,
    val horizontalAlignment: String? = null, // "CenterHorizontally", "Start", "End"
    val verticalAlignment: String? = null // "CenterVertically", "Top", "Bottom"
)

// --- Retrofit Setup ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-2.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    val service: GeminiApiService by lazy {
        val json = Json { ignoreUnknownKeys = true }
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        retrofit.create(GeminiApiService::class.java)
    }
}

// --- Usage Example ---

suspend fun generateDynamicWidget(prompt: String): String = withContext(Dispatchers.IO) {
    val apiKey = BuildConfig.GEMINI_API_KEY
    if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
        throw IllegalStateException("API Key is missing. Please set GEMINI_API_KEY in the Secrets panel.")
    }

    val request = GenerateContentRequest(
        contents = listOf(Content(
            parts = listOf(Part(text = prompt))
        )),
        systemInstruction = Content(
            parts = listOf(Part(text = """
                You are an expert app designer and developer building a Server-Driven UI widget for Android.
        The user will describe a widget they want on their home screen.
        Generate ONLY valid JSON matching this schema:
        {
          "initialState": { "state_key_1": "default_value" },
          "ui": {
            "type": "Column" | "Row" | "Text" | "Button",
            "text": "Static text",
            "bindText": "state_key_to_display", 
            "action": "APPEND:key:val" | "CLEAR:key" | "SET:key:val" | "CALCULATE:key",
            "children": [ ... ],
            "weight": 1.0,
            "backgroundColor": "#1E1E1E",
            "textColor": "#FFFFFF",
            "fontSize": 24,
            "padding": 8,
            "cornerRadius": 16,
            "fillMaxWidth": true,
            "fillMaxHeight": true,
            "horizontalAlignment": "CenterHorizontally" | "Start" | "End",
            "verticalAlignment": "CenterVertically" | "Top" | "Bottom"
          }
        }
        Do not output any markdown formatting, only the raw JSON.
        Actions for Button:
        - APPEND:state_key:value (appends value to state)
        - CLEAR:state_key (clears state)
        - SET:state_key:value (sets state)
        - CALCULATE:state_key (evaluates math expression in state and sets result)
            """.trimIndent()))
        ),
        generationConfig = GenerationConfig(
            temperature = 0.7f
        )
    )
    
    try {
        val response = RetrofitClient.service.generateContent(apiKey, request)
        response.candidates.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: throw Exception("Empty response from Gemini")
    } catch (e: retrofit2.HttpException) {
        val errorBody = e.response()?.errorBody()?.string() ?: ""
        throw Exception("API Error: ${e.code()} $errorBody", e)
    } catch (e: Exception) {
        throw Exception("Network Error: ${e.message}", e)
    }
}
