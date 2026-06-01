package com.example.data.model

data class Language(
    val name: String,
    val code: String, // STT locale code e.g. "en-US", "bn-BD", "ar-EG"
    val ttsLocale: String, // Code for standard TTS
    val flagEmoji: String,
    val isFrequent: Boolean = false
)

data class Dialect(
    val name: String,
    val description: String,
    val baseLanguageCode: String,
    val tag: String
)

object LanguageHelper {
    val languages = listOf(
        Language("Auto-Detect", "auto", "en", "🔍", isFrequent = true),
        Language("English (US)", "en-US", "en_US", "🇺🇸", isFrequent = true),
        Language("English (UK)", "en-GB", "en_GB", "🇬🇧"),
        Language("Bengali (Bangladesh)", "bn-BD", "bn", "🇧🇩", isFrequent = true),
        Language("Bengali (India)", "bn-IN", "bn", "🇮🇳"),
        Language("Spanish (Spain)", "es-ES", "es", "🇪🇸", isFrequent = true),
        Language("Spanish (LatAm)", "es-MX", "es", "🇲🇽"),
        Language("Arabic (Egypt)", "ar-EG", "ar", "🇪🇬", isFrequent = true),
        Language("Arabic (Saudi Arabia)", "ar-SA", "ar", "🇸🇦"),
        Language("Hindi", "hi-IN", "hi", "🇮🇳", isFrequent = true),
        Language("Urdu", "ur-PK", "ur", "🇵🇰", isFrequent = true),
        Language("French", "fr-FR", "fr", "🇫🇷", isFrequent = true),
        Language("German", "de-DE", "de", "🇩🇪"),
        Language("Japanese", "ja-JP", "ja", "🇯🇵", isFrequent = true),
        Language("Chinese (Mandarin)", "zh-CN", "zh", "🇨🇳", isFrequent = true),
        Language("Portuguese", "pt-PT", "pt", "🇵🇹"),
        Language("Russian", "ru-RU", "ru", "🇷🇺"),
        Language("Italian", "it-IT", "it", "🇮🇹"),
        Language("Turkish", "tr-TR", "tr", "🇹🇷"),
        Language("Korean", "ko-KR", "ko", "🇰🇷", isFrequent = true),
        Language("Vietnamese", "vi-VN", "vi", "🇻🇳"),
        Language("Thai (Thailand)", "th-TH", "th", "🇹🇭", isFrequent = true),
        Language("Malay (Malaysia)", "ms-MY", "ms", "🇲🇾", isFrequent = true),
        Language("Indonesian (Indonesia)", "id-ID", "id", "🇮🇩", isFrequent = true),
        Language("Dutch", "nl-NL", "nl", "🇳🇱"),
        Language("Swedish", "sv-SE", "sv", "🇸🇪"),
        Language("Polish", "pl-PL", "pl", "🇵🇱")
    )

    val dialects = listOf(
        Dialect("Standard / General", "Neutral modern standard pronunciation", "all", "Standard"),
        Dialect("Sylheti Style", "Northeastern regional dialect of Bangla, widely spoken in Sylhet, UK and US", "bn-BD", "Sylheti"),
        Dialect("Chittagonian Style", "Maritime regional Bengali variant spoken in Chittagong, distinct phonology", "bn-BD", "Chittagonian"),
        Dialect("Noakhali Style", "Southeastern colloquial variant of Bengali with distinct vowel changes", "bn-BD", "Noakhali"),
        Dialect("Gulf Arabic Accent", "Regional Arabic dialect spoken in Saudi Arabia, UAE, Qatar, Kuwait", "ar-SA", "Gulf"),
        Dialect("Egyptian Arabic Accent", "Most widely understood Arabic dialect with distinct G-sounds", "ar-EG", "Egyptian"),
        Dialect("Bhojpuri / Hindi Accent", "Regional Hindi variant widely spoken in East India", "hi-IN", "Bhojpuri"),
        Dialect("Lahori Urdu Accent", "North-central Pakistani colloquial variant of Urdu", "ur-PK", "Lahori"),
        Dialect("British Received Pronunciation", "Queen's English/received accent of the United Kingdom", "en-GB", "RP"),
        Dialect("American Southern Accent", "Southern colloquial, colorful slang and diphthongs", "en-US", "Southern"),
        
        // Indonesian regional accents/slang
        Dialect("Jakarta Gaul Slang", "Modern Indonesian street style and popular urban slang", "id-ID", "Jakarta Gaul"),
        Dialect("Javanese Accent style", "Indonesian spoken with regional Javanese accent features and loanwords", "id-ID", "Javanese"),
        Dialect("Sundanese Melodic style", "Colloquial Indonesian mixed with Sundanese phrase endings and intonation", "id-ID", "Sundanese"),
        
        // Malaysian regional accents/dialects
        Dialect("Standard Malaysian BM", "Official formal Bahasa Melayu as spoken in educational and news environments", "ms-MY", "Standard BM"),
        Dialect("Baso Kelate (Kelantanese)", "Highly distinct, fast regional Malay dialect of Kelantan with unique vowels", "ms-MY", "Kelantanese"),
        Dialect("Pelat Utara (Kedahan)", "Colloquial northern Malaysian dialect with distinct accent and vocabulary", "ms-MY", "Kedahan"),
        
        // Thai regional dialects
        Dialect("Bangkok Central Thai", "Official administrative Thai accents, standard tones, and polite structures", "th-TH", "Central Thai"),
        Dialect("Isan Style (Northeastern)", "Spoken in northeastern Thailand with strong Lao linguistic similarities", "th-TH", "Isan Thai"),
        Dialect("Lanna Style (Northern)", "Musical, slow-paced dialect of Chiang Mai and northern provinces", "th-TH", "Northern Thai"),
        Dialect("Dambro Style (Southern)", "Rapidly spoken colloquial dialect of Southern Thailand with local abbreviations", "th-TH", "Southern Thai")
    )

    fun getLanguageByCode(code: String): Language {
        return languages.find { it.code == code } ?: Language("Unknown", code, "en", "🏳️")
    }
}
