package com.vegasatech.ads.ui

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vegasatech.ads.R
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.SPEECH_LANG
import com.vegasatech.ads.data.Store

/** Little sounds: a soft pop when a word lands as a chip, a sparkle when the AI adds something. Quiet, and never on silent. */
object Sfx {
    private var pool: SoundPool? = null
    private var pop = 0
    private var sparkle = 0
    private lateinit var audio: AudioManager

    fun init(ctx: Context) {
        audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        pool = SoundPool.Builder().setMaxStreams(4)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build().also {
                pop = it.load(ctx, R.raw.pop, 1)
                sparkle = it.load(ctx, R.raw.sparkle, 1)
            }
    }

    private fun ok() = Store.state.sounds && this::audio.isInitialized && audio.ringerMode == AudioManager.RINGER_MODE_NORMAL

    /** [n] makes each pop a little higher, so a row of chips sounds like progress. */
    fun pop(n: Int = 0) { if (ok()) pool?.play(pop, 0.45f, 0.45f, 1, 0, (1f + 0.06f * (n % 8)).coerceAtMost(1.6f)) }
    fun sparkle() { if (ok()) pool?.play(sparkle, 0.4f, 0.4f, 1, 0, 1f) }
}

/** Speech to text that shows the words while you are still talking (Android's own recogniser). */
object LiveListener {
    var listening by mutableStateOf(false); private set
    /** 0..1 loudness, for the moving rings and sound wave. */
    var level by mutableFloatStateOf(0f); private set
    private var sr: SpeechRecognizer? = null

    fun available(ctx: Context) = SpeechRecognizer.isRecognitionAvailable(ctx)

    fun start(ctx: Context, onWords: (String, Boolean) -> Unit, onFail: (String) -> Unit) {
        stop()
        val r = runCatching { SpeechRecognizer.createSpeechRecognizer(ctx) }.getOrNull() ?: return onFail("Voice typing isn't available on this phone. Please type instead.")
        sr = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(db: Float) { level = ((db + 2f) / 12f).coerceIn(0f, 1f) }
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() { level = 0f }
            override fun onError(e: Int) {
                listening = false; level = 0f
                if (e == SpeechRecognizer.ERROR_NO_MATCH || e == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) onFail("Didn't catch that. Tap the mic and try again.")
                else if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) onFail("Please allow the microphone to speak.")
                else if (e != SpeechRecognizer.ERROR_CLIENT) onFail("Couldn't hear you just now. Please try again, or type.")
            }
            override fun onResults(b: Bundle?) {
                listening = false; level = 0f
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { onWords(it, true) }
            }
            override fun onPartialResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { onWords(it, false) }
            }
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, SPEECH_LANG[Store.state.lang] ?: "en-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
        }
        listening = true
        runCatching { r.startListening(i) }.onFailure { listening = false; onFail("Voice typing isn't available on this phone. Please type instead.") }
    }

    fun stop() {
        runCatching { sr?.stopListening(); sr?.destroy() }
        sr = null; listening = false; level = 0f
    }
}

/**
 * Spots the useful words as people type or speak (products, business types, places, days, names),
 * so they can light up and fly into chips at once. Filler words ("hai", "mein", "aur") are never picked.
 * The AI checks the whole sentence after a pause and adds what this list can't know.
 */
object Words {
    data class Hit(val start: Int, val end: Int, val label: String)

    private val PRODUCTS = mapOf(
        "🕶" to "sunglasses|shades|goggles|spectacles|specs|frames|chashma|chashme",
        "⌚" to "watch|watches|ghadi|ghadiyan",
        "👛" to "wallet|wallets|purse|purses",
        "💎" to "earring|earrings|jhumka|jhumke|jewellery|jewelry|rings|necklace|bangles|chudiyan|bracelet|bracelets",
        "👔" to "belt|belts|ties|shirts|shirt|t-shirts|tshirts|jeans|trousers|jackets|jacket|hoodies|suits|suit|kurta|kurtas|kurti|kurtis|saree|sarees|lehenga|lehengas|dupatta|clothes|kapde|kapdon",
        "👟" to "shoes|sneakers|sandals|chappal|chappals|juttis|jutti",
        "👜" to "bags|bag|handbags|backpacks|accessories",
        "🧴" to "perfume|perfumes|cosmetics",
        "🎂" to "cake|cakes|pastry|pastries|cookies",
        "🍕" to "pizza|pizzas|burger|burgers|sandwich|sandwiches|momos|noodles|chowmein",
        "☕" to "chai|tea|coffee|shakes|juice|juices",
        "🍛" to "thali|biryani|paneer|dosa|idli|samosa|chaat|golgappe|paratha|parathe|naan|sweets|mithai|ladoo|lassi",
        "💇" to "haircut|haircuts|facial|facials|makeup|mehndi|bridal|waxing|spa|massage|manicure|pedicure",
        "🛏" to "rooms|room|stay|stays|cottages|dorm",
        "📚" to "tuition|tuitions|coaching|classes|class|courses|ielts|neet|jee|books|stationery",
        "🏋" to "gym|yoga|zumba|fitness|dance",
        "📱" to "mobiles|mobile|phones|phone covers|mobile accessories|laptops|laptop|chargers|earphones",
        "💊" to "medicines|medicine|pharmacy",
        "🛋" to "furniture|sofas|beds|curtains",
        "💐" to "flowers|bouquets|plants",
        "🧸" to "toys|gifts|gift",
    )
    private val TYPES = mapOf(
        "Shop" to "dukaan|dukan|shop|store|showroom|boutique", "Cafe" to "cafe|café|coffee shop", "Restaurant" to "restaurant|dhaba|hotel restaurant|food stall|stall",
        "Salon" to "salon|parlour|parlor|beauty parlour", "Clinic" to "clinic|hospital|dental|dentist|doctor", "Hotel" to "hotel|homestay|guest house|resort|hostel",
        "Bakery" to "bakery|cake shop", "Coaching" to "academy|institute|coaching centre|tuition centre", "Gym" to "gym|fitness centre",
    )
    private val EVENTS = mapOf("🎂" to "birthday|bday|janamdin", "🎉" to "party|farewell|reunion|get together", "💍" to "wedding|shaadi|engagement|anniversary|reception",
        "🎪" to "fest|festival|mela|exhibition|sale")
    private val DAYS = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
    private val STOP = setOf("Meri", "Mera", "Mere", "Hum", "Main", "Mai", "My", "I", "We", "The", "Our", "Hamari", "Hamara", "Aur", "Hai", "And", "In", "At", "Ki", "Ka", "Ke")

