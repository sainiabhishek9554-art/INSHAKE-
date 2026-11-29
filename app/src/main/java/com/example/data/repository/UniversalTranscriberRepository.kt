package com.example.data.repository

import com.example.data.model.CountryTravelPreset
import com.example.data.model.TravelPhraseItem
import com.example.data.model.UniversalLanguage

object UniversalTranscriberRepository {

    val AUTO_DETECT_LANGUAGE = UniversalLanguage(
        id = "auto_detect",
        name = "Auto-Detect Language",
        nativeScript = "✨ Auto-Sense Any Language",
        country = "Global AI",
        flag = "🌐",
        localeTag = "en-US",
        sampleGreeting = "Auto Listen",
        isAutoDetect = true
    )

    val allLanguages: List<UniversalLanguage> = listOf(
        AUTO_DETECT_LANGUAGE,
        // East Asia & Pacific
        UniversalLanguage("ja", "Japanese", "日本語 (にほんご)", "Japan", "🇯🇵", "ja-JP", "こんにちは (Konnichiwa)"),
        UniversalLanguage("zh_cn", "Mandarin Chinese (Simplified)", "中文 (简体)", "China", "🇨🇳", "zh-CN", "你好 (Nǐ hǎo)"),
        UniversalLanguage("zh_tw", "Mandarin Chinese (Traditional)", "中文 (繁體)", "Taiwan", "🇹🇼", "zh-TW", "您好 (Nín hǎo)"),
        UniversalLanguage("ko", "Korean", "한국어 (Hangul)", "South Korea", "🇰🇷", "ko-KR", "안녕하세요 (Annyeonghaseyo)"),
        UniversalLanguage("vi", "Vietnamese", "Tiếng Việt", "Vietnam", "🇻🇳", "vi-VN", "Xin chào"),
        UniversalLanguage("th", "Thai", "ภาษาไทย", "Thailand", "🇹🇭", "th-TH", "สวัสดี (Sawatdee)"),
        UniversalLanguage("id", "Indonesian", "Bahasa Indonesia", "Indonesia", "🇮🇩", "id-ID", "Halo / Selamat pagi"),
        UniversalLanguage("ms", "Malay", "Bahasa Melayu", "Malaysia", "🇲🇾", "ms-MY", "Selamat sejahtera"),
        UniversalLanguage("tl", "Filipino / Tagalog", "Wikang Filipino", "Philippines", "🇵🇭", "tl-PH", "Kamusta"),

        // Americas & English
        UniversalLanguage("en_us", "English (US)", "American English", "United States", "🇺🇸", "en-US", "Hello / What's up"),
        UniversalLanguage("en_uk", "English (UK)", "British English", "United Kingdom", "🇬🇧", "en-GB", "Cheers / Good day"),
        UniversalLanguage("en_au", "English (Australia)", "Aussie English", "Australia", "🇦🇺", "en-AU", "G'day mate"),
        UniversalLanguage("es_mx", "Spanish (Latin America / Mexico)", "Español Mexicano", "Mexico", "🇲🇽", "es-MX", "¡Hola! ¿Qué onda?"),
        UniversalLanguage("es_es", "Spanish (Spain)", "Castellano", "Spain", "🇪🇸", "es-ES", "¡Hola! ¿Qué tal?"),
        UniversalLanguage("pt_br", "Portuguese (Brazil)", "Português Brasileiro", "Brazil", "🇧🇷", "pt-BR", "Olá! Tudo bem?"),
        UniversalLanguage("pt_pt", "Portuguese (Portugal)", "Português Europeu", "Portugal", "🇵🇹", "pt-PT", "Olá! Como está?"),

        // Europe
        UniversalLanguage("fr", "French", "Français", "France", "🇫🇷", "fr-FR", "Bonjour / Salut"),
        UniversalLanguage("de", "German", "Deutsch", "Germany", "🇩🇪", "de-DE", "Guten Tag / Hallo"),
        UniversalLanguage("it", "Italian", "Italiano", "Italy", "🇮🇹", "it-IT", "Ciao / Buongiorno"),
        UniversalLanguage("ru", "Russian", "Русский язык", "Russia", "🇷🇺", "ru-RU", "Привет / Здравствуйте"),
        UniversalLanguage("nl", "Dutch", "Nederlands", "Netherlands", "🇳🇱", "nl-NL", "Hallo / Goedemorgen"),
        UniversalLanguage("sv", "Swedish", "Svenska", "Sweden", "🇸🇪", "sv-SE", "Hej / Hallå"),
        UniversalLanguage("no", "Norwegian", "Norsk", "Norway", "🇳🇴", "no-NO", "Hei / God dag"),
        UniversalLanguage("da", "Danish", "Dansk", "Denmark", "🇩🇰", "da-DK", "Hej / Goddag"),
        UniversalLanguage("fi", "Finnish", "Suomi", "Finland", "🇫🇮", "fi-FI", "Hei / Päivää"),
        UniversalLanguage("pl", "Polish", "Polski", "Poland", "🇵🇱", "pl-PL", "Cześć / Dzień dobry"),
        UniversalLanguage("uk", "Ukrainian", "Українська мова", "Ukraine", "🇺🇦", "uk-UA", "Привіт / Добрий день"),
        UniversalLanguage("el", "Greek", "Ελληνικά", "Greece", "🇬🇷", "el-GR", "Γειά σας (Geia sas)"),
        UniversalLanguage("tr", "Turkish", "Türkçe", "Turkey", "🇹🇷", "tr-TR", "Merhaba / Selam"),
        UniversalLanguage("cs", "Czech", "Čeština", "Czech Republic", "🇨🇿", "cs-CZ", "Ahoj / Dobrý den"),
        UniversalLanguage("ro", "Romanian", "Română", "Romania", "🇷🇴", "ro-RO", "Salut / Bună ziua"),
        UniversalLanguage("hu", "Hungarian", "Magyar", "Hungary", "🇭🇺", "hu-HU", "Szia / Jó napot"),

        // Middle East & Africa
        UniversalLanguage("ar_sa", "Arabic (Saudi / Gulf)", "العربية الخليجية", "Saudi Arabia", "🇸🇦", "ar-SA", "مرحباً / السلام عليكم"),
        UniversalLanguage("ar_ae", "Arabic (UAE / Dubai)", "العربية الإماراتية", "United Arab Emirates", "🇦🇪", "ar-AE", "أهلاً وسهلاً"),
        UniversalLanguage("ar_eg", "Arabic (Egypt)", "العامية المصرية", "Egypt", "🇪🇬", "ar-EG", "أهلاً يا باشا / إزيك"),
        UniversalLanguage("he", "Hebrew", "עברית", "Israel", "🇮🇱", "he-IL", "שלום (Shalom)"),
        UniversalLanguage("fa", "Persian / Farsi", "فارسی", "Iran", "🇮🇷", "fa-IR", "سلام (Salam)"),
        UniversalLanguage("sw", "Swahili", "Kiswahili", "Kenya / Tanzania", "🇰🇪", "sw-KE", "Jambo / Habari"),

        // India & South Asia
        UniversalLanguage("hi", "Hindi", "हिन्दी", "India", "🇮🇳", "hi-IN", "नमस्ते (Namaste)"),
        UniversalLanguage("haryanvi", "Haryanvi", "हरियाणवी", "India (Haryana/NCR)", "🌾", "hi-IN", "राम राम लाडले!"),
        UniversalLanguage("punjabi", "Punjabi", "ਪੰਜਾਬੀ", "India (Punjab)", "🥁", "pa-IN", "ਸਤਿ ਸ੍ਰੀ ਅਕਾਲ ਜੀ!"),
        UniversalLanguage("bengali", "Bengali", "বাংলা", "India / Bangladesh", "🇮🇳", "bn-IN", "নমস্কার (Nomoshkar)"),
        UniversalLanguage("tamil", "Tamil", "தமிழ்", "India (Tamil Nadu)", "🛕", "ta-IN", "வணக்கம் (Vanakkam)"),
        UniversalLanguage("telugu", "Telugu", "తెలుగు", "India (Telangana/AP)", "💎", "te-IN", "నమస్కారం (Namaskaram)"),
        UniversalLanguage("marathi", "Marathi", "मराठी", "India (Maharashtra)", "🚩", "mr-IN", "नमस्कार (Namaskar)"),
        UniversalLanguage("gujarati", "Gujarati", "ગુજરાતી", "India (Gujarat)", "🪁", "gu-IN", "કેમ છો? (Kem chho?)"),
        UniversalLanguage("kannada", "Kannada", "ಕನ್ನಡ", "India (Karnataka)", "🐘", "kn-IN", "ನಮಸ್ಕಾರ (Namaskara)"),
        UniversalLanguage("malayalam", "Malayalam", "മലയാളം", "India (Kerala)", "🌴", "ml-IN", "നമസ്കാരം (Namaskaram)"),
        UniversalLanguage("urdu", "Urdu", "اردو", "India / Pakistan", "🇵🇰", "ur-PK", "آداب / السلام علیکم"),
        UniversalLanguage("rajasthani", "Rajasthani", "राजस्थानी", "India (Rajasthan)", "🐪", "hi-IN", "खम्मा घणी सा!"),
        UniversalLanguage("bhojpuri", "Bhojpuri", "भोजपुरी", "India (Bihar/UP)", "✨", "hi-IN", "प्रणाम भइया! का हाल बा?")
    )

