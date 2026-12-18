package com.vegasatech.ads.data

/** Text in the user's language, falling back to English. */
fun tr(key: String): String {
    val lang = Store.state.lang
    return Strings.all[lang]?.get(key) ?: Strings.all["en"]?.get(key) ?: Extra[key] ?: key
}

/** The 12 languages for ads, voice and the mic: each name in its own script. The app's own screens use English
 *  for languages that don't have their own screen words yet. */
val LANG_NAMES = linkedMapOf("en" to "English", "hing" to "Hinglish", "hi" to "हिंदी", "pa" to "ਪੰਜਾਬੀ", "mr" to "मराठी", "gu" to "ગુજરાતી",
    "bn" to "বাংলা", "ta" to "தமிழ்", "te" to "తెలుగు", "kn" to "ಕನ್ನಡ", "ml" to "മലയാളം", "or" to "ଓଡ଼ିଆ")
/** How to ask the AI to write in each language (the script matters). */
val LANG_WORDS = mapOf("en" to "simple English", "hing" to "Hinglish (Hindi in English letters, mixed with English)", "hi" to "simple Hindi in Devanagari script",
    "pa" to "simple Punjabi in Gurmukhi script", "mr" to "simple Marathi in Devanagari script", "gu" to "simple Gujarati in Gujarati script",
    "bn" to "simple Bengali in Bengali script", "ta" to "simple Tamil in Tamil script", "te" to "simple Telugu in Telugu script",
    "kn" to "simple Kannada in Kannada script", "ml" to "simple Malayalam in Malayalam script", "or" to "simple Odia in Odia script")
/** The same languages' names in English, shown small under each. */
val LANG_EN = mapOf("en" to "English", "hing" to "Hindi in English letters", "hi" to "Hindi", "pa" to "Punjabi", "mr" to "Marathi", "gu" to "Gujarati",
    "bn" to "Bengali", "ta" to "Tamil", "te" to "Telugu", "kn" to "Kannada", "ml" to "Malayalam", "or" to "Odia")
val LANG_GLYPH = mapOf("en" to "Aa", "hing" to "Hi", "hi" to "अ", "pa" to "ੳ", "mr" to "म", "gu" to "ગ", "bn" to "অ", "ta" to "அ", "te" to "అ", "kn" to "ಅ", "ml" to "അ", "or" to "ଅ")
val SPEECH_LANG = mapOf("en" to "en-IN", "hing" to "hi-IN", "hi" to "hi-IN", "pa" to "pa-IN", "mr" to "mr-IN", "gu" to "gu-IN",
    "bn" to "bn-IN", "ta" to "ta-IN", "te" to "te-IN", "kn" to "kn-IN", "ml" to "ml-IN", "or" to "or-IN")

/** Words for the screens added after the prototype (English for now). */
private val Extra = mapOf(
    "fSquare" to "Square", "fSquareS" to "Any feed, WhatsApp DP",
)

/**
 * On-device "AI" (stage 1): understands what the owner says or types and turns it into an ad.
 * The online AI can replace this later without changing the screens.
 */
