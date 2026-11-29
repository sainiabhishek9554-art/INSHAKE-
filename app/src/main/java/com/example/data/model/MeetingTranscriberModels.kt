package com.example.data.model

/**
 * Enhanced Data Models for the Universal Meeting Transcriber & Live Travel Interpreter.
 */
data class MeetingTranscriptItem(
    val id: String,
    val speakerName: String,
    val speakerRole: String, // e.g. "Foreign Speaker (🇯🇵 Japanese)", "My Voice (🇺🇸 English)"
    val timestamp: String,
    val originalText: String,
    val originalLang: String,
    val translatedText: String,
    val targetLang: String,
    val phoneticRomanization: String = "",
    val isForeignSpeaker: Boolean = false,
    val isPinned: Boolean = false,
    val confidenceScore: Float = 0.98f
)

data class MeetingSummary(
    val executiveSummary: String,
    val keyDecisions: List<String>,
    val actionItems: List<String>,
    val speakerContributions: String,
    val sentimentTone: String = "Productive & Decisive",
    val languagesDetected: List<String> = emptyList(),
    val keyTopics: List<String> = emptyList(),
    val generatedTimestamp: String = ""
)

data class UniversalLanguage(
    val id: String,
    val name: String,
    val nativeScript: String,
    val country: String,
    val flag: String,
    val localeTag: String, // e.g. "ja-JP", "en-US", "hi-IN"
    val sampleGreeting: String = "Hello",
    val isAutoDetect: Boolean = false
)

data class TravelPhraseItem(
    val id: String,
    val category: String, // e.g. "Essentials", "Directions", "Dining", "Emergency", "Hotel", "Shopping", "Business"
    val englishText: String,
    val icon: String = "💬"
)

data class CountryTravelPreset(
    val id: String,
    val countryName: String,
    val flag: String,
    val primaryLanguage: String,
    val nativeName: String,
    val localeTag: String,
    val quickDescription: String,
    val sampleGreetings: List<String>
)
