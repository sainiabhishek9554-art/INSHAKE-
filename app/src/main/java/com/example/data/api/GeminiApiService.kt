package com.example.data.api

import com.example.BuildConfig
import com.example.data.model.GenerateContentRequest
import com.example.data.model.GenerateContentResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Streaming
import java.util.concurrent.TimeUnit

interface GeminiApiService {
    @POST("v1beta/models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse

    @POST("v1beta/models/{model}:streamGenerateContent?alt=sse")
    @Streaming
    suspend fun streamGenerateContent(
        @Path("model") model: String,
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): ResponseBody
}

class FastNetworkAndRetryInterceptor : okhttp3.Interceptor {
    override fun intercept(chain: okhttp3.Interceptor.Chain): okhttp3.Response {
        val request = chain.request()
        try {
            val response = chain.proceed(request)
            if (response.isSuccessful || (response.code in 400..499 && response.code != 429)) {
                return response
            }
            response.close()
        } catch (e: Exception) {
            if (e is java.io.EOFException) throw e
        }

        // Fast immediate second attempt without blocking thread sleeps
        return chain.proceed(request)
    }
}

object GeminiApiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"
    private const val PREFS_NAME = "gemini_api_client_prefs"
    private const val KEY_CUSTOM_API_KEY = "custom_gemini_api_key"

    private var customApiKey: String? = null
    private var appContext: android.content.Context? = null

    val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val connectionPool = okhttp3.ConnectionPool(10, 5, TimeUnit.MINUTES)

    private val okHttpClient = OkHttpClient.Builder()
        .connectionPool(connectionPool)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor(FastNetworkAndRetryInterceptor())
        .build()

    fun initialize(context: android.content.Context) {
        appContext = context.applicationContext
        try {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            val savedKey = prefs.getString(KEY_CUSTOM_API_KEY, null)
            if (!savedKey.isNullOrBlank()) {
                customApiKey = savedKey.trim()
            }
        } catch (_: Throwable) {}
    }

    fun warmUpConnection() {
        // Asynchronously warm up the connection pool and DNS cache
        try {
            val request = okhttp3.Request.Builder()
                .url(BASE_URL)
                .head()
                .build()
            okHttpClient.newCall(request).enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    response.close()
                }
            })
        } catch (_: Throwable) {}
    }

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }

    fun setApiKey(key: String, context: android.content.Context? = null) {
        val trimmed = key.trim()
        customApiKey = trimmed
        val ctx = context?.applicationContext ?: appContext
        try {
            ctx?.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                ?.edit()
                ?.putString(KEY_CUSTOM_API_KEY, trimmed)
                ?.apply()
        } catch (_: Throwable) {}
    }

    fun getApiKey(context: android.content.Context? = null): String {
        val custom = customApiKey
        if (!custom.isNullOrBlank()) {
            return custom
        }
        val ctx = context?.applicationContext ?: appContext
        if (ctx != null) {
            try {
                val saved = ctx.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
                    .getString(KEY_CUSTOM_API_KEY, null)
                if (!saved.isNullOrBlank()) {
                    customApiKey = saved.trim()
                    return saved.trim()
                }
            } catch (_: Throwable) {}
        }
        return try {
            val buildConfigKey = BuildConfig.GEMINI_API_KEY
            if (buildConfigKey.isNotBlank() && buildConfigKey != "MY_GEMINI_API_KEY") buildConfigKey else ""
        } catch (_: Exception) {
            ""
        }
    }

    fun isApiKeyConfigured(context: android.content.Context? = null): Boolean {
        val key = getApiKey(context)
        return key.isNotBlank() && key != "MY_GEMINI_API_KEY"
    }

    /**
     * Pings the Gemini API with a test probe to verify API key validity and network connection.
     */
    suspend fun testConnection(testKey: String): Result<String> {
        val keyToTest = testKey.trim().ifEmpty { getApiKey() }
        if (keyToTest.isBlank() || keyToTest == "MY_GEMINI_API_KEY") {
            return Result.failure(IllegalStateException("API Key is empty or placeholder."))
        }
        return try {
            val testRequest = GenerateContentRequest(
                contents = listOf(
                    com.example.data.model.GeminiContent(
                        parts = listOf(com.example.data.model.GeminiPart(text = "Hello! Echo 'OK' if you can read this."))
                    )
                ),
                generationConfig = com.example.data.model.GeminiGenerationConfig(maxOutputTokens = 10)
            )
            val response = service.generateContent("gemini-flash-latest", keyToTest, testRequest)
            val reply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "Connected"
            Result.success("Success: $reply")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

