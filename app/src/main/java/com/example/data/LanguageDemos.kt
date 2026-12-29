package com.example.data

data class LanguageDemoPreset(
    val codeName: String,
    val nativeLabel: String,
    val bcp47: String,
    val sampleUtterance: String,
    val displayText: String,
    val speechText: String
)

/**
 * Curated multilingual showcase presets with separate:
 * - displayText: Romanized / readable on-screen text (Tenglish for Telugu, Hinglish for Hindi, etc.)
 * - speechText: Strictly native script sent exclusively to Sarvam AI TTS with matching language_code.
 */
object LanguageDemos {

    val all: List<LanguageDemoPreset> = listOf(
        LanguageDemoPreset(
            codeName = "Telugu",
            nativeLabel = "తెలుగు",
            bcp47 = "te-IN",
            sampleUtterance = "Naa peru Sai Kumar, AP Guntur district, OBC, B.Tech 2nd year, 84% marks, income 1.8 lakh. Telugu lo cheppu.",
            displayText = "Namaste Sai Kumar! Nenu mee details auto-fill chesanu. Meeru AP Vidya Deevena (100% tuition fee) mariyu Vasathi Deevena (₹20,000/yr) ki eligible avutaru. Income certificate, Caste certificate, Bank passbook ready ga unchukondi.",
            speechText = "నమస్తే సాయి కుమార్! నేను మీ వివరాలు ఆటో ఫిల్ చేసాను. మీరు ఆంధ్రప్రదేశ్ విద్యా దీవెన నూరు శాతం ట్యూషన్ ఫీజు మరియు వసతి దీవెన ఇరవై వేల రూపాయలకు అర్హులు. ఇన్‌కమ్ సర్టిఫికెట్, కుల ధృవీకరణ పత్రం మరియు బ్యాంక్ పాస్‌బుక్ సిద్ధంగా ఉంచుకోండి."
        ),
        LanguageDemoPreset(
            codeName = "Hindi",
            nativeLabel = "हिंदी",
            bcp47 = "hi-IN",
            sampleUtterance = "Mera naam Priya Verma hai, UP Lucknow, OBC, BSc, 82% marks, family income 2 lakh. Hindi mein bolo.",
            displayText = "Namaste Priya! Aapki details auto-fill ho gayi hain. Aap UP Post-Matric Scholarship aur National Scholarship Portal ke liye eligible hain — lagbhag ₹36,000 saalana mil sakta hai. Income certificate, marksheet aur bank passbook ready rakhein.",
            speechText = "नमस्ते प्रिया! आपकी जानकारी ऑटो फिल हो गई है। आप यूपी पोस्ट मैट्रिक स्कॉलरशिप और नेशनल स्कॉलरशिप पोर्टल के लिए पात्र हैं, जिससे आपको लगभग छत्तीस हजार रुपये सालाना मिल सकते हैं। आय प्रमाण पत्र, मार्कशीट और बैंक पासबुक तैयार रखें।"
        ),
        LanguageDemoPreset(
            codeName = "Tamil",
            nativeLabel = "தமிழ்",
            bcp47 = "ta-IN",
            sampleUtterance = "En peyar Karthik, Tamil Nadu, OBC, Engineering, 83% marks, income 1.9 lakh. Tamil la sollunga.",
            displayText = "Vanakkam Karthik! Ungal details auto-fill aagiduchu. Neenga Tamil Nadu Post-Matric & National scholarships-ku eligible — varushathuku ₹30,000+ kidaikkum. Income, community certificate & bank passbook ready-ah vachukkonga.",
            speechText = "வணக்கம் கார்த்திக்! உங்கள் விவரங்கள் தானாக நிரப்பப்பட்டுள்ளன. நீங்கள் தமிழ்நாடு போஸ்ட் மெட்ரிக் மற்றும் தேசிய உதவித்தொகைக்கு தகுதியுடையவர். ஆண்டுக்கு முப்பதாயிரம் ரூபாய்களுக்கு மேல் கிடைக்க வாய்ப்புள்ளது. வருமான சான்றிதழ், சாதி சான்றிதழ் மற்றும் வங்கி கணக்கு புத்தகத்தை தயாராக வைத்திருங்கள்."
        ),
        LanguageDemoPreset(
            codeName = "Kannada",
            nativeLabel = "ಕನ್ನಡ",
            bcp47 = "kn-IN",
            sampleUtterance = "Nanna hesaru Deepa, Karnataka, OBC, B.E, 85% marks, income 1.7 lakh. Kannada dalli heli.",
            displayText = "Namaskara Deepa! Nimma details auto-fill aagide. Neevu Karnataka SSP Post-Matric & Merit Scholarship-ge eligible — varshakke ₹25,000+ sigutte. Income certificate, marks card & bank passbook ready ittkoli.",
            speechText = "ನಮಸ್ಕಾರ ದೀಪಾ! ನಿಮ್ಮ ವಿವರಗಳನ್ನು ಆಟೋ ಫಿಲ್ ಮಾಡಲಾಗಿದೆ. ನೀವು ಕರ್ನಾಟಕ ಎಸ್‌ಎಸ್‌ಪಿ ಪೋಸ್ಟ್ ಮೆಟ್ರಿಕ್ ಮತ್ತು ಮೆರಿಟ್ ವಿದ್ಯಾರ್ಥಿವೇತನಕ್ಕೆ ಅರ್ಹರಾಗಿದ್ದೀರಿ. ವರ್ಷಕ್ಕೆ ಇಪ್ಪತ್ತೈದು ಸಾವಿರ ರೂಪಾಯಿಗಳಿಗೂ ಹೆಚ್ಚು ಸಿಗಲಿದೆ. ಆದಾಯ ಪ್ರಮಾಣಪತ್ರ, ಅಂಕಪಟ್ಟಿ ಮತ್ತು ಬ್ಯಾಂಕ್ ಪಾಸ್‌ಬುಕ್ ಸಿದ್ಧವಾಗಿಟ್ಟುಕೊಳ್ಳಿ."
        ),
        LanguageDemoPreset(
            codeName = "Marathi",
            nativeLabel = "मराठी",
            bcp47 = "mr-IN",
            sampleUtterance = "Maze naav Rohan Patil, Maharashtra, OBC, B.Tech, 81% marks, income 2 lakh. Marathi madhe sanga.",
            displayText = "Namaskar Rohan! Tumchi mahiti auto-fill jhali aahe. Tumhi MahaDBT Post-Matric Scholarship sathi patra aahat — tuition fee ani maintenance support milel. Income certificate, caste certificate ani bank passbook tayar theva.",
            speechText = "नमस्कार रोहन! तुमची माहिती ऑटो फिल झाली आहे. तुम्ही महा डीबीटी पोस्ट मॅट्रिक शिष्यवृत्तीसाठी पात्र आहात, ज्यामध्ये ट्युशन फी आणि देखभाल भत्ता मिळतो. उत्पन्न दाखला, जात प्रमाणपत्र आणि बँक पासबुक तयार ठेवा."
        ),
        LanguageDemoPreset(
            codeName = "Bengali",
            nativeLabel = "বাংলা",
            bcp47 = "bn-IN",
            sampleUtterance = "Amar naam Ananya Sen, West Bengal, OBC, BSc, 84% marks, income 1.8 lakh. Banglay bolo.",
            displayText = "Nomoshkar Ananya! Apnar tottho auto-fill hoye geche. Apni Swami Vivekananda Merit-cum-Means Scholarship er jonno joggo — bochore ₹18,000+ paben. Income certificate, marksheet ebong bank passbook ready rakhun.",
            speechText = "নমস্কার অনন্যা! আপনার তথ্য অটো ফিল হয়ে গেছে। আপনি স্বামী বিবেকানন্দ মেরিট কাম মিনস স্কলারশিপের জন্য যোগ্য। বছরে আঠারো হাজার টাকার বেশি পেতে পারেন। আয়ের শংসাপত্র, মার্কশিট এবং ব্যাংক পাসবুক প্রস্তুত রাখুন।"
        ),
        LanguageDemoPreset(
            codeName = "English",
            nativeLabel = "English",
            bcp47 = "en-IN",
            sampleUtterance = "My name is Sai Kumar, Andhra Pradesh, OBC, B.Tech 2nd year, 84% marks, annual income 1.8 lakh.",
            displayText = "Hello Sai Kumar! Your profile is filled and matched with Vidya Deevena (100% tuition fee) plus Vasathi Deevena (₹20,000/yr). Please keep your Income Certificate, Caste Certificate, Bonafide, and Bank Passbook ready.",
            speechText = "Hello Sai Kumar! Your profile is filled and matched with Vidya Deevena full tuition fee reimbursement plus Vasathi Deevena twenty thousand rupees per year. Please keep your Income Certificate, Caste Certificate, Bonafide Certificate, and Bank Passbook ready."
        )
    )

    fun forLanguage(languageName: String): LanguageDemoPreset =
        all.firstOrNull { it.codeName.equals(languageName.trim(), ignoreCase = true) } ?: all.last()
}