    private fun word(alts: String) = Regex("(?<![\\p{L}])(" + alts + ")(?![\\p{L}])", RegexOption.IGNORE_CASE)
    private val P = PRODUCTS.map { (ic, w) -> ic to word(w) }
    private val T = TYPES.map { (lb, w) -> lb to word(w) }
    private val E = EVENTS.map { (ic, w) -> ic to word(w) }
    private val CITIES by lazy { word(Catalog.CITIES.joinToString("|") { Regex.escape(it) } + "|Delhi|Gurdaspur|Batala|Mukerian|Dinanagar|Sujanpur") }
    private val DAY = word(DAYS.joinToString("|"))
    private val TIME = Regex("(?<![\\d])(\\d{1,2})(:\\d{2})?\\s?(am|pm|baje)(?![\\p{L}])", RegexOption.IGNORE_CASE)
    private val NAME = Regex("(?<![\\p{L}])((?:[A-Z][\\p{L}'&]+)(?:\\s+(?:[A-Z][\\p{L}'&]+|&)){1,3})")

    private fun cap(s: String) = s.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }

    /** Is this chip something they sell (watches, cakes…), not a place, name, day or event? */
    fun isProduct(label: String) = PRODUCTS.keys.any { label.startsWith(it) }

    fun find(text: String): List<Hit> {
        val out = mutableListOf<Hit>()
        CITIES.findAll(text).forEach { out += Hit(it.range.first, it.range.last + 1, "📍 " + cap(it.value)) }
        // Names first ("Sharma Tea Stall" is a name, not tea): two or more capitalised words, not at the very start, not a city
        NAME.findAll(text).forEach { m ->
            val words = m.value.split(Regex("\\s+")).filter { it !in STOP }
            if (m.range.first == 0 || words.size < 2) return@forEach
            if (out.any { it.start < m.range.last + 1 && m.range.first < it.end }) return@forEach
            out += Hit(m.range.first, m.range.last + 1, "🏪 " + words.joinToString(" "))
        }
        fun free(r: IntRange) = out.none { it.start < r.last + 1 && r.first < it.end }
        P.forEach { (ic, rx) -> rx.findAll(text).filter { free(it.range) }.forEach { out += Hit(it.range.first, it.range.last + 1, "$ic " + cap(it.value)) } }
        T.forEach { (lb, rx) -> rx.findAll(text).filter { free(it.range) }.forEach { out += Hit(it.range.first, it.range.last + 1, "🏷 $lb") } }
        E.forEach { (ic, rx) -> rx.findAll(text).filter { free(it.range) }.forEach { out += Hit(it.range.first, it.range.last + 1, "$ic " + cap(it.value)) } }
        // Prices and offers (so "₹60" and "20% off" light up too)
        Regex("(₹|rs\\.?\\s?)\\s?\\d[\\d,]*|\\d[\\d,]*\\s?(rs|rupees|rupaye|/-)", RegexOption.IGNORE_CASE).findAll(text).filter { free(it.range) }
            .forEach { out += Hit(it.range.first, it.range.last + 1, "💰 ₹" + it.value.filter { c -> c.isDigit() || c == ',' }) }
        Regex("\\d+\\s?(%|percent|pc)(\\s?off)?|buy\\s?\\d+\\s?get\\s?\\d+|\\bsale\\b|\\bdiscount\\b", RegexOption.IGNORE_CASE).findAll(text).filter { free(it.range) }
            .forEach { out += Hit(it.range.first, it.range.last + 1, "🔥 " + cap(it.value.replace(Regex("\\s?(percent|pc)", RegexOption.IGNORE_CASE), "%"))) }
        Regex("\\b(naya|nayi|new|aaj se|today|fresh)\\b", RegexOption.IGNORE_CASE).findAll(text).filter { free(it.range) }
            .forEach { out += Hit(it.range.first, it.range.last + 1, "✨ " + cap(it.value)) }
        DAY.findAll(text).forEach { out += Hit(it.range.first, it.range.last + 1, "📅 " + cap(it.value)) }
        TIME.findAll(text).forEach { out += Hit(it.range.first, it.range.last + 1, "🕗 " + it.value.lowercase()) }
        return out.sortedBy { it.start }.distinctBy { it.label.lowercase() }
    }
}
