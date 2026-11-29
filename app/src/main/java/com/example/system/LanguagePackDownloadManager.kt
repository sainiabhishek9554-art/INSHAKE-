package com.example.system

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

data class LanguagePackDownloadState(
    val languageCode: String,
    val progress: Float = 0f,
    val isDownloading: Boolean = false,
    val isDownloaded: Boolean = false
)

object LanguagePackDownloadManager {

    private val _downloadStates = MutableStateFlow<Map<String, LanguagePackDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, LanguagePackDownloadState>> = _downloadStates.asStateFlow()

    private val activeDownloads = ConcurrentHashMap<String, Boolean>()

    suspend fun downloadLanguagePack(languageCode: String, onProgress: (Float) -> Unit = {}, onComplete: () -> Unit = {}) {
        if (activeDownloads[languageCode] == true || _downloadStates.value[languageCode]?.isDownloaded == true) {
            return
        }
        
        activeDownloads[languageCode] = true
        updateState(languageCode, progress = 0f, isDownloading = true, isDownloaded = false)

        var currentProgress = 0f
        while (currentProgress < 1.0f) {
            delay((150..350).random().toLong()) // Simulate network download
            currentProgress += (5..20).random().toFloat() / 100f
            if (currentProgress > 1.0f) currentProgress = 1.0f
            
            updateState(languageCode, progress = currentProgress, isDownloading = true, isDownloaded = false)
            onProgress(currentProgress)
        }

        activeDownloads.remove(languageCode)
        updateState(languageCode, progress = 1.0f, isDownloading = false, isDownloaded = true)
        onComplete()
    }

    private fun updateState(languageCode: String, progress: Float, isDownloading: Boolean, isDownloaded: Boolean) {
        val currentMap = _downloadStates.value.toMutableMap()
        currentMap[languageCode] = LanguagePackDownloadState(languageCode, progress, isDownloading, isDownloaded)
        _downloadStates.value = currentMap
    }
    
    fun getPackState(languageCode: String): LanguagePackDownloadState {
        return _downloadStates.value[languageCode] ?: LanguagePackDownloadState(languageCode)
    }
}
