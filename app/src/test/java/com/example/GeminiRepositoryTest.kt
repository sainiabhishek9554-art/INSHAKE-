package com.example

import com.example.data.api.GeminiApiClient
import com.example.data.api.GeminiApiService
import com.example.data.model.GeminiCandidate
import com.example.data.model.GeminiContent
import com.example.data.model.GeminiPart
import com.example.data.model.GenerateContentRequest
import com.example.data.model.GenerateContentResponse
import com.example.data.repository.GeminiRepository
import com.example.data.repository.GeminiRepositoryImpl
import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiRepositoryTest {

    private class FakeGeminiApiService(
        private val mockResponseText: String = "Hello from Gemini AI"
    ) : GeminiApiService {
        override suspend fun generateContent(
            model: String,
            apiKey: String,
            request: GenerateContentRequest
        ): GenerateContentResponse {
            return GenerateContentResponse(
                candidates = listOf(
                    GeminiCandidate(
                        content = GeminiContent(
                            parts = listOf(GeminiPart(text = mockResponseText))
                        )
                    )
                )
            )
        }

        override suspend fun streamGenerateContent(
            model: String,
            apiKey: String,
            request: GenerateContentRequest
        ): ResponseBody {
            throw UnsupportedOperationException("Streaming not used in this test")
        }
    }

    @Test
    fun testGenerateTextSuccess() = runBlocking {
        GeminiApiClient.setApiKey("test_mock_api_key_12345")
        val fakeService = FakeGeminiApiService("Simulated AI response")
        val repository: GeminiRepository = GeminiRepositoryImpl(fakeService)

        val result = repository.generateText("Say hello")
        assertTrue(result.isSuccess)
        assertEquals("Simulated AI response", result.getOrNull())
    }

    @Test
    fun testApiKeyConfiguration() {
        GeminiApiClient.setApiKey("valid_sample_key")
        val repository: GeminiRepository = GeminiRepositoryImpl(FakeGeminiApiService())
        assertTrue(repository.isApiKeyConfigured())
        assertEquals("valid_sample_key", repository.getApiKey())
    }
}
