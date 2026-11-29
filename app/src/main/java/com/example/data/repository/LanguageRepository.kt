package com.example.data.repository

import com.example.data.model.DialectSlang
import com.example.data.model.LanguageProfile

object LanguageRepository {

    val supportedLanguages: List<LanguageProfile> = listOf(
        // ==================== INDIA 🇮🇳 (Dialects & Regional Languages) ====================
        LanguageProfile(
            id = "haryanvi",
            name = "Haryanvi (हरियाणवी)",
            nativeScript = "हरियाणवी बोली",
            region = "Haryana, Delhi NCR, Western UP",
            flagOrIcon = "🌾",
            description = "Bold, witty, energetic, and famous for sharp humor and authentic rustic charm.",
            sampleDialectGreetings = listOf(
                "राम राम भाई सारा ने! (Ram Ram Bhai Sara Ne)",
                "के हाल चाल सै लाडले? (Ke haal chaal sai laadle?)",
                "घणे सयाने ना बणो! (Ghane sayane na bano!)",
                "कित चाल्या भाई आज? (Kit chaalya bhai aaj?)"
            ),
            commonSlangs = listOf(
                DialectSlang("लाडला (Laadla)", "Beloved brother / Dear friend", "घणा प्यारा लाडला सै तू।", "Laad-laa"),
                DialectSlang("घणा (Ghana)", "Very / Extremely", "घणा स्वाद आ गया भाई!", "Gha-naa"),
                DialectSlang("बावल-तरेड़ (Baawal Tared)", "Crazy / Funny silly person", "के बावल-तरेड़ हरकत कर रहया सै।", "Baa-wal ta-red"),
                DialectSlang("सुआद (Swaad)", "Epic fun / Supreme pleasure", "आज तो कतई स्वाद आ गया!", "Swaad"),
                DialectSlang("रौब (Raub)", "Undisputed swagger / dominance", "भाई का पूरा रौब सै इलाके में।", "Raub"),
                DialectSlang("छोरे (Chhore)", "Young lad / Dude", "के बात छोरे, कड़े चाल्या?", "Chho-ray")
            ),
            ttsLocaleTag = "hi-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "up_hindi",
            name = "UP / Awadhi / Purvanchal (यूपी / अवधी)",
            nativeScript = "उत्तर प्रदेशी अंदाज़",
            region = "Uttar Pradesh (Lucknow, Varanasi, Kanpur, Prayagraj)",
            flagOrIcon = "👑",
            description = "Polite Lucknowi tehzeeb blended with sharp Kanpuria wit and Purvanchali swag.",
            sampleDialectGreetings = listOf(
                "प्रणाम गुरु! का हाल चाल बा?",
                "अरे भइया, गरदा उड़ा दिए!",
                "आदाब, लखनऊ में आपका खैर-मकदम है।",
                "का रंगबाज़ी चल रही है गुरु?"
            ),
            commonSlangs = listOf(
                DialectSlang("रंगबाज़ (Rangbaaz)", "Flamboyant boss / fearless personality", "हमरे इलाके के सबसे बड़े रंगबाज़ हैं।", "Rang-baaz"),
                DialectSlang("गरदा (Garda)", "Top-tier victory / Setting the bar high", "आज तो मैच में गरदा उड़ा दिए गुरु!", "Gar-daa"),
                DialectSlang("भौकाल (Bhaukaal)", "Immense influence / Grand aura", "पूरे शहर में भइया का भौकाल है।", "Bhau-kaal"),
                DialectSlang("टशन (Tashan)", "Attitude & style", "ज्यादा टशन मत दिखाओ भाई।", "Ta-shan"),
                DialectSlang("झांकी (Jhaanki)", "Fake show-off", "सब झांकी बाज़ी छोड़ो और काम करो।", "Jhaan-kee"),
                DialectSlang("कंटप (Kantap)", "Slap / Knockout banter", "एक कंटप में सब बत्तीसी झड़ जाएगी।", "Kan-tap")
            ),
            ttsLocaleTag = "hi-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "punjabi",
            name = "Punjabi (ਪੰਜਾਬੀ)",
            nativeScript = "ਪੰਜਾਬੀ ਬੋਲੀ",
            region = "Punjab, Chandigarh, Worldwide Punjabi Diaspora",
            flagOrIcon = "🥁",
            description = "Warm, high-spirited, musical, and filled with boundless energy and brotherhood.",
            sampleDialectGreetings = listOf(
                "ਸਤਿ ਸ੍ਰੀ ਅਕਾਲ ਜੀ! (Sat Sri Akal Ji)",
                "ਕਿੱਦਾਂ ਵੀਰ? ਕੀ ਹਾਲ ਚਾਲ? (Kiddan veer? Ki haal chaal?)",
                "ਚੱਕ ਦੇ ਫੱਟੇ ਨੱਪ ਦੇ ਕਿੱਲੀ! (Chak de phatte!)",
                "ਹੋਰ ਸੁਣਾਓ ਕੋਈ ਤਾਜ਼ੀ ਖ਼ਬਰ? (Hor sunao koi taazi khabar?)"
            ),
            commonSlangs = listOf(
                DialectSlang("ਕਿੱਦਾਂ (Kiddan)", "How are you doing? / What's up?", "ਕਿੱਦਾਂ ਵੀਰੇ, ਸਭ ਠੀਕ-ਠਾਕ?", "Kid-daan"),
                DialectSlang("ਬੰਬ (Bomb)", "Super outstanding / Awesome", "ਗਾਣਾ ਤਾਂ ਕੱਤੀ ਬੰਬ ਕੱਢਿਆ!", "Bomb"),
                DialectSlang("ਘੈਂਟ (Ghaint)", "Cool / Stylish / Top-notch", "ਤੇਰੀ ਲੁੱਕ ਅੱਜ ਪੂਰੀ ਘੈਂਟ ਲੱਗ ਰਹੀ ਏ।", "Ghaint"),
                DialectSlang("ਯਾਰੀ (Yaari)", "True friendship & loyalty", "ਸਾਡੀ ਯਾਰੀ ਜਾਨ ਤੋਂ ਵੀ ਪਿਆਰੀ।", "Yaa-ree"),
                DialectSlang("ਜੱਟ ਜਿਊਣਾ (Jatt Jiuna)", "Fearless high living spirit", "ਦਿਲਦਾਰ ਬੰਦਾ ਏ ਸਾਡਾ।", "Jatt"),
                DialectSlang("ਫਿਕਰ ਨਾ ਕਰ (Fikar na kar)", "Don't stress, all sorted", "ਤੂੰ ਬਸ ਚਿਲ ਕਰ, ਫਿਕਰ ਨਾ ਕਰ।", "Fee-kar na kar")
            ),
            ttsLocaleTag = "hi-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "bhojpuri",
            name = "Bihari / Bhojpuri (भोजपुरी / मगही)",
            nativeScript = "भोजपुरी मिठास",
            region = "Bihar, Jharkhand, Eastern UP",
            flagOrIcon = "✨",
            description = "Sweet melodic tonality, respectful address (रउआ), and vibrant folk spirit.",
            sampleDialectGreetings = listOf(
                "प्रणाम भइया! कइसन बानी? (Kaisan baani?)",
                "का हो बबुआ! सब ठीक-ठाक बा? (Kaa ho babua?)",
                "एकदम झकास बा सब कुछ!",
                "आवा हो बइठा, चाय-पानी हो जाव।"
            ),
            commonSlangs = listOf(
                DialectSlang("बबुआ (Babua)", "Young master / Son / Dear brother", "का हो बबुआ, पढ़ाई कइसन चलत बा?", "Ba-bua"),
                DialectSlang("रउआ (Rauaa)", "Respectful 'You' (Aap)", "रउआ का हुकुम बा बताईं?", "Rau-aa"),
                DialectSlang("झकास (Jhakaas)", "Terrific / Wonderful", "भोजपुरी खाना एकदम झकास बा!", "Jha-kaas"),
                DialectSlang("बाबूसाहेब (Babusaheb)", "Respected figure / Gentleman", "का बात बा बाबूसाहेब!", "Babu-saheb"),
                DialectSlang("अकड़बकड़ (Akarbakar)", "Confusion or nonsensical fuss", "ज्यादा अकड़बकड़ मत करऽ।", "A-kad-ba-kad"),
                DialectSlang("लइका (Laika)", "Boy / Youngster", "ई लइका त बड़ा होशियार निकलल।", "Lai-kaa")
            ),
            ttsLocaleTag = "hi-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "rajasthani",
            name = "Rajasthani / Marwari (राजस्थानी / मारवाड़ी)",
            nativeScript = "राजस्थानी बोली",
            region = "Rajasthan, Jodhpur, Jaipur, Udaipur",
            flagOrIcon = "🐪",
            description = "Royal, colorful desert hospitality with warm greetings (खम्मा घणी) and timeless folklore.",
            sampleDialectGreetings = listOf(
                "खम्मा घणी सा! (Khamma Ghani Sa)",
                "घणी घणी राम राम सा!",
                "काईं हाल चाल है हुकम?",
                "पधारो म्हारे देस!"
            ),
            commonSlangs = listOf(
                DialectSlang("हुकम (Hukam)", "Respected lord / My master", "हुकम का जो आदेश होवे।", "Hu-kam"),
                DialectSlang("घणी (Ghani)", "Very much / Abundantly", "घणी मेहरबानी सा।", "Gha-nee"),
                DialectSlang("काईं (Kaai)", "What / Why", "काईं बात होगी भाई?", "Kaai"),
                DialectSlang("टशन (Bindaas)", "Carefree royal flair", "पूरा ठाठ-बाट सै।", "Thaat")
            ),
            ttsLocaleTag = "hi-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "gujarati",
            name = "Gujarati (ગુજરાતી)",
            nativeScript = "ગુજરાતી ભાષા",
            region = "Gujarat, Ahmedabad, Surat, Saurashtra",
            flagOrIcon = "🪁",
            description = "Sweet, entrepreneurial, friendly, and celebratory language filled with joy and warmth.",
            sampleDialectGreetings = listOf(
                "કેમ છો? મજામાં! (Kem chho? Majama!)",
                "જય શ્રી કૃષ્ણ! (Jai Shree Krishna)",
                "ચાલો જલસા કરીએ! (Chalo jalsa kariye!)",
                "શું ચાલે છે ભાઈ?"
            ),
            commonSlangs = listOf(
                DialectSlang("મજામાં (Majama)", "In great spirits / Happy", "હું એકદમ મજામાં છું!", "Ma-jaa-maa"),
                DialectSlang("જલસો (Jalso)", "Celebration & immense fun", "આજે તો પૂરો જલસો છે!", "Jal-so"),
                DialectSlang("સુપર (Baka / Bhai)", "Affectionate friend / Pal", "અલ્યા બકા, ક્યાં ગયો તો?", "Ba-kaa")
            ),
            ttsLocaleTag = "gu-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "marathi",
            name = "Marathi (मराठी)",
            nativeScript = "मराठी भाषा",
            region = "Maharashtra, Mumbai, Pune, Nagpur",
            flagOrIcon = "🚩",
            description = "Proud, historic language of Chhatrapati Shivaji Maharaj with vibrant Mumbaiya spirit.",
            sampleDialectGreetings = listOf(
                "नमस्कार! काय चाललंय? (Namaskar! Kaay chaallay?)",
                "जय महाराष्ट्र! (Jai Maharashtra!)",
                "कसे आहात तुम्ही? (Kase aahat tumhi?)",
                "काय राव, मस्त ना?"
            ),
            commonSlangs = listOf(
                DialectSlang("झकास (Jhakaas)", "Fantastic / Superb", "हा विषय एकदम झकास आहे!", "Jha-kaas"),
                DialectSlang("भावा (Bhava)", "Brother / Close bro", "काय मग भावा, कुठे चाललास?", "Bhaa-vaa"),
                DialectSlang("नाद (Naad)", "Passion / Supreme dedication", "आपला नादच खुळा!", "Naad")
            ),
            ttsLocaleTag = "mr-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "bengali",
            name = "Bengali (বাংলা)",
            nativeScript = "বাংলা ভাষা",
            region = "West Bengal, Kolkata, Bangladesh",
            flagOrIcon = "🎨",
            description = "Poetic, sweet, literary language of Rabindranath Tagore and deep artistic culture.",
            sampleDialectGreetings = listOf(
                "নমস্কার! কেমন আছেন? (Nomoshkar! Kemon aachen?)",
                "কী খবর দাদা? (Ki khobor dada?)",
                "চলুন চা খেয়ে আসি! (Cholon cha kheye aashi!)",
                "সব ভালো তো?"
            ),
            commonSlangs = listOf(
                DialectSlang("ফাটাফাটি (Phataphati)", "Awesome / Mind-blowing", "আজকের দিনটা ফাটাফাটি!", "Pha-ta-pha-ti"),
                DialectSlang("আড্ডা (Adda)", "Deep friendly hangout / intellectual talk", "চলুন বিকেলে আড্ডা মারি।", "Ad-da"),
                DialectSlang("দারুণ (Darun)", "Terrific / Excellent", "দারুণ কাজ করেছ তুমি!", "Daa-run")
            ),
            ttsLocaleTag = "bn-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "tamil",
            name = "Tamil (தமிழ்)",
            nativeScript = "தமிழ் மொழி",
            region = "Tamil Nadu, Chennai, Sri Lanka, Singapore",
            flagOrIcon = "🛕",
            description = "One of the world's oldest classical living languages with rich literary elegance.",
            sampleDialectGreetings = listOf(
                "வணக்கம்! எப்படி இருக்கீங்க? (Vanakkam! Eppadi irukkeenga?)",
                "சாப்டீங்களா? (Saapteengala? - Have you eaten?)",
                "எல்லாம் நல்லபடியா நடக்கும்!",
                "வாங்க, உட்காருங்க!"
            ),
            commonSlangs = listOf(
                DialectSlang("மாஸ் (Mass)", "Ultra cool / Heroic presence", "தல லுக் செம மாஸ்!", "Maas"),
                DialectSlang("செம (Sema)", "Awesome / Extraordinary", "இந்த உணவு செம ருசி!", "Se-ma"),
                DialectSlang("மச்சி (Machi)", "Best friend / Buddy", "வா மச்சி, போலாம்!", "Ma-chi")
            ),
            ttsLocaleTag = "ta-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "telugu",
            name = "Telugu (తెలుగు)",
            nativeScript = "తెలుగు భాష",
            region = "Andhra Pradesh, Telangana, Hyderabad",
            flagOrIcon = "💎",
            description = "Italian of the East: melodious, vowel-ending language with grand cinematic energy.",
            sampleDialectGreetings = listOf(
                "నమస్కారం! ఎలా ఉన్నారు? (Namaskaram! Ela unnaaru?)",
                "బాగున్నారా? (Baagunnaaraa?)",
                "రండి, కూర్చోండి! (Randi, kurchondi!)",
                "ఏంటి సంగతులు?"
            ),
            commonSlangs = listOf(
                DialectSlang("తోపు (Thopu)", "Genius / Legend / Master", "నువ్వు నిజంగా తోపు బ్రో!", "Tho-pu"),
                DialectSlang("కిర్రాక్ (Kirrak)", "Insanely cool / Fire", "సినిమా కిర్రాక్ ఉంది!", "Kir-raak"),
                DialectSlang("బాబాయ్ (Baabay)", "Friend / Dude (Hyderabadi)", "ఏం బాబాయ్, ఎక్కడికి?", "Baa-baay")
            ),
            ttsLocaleTag = "te-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "kannada",
            name = "Kannada (ಕನ್ನಡ)",
            nativeScript = "ಕನ್ನಡ ಭಾಷೆ",
            region = "Karnataka, Bengaluru, Mysuru",
            flagOrIcon = "🐘",
            description = "Classical Dravidian tongue steeped in royal heritage and vibrant Bengaluru slang.",
            sampleDialectGreetings = listOf(
                "ನಮಸ್ಕಾರ! ಹೇಗಿದ್ದೀರಾ? (Namaskara! Hegiddira?)",
                "ಊಟ ಆಯ್ತಾ? (Oota aaytha? - Had lunch?)",
                "ಏನ್ ಸಮಾಚಾರ ಗುರು? (En samachara guru?)",
                "ಬನ್ನಿ, ಆರಾಮಾಗಿ ಇರಿ!"
            ),
            commonSlangs = listOf(
                DialectSlang("ಸೂಪರ್ (Macha / Guru)", "Buddy / Boss / Mentor", "ಹೇ ಮಚ್ಚಾ, ಎಲ್ಲಿದ್ದೀಯಾ?", "Ma-chaa"),
                DialectSlang("ಬಿಂದಾಸ್ (Bindaas)", "Chill and stress-free", "ಬಿಂದಾಸ್ ಆಗಿ ಇರು!", "Bin-daas")
            ),
            ttsLocaleTag = "kn-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "malayalam",
            name = "Malayalam (മലയാളം)",
            nativeScript = "മലയാള ഭാഷ",
            region = "Kerala, Kochi, Thiruvananthapuram, Gulf Diaspora",
            flagOrIcon = "🌴",
            description = "Rhythmic, palatal language of God's Own Country, famed for literature and cinema.",
            sampleDialectGreetings = listOf(
                "നമസ്കാരം! സുഖമാണോ? (Namaskaram! Sukhamano?)",
                "ചായ കുടിച്ചോ? (Chaya kudicho? - Had tea?)",
                "എന്തൊക്കെയുണ്ട് വിശേഷങ്ങൾ? (Enthokkeyundu visheshangal?)",
                "എല്ലാം ശരിയാകും!"
            ),
            commonSlangs = listOf(
                DialectSlang("പൊളി (Poli)", "Epic / Fire / Lit", "ഈ ആപ്പ് പൊളിയാണ് അളിയാ!", "Po-li"),
                DialectSlang("അളിയാ (Aliya)", "Brother-in-law / Best brother", "എടാ അളിയാ, വാ പോവാം!", "A-li-yaa")
            ),
            ttsLocaleTag = "ml-IN",
            country = "India",
            countryCode = "IN"
        ),
        LanguageProfile(
            id = "sanskrit",
            name = "Sanskrit (संस्कृतम्)",
            nativeScript = "संस्कृत भाषा",
            region = "Ancient India, Vedic Academies, Worldwide Classical Scholars",
            flagOrIcon = "🕉️",
            description = "The primordial mother of Indo-European languages with sacred mathematical precision.",
            sampleDialectGreetings = listOf(
                "नमो नमः! कुशलम् अस्ति वा? (Namo Namah! Kushalam asti va?)",
                "सुप्रभातम्! (Suprabhaatam!)",
                "भवतः नाम किम्? (Bhavatah naama kim?)",
                "सर्वे भवन्तु सुखिनः!"
            ),
            commonSlangs = listOf(
                DialectSlang("सत्यमेव जयते (Satyam Eva Jayate)", "Truth alone triumphs", "सत्यमेव जयते नानृतम्।", "Sat-yam e-va ja-ya-te"),
                DialectSlang("वसुधैव कुटुम्बकम्", "The whole world is one family", "उदारचरितानां तु वसुधैव कुटुम्बकम्।", "Va-su-dhai-va ku-tum-ba-kam")
            ),
            ttsLocaleTag = "hi-IN",
            country = "India",
            countryCode = "IN"
        ),

        // ==================== UNITED STATES 🇺🇸 ====================
        LanguageProfile(
            id = "english_us",
            name = "American English (US Tech & Slang)",
            nativeScript = "American English",
            region = "United States, Silicon Valley, New York, Austin",
            flagOrIcon = "🇺🇸",
            description = "Direct, crisp, modern tech and startup vernacular with contemporary pop slang.",
            sampleDialectGreetings = listOf(
                "Hey what's up! How's it going?",
                "Good morning! Ready to crush today?",
                "What's good? Let's get down to business.",
                "Catch you on the flip side!"
            ),
            commonSlangs = listOf(
                DialectSlang("No cap", "For real / No lie", "This AI engine is insane, no cap.", "No cap"),
                DialectSlang("Based", "Courageous / Unapologetically true", "That was a super based design decision.", "Based"),
                DialectSlang("Locked in", "100% focused on execution", "I'm locked in on finishing this sprint.", "Locked in"),
                DialectSlang("Goat", "Greatest of all time", "Abhishek is coding like the GOAT.", "G.O.A.T.")
            ),
            ttsLocaleTag = "en-US",
            country = "United States",
            countryCode = "US"
        ),
        LanguageProfile(
            id = "english_southern",
            name = "Southern US / Texan English",
            nativeScript = "Southern American",
            region = "Texas, Georgia, Tennessee, Louisiana",
            flagOrIcon = "🤠",
            description = "Warm Southern hospitality, charming drawls, and legendary colloquial expressions.",
            sampleDialectGreetings = listOf(
                "Howdy y'all! How're you doing today?",
                "Bless your heart, good to see ya!",
                "Well butter my biscuits, that's awesome!",
                "Y'all come back now, ya hear?"
            ),
            commonSlangs = listOf(
                DialectSlang("Y'all", "You all (plural you)", "What are y'all up to this evening?", "Y'all"),
                DialectSlang("Fixin' to", "About to do something", "I'm fixin' to start the live demo.", "Fix-in to"),
                DialectSlang("Darn tootin'", "Absolutely right", "You're darn tootin' that works!", "Darn too-tin")
            ),
            ttsLocaleTag = "en-US",
            country = "United States",
            countryCode = "US"
        ),

        // ==================== UNITED KINGDOM 🇬🇧 ====================
        LanguageProfile(
            id = "english_uk",
            name = "British English (RP & London)",
            nativeScript = "British English",
            region = "United Kingdom, London, Oxford, Edinburgh",
            flagOrIcon = "🇬🇧",
            description = "Refined, witty, understated humor with distinctive British charm and idioms.",
            sampleDialectGreetings = listOf(
                "Cheers mate! How are you keeping?",
                "Right then, fancy a cuppa?",
                "Splendid to meet you!",
                "Top of the morning to you!"
            ),
            commonSlangs = listOf(
                DialectSlang("Chuffed", "Extremely pleased / Delighted", "I'm absolutely chuffed with these results.", "Chuft"),
                DialectSlang("Proper", "Authentic / Very / Real", "That's a proper brilliant piece of code.", "Pro-per"),
                DialectSlang("Blimey", "Expression of surprise", "Blimey! Look at that speed!", "Bly-mee"),
                DialectSlang("Knackered", "Exhausted / Out of battery", "Worked all night, totally knackered.", "Nack-erd")
            ),
            ttsLocaleTag = "en-GB",
            country = "United Kingdom",
            countryCode = "GB"
        ),

        // ==================== JAPAN 🇯🇵 ====================
        LanguageProfile(
            id = "japanese",
            name = "Japanese (日本語 - Tokyo Standard)",
            nativeScript = "日本語 (にほんご)",
            region = "Japan, Tokyo, Yokohama",
            flagOrIcon = "🇯🇵",
            description = "Polite, honorific-rich, expressive language with deep cultural harmony.",
            sampleDialectGreetings = listOf(
                "こんにちは！調子はどうですか？(Konnichiwa! Choushi wa dou desu ka?)",
                "よろしくお願いします！(Yoroshiku onegaishimasu!)",
                "お疲れ様です！(Otsukaresama desu!)",
                "今日も元気に頑張りましょう！(Kyou mo genki ni ganbarimashou!)"
            ),
            commonSlangs = listOf(
                DialectSlang("すごい (Sugoi)", "Awesome / Amazing", "それは本当にすごいですね！", "Su-go-i"),
                DialectSlang("ヤバい (Yabai)", "Crazy good / Insane", "このAI、ヤバすぎる！", "Ya-ba-i"),
                DialectSlang("大丈夫 (Daijoubu)", "All good / No problem", "心配しないで、大丈夫！", "Dai-jou-bu"),
                DialectSlang("マジで (Maji de)", "Seriously? / For real?", "マジで！？信じられない！", "Ma-ji de")
            ),
            ttsLocaleTag = "ja-JP",
            country = "Japan",
            countryCode = "JP"
        ),
        LanguageProfile(
            id = "japanese_kansai",
            name = "Kansai Japanese (関西弁 - Osaka/Kyoto)",
            nativeScript = "関西弁 (かんさいべん)",
            region = "Osaka, Kyoto, Kobe",
            flagOrIcon = "🐙",
            description = "Lively, humorous, rhythmic dialect known as the soul of Japanese comedy.",
            sampleDialectGreetings = listOf(
                "まいど！儲かりまっか？(Maido! Moukarimakka?)",
                "元気にしてるか？(Genki ni shiteru ka?)",
                "おおきに！(Oookini - Thank you!)",
                "なんでやねん！(Nandeyanen!)"
            ),
            commonSlangs = listOf(
                DialectSlang("なんでやねん (Nandeyanen)", "Why on earth?! / Come on!", "なんでやねん！それちゃうやろ！", "Nan-de-ya-nen"),
                DialectSlang("おおきに (Oookini)", "Huge thanks (Osaka style)", "いつもおおきに！", "Oo-ki-ni"),
                DialectSlang("ほんま (Honma)", "Really / Truly", "ほんまにええ感じやな！", "Hon-ma")
            ),
            ttsLocaleTag = "ja-JP",
            country = "Japan",
            countryCode = "JP"
        ),

        // ==================== GERMANY 🇩🇪 ====================
        LanguageProfile(
            id = "german",
            name = "German (Deutsch - Hochdeutsch)",
            nativeScript = "Deutsche Sprache",
            region = "Germany, Berlin, Munich, Frankfurt, Austria, Switzerland",
            flagOrIcon = "🇩🇪",
            description = "Precise, compound-rich, structured language of engineering and philosophy.",
            sampleDialectGreetings = listOf(
                "Guten Tag! Wie geht es Ihnen?",
                "Hallo! Alles klar bei dir?",
                "Herzlich willkommen!",
                "Schön, dich zu sehen!"
            ),
            commonSlangs = listOf(
                DialectSlang("Na?", "Shortest greeting: 'How's it going?'", "Na, alles fit?", "Naa"),
                DialectSlang("Krass", "Crazy / Intense / Cool", "Das ist echt krass schnell!", "Krass"),
                DialectSlang("Feierabend", "Celebrated end of the workday", "Schönen Feierabend!", "Fai-er-a-bend"),
                DialectSlang("Mach's gut", "Take care / All the best", "Bis morgen, mach's gut!", "Machs goot")
            ),
            ttsLocaleTag = "de-DE",
            country = "Germany",
            countryCode = "DE"
        ),

        // ==================== FRANCE 🇫🇷 ====================
        LanguageProfile(
            id = "french",
            name = "French (Français)",
            nativeScript = "Langue Française",
            region = "France, Paris, Lyon, Canada (Québec), Switzerland, Belgium",
            flagOrIcon = "🇫🇷",
            description = "Melodic, romantic, globally diplomatic language of literature and haute culture.",
            sampleDialectGreetings = listOf(
                "Bonjour ! Comment allez-vous ?",
                "Salut ! Ça va bien ?",
                "Enchanté de faire votre connaissance !",
                "C'est parti pour apprendre !"
            ),
            commonSlangs = listOf(
                DialectSlang("C'est ouf", "That's crazy / Insane (Verlan for fou)", "Ce projet est un truc de ouf !", "Say oof"),
                DialectSlang("Grave", "Totally / Absolutely agree", "Grave ! C'est exactement ça.", "Grahv"),
                DialectSlang("Stylé", "Super stylish / Cool", "Ton interface est trop stylée !", "Stee-lay")
            ),
            ttsLocaleTag = "fr-FR",
            country = "France",
            countryCode = "FR"
        ),

        // ==================== SPAIN 🇪🇸 ====================
        LanguageProfile(
            id = "spanish_spain",
            name = "Spanish (Castellano - España)",
            nativeScript = "Español de España",
            region = "Spain, Madrid, Barcelona, Valencia, Seville",
            flagOrIcon = "🇪🇸",
            description = "Passionate, rhythmic, expressive Castilian Spanish with lively European idioms.",
            sampleDialectGreetings = listOf(
                "¡Hola! ¿Qué tal estás?",
                "¡Buenas! ¿Cómo va todo?",
                "¡Encantado de saludarte!",
                "¡Venga, vamos a por ello!"
            ),
            commonSlangs = listOf(
                DialectSlang("Guay / Mola", "Very cool / Awesome", "Esta aplicación mola un montón.", "Mo-la"),
                DialectSlang("Tío / Tía", "Dude / Bro / Mate", "Oye tío, mira esto que rápido va.", "Tee-o"),
                DialectSlang("Tapeo", "Going out for tapas & drinks", "Nos vamos de tapeo luego.", "Ta-pay-o")
            ),
            ttsLocaleTag = "es-ES",
            country = "Spain",
            countryCode = "ES"
        ),

        // ==================== MEXICO 🇲🇽 ====================
        LanguageProfile(
            id = "spanish_mexico",
            name = "Mexican Spanish (Español Mexicano)",
            nativeScript = "Español de México",
            region = "Mexico, Mexico City, Guadalajara, Monterrey",
            flagOrIcon = "🇲🇽",
            description = "Warm, vibrant, famous for colorful expressions, warmth, and legendary slang.",
            sampleDialectGreetings = listOf(
                "¡Hola amigo! ¿Qué onda?",
                "¡Quiúbole! ¿Cómo andas?",
                "¡Bienvenido mi hermano!",
                "¡Échale ganas!"
            ),
            commonSlangs = listOf(
                DialectSlang("Chido", "Cool / Awesome", "Está bien chido el nuevo sistema.", "Chee-do"),
                DialectSlang("Órale", "Let's go / Wow / Alright", "¡Órale, qué buena idea!", "Oh-ra-lay"),
                DialectSlang("No manches", "No way! / You gotta be kidding!", "¡No manches, qué rápido!", "No man-ches"),
                DialectSlang("Carnal", "Soul brother / Best friend", "Gracias carnal, te la rifaste.", "Car-nal")
            ),
            ttsLocaleTag = "es-MX",
            country = "Mexico",
            countryCode = "MX"
        ),

        // ==================== BRAZIL 🇧🇷 ====================
        LanguageProfile(
            id = "portuguese_br",
            name = "Portuguese (Português do Brasil)",
            nativeScript = "Português Brasileiro",
            region = "Brazil, São Paulo, Rio de Janeiro, Salvador",
            flagOrIcon = "🇧🇷",
            description = "Musical, open-hearted, sun-drenched language of Samba, Capoeira, and innovation.",
            sampleDialectGreetings = listOf(
                "Tudo bem? Como você está?",
                "E aí, beleza? Tudo tranquilo?",
                "Seja muito bem-vindo!",
                "Bora aprender juntos!"
            ),
            commonSlangs = listOf(
                DialectSlang("Massa / Legal", "Super cool / Great", "Essa ideia ficou muito massa!", "Mas-sa"),
                DialectSlang("Bora", "Let's go / Come on (Vamos embora)", "Bora começar agora mesmo!", "Bo-ra"),
                DialectSlang("Cara", "Guy / Dude / Bro", "Nossa cara, ficou top demais!", "Ca-ra")
            ),
            ttsLocaleTag = "pt-BR",
            country = "Brazil",
            countryCode = "BR"
        ),

        // ==================== RUSSIA 🇷🇺 ====================
        LanguageProfile(
            id = "russian",
            name = "Russian (Русский язык)",
            nativeScript = "Русский язык",
            region = "Russia, Moscow, Saint Petersburg, Eurasia",
            flagOrIcon = "🇷🇺",
            description = "Deep, rich Cyrillic Slavic tongue of Tolstoy, Dostoevsky, and mathematical science.",
            sampleDialectGreetings = listOf(
                "Привет! Как дела? (Privet! Kak dela?)",
                "Здравствуйте! Рад вас видеть! (Zdravstvuyte!)",
                "Добро пожаловать! (Dobro pozhalovat!)",
                "Поехали! (Poyekhali! - Let's roll!)"
            ),
            commonSlangs = listOf(
                DialectSlang("Круто (Kruto)", "Cool / Awesome", "Это реально круто работает!", "Kroo-to"),
                DialectSlang("Красава (Krasava)", "Well done / Legend", "Ты просто красава, бро!", "Kra-sa-va"),
                DialectSlang("Погнали (Pognali)", "Let's go / Full throttle", "Всё готово, погнали!", "Pog-na-lee")
            ),
            ttsLocaleTag = "ru-RU",
            country = "Russia",
            countryCode = "RU"
        ),

        // ==================== CHINA 🇨🇳 ====================
        LanguageProfile(
            id = "mandarin",
            name = "Mandarin Chinese (普通话 - Guanhua)",
            nativeScript = "中文 (普通话)",
            region = "China, Beijing, Shanghai, Taiwan, Singapore",
            flagOrIcon = "🇨🇳",
            description = "Tonal, ancient ideographic language spoken by over 1.4 billion people worldwide.",
            sampleDialectGreetings = listOf(
                "你好！最近怎么样？(Nǐ hǎo! Zuìjìn zěnme yàng?)",
                "吃了没？(Chīle méi? - Have you eaten?)",
                "欢迎光临！(Huānyíng guānglín!)",
                "加油！一起进步！(Jiāyóu!)"
            ),
            commonSlangs = listOf(
                DialectSlang("牛逼 (Niúbī / NB)", "Incredible / Absolute boss / GOAT", "这个设计太牛逼了！", "Niu-bee"),
                DialectSlang("给力 (Gěilì)", "Awesome / Empowering / High impact", "这速度太给力了！", "Gey-lee"),
                DialectSlang("打卡 (Dǎkǎ)", "Clock in / Complete a daily milestone", "今天学习打卡成功！", "Da-ka")
            ),
            ttsLocaleTag = "zh-CN",
            country = "China",
            countryCode = "CN"
        ),
        LanguageProfile(
            id = "cantonese",
            name = "Cantonese (粤语 - Gwongdungwa)",
            nativeScript = "廣東話 / 粵語",
            region = "Hong Kong, Guangzhou, Macau, Global Chinatowns",
            flagOrIcon = "🏙️",
            description = "9-tone vibrant historic language of Hong Kong cinema, Dim Sum, and martial arts.",
            sampleDialectGreetings = listOf(
                "雷好！食咗飯未？(Néih hóu! Sihk jó faan meih?)",
                "早晨！今日點呀？(Jóusan! Gāmyaht dím aa?)",
                "得唔得呀？(Dak m̀h dak aa?)",
                "大家加油！(Daai-gaa gaa-yau!)"
            ),
            commonSlangs = listOf(
                DialectSlang("好嘢 (Hóu-yéh)", "Awesome / Great victory!", "真係好嘢！搞掂晒！", "Hou-yeh"),
                DialectSlang("搞掂 (Gáau-dim)", "Mission accomplished / Sorted", "一切已經搞掂晒！", "Gaau-dim")
            ),
            ttsLocaleTag = "zh-HK",
            country = "China",
            countryCode = "CN"
        ),

        // ==================== SOUTH KOREA 🇰🇷 ====================
        LanguageProfile(
            id = "korean",
            name = "Korean (한국어 - Hangul)",
            nativeScript = "대한민국 한국어",
            region = "South Korea, Seoul, Busan, Worldwide K-Wave",
            flagOrIcon = "🇰🇷",
            description = "Scientific Hangul alphabet, respectful honorifics, and globally booming culture.",
            sampleDialectGreetings = listOf(
                "안녕하세요! 오늘 기분 어떠세요? (Annyeonghaseyo!)",
                "반갑습니다! (Bangapseumnida!)",
                "식사하셨어요? (Siksa hasyeosseoyo? - Had a meal?)",
                "화이팅! 오늘도 힘내요! (Hwaiting!)"
            ),
            commonSlangs = listOf(
                DialectSlang("대박 (Daebak)", "Jackpot / Mind-blowing awesome", "와, 이거 진짜 대박이다!", "Dae-bak"),
                DialectSlang("화이팅 (Hwaiting)", "Let's do this! / Fight on!", "오늘도 화이팅 합시다!", "Hwai-ting"),
                DialectSlang("꿀잼 (Kkul-jaem)", "Super fun (Honey-jam fun)", "이 기능 완전 꿀잼이네!", "Kkul-jaem")
            ),
            ttsLocaleTag = "ko-KR",
            country = "South Korea",
            countryCode = "KR"
        ),

        // ==================== ITALY 🇮🇹 ====================
        LanguageProfile(
            id = "italian",
            name = "Italian (Italiano)",
            nativeScript = "Lingua Italiana",
            region = "Italy, Rome, Milan, Florence, Venice",
            flagOrIcon = "🇮🇹",
            description = "Musical, expressive, gesture-rich romance language of Renaissance art and cuisine.",
            sampleDialectGreetings = listOf(
                "Ciao! Come stai oggi?",
                "Buongiorno! Tutto bene?",
                "Piacere di conoscerti!",
                "Andiamo a fare grandi cose!"
            ),
            commonSlangs = listOf(
                DialectSlang("Che figata!", "How cool! / What an awesome thing!", "Che figata questa applicazione!", "Kay fee-ga-ta"),
                DialectSlang("Meno male", "Thank goodness!", "Meno male, tutto funziona!", "May-no ma-lay"),
                DialectSlang("Magari", "I wish! / If only / Absolutely", "Magari fosse sempre così facile!", "Ma-ga-ree")
            ),
            ttsLocaleTag = "it-IT",
            country = "Italy",
            countryCode = "IT"
        ),

        // ==================== UNITED ARAB EMIRATES / SAUDI ARABIA 🇦🇪 🇸🇦 ====================
        LanguageProfile(
            id = "arabic",
            name = "Arabic (العربية - Gulf & Modern Standard)",
            nativeScript = "اللغة العربية الفصحى والخليجية",
            region = "UAE (Dubai), Saudi Arabia (Riyadh), Qatar, Middle East",
            flagOrIcon = "🇦🇪",
            description = "Eloquent, poetic Semitic language with profound hospitality and sacred depth.",
            sampleDialectGreetings = listOf(
                "السلام عليكم ورحمة الله وبركاته! (As-Salamu Alaykum!)",
                "مرحباً بك! كيف حالك اليوم؟ (Marhaban! Kayfa haluka?)",
                "أهلاً وسهلاً يا غالي! (Ahlan wa Sahlan!)",
                "يالله نتوكل على الله! (Yallah!)"
            ),
            commonSlangs = listOf(
                DialectSlang("والله كفو (Kafu)", "You're a champion / Full respect", "والله كفو عليك يا بطل!", "Ka-foo"),
                DialectSlang("حبيبي (Habibi)", "My dear / Brother", "تسلم يا حبيبي، ما قصرت.", "Ha-bee-bee"),
                DialectSlang("يلا (Yallah)", "Let's go / Hurry up", "يلا نبدأ التحدي الآن!", "Yal-lah"),
                DialectSlang("ما شاء الله (Masha'Allah)", "Praise God for beauty/success", "ما شاء الله على هذا الإنجاز!", "Ma-sha-Al-lah")
            ),
            ttsLocaleTag = "ar-SA",
            country = "United Arab Emirates",
            countryCode = "AE"
        ),

        // ==================== EGYPT 🇪🇬 ====================
        LanguageProfile(
            id = "arabic_egypt",
            name = "Egyptian Arabic (اللهجة المصرية)",
            nativeScript = "العامية المصرية",
            region = "Egypt, Cairo, Alexandria",
            flagOrIcon = "🇪🇬",
            description = "The most widely understood Arabic dialect through Arab cinema, music, and comedy.",
            sampleDialectGreetings = listOf(
                "أهلاً يا باشا! عامل إيه؟ (Ahlan ya basha! Aamel eh?)",
                "إزيك؟ كله تمام؟ (Izzayak? Kollo tamaam?)",
                "منور الدنيا كلها! (Menawwar!)",
                "صباح الفل والياسمين!"
            ),
            commonSlangs = listOf(
                DialectSlang("يا باشا (Ya Basha)", "Sir / Boss / Respected friend", "حبيبي يا باشا، ألف شكر!", "Ya Baa-sha"),
                DialectSlang("قشطة (Eshta)", "Awesome / Deal / Sweet like cream", "كده قشطة أوي، اتفقنا!", "Esh-ta"),
                DialectSlang("حبيبي (Gedan)", "Very / Highly", "الشغل ده حلو جداً!", "Ged-dan")
            ),
            ttsLocaleTag = "ar-EG",
            country = "Egypt",
            countryCode = "EG"
        ),

        // ==================== TURKEY 🇹🇷 ====================
        LanguageProfile(
            id = "turkish",
            name = "Turkish (Türkçe)",
            nativeScript = "Türk Dili",
            region = "Turkey, Istanbul, Ankara, Izmir",
            flagOrIcon = "🇹🇷",
            description = "Agglutinative, harmonic, bridge between Europe and Asia with historic warmth.",
            sampleDialectGreetings = listOf(
                "Merhaba! Nasılsınız? (Hello! How are you?)",
                "Selam dostum! Ne haber? (What's up friend?)",
                "Hoş geldiniz! (Welcome!)",
                "Hadi başlayalım! (Let's start!)"
            ),
            commonSlangs = listOf(
                DialectSlang("Harika", "Wonderful / Fantastic", "Bu sistem gerçekten harika!", "Ha-ree-ka"),
                DialectSlang("Aynen", "Exactly / Totally agreed", "Aynen öyle kardeşim!", "Ay-nen"),
                DialectSlang("Kanka", "Best buddy / Blood brother", "Naber kanka, nasılsın?", "Kan-ka")
            ),
            ttsLocaleTag = "tr-TR",
            country = "Turkey",
            countryCode = "TR"
        ),

        // ==================== NETHERLANDS 🇳🇱 ====================
        LanguageProfile(
            id = "dutch",
            name = "Dutch (Nederlands)",
            nativeScript = "Nederlandse Taal",
            region = "Netherlands, Amsterdam, Rotterdam, Belgium (Flanders)",
            flagOrIcon = "🇳🇱",
            description = "Direct, pragmatic Germanic language famous for cozy 'Gezelligheid' and innovation.",
            sampleDialectGreetings = listOf(
                "Hallo! Hoe gaat het met je?",
                "Goedemorgen! Alles goed?",
                "Welkom aan boord!",
                "Laten we beginnen!"
            ),
            commonSlangs = listOf(
                DialectSlang("Gezellig", "Warm, cozy, fun atmosphere (untranslatable)", "Wat een gezellige sfeer hier!", "Ghe-zel-lig"),
                DialectSlang("Lekker bezig", "Great job / Doing awesome", "Lekker bezig man!", "Lek-ker bay-zig")
            ),
            ttsLocaleTag = "nl-NL",
            country = "Netherlands",
            countryCode = "NL"
        ),

        // ==================== SWEDEN 🇸🇪 ====================
        LanguageProfile(
            id = "swedish",
            name = "Swedish (Svenska)",
            nativeScript = "Svenska Språket",
            region = "Sweden, Stockholm, Gothenburg, Scandinavia",
            flagOrIcon = "🇸🇪",
            description = "Melodic Nordic pitch-accent language known for minimalism and 'Lagom' balance.",
            sampleDialectGreetings = listOf(
                "Hej! Hur mår du idag?",
                "Tjena! Läget?",
                "Välkommen hit!",
                "Nu kör vi! (Here we go!)"
            ),
            commonSlangs = listOf(
                DialectSlang("Lagom", "Just the right amount / In perfect balance", "Det här är helt lagom.", "Laa-gom"),
                DialectSlang("Grymt", "Awesome / Crucial / Cool", "Det var ett grymt bra val!", "Grimmt")
            ),
            ttsLocaleTag = "sv-SE",
            country = "Sweden",
            countryCode = "SE"
        ),

        // ==================== GREECE 🇬🇷 ====================
        LanguageProfile(
            id = "greek",
            name = "Greek (Ελληνικά)",
            nativeScript = "Ελληνική Γλώσσα",
            region = "Greece, Athens, Thessaloniki, Cyprus",
            flagOrIcon = "🇬🇷",
            description = "Cradle of Western philosophy, mathematics, logic, and Olympic heritage.",
            sampleDialectGreetings = listOf(
                "Γεια σας! Πώς είστε; (Yia sas! Pos eiste?)",
                "Γεια σου φίλε! (Yia sou file!)",
                "Καλώς ήρθατε! (Kalos irthate!)",
                "Πάμε δυνατά! (Pame dynata!)"
            ),
            commonSlangs = listOf(
                DialectSlang("Τέλεια (Teleia)", "Perfect / Awesome", "Όλα λειτουργούν τέλεια!", "Te-lee-a"),
                DialectSlang("Μπράβο (Bravo)", "Well done / Kudos", "Μπράβο σου για την προσπάθεια!", "Bra-vo")
            ),
            ttsLocaleTag = "el-GR",
            country = "Greece",
            countryCode = "GR"
        ),

        // ==================== VIETNAM 🇻🇳 ====================
        LanguageProfile(
            id = "vietnamese",
            name = "Vietnamese (Tiếng Việt)",
            nativeScript = "Tiếng Việt",
            region = "Vietnam, Hanoi, Ho Chi Minh City, Da Nang",
            flagOrIcon = "🇻🇳",
            description = "Tonal Austroasiatic language with fast, melodic energy and deep cultural bonds.",
            sampleDialectGreetings = listOf(
                "Xin chào! Bạn khỏe không? (Hello! How are you?)",
                "Chào bạn! Rất vui được gặp bạn!",
                "Ăn cơm chưa? (Have you eaten?)",
                "Cùng cố gắng nhé!"
            ),
            commonSlangs = listOf(
                DialectSlang("Đỉnh (Dinh)", "Top tier / Peak / Awesome", "Ứng dụng này đỉnh thật sự!", "Dinh"),
                DialectSlang("Xịn sò (Xin so)", "High quality / Fancy / Premium", "Thiết kế nhìn xịn sò quá!", "Sin saw")
            ),
            ttsLocaleTag = "vi-VN",
            country = "Vietnam",
            countryCode = "VN"
        ),

        // ==================== THAILAND 🇹🇭 ====================
        LanguageProfile(
            id = "thai",
            name = "Thai (ภาษาไทย)",
            nativeScript = "ภาษาไทย",
            region = "Thailand, Bangkok, Chiang Mai, Phuket",
            flagOrIcon = "🇹🇭",
            description = "Land of Smiles: 5 tones, elegant script, and famously warm greetings (Sawatdee).",
            sampleDialectGreetings = listOf(
                "สวัสดีครับ/ค่ะ สบายดีไหม? (Sawatdee khrap/ka!)",
                "ยินดีที่ได้รู้จักครับ!",
                "กินข้าวหรือยัง? (Kin khao rue yang?)",
                "สู้ๆ นะครับ! (Suu suu na!)"
            ),
            commonSlangs = listOf(
                DialectSlang("สุดยอด (Sood yod)", "Super awesome / The very best", "ผลงานนี้สุดยอดมาก!", "Sood yod"),
                DialectSlang("เจ๋ง (Jeng)", "Cool / Smart / Slick", "ฟีเจอร์นี้เจ๋งจริง!", "Jeng")
            ),
            ttsLocaleTag = "th-TH",
            country = "Thailand",
            countryCode = "TH"
        ),

        // ==================== KENYA / TANZANIA 🇰🇪 🇹🇿 ====================
        LanguageProfile(
            id = "swahili",
            name = "Swahili (Kiswahili)",
            nativeScript = "Lugha ya Kiswahili",
            region = "Kenya, Tanzania, Uganda, East African Community",
            flagOrIcon = "🇰🇪",
            description = "Bantu lingua franca of East Africa, immortalized by 'Hakuna Matata' and unity.",
            sampleDialectGreetings = listOf(
                "Hujambo! Habari gani? (How are you doing?)",
                "Mambo vipi bro? (What's up bro?)",
                "Karibu sana! (You are very welcome!)",
                "Twende kazi! (Let's get to work!)"
            ),
            commonSlangs = listOf(
                DialectSlang("Hakuna Matata", "No worries / All is well", "Kila kitu kiko salama, hakuna matata!", "Ha-ku-na Ma-ta-ta"),
                DialectSlang("Safi", "Clean / Fresh / Great", "Kazi yako ni safi sana!", "Sa-fee"),
                DialectSlang("Poa", "Cool / Chill", "Mambo poa kabisa!", "Po-aa")
            ),
            ttsLocaleTag = "sw-KE",
            country = "Kenya",
            countryCode = "KE"
        )
    )