    val travelPresets: List<CountryTravelPreset> = listOf(
        CountryTravelPreset(
            id = "japan",
            countryName = "Japan (Tokyo/Kyoto/Osaka)",
            flag = "🇯🇵",
            primaryLanguage = "Japanese",
            nativeName = "日本語 (にほんご)",
            localeTag = "ja-JP",
            quickDescription = "Navigate Tokyo subways, order authentic ramen, ask local directions & speak polite keigo.",
            sampleGreetings = listOf("こんにちは (Konnichiwa)", "すみません (Sumimasen)", "いくらですか？ (Ikura desu ka?)")
        ),
        CountryTravelPreset(
            id = "usa_global",
            countryName = "United States / Global Business",
            flag = "🇺🇸",
            primaryLanguage = "English (US)",
            nativeName = "American English",
            localeTag = "en-US",
            quickDescription = "International conferences, tech pitches, hotel check-ins & global business meetings.",
            sampleGreetings = listOf("Hello, pleased to meet you", "Could you please assist me?", "Let's review the agenda")
        ),
        CountryTravelPreset(
            id = "france",
            countryName = "France (Paris/Lyon)",
            flag = "🇫🇷",
            primaryLanguage = "French",
            nativeName = "Français",
            localeTag = "fr-FR",
            quickDescription = "Boutique shopping, French cuisine dining, museum transit & polite Parisian etiquette.",
            sampleGreetings = listOf("Bonjour !", "S'il vous plaît", "L'addition, s'il vous plaît")
        ),
        CountryTravelPreset(
            id = "germany",
            countryName = "Germany (Berlin/Munich)",
            flag = "🇩🇪",
            primaryLanguage = "German",
            nativeName = "Deutsch",
            localeTag = "de-DE",
            quickDescription = "Engineering summits, Autobahn navigation, train booking & precise business dialog.",
            sampleGreetings = listOf("Guten Tag", "Entschuldigung", "Wie viel kostet das?")
        ),
        CountryTravelPreset(
            id = "china",
            countryName = "China (Beijing/Shanghai/Shenzhen)",
            flag = "🇨🇳",
            primaryLanguage = "Mandarin Chinese (Simplified)",
            nativeName = "中文 (普通话)",
            localeTag = "zh-CN",
            quickDescription = "Wholesale markets, tech manufacturing, high-speed rail & WeChat payment queries.",
            sampleGreetings = listOf("你好 (Nǐ hǎo)", "请问多少钱？ (Duōshǎo qián?)", "太好吃了！ (Tài hǎochī le!)")
        ),
        CountryTravelPreset(
            id = "south_korea",
            countryName = "South Korea (Seoul/Busan)",
            flag = "🇰🇷",
            primaryLanguage = "Korean",
            nativeName = "한국어",
            localeTag = "ko-KR",
            quickDescription = "K-culture tours, street food dining, Gangnam tech districts & metro navigation.",
            sampleGreetings = listOf("안녕하세요 (Annyeonghaseyo)", "얼마예요? (Eolmayeyo?)", "감사합니다 (Gamsahamnida)")
        ),
        CountryTravelPreset(
            id = "uae_gulf",
            countryName = "UAE / Gulf (Dubai/Riyadh)",
            flag = "🇦🇪",
            primaryLanguage = "Arabic (UAE / Dubai)",
            nativeName = "العربية",
            localeTag = "ar-AE",
            quickDescription = "Luxury shopping, airport transit, business trade & desert safari communication.",
            sampleGreetings = listOf("مرحباً (Marhaban)", "كم السعر؟ (Kam as-si'r?)", "شكراً جزيلاً (Shukran)")
        ),
        CountryTravelPreset(
            id = "spain",
            countryName = "Spain (Madrid/Barcelona)",
            flag = "🇪🇸",
            primaryLanguage = "Spanish (Spain)",
            nativeName = "Español",
            localeTag = "es-ES",
            quickDescription = "Tapas ordering, beach transit, cultural landmarks & friendly Spanish conversations.",
            sampleGreetings = listOf("¡Hola! Buenos días", "¿Cuánto cuesta?", "¿Dónde está la estación?")
        ),
        CountryTravelPreset(
            id = "italy",
            countryName = "Italy (Rome/Milan/Florence)",
            flag = "🇮🇹",
            primaryLanguage = "Italian",
            nativeName = "Italiano",
            localeTag = "it-IT",
            quickDescription = "Trattoria dining, espresso etiquette, historic museums & Italian fashion boutiques.",
            sampleGreetings = listOf("Buongiorno !", "Un caffè, per favore", "Dov'è il bagno?")
        ),
        CountryTravelPreset(
            id = "india",
            countryName = "India (Multi-Dialect & Hindi)",
            flag = "🇮🇳",
            primaryLanguage = "Hindi",
            nativeName = "हिन्दी",
            localeTag = "hi-IN",
            quickDescription = "Local market bargaining, vibrant transit, regional hospitality & tech enterprise.",
            sampleGreetings = listOf("नमस्ते (Namaste)", "यह कितने का है? (Kitne ka hai?)", "धन्यवाद (Dhanyavaad)")
        ),
        CountryTravelPreset(
            id = "russia",
            countryName = "Russia (Moscow/Saint Petersburg)",
            flag = "🇷🇺",
            primaryLanguage = "Russian",
            nativeName = "Русский",
            localeTag = "ru-RU",
            quickDescription = "Red Square transit, winter travel, Russian tea houses & classical culture.",
            sampleGreetings = listOf("Здравствуйте (Zdravstvuyte)", "Сколько это стоит?", "Спасибо (Spasibo)")
        ),
        CountryTravelPreset(
            id = "thailand",
            countryName = "Thailand (Bangkok/Phuket)",
            flag = "🇹🇭",
            primaryLanguage = "Thai",
            nativeName = "ภาษาไทย",
            localeTag = "th-TH",
            quickDescription = "Night markets, island ferrying, tuk-tuk rides & respectful Thai cultural etiquette.",
            sampleGreetings = listOf("สวัสดีครับ/ค่ะ (Sawatdee)", "ลดได้ไหม? (Can you discount?)", "ขอบคุณ (Khop khun)")
        )
    )