object Brain {
    private val KEYS = listOf(
        Triple("shop", Regex("kapd|kapr|cloth|garment|shop|dukaan|dukan|store|ਕੱਪੜ|कपड़|दुकान|ਦੁਕਾਨ|boutique|shoe|juti|mobile", RegexOption.IGNORE_CASE), "Shop"),
        Triple("food", Regex("food|khana|dhaba|restaurant|cafe|bakery|sweet|mithai|thali|खाना|ਖਾਣਾ|ढाबा|ਢਾਬਾ", RegexOption.IGNORE_CASE), "Food"),
        Triple("hotel", Regex("hotel|resort|homestay|stay|room|होटल|ਹੋਟਲ", RegexOption.IGNORE_CASE), "Hotel"),
        Triple("salon", Regex("salon|parlou?r|beauty|hair|spa|सैलून|पार्लर|ਪਾਰਲਰ", RegexOption.IGNORE_CASE), "Salon"),
        Triple("classes", Regex("class|coaching|tuition|academy|school|institute|कोचिंग|ਕੋਚਿੰਗ", RegexOption.IGNORE_CASE), "Classes"),
        Triple("clinic", Regex("clinic|doctor|hospital|dental|physio|क्लिनिक|ਕਲੀਨਿਕ", RegexOption.IGNORE_CASE), "Clinic"),
        Triple("event", Regex("event|party|wedding|function|opening|ਸਮਾਗਮ", RegexOption.IGNORE_CASE), "Event"),
    )
    private val OCC = listOf(
        Regex("diwali|दिवाली|ਦੀਵਾਲੀ", RegexOption.IGNORE_CASE) to "Diwali Sale",
        Regex("lohri|लोहड़ी|ਲੋਹੜੀ", RegexOption.IGNORE_CASE) to "Lohri Offer",
        Regex("holi|होली|ਹੋਲੀ", RegexOption.IGNORE_CASE) to "Holi Sale",
        Regex("christmas|xmas", RegexOption.IGNORE_CASE) to "Christmas Sale",
        Regex("new year|naya saal", RegexOption.IGNORE_CASE) to "New Year Offer",
        Regex("opening|inauguration|udghatan", RegexOption.IGNORE_CASE) to "Grand Opening",
        Regex("new stock|naya maal|new arrival|collection", RegexOption.IGNORE_CASE) to "New Collection",
        Regex("wedding|shaadi|bridal", RegexOption.IGNORE_CASE) to "Wedding Special",
        Regex("sale|सेल|ਸੇਲ|discount|chhoot|छूट|ਛੋਟ", RegexOption.IGNORE_CASE) to "Big Sale",
    )
    private val PHONE = Regex("[6-9]\\d{9}")

    data class Heard(val ad: Ad, val summary: String)

    fun understand(txt: String, fmt: String): Heard {
        val hit = KEYS.firstOrNull { it.second.containsMatchIn(txt) }
        val cat = hit?.first ?: "any"
        val type = hit?.third ?: ""
        val city = Catalog.CITIES.firstOrNull { txt.contains(it, ignoreCase = true) }
            ?: if (Regex("ਪਠਾਨਕੋਟ|पठानकोट").containsMatchIn(txt)) "Pathankot" else ""
        val pct = Regex("(\\d{1,2})\\s*(%|percent|pratishat|प्रतिशत|ਪ੍ਰਤੀਸ਼ਤ)", RegexOption.IGNORE_CASE).find(txt)?.groupValues?.get(1)
        val occ = OCC.firstOrNull { it.first.containsMatchIn(txt) }?.second
        val ph = PHONE.find(txt.replace(Regex("\\s"), ""))?.value
        Store.brand { b ->
            b.copy(cat = cat, city = city.ifEmpty { b.city }, phone = ph ?: b.phone, type = b.type.ifEmpty { type })
        }
        val first = Catalog.ideasFor(cat).first()
        val ad = Ad(title = occ ?: first.title, sub = first.sub, pal = first.pal, fmt = fmt,
            badge = if (pct != null) "$pct% OFF" else first.badge)
        val bits = listOfNotNull(type.ifEmpty { null }, city.ifEmpty { null }, pct?.let { "$it% off" })
        return Heard(ad, "Heard you ✓" + if (bits.isEmpty()) "" else " · " + bits.joinToString(" · "))
    }

    data class Result(val ad: Ad, val reply: String, val phone: String? = null, val unknown: Boolean = false)