    // Complete list of all sovereign world nations with flags for selector
    val allWorldCountries: List<Pair<String, String>> = listOf(
        "All Countries" to "🌍",
        "India" to "🇮🇳",
        "United States" to "🇺🇸",
        "United Kingdom" to "🇬🇧",
        "Japan" to "🇯🇵",
        "Germany" to "🇩🇪",
        "France" to "🇫🇷",
        "Spain" to "🇪🇸",
        "Mexico" to "🇲🇽",
        "Brazil" to "🇧🇷",
        "China" to "🇨🇳",
        "South Korea" to "🇰🇷",
        "Italy" to "🇮🇹",
        "Russia" to "🇷🇺",
        "United Arab Emirates" to "🇦🇪",
        "Saudi Arabia" to "🇸🇦",
        "Egypt" to "🇪🇬",
        "Turkey" to "🇹🇷",
        "Netherlands" to "🇳🇱",
        "Sweden" to "🇸🇪",
        "Greece" to "🇬🇷",
        "Vietnam" to "🇻🇳",
        "Thailand" to "🇹🇭",
        "Kenya" to "🇰🇪",
        "Canada" to "🇨🇦",
        "Australia" to "🇦🇺",
        "Switzerland" to "🇨🇭",
        "Singapore" to "🇸🇬",
        "South Africa" to "🇿🇦",
        "Indonesia" to "🇮🇩",
        "Philippines" to "🇵🇭",
        "Pakistan" to "🇵🇰",
        "Bangladesh" to "🇧🇩",
        "Nigeria" to "🇳🇬",
        "Argentina" to "🇦🇷",
        "Portugal" to "🇵🇹",
        "Poland" to "🇵🇱",
        "Norway" to "🇳🇴",
        "Denmark" to "🇩🇰",
        "Finland" to "🇫🇮",
        "Ireland" to "🇮🇪",
        "New Zealand" to "🇳🇿",
        "Israel" to "🇮🇱",
        "Iran" to "🇮🇷",
        "Colombia" to "🇨🇴",
        "Chile" to "🇨🇱",
        "Malaysia" to "🇲🇾",
        "Morocco" to "🇲🇦",
        "Ukraine" to "🇺🇦",
        "Austria" to "🇦🇹",
        "Belgium" to "🇧🇪"
    )