    val travelPhrases: List<TravelPhraseItem> = listOf(
        // Essentials & Greetings
        TravelPhraseItem("p1", "Essentials", "Hello! Good morning. How are you?", "👋"),
        TravelPhraseItem("p2", "Essentials", "Thank you very much! Have a great day.", "🙏"),
        TravelPhraseItem("p3", "Essentials", "Excuse me, do you speak English or understand this app?", "🗣️"),
        TravelPhraseItem("p4", "Essentials", "Please wait a moment, I am using an AI live translator.", "⏳"),
        TravelPhraseItem("p5", "Essentials", "Yes, please / No, thank you.", "👍"),

        // Directions & Transit
        TravelPhraseItem("p6", "Directions", "Where is the nearest train station or subway entrance?", "🚇"),
        TravelPhraseItem("p7", "Directions", "How do I get to the city center from here?", "🗺️"),
        TravelPhraseItem("p8", "Directions", "Could you please show me this address on Google Maps?", "📍"),
        TravelPhraseItem("p9", "Directions", "Which platform does the airport train leave from?", "✈️"),
        TravelPhraseItem("p10", "Directions", "Please take me to this hotel address.", "🚕"),

        // Dining & Food
        TravelPhraseItem("p11", "Dining", "Can I please have the menu and a glass of water?", "🍽️"),
        TravelPhraseItem("p12", "Dining", "What is your best recommended local specialty dish?", "🍜"),
        TravelPhraseItem("p13", "Dining", "I am vegetarian / I have an allergy to peanuts and seafood.", "🥗"),
        TravelPhraseItem("p14", "Dining", "Could we please get the check / bill?", "💳"),
        TravelPhraseItem("p15", "Dining", "The food is absolutely delicious! Compliments to the chef.", "😋"),

        // Hotel & Accommodation
        TravelPhraseItem("p16", "Hotel", "Hello, I have a reservation under my name for check-in.", "🏨"),
        TravelPhraseItem("p17", "Hotel", "What is the Wi-Fi network name and password?", "📶"),
        TravelPhraseItem("p18", "Hotel", "Could I leave my luggage here until this evening?", "🧳"),
        TravelPhraseItem("p19", "Hotel", "What time is checkout and breakfast served?", "🍳"),

        // Shopping & Money
        TravelPhraseItem("p20", "Shopping", "How much does this cost in total?", "🏷️"),
        TravelPhraseItem("p21", "Shopping", "Do you accept credit cards or digital mobile payments?", "💳"),
        TravelPhraseItem("p22", "Shopping", "Is it possible to get a tax-free refund for tourists?", "🛍️"),
        TravelPhraseItem("p23", "Shopping", "Can I try this on / Do you have a larger size?", "👕"),

        // Emergency & Medical
        TravelPhraseItem("p24", "Emergency", "I need urgent medical help. Please call an ambulance!", "🚑"),
        TravelPhraseItem("p25", "Emergency", "Where is the nearest pharmacy or hospital?", "🏥"),
        TravelPhraseItem("p26", "Emergency", "I lost my passport and bag. Where is the police station?", "👮"),
        TravelPhraseItem("p27", "Emergency", "I don't feel well. I have a fever and headache.", "💊"),

        // Business & Meetings
        TravelPhraseItem("p28", "Business", "Welcome to the meeting. Let us begin our discussion.", "🤝"),
        TravelPhraseItem("p29", "Business", "Could you please clarify that point in more detail?", "📊"),
        TravelPhraseItem("p30", "Business", "We agree with this proposal and look forward to partnering.", "💼"),
        TravelPhraseItem("p31", "Business", "Let us summarize key action items and next steps.", "📝")
    )

    fun findLanguageByQuery(query: String): UniversalLanguage? {
        val q = query.trim().lowercase()
        return allLanguages.find {
            it.name.lowercase().contains(q) ||
                    it.country.lowercase().contains(q) ||
                    it.nativeScript.lowercase().contains(q) ||
                    it.localeTag.lowercase().contains(q)
        }
    }

    fun findLanguageById(id: String): UniversalLanguage {
        return allLanguages.find { it.id == id } ?: allLanguages[1]
    }
}