    /** Chat commands in the editor: "bigger", "20% off", "colour", "hindi", "title: ...", etc. */
    fun command(t: String, a: Ad, hasBrandColours: Boolean): Result {
        val s = t.lowercase().trim()
        val pctM = Regex("(\\d{1,2})\\s*%").find(s)
        val compact = s.replace(Regex("\\s"), "")
        return when {
            Regex("bigger|bada|badi|zyada|larger|बड़ा|ਵੱਡਾ").containsMatchIn(s) ->
                Result(a.copy(size = minOf(1.5f, a.size + 0.15f)), "Made the big line bigger.")
            Regex("smaller|chhota|chota|छोटा|ਛੋਟਾ").containsMatchIn(s) ->
                Result(a.copy(size = maxOf(0.6f, a.size - 0.15f)), "Made it a bit smaller.")
            pctM != null -> {
                val n = pctM.groupValues[1]
                Result(a.copy(badge = "$n% OFF"), "Added a $n% off sticker.")
            }
            Regex("colou?r|rang|रंग|ਰੰਗ").containsMatchIn(s) -> {
                val min = if (hasBrandColours) -1 else 0
                val next = if (a.pal + 1 >= Catalog.PAL.size) min else a.pal + 1
                Result(a.copy(pal = next), if (next == -1) "Using your logo colours." else "New colours. Say it again for another look.")
            }
            Regex("hindi|हिंदी").containsMatchIn(s) -> {
                val nt = Catalog.HI[a.title]; val ns = Catalog.HI[a.sub]
                Result(a.copy(title = nt ?: a.title, sub = ns ?: a.sub),
                    if (nt != null || ns != null) "Changed the words to Hindi." else "I couldn't change these words yet. Type the Hindi words, like: title: बड़ी सेल")
            }
            Regex("remove (the )?(sticker|badge)|no sticker|sticker hatao").containsMatchIn(s) ->
                Result(a.copy(badge = ""), "Removed the sticker.")
            Regex("(phone|number)").containsMatchIn(s) && PHONE.containsMatchIn(compact) -> {
                val p = PHONE.find(compact)!!.value
                Result(a, "Added your WhatsApp number.", phone = p)
            }
            Regex("^(title|heading|big line)\\s*[:\\-]?\\s*").containsMatchIn(s) ->
                Result(a.copy(title = t.replace(Regex("^(title|heading|big line)\\s*[:\\-]?\\s*", RegexOption.IGNORE_CASE), "").take(60)), "Changed the big line.")
            Regex("^(sub|small line|line 2)\\s*[:\\-]?\\s*").containsMatchIn(s) ->
                Result(a.copy(sub = t.replace(Regex("^(sub|small line|line 2)\\s*[:\\-]?\\s*", RegexOption.IGNORE_CASE), "").take(50)), "Changed the small line.")
            Regex("^(say|write|likho|likh do)\\s+").containsMatchIn(s) ->
                Result(a.copy(title = t.replace(Regex("^(say|write|likho|likh do)\\s+", RegexOption.IGNORE_CASE), "").trim('"', '“', '”').take(60)), "Changed the big line.")
            t.length <= 28 -> Result(a.copy(title = t.trim()), "Put that as the big line. Say “colour” or “bigger” to style it.")
            else -> Result(a, "", unknown = true)
        }
    }

    /** Picks the shop name out of text read from a shop board photo. */
    fun nameFromBoard(text: String): Pair<String, String?> {
        val lines = text.split('\n').map { it.replace(Regex("[^A-Za-z0-9 &'.-]"), "").trim() }
            .filter { it.length >= 3 && Regex("[A-Za-z]{3}").containsMatchIn(it) }
        fun score(l: String) = l.count { it.isUpperCase() } * 2 + l.length - if (Regex("\\d{5}").containsMatchIn(l)) 20 else 0
        val name = (lines.maxByOrNull { score(it) } ?: "").replace(Regex("\\s+"), " ").take(28)
        val ph = PHONE.find(text.replace(Regex("[\\s-]"), ""))?.value
        val tc = name.lowercase().split(' ').joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
        return tc to ph
    }
}