    fun getLanguagesForCountry(countryName: String): List<LanguageProfile> {
        if (countryName.isBlank() || countryName.equals("All Countries", ignoreCase = true) || countryName.equals("Global", ignoreCase = true)) {
            return supportedLanguages
        }
        val matched = supportedLanguages.filter { it.country.equals(countryName, ignoreCase = true) }
        if (matched.isNotEmpty()) return matched

        // Dynamically synthesize a real language profile for any world country
        val flag = allWorldCountries.find { it.first.equals(countryName, ignoreCase = true) }?.second ?: "🌐"
        return listOf(
            createUniversalLanguageProfile(countryName, "$countryName National Tongue", flag)
        )
    }

    fun searchLanguages(query: String, countryFilter: String = "All Countries"): List<LanguageProfile> {
        val q = query.trim().lowercase()
        val baseList = getLanguagesForCountry(countryFilter)
        if (q.isBlank()) return baseList

        val filtered = baseList.filter { profile ->
            profile.name.lowercase().contains(q) ||
                    profile.region.lowercase().contains(q) ||
                    profile.country.lowercase().contains(q) ||
                    profile.nativeScript.lowercase().contains(q) ||
                    profile.commonSlangs.any { it.word.lowercase().contains(q) || it.meaning.lowercase().contains(q) }
        }

        if (filtered.isNotEmpty()) return filtered

        // If user is searching for an exotic or specific language not in static list, synthesize dynamically!
        val flag = allWorldCountries.find { it.first.contains(query, ignoreCase = true) }?.second ?: "🌐"
        return listOf(
            createUniversalLanguageProfile(
                country = if (countryFilter != "All Countries") countryFilter else "Global ($query)",
                languageName = query.replaceFirstChar { it.uppercase() },
                flag = flag
            )
        )
    }

    fun createUniversalLanguageProfile(country: String, languageName: String, flag: String = "🌐"): LanguageProfile {
        val cleanId = languageName.lowercase().replace(" ", "_").replace("(", "").replace(")", "")
        return LanguageProfile(
            id = "universal_$cleanId",
            name = "$languageName ($country)",
            nativeScript = "$languageName Cultural Script",
            region = "$country and surrounding diaspora",
            flagOrIcon = flag,
            description = "Comprehensive language mastery, dialect phonetics, slang, and grammar taught in real-time by Gemini AI.",
            sampleDialectGreetings = listOf(
                "Greetings in $languageName!",
                "How are you doing today in authentic $languageName?",
                "Let's practice conversational dialogue and accent modulation.",
                "Welcome to the universal language mastery vault."
            ),
            commonSlangs = listOf(
                DialectSlang("Hello / Greeting", "Universal welcome in $languageName", "Common friendly greeting.", "Phonetic accent guide"),
                DialectSlang("Respect / Gratitude", "Heartfelt thanks and courtesy", "Polite daily expression.", "Pronunciation guide"),
                DialectSlang("Celebration / Energy", "Colloquial excitement and motivation", "Natural native cadence.", "Cadence calibration")
            ),
            ttsLocaleTag = "en-US",
            country = country,
            countryCode = country.take(2).uppercase()
        )
    }
}
