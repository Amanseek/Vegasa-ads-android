package com.vegasatech.ads.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import com.vegasatech.ads.render.AdRenderer
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Talks to the same Vegasa AI backend the website uses (vegasatech.in/ads/...).
 * No secret keys live in the app: the backend holds them and applies its daily spending cap.
 * Every call is blocking: run it off the main thread.
 */
object Backend {
    private const val BASE = "https://vegasatech.in"

    /** A random id for this phone (not linked to the person). The backend uses it for the free daily allowance. */
    @Volatile var device: String = ""
    fun init(ctx: Context) {
        val p = ctx.getSharedPreferences("vegasa", Context.MODE_PRIVATE)
        device = p.getString("device", null) ?: java.util.UUID.randomUUID().toString().also { p.edit().putString("device", it).apply() }
    }

    /** A plain-words error to show the owner. */
    class Problem(msg: String) : Exception(msg)

    private val LANG_NAME = mapOf("en" to "English", "hi" to "Hindi", "hing" to "Hinglish", "pa" to "Punjabi", "mr" to "Marathi", "gu" to "Gujarati",
        "bn" to "Bengali", "ta" to "Tamil", "te" to "Telugu", "kn" to "Kannada", "ml" to "Malayalam", "or" to "Odia")

    // ---------- low level ----------

    private fun open(path: String, method: String = "GET", timeoutSec: Int = 60): HttpURLConnection =
        (URL(BASE + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = timeoutSec * 1000
            setRequestProperty("User-Agent", "VegasaAdsAndroid")
            if (device.isNotEmpty()) setRequestProperty("x-vegasa-device", device)
        }

    private fun postJson(path: String, body: JSONObject, timeoutSec: Int = 90): ByteArray {
        val c = open(path, "POST", timeoutSec)
        try {
            c.doOutput = true
            c.setRequestProperty("content-type", "application/json")
            c.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = c.responseCode
            val bytes = (if (code in 200..299) c.inputStream else c.errorStream)?.use { it.readBytes() } ?: ByteArray(0)
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(String(bytes)).optString("error") }.getOrNull()
                throw Problem(msg?.takeIf { it.isNotBlank() } ?: friendly(code))
            }
            return bytes
        } catch (e: Problem) { throw e
        } catch (e: Exception) { throw Problem("No internet right now. Please check your connection and try again.")
        } finally { c.disconnect() }
    }

    /** For the acted ads (data/Acted.kt): a server file, and a JSON request. */
    fun bytes(path: String, timeoutSec: Int = 60): ByteArray = get(path, timeoutSec)
    fun post(path: String, body: JSONObject, timeoutSec: Int = 60): JSONObject = JSONObject(String(postJson(path, body, timeoutSec)))
    fun getJson(path: String, timeoutSec: Int = 30): JSONObject = JSONObject(String(get(path, timeoutSec)))

    private fun get(path: String, timeoutSec: Int = 60): ByteArray {
        val c = open(path, "GET", timeoutSec)
        try {
            val code = c.responseCode
            if (code !in 200..299) {
                // keep the server's own words ("Not found", a limit message...): screens act on them
                val msg = runCatching { JSONObject(String(c.errorStream!!.use { it.readBytes() })).optString("error") }.getOrNull()
                throw Problem(msg?.takeIf { it.isNotBlank() } ?: friendly(code))
            }
            return c.inputStream.use { it.readBytes() }
        } catch (e: Problem) { throw e
        } catch (e: Exception) { throw Problem("No internet right now. Please check your connection and try again.")
        } finally { c.disconnect() }
    }

    data class Biz(
        val name: String, val type: String, val cat: String, val sells: List<String>, val city: String, val area: String, val phone: String,
        val extra: List<String>, val rating: String, val reviews: Int, val found: Boolean, val praise: List<String>,
    )

    /** What the owner said about their business, understood by the AI. [quick] = no Google lookup (for live chips). */
    fun biz(text: String, kind: String, lang: String, quick: Boolean): Biz {
        val o = JSONObject(String(postJson("/ads/biz", JSONObject().put("text", text.take(500)).put("kind", kind).put("lang", lang).put("quick", quick), if (quick) 25 else 60)))
        val g = o.optJSONObject("google")
        fun JSONArray?.list() = this.strings()
        return Biz(
            name = g?.optString("name")?.takeIf { it.isNotBlank() } ?: o.optString("name"), type = o.optString("type"), cat = o.optString("cat", "any"),
            sells = o.optJSONArray("sells").list(), city = o.optString("city"), area = o.optString("area"), phone = o.optString("phone"),
            extra = o.optJSONArray("extra").list(),
            rating = g?.optDouble("rating")?.takeIf { !it.isNaN() && it > 0 }?.let { "%.1f".format(it) } ?: "",
            reviews = g?.optInt("reviews") ?: 0, found = g != null, praise = g?.optJSONArray("praise").list(),
        )
    }

    /** Tells our server about a Google Play purchase. Returns the plan period ("monthly"/"quarterly"/"yearly"). */
    fun verify(token: String, product: String): String {
        val o = JSONObject(String(postJson("/ads/verify", JSONObject().put("token", token).put("product", product), 30)))
        return o.optString("base")
    }

    private fun friendly(code: Int) = when (code) {
        429 -> "Too many tries just now. Please wait a few minutes."
        in 500..599 -> "The AI is busy right now. Please try again in a minute."
        else -> "Something went wrong. Please try again."
    }

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).take(10).joinToString("") { "%02x".format(it) }

    // ---------- ad ideas and writing ----------

    data class AiIdea(
        val title: String, val big: String, val small: String, val badge: String, val cta: String,
        val mood: List<String>, val season: String, val caption: String, val hashtags: List<String>,
        val points: List<String> = emptyList(), val quote: String = "", val accent: String = "", val templates: List<String> = emptyList(),
        val why: String = "",
    )

    private fun about(b: Brand, extra: String): String = listOf(
        b.type.ifBlank { Catalog.CATS.firstOrNull { it.key == b.cat }?.name ?: "" }.let { if (it.isNotBlank()) "Business type: $it" else "" },
        if (b.sells.isNotBlank()) "Sells: " + b.sellList.joinToString(", ") else "",
        listOf(b.area, b.city).filter { it.isNotBlank() }.joinToString(", ").let { if (it.isNotBlank()) "Area: $it" else "" },
        if (b.landmark.isNotBlank()) "Where to find them: ${b.landmark}" else "",
        if (b.hours.isNotBlank()) "Open: ${b.hours}" else "",
        if (b.phone.isNotBlank()) "Phone/WhatsApp: ${b.phone}" else "",
        if (b.rating.isNotBlank()) "Google rating ${b.rating} from ${b.reviews} reviews" else "",
        if (b.about.isNotBlank()) "Owner says: " + b.about.take(300) else "",
        if (b.factList.isNotEmpty()) "The owner told us: " + b.factList.joinToString("; ") { (q, a) -> "$q $a" }.take(700) else "",
        extra,
    ).filter { it.isNotBlank() }.joinToString(". ").take(1500)

    /** Ad ideas from the owner's details. [own] = make one idea from what the owner said. */
    fun ideas(brand: Brand, lang: String, own: String? = null, more: Boolean = false): List<AiIdea> {
        val body = JSONObject()
            .put("name", brand.name).put("lang", lang).put("goal", "")
            .put("about", about(brand, own ?: ""))
        if (!own.isNullOrBlank()) body.put("own", own.take(200))
        if (more) body.put("more", true)
        val o = JSONObject(String(postJson("/ads/plan", body)))
        val arr = o.optJSONArray("ideas") ?: JSONArray()
        return (0 until arr.length()).map { arr.getJSONObject(it) }.map { x ->
            AiIdea(
                title = x.optString("title"), big = x.optString("big"), small = x.optString("small"),
                badge = x.optString("badge"), cta = x.optString("cta"),
                mood = x.optJSONArray("mood").strings(), season = x.optString("season", "none"),
                caption = x.optString("caption"), hashtags = x.optJSONArray("hashtags").strings(),
                points = x.optJSONArray("points").strings(), quote = x.optString("quote"), accent = x.optString("accent"),
                templates = x.optJSONArray("templates").strings(), why = x.optString("why"),
            )
        }.filter { it.big.isNotBlank() }.ifEmpty { throw Problem("The AI didn't come up with ideas this time. Please try again.") }
    }

    /** Create: what the AI understood from what they typed, and 3 different ads (a photo, big words, a scene). */
    data class Made(val understood: String, val subject: String, val ads: List<MadeAd>)
    data class MadeAd(val look: String, val picture: String, val big: String, val small: String, val cta: String, val badge: String,
                      val why: String, val slides: List<String>, val music: String, val season: String, val caption: String, val hashtags: List<String>,
                      val scenes: List<Scene> = emptyList(), val wa: Boolean = true, val contact: String = "",
                      val textStyle: String = "", val hl: String = "", val pos: String = "")
    fun make3(brand: Brand, want: String, fmt: String, lang: String, scenes: Int = 5): Made {
        val body = JSONObject().put("want", want.take(600)).put("fmt", fmt).put("lang", lang).put("scenes", scenes).put("about", about(brand, "Name: ${brand.name}"))
        val o = JSONObject(String(postJson("/ads/make3", body, 60)))
        val arr = o.optJSONArray("ads") ?: throw Problem("The AI couldn't make ads this time. Please try again.")
        val ads = (0 until arr.length()).map { arr.getJSONObject(it) }.map { x ->
            MadeAd(x.optString("look"), x.optString("picture"), x.optString("big"), x.optString("small"), x.optString("cta"), x.optString("badge"),
                x.optString("why"), x.optJSONArray("slides").strings(), x.optString("music", "upbeat"), x.optString("season", "none"),
                x.optString("caption"), x.optJSONArray("hashtags").strings(),
                x.optJSONArray("scenes")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { c -> Scene(c.optString("role"), c.optString("words"), c.optString("sub"), c.optString("picture"), "", c.optString("clip"), d = c.optJSONObject("d")?.toString().orEmpty()) } } ?: emptyList(),
                x.optBoolean("wa", true), x.optString("contact"),
                x.optJSONObject("text")?.optString("style").orEmpty(), x.optJSONObject("text")?.optString("hl").orEmpty(), x.optJSONObject("text")?.optString("pos").orEmpty())
        }.filter { it.big.isNotBlank() }.ifEmpty { throw Problem("The AI couldn't make ads this time. Please try again.") }
        return Made(o.optString("understood", "Your ad"), o.optString("subject"), ads)
    }

    /** One made ad as an ad in the app ([fmt] is the app's size key). */
    fun toAd(m: MadeAd, fmt: String, pal: Int, phone: String, brand: Brand? = null): Ad = Ad(
        title = m.big.take(60), sub = m.small.take(60), badge = m.badge.take(14).uppercase(), pal = pal, fmt = fmt,
        caption = (m.caption + contactLines(brand, m.contact) + if (m.hashtags.isNotEmpty()) "\n\n" + m.hashtags.joinToString(" ") { "#$it" } else "").take(1100),
        music = m.music.ifBlank { "upbeat" }, mood = m.picture, season = m.season, cta = m.cta.take(30),
        tpl = "big", tpls = if (m.look == "bold") "big|minimal|split" else "big|split|newarrival",
        why = m.why.take(140), slides = m.slides.take(5).joinToString("|") { it.replace("|", "/") }, voiceOn = false,
        scenes = if (m.scenes.size > 1) Scene.write(m.scenes) else "", wa = m.wa, contact = m.contact,
        look = m.textStyle, hl = m.hl, pos = m.pos,
    )

    /** Where and how to reach them, for the caption (people can tap the number and the map link). */
    private fun contactLines(b: Brand?, contact: String): String {
        if (b == null || contact == "none") return ""
        val l = listOfNotNull(
            b.landmark.ifBlank { listOf(b.area, b.city).filter { it.isNotBlank() }.joinToString(", ") }.takeIf { it.isNotBlank() && contact != "online" }?.let { "📍 $it" },
            b.hours.takeIf { it.isNotBlank() && contact == "visit" }?.let { "🕘 $it" },
            b.maps.takeIf { it.isNotBlank() && contact == "visit" }?.let { "🗺️ $it" },
            b.phone.takeIf { it.isNotBlank() }?.let { "📞 $it" + if (contact == "whatsapp" || contact == "call") " (WhatsApp)" else "" },
        )
        return if (l.isEmpty()) "" else "\n\n" + l.joinToString("\n")
    }

    /** The AI changes the ad's words the way they asked ("shorter", "in Hindi", "add 20% off"). */
    data class Words(val big: String, val small: String, val badge: String, val cta: String, val caption: String, val hl: String = "",
                     val scenes: List<Pair<String, String>> = emptyList(), val said: String = "")
    fun rewrite(brand: Brand, ad: Ad, ask: String, lang: String): Words {
        val sc = ad.sceneList
        val body = JSONObject().put("ask", ask.take(200)).put("lang", lang).put("about", about(brand, "Name: ${brand.name}"))
            .put("want", ad.want.ifBlank { listOf(ad.title, ad.sub).filter { it.isNotBlank() }.joinToString(". ") }.take(400))
            .put("big", ad.title).put("small", ad.sub).put("badge", ad.badge).put("cta", ad.cta).put("caption", ad.caption.take(600))
            .put("scenes", JSONArray().apply { if (sc.size > 1) sc.forEach { put(JSONObject().put("words", it.words).put("sub", it.sub)) } })
        val o = JSONObject(String(postJson("/ads/rewrite", body, 40)))
        if (o.has("error")) throw Problem(o.optString("error"))
        val outScenes = o.optJSONArray("scenes")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { it.optString("words") to it.optString("sub") } } ?: emptyList()
        return Words(o.optString("big").ifBlank { ad.title }, o.optString("small"), o.optString("badge"), o.optString("cta"), o.optString("caption"),
            o.optString("hl"), outScenes, o.optString("said"))
    }

    /** Short things to make today, written by the AI from the business and the date (refreshed once a day). */
    fun suggest(brand: Brand, lang: String): List<String> {
        val body = JSONObject().put("lang", lang).put("about", about(brand, "Name: ${brand.name}"))
        return JSONObject(String(postJson("/ads/suggest", body, 25))).optJSONArray("ideas").strings().take(6)
    }

    /** The AI's next question to understand the business, with suggested answers (null when it knows enough). */
    data class Learn(val q: String, val why: String, val options: List<String>, val key: String = "")
    fun learn(brand: Brand, lang: String): Learn? {
        val body = JSONObject().put("lang", lang).put("about", about(brand, "Name: ${brand.name}"))
            .put("asked", JSONArray(brand.facts.lines().mapNotNull { l -> l.split("|", limit = 2).firstOrNull()?.takeIf { it.isNotBlank() } }))
        val o = JSONObject(String(postJson("/ads/learn", body, 25)))
        val q = o.optJSONObject("next") ?: return null
        return Learn(q.optString("q"), q.optString("why"), q.optJSONArray("options").strings(), q.optString("key")).takeIf { it.q.isNotBlank() }
    }

    /** One quick question when something important is missing (null = nothing to ask). Not counted as an AI ad. */
    data class Ask(val q: String, val options: List<String>, val key: String = "")
    fun ask(brand: Brand, want: String, fmt: String, lang: String): Ask? = runCatching {
        val body = JSONObject().put("want", want.take(400)).put("fmt", fmt).put("lang", lang).put("about", about(brand, "Name: ${brand.name}"))
        val a = JSONObject(String(postJson("/ads/ask", body, 20))).optJSONObject("ask") ?: return null
        Ask(a.optString("q"), a.optJSONArray("options").strings(), a.optString("key")).takeIf { it.q.isNotBlank() }
    }.getOrNull()

    /** The questions this ad really needs (0-3, most important first): the AI decides how many. */
    fun asks(brand: Brand, want: String, fmt: String, lang: String): List<Ask> = runCatching {
        val body = JSONObject().put("want", want.take(400)).put("fmt", fmt).put("lang", lang).put("about", about(brand, "Name: ${brand.name}")).put("many", true)
        val arr = JSONObject(String(postJson("/ads/ask", body, 20))).optJSONArray("asks") ?: return emptyList()
        (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.map { a -> Ask(a.optString("q"), a.optJSONArray("options").strings(), a.optString("key")) }.filter { it.q.isNotBlank() }.take(3)
    }.getOrDefault(emptyList())

    /** The pictures for a story video's scenes, made together (one AI video). Null where one couldn't be made. */
    fun story(ctx: Context, pictures: List<String>, season: String): List<String?> {
        val body = JSONObject().put("pictures", JSONArray(pictures.map { it.take(110) })).put("season", season.ifBlank { "none" })
        val arr = JSONObject(String(postJson("/ads/story", body, 180))).optJSONArray("srcs") ?: throw Problem("We couldn't make the pictures just now. Please try again.")
        return (0 until arr.length()).map { i -> arr.optString(i).takeIf { it.isNotBlank() && it != "null" }?.let { src -> runCatching { savePicture(ctx, get(src, 60)) }.getOrNull() } }
    }

    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }

    /** Turns an AI idea into an ad. */
    fun toAd(i: AiIdea, fmt: String, pal: Int, phone: String): Ad = Ad(
        title = i.big.take(60), sub = i.small.take(60), badge = i.badge.take(14).uppercase(), pal = pal, fmt = fmt,
        caption = (i.caption + if (i.hashtags.isNotEmpty()) "\n\n" + i.hashtags.joinToString(" ") { "#$it" } else "").take(900),
        music = musicFor(i), mood = i.mood.joinToString("|"), season = i.season, cta = i.cta.take(30),
        points = i.points.take(6).joinToString("|") { it.replace("|", "/") }, quote = i.quote.take(140), accent = i.accent.take(16),
        tpls = com.vegasatech.ads.render.Designs.fromWebsite(i.templates).joinToString("|"),
        tpl = com.vegasatech.ads.render.Designs.fromWebsite(i.templates).firstOrNull() ?: "big",
        why = i.why.take(140),
    )

    /** Picks background music that suits the idea. */
    fun musicFor(i: AiIdea): String = when {
        i.season.contains("lohri", true) || Store.state.lang == "pa" -> "bhangra"
        i.season.contains("diwali", true) || i.season.contains("holi", true) || i.season.contains("wedding", true) -> "festive"
        i.season.contains("christmas", true) || i.season.contains("new", true) -> "upbeat"
        else -> "upbeat"
    }

    // ---------- sound ----------

    /** The words the voice will say (about 12 seconds). */
    fun script(brand: Brand, ad: Ad, lang: String): String {
        val body = JSONObject()
            .put("name", brand.name).put("type", brand.type).put("area", brand.city)
            .put("title", ad.title).put("big", ad.title).put("small", ad.sub).put("badge", ad.badge)
            .put("cta", ad.cta.ifBlank { "WhatsApp us today" }).put("phone", brand.phone)
            .put("lang", LANG_NAME[lang] ?: "English").put("kind", "ad").put("seconds", 12)
        return JSONObject(String(postJson("/ads/script", body))).optString("script").ifBlank { throw Problem("We couldn't write the words just now.") }
    }

    /** Recorded voice (WAV), kept on the phone so the same words never cost twice. */
    fun voice(ctx: Context, script: String, who: String, lang: String): File {
        val f = File(File(ctx.cacheDir, "voice").apply { mkdirs() }, hash("$who|$lang|$script") + ".wav")
        if (f.exists() && f.length() > 1000) return f
        val body = JSONObject().put("script", script).put("voice", who).put("lang", LANG_NAME[lang] ?: "English")
        f.writeBytes(postJson("/ads/voice", body, 120))
        return f
    }

    /** Background music (made once by Vegasa, kept on the phone after the first download). */
    /** The beat of a music track: (seconds between beats, time of the first beat), or null if not known.
     *  The list comes from our server once and is kept on the phone. */
    fun beatOf(ctx: Context, id: String): Pair<Float, Float>? {
        val f = File(File(ctx.filesDir, "music").apply { mkdirs() }, "beats.json")
        fun read(): JSONObject? = runCatching { JSONObject(f.readText()) }.getOrNull()
        var o = read()
        // refreshed once a day, so better beats from the server reach phones that already have a list
        if (o?.has(id) != true || System.currentTimeMillis() - f.lastModified() > 86_400_000L) runCatching {
            val got = JSONObject(String(get("/ads/music", 20))).optJSONObject("beats")
            if (got != null) { f.writeText(got.toString()); o = got }
        }
        val b = o?.optJSONObject(id) ?: return null
        val bpm = b.optDouble("bpm", 0.0); if (bpm < 50 || bpm > 200) return null
        return (60.0 / bpm).toFloat() to b.optDouble("at", 0.0).toFloat().coerceIn(0f, 2f)
    }

    fun music(ctx: Context, id: String): File {
        val f = File(File(ctx.filesDir, "music").apply { mkdirs() }, "$id.mp3")
        if (f.exists() && f.length() > 10_000) return f
        val tmp = File(f.parentFile, "$id.part")
        tmp.writeBytes(get("/ads/music/$id.mp3", 90))
        tmp.renameTo(f)
        return f
    }

    val MUSIC = listOf(
        "upbeat" to "Happy", "festive" to "Festive", "bhangra" to "Bhangra", "bollywood" to "Bollywood",
        "calm" to "Calm", "luxury" to "Luxury", "devotional" to "Peaceful", "hills" to "Nature",
        "business" to "Business", "cinematic" to "Cinematic", "lofi" to "Lo-fi", "playful" to "Playful",
        "shaadi" to "Shaadi", "garba" to "Garba", "sufi" to "Sufi", "xmas" to "Christmas",
        "sale" to "Sale hype", "kids" to "Kids", "south" to "South Indian", "gym" to "Gym",
    )

    // ---------- pictures ----------

    /** AI background picture for this ad. Returns the saved photo path. */
    fun aiBackground(ctx: Context, brand: Brand, ad: Ad): String {
        val body = JSONObject().put("type", brand.type.ifBlank { brand.cat }).put("area", brand.city)
            .put("title", ad.title).put("big", ad.title)
            .put("mood", JSONArray(ad.mood.split("|").filter { it.isNotBlank() })).put("season", ad.season.ifBlank { "none" })
        val src = JSONObject(String(postJson("/ads/aibg", body, 120))).optString("src")
        if (src.isBlank()) throw Problem("We couldn't make a picture just now. Please try again.")
        return savePicture(ctx, get(src, 60))
    }

    /**
     * One real-looking AI photo of what they sell, in one [look] (dark, wood, life, studio, festive).
     * Each call is one AI picture from the day's allowance. Returns the saved photo path.
     */
    fun aiProduct(ctx: Context, subject: String, look: String, season: String, n: Int, tall: Boolean = false): String {
        val body = JSONObject().put("style", "product").put("subject", subject.take(110)).put("look", look).put("season", season.ifBlank { "none" }).put("n", n).put("tall", tall)
        val src = JSONObject(String(postJson("/ads/aibg", body, 120))).optString("src")
        if (src.isBlank()) throw Problem("We couldn't make a picture just now. Please try again.")
        return savePicture(ctx, get(src, 60))
    }

    /** Better light, colour and sharpness for the owner's own photo. Nothing is added or removed. */
    fun improvePhoto(ctx: Context, path: String): String {
        val b = AdRenderer.photo(path, 1280) ?: throw Problem("Couldn't open that photo.")
        val out = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 88, out)
        val body = JSONObject().put("photo", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)).put("ratio", b.width / b.height.toDouble())
        val src = JSONObject(String(postJson("/ads/enhance", body, 120))).optString("src")
        if (src.isBlank()) throw Problem("We couldn't improve that photo just now. Please try again.")
        return savePicture(ctx, get(src, 60))
    }

    /** A free stock photo (Pixabay, through our server) for this business type. [n] picks a different one each time. */
    /** The AI's plan for what the owner wants to do: a few posts, each with what, where and when. */
    data class PlanStep(val kind: String, val title: String, val where: String, val whenText: String, val prompt: String)
    data class Plan(val goal: String, val title: String, val why: String, val steps: List<PlanStep>)
    fun goal(brand: Brand, goal: String, lang: String, change: String? = null, prev: Plan? = null): Plan {
        val body = JSONObject().put("goal", goal.take(300)).put("about", about(brand, "Name: ${brand.name}")).put("lang", lang)
        if (change != null && prev != null) body.put("change", change.take(200)).put("prev", (listOf(prev.title) + prev.steps.map { "${it.title} (${it.where}, ${it.whenText})" }).joinToString("; "))
        val o = JSONObject(String(postJson("/ads/goal", body, 60)))
        val arr = o.optJSONArray("steps") ?: throw Problem("The AI couldn't make a plan. Please try again.")
        val steps = (0 until arr.length()).map { i -> arr.getJSONObject(i).let { PlanStep(it.optString("kind", "post"), it.optString("title"), it.optString("where"), it.optString("when"), it.optString("prompt")) } }
        return Plan(goal, o.optString("title"), o.optString("why"), steps)
    }

    /** Today's AI on this phone: (used, max) for AI ads and for AI pictures. Null if the server can't be reached. */
    data class Usage(val ideas: Pair<Int, Int>, val pics: Pair<Int, Int>, val plan: String = "", val paid: String = "", val until: Long = 0, val renews: Boolean = true,
                     val alive: Pair<Int, Int> = 0 to 1, val monthly: Boolean = false)
    fun usage(): Usage? = runCatching {
        val o = JSONObject(String(get("/ads/usage", 15)))
        val i = o.getJSONObject("ideas"); val p = o.getJSONObject("pics"); val a = o.optJSONObject("alive")
        Usage(i.optInt("used") to i.optInt("max", 5), p.optInt("used") to p.optInt("max", 5),
            o.optString("plan"), o.optString("paid"), o.optLong("until"), o.optBoolean("renews", true),
            (a?.optInt("used") ?: 0) to (a?.optInt("max", 1) ?: 1), o.optBoolean("month"))
    }.getOrNull()

    /** Sends the last crash's error text to Vegasa (no personal details), so problems on real phones can be fixed. */
    fun sendCrash(text: String) { postJson("/ads/crash", JSONObject().put("text", text.take(7000)), 20) }

    // ---------- "Premium video": real AI video clips for each scene ----------

    /** Which scene picture is the owner's own (their photo, never shared or reused), and which is an AI or stock picture. */
    private fun ownPicture(path: String): Boolean {
        val n = File(path).name
        return path.isNotBlank() && !path.startsWith("res:") && !n.startsWith("ai_") && !n.startsWith("web_") && !n.startsWith("clip_")
    }
    private fun isStockClip(path: String) = path.contains("/clips/")

    /**
     * Turns the scenes of [ad] into short real moving clips (3 seconds each; the phone plays them back and forth to fill the scene).
     * Clips already in Vegasa's library are free; the rest are made from each scene's picture. Scenes that already show the owner's
     * own video stay as they are. [say] reports progress. Returns the scenes with their new clips (unchanged ones where it failed).
     */
    fun bringAlive(ctx: Context, ad: Ad, say: (String) -> Unit): List<Scene> {
        var sc = ad.sceneList
        if (sc.size < 2) return sc
        val dir = File(ctx.filesDir, "alive").apply { mkdirs() }
        fun keyOf(c: Scene) = c.clip.ifBlank { c.pic }.ifBlank { c.words }
        fun fetchClip(url: String): String { val f = File(dir, "alive_" + hash(url) + ".mp4"); if (!f.exists() || f.length() < 20_000) { val tmp = File(f.path + ".part"); tmp.writeBytes(get(url, 60)); tmp.renameTo(f) }; return f.absolutePath }
        fun alive(c: Scene) = File(c.video).name.startsWith("alive_")
        fun ownVideo(c: Scene) = c.video.isNotBlank() && !isStockClip(c.video) && !alive(c)
        val todo = sc.indices.filter { !ownVideo(sc[it]) && !alive(sc[it]) && !sc[it].still }
        if (todo.isEmpty()) return sc
        // 1) the library first (free): scenes that aren't the owner's own picture
        say("Looking for ready clips…")
        val libAsk = todo.filter { !ownPicture(sc[it].bg) }
        if (libAsk.isNotEmpty()) runCatching {
            val o = JSONObject(String(postJson("/ads/alive/lib", JSONObject().put("keys", JSONArray(libAsk.map { keyOf(sc[it]) })), 20)))
            val hits = o.optJSONObject("hits")
            if (hits != null) sc = sc.mapIndexed { k, c -> val u = if (k in libAsk) hits.optString(keyOf(c)) else ""; if (u.isNotBlank()) runCatching { c.copy(video = fetchClip(u)) }.getOrDefault(c) else c }
        }
        val need = todo.filter { !alive(sc[it]) }
        if (need.isEmpty()) return sc
        // 2) a start picture for each scene: its own picture, or an AI picture where it only had a stock clip
        val noPic = need.filter { k -> sc[k].bg.isBlank() || File(sc[k].bg).name.startsWith("clip_") }
        if (noPic.isNotEmpty()) {
            say("Making the scene pictures…")
            val pics = runCatching { story(ctx, noPic.map { sc[it].pic.ifBlank { sc[it].words } }, ad.season) }.getOrDefault(emptyList())
            sc = sc.mapIndexed { k, c -> val j = noPic.indexOf(k); val pic = pics.getOrNull(j); if (j >= 0 && !pic.isNullOrBlank()) c.copy(bg = pic) else c }
        }
        // 3) ask for the clips
        say("Making your Premium video…")
        val arr = JSONArray()
        val sent = need.filter { sc[it].bg.isNotBlank() && File(sc[it].bg).exists() }
        for (k in sent) {
            val c = sc[k]
            val b = android.graphics.BitmapFactory.decodeFile(c.bg) ?: continue
            val sc0 = minOf(1f, 1280f / maxOf(b.width, b.height))
            val small = if (sc0 < 1f) android.graphics.Bitmap.createScaledBitmap(b, (b.width * sc0).toInt(), (b.height * sc0).toInt(), true) else b
            val bo = java.io.ByteArrayOutputStream(); small.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, bo)
            arr.put(JSONObject().put("key", if (ownPicture(c.bg)) "" else keyOf(c)).put("own", ownPicture(c.bg)).put("subject", c.pic.ifBlank { c.words })
                .put("img", android.util.Base64.encodeToString(bo.toByteArray(), android.util.Base64.NO_WRAP)))
        }
        if (arr.length() == 0) return sc
        // one scene changed in a video that's already Premium: a small re-do, not a whole new Premium video
        val fix = sent.size == 1 && sc.any { alive(it) }
        val o = JSONObject(String(postJson("/ads/alive", JSONObject().put("scenes", arr).put("fix", fix), 120)))
        val jobs = o.optJSONArray("jobs") ?: return sc
        val waiting = mutableMapOf<Int, String>()   // scene -> job
        for (i in 0 until minOf(jobs.length(), sent.size)) {
            val x = jobs.getJSONObject(i); val k = sent[i]
            when {
                x.optString("clip").isNotBlank() -> sc = sc.mapIndexed { j, c -> if (j == k) runCatching { c.copy(video = fetchClip(x.optString("clip"))) }.getOrDefault(c) else c }
                x.optString("job").isNotBlank() -> waiting[k] = x.optString("job")
            }
        }
        // 4) wait for them (about a minute), each checked every few seconds
        val start = System.currentTimeMillis()
        while (waiting.isNotEmpty() && System.currentTimeMillis() - start < 150_000) {
            Thread.sleep(5000)
            say("Making your Premium video… ${sc.size - waiting.size} of ${sc.size} scenes")
            for ((k, jid) in waiting.toMap()) {
                val r = runCatching { JSONObject(String(get("/ads/alive/job/$jid", 30))) }.getOrNull() ?: continue
                when (r.optString("status")) {
                    "completed" -> { val u = r.optString("clip"); if (u.isNotBlank()) sc = sc.mapIndexed { j, c -> if (j == k) runCatching { c.copy(video = fetchClip(u)) }.getOrDefault(c) else c }; waiting.remove(k) }
                    "failed", "cancelled", "expired" -> waiting.remove(k)
                }
            }
        }
        return sc
    }

    /** A free photo for any words, e.g. "men sunglasses". Saved on the phone; null if none found. */
    /** A real moving clip for a video scene (free stock video). Returns the clip file and a still from it, or null. */
    fun clipFor(ctx: Context, query: String, scene: String = "", n: Int = 0, skip: Set<String> = emptySet()): Pair<String, String>? {
        if (query.isBlank()) return null
        // the server's AI checks each clip against the scene ("for"), and sends only ones that fit
        val o = JSONObject(String(get("/ads/clips?n=4&q=" + java.net.URLEncoder.encode(query.take(50), "UTF-8") + "&for=" + java.net.URLEncoder.encode(scene.take(160), "UTF-8"), 45)))
        val arr = o.optJSONArray("clips") ?: return null
        val list = (0 until arr.length()).map { arr.getJSONObject(it) }.filter { it.optString("url").isNotBlank() && it.optString("url") !in skip }
        if (list.isEmpty()) return null
        val c = list[n % list.size]
        val url = c.optString("url")
        val dir = File(ctx.cacheDir, "clips").apply { mkdirs() }
        val mp4 = File(dir, hash(url) + ".mp4")
        if (!mp4.exists() || mp4.length() < 20_000) download(url, mp4, 45)
        val thumb = File(Store.mediaDir(ctx), "clip_" + hash(url) + ".jpg")
        if (!thumb.exists()) runCatching {
            val r = android.media.MediaMetadataRetriever()
            try { r.setDataSource(mp4.absolutePath); r.getFrameAtTime(1_000_000L)?.let { b -> thumb.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) } } } finally { r.release() }
        }
        return mp4.absolutePath to (if (thumb.exists()) thumb.absolutePath else "")
    }

    /** Downloads a file from another website (stock clips), to a temporary name first so a broken download is never used. */
    private fun download(url: String, to: File, timeoutSec: Int) {
        val c = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = timeoutSec * 1000; setRequestProperty("User-Agent", "VegasaAdsAndroid")
        }
        try {
            if (c.responseCode !in 200..299) throw Problem("Couldn't get that video clip.")
            val tmp = File(to.path + ".part")
            c.inputStream.use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
            if (tmp.length() < 20_000 || !tmp.renameTo(to)) { tmp.delete(); throw Problem("Couldn't get that video clip.") }
        } finally { c.disconnect() }
    }

    fun photoFor(ctx: Context, query: String, tall: Boolean, n: Int = 0): String? {
        if (query.isBlank()) return null
        repeat(2) { attempt ->
            val o = JSONObject(String(get("/ads/photos?q=" + java.net.URLEncoder.encode(query.take(60), "UTF-8") + if (tall) "&o=tall" else "", 30)))
            val arr = o.optJSONArray("photos")
            if (arr != null && arr.length() > 0) {
                val pick = arr.getJSONObject(n % minOf(4, arr.length())).optString("src")
                if (pick.isNotBlank()) {
                    val f = File(Store.mediaDir(ctx), "web_" + hash(pick) + ".jpg")
                    if (!f.exists()) f.writeBytes(get(pick, 60))
                    return f.absolutePath
                }
            }
            if (attempt == 0) Thread.sleep(1500)
        }
        return null
    }

    /** Free photo addresses for [query] (not downloaded yet). */
    fun photoList(query: String, tall: Boolean): List<String> = runCatching {
        if (query.isBlank()) return emptyList()
        repeat(2) { attempt ->
            val arr = JSONObject(String(get("/ads/photos?q=" + java.net.URLEncoder.encode(query.take(60), "UTF-8") + if (tall) "&o=tall" else "", 30))).optJSONArray("photos")
            if (arr != null && arr.length() > 0) return (0 until arr.length()).map { arr.getJSONObject(it).optString("src") }.filter { it.isNotBlank() }
            if (attempt == 0) Thread.sleep(1500)   // the photo search sometimes answers empty at first
        }
        emptyList<String>()
    }.getOrDefault(emptyList())

    /** The server's picture check: which free photos fit this business (null = it couldn't tell; those are kept). */
    fun photoCheck(about: String, urls: List<String>): List<Boolean?> = runCatching {
        if (urls.isEmpty()) return emptyList()
        val ok = JSONObject(String(postJson("/ads/photocheck", JSONObject().put("about", about.take(200)).put("photos", JSONArray(urls)), 30))).optJSONArray("ok")
        urls.indices.map { i -> if (ok == null || i >= ok.length() || ok.isNull(i)) null else ok.optBoolean(i) }
    }.getOrDefault(urls.map { null })

    /** Downloads a free photo once and keeps it on the phone. */
    fun keepPhoto(ctx: Context, src: String): String? = runCatching {
        val f = File(Store.mediaDir(ctx), "web_" + hash(src) + ".jpg")
        if (!f.exists()) f.writeBytes(get(src, 60))
        f.absolutePath
    }.getOrNull()

    fun webPhoto(ctx: Context, cat: String, tall: Boolean, n: Int): String? {
        for (q in Catalog.PHOTO_Q[cat] ?: listOf("shopping")) {
            repeat(2) { attempt ->
                val o = JSONObject(String(get("/ads/photos?q=" + java.net.URLEncoder.encode(q, "UTF-8") + if (tall) "&o=tall" else "", 30)))
                val arr = o.optJSONArray("photos")
                if (arr != null && arr.length() > 0) {
                    // Only the top results: further down the list the photos often don't fit the business.
                    val pick = arr.getJSONObject(n % minOf(6, arr.length())).optString("src")
                    if (pick.isNotBlank()) {
                        val f = File(Store.mediaDir(ctx), "web_" + hash(pick) + ".jpg")
                        if (!f.exists()) f.writeBytes(get(pick, 60))
                        return f.absolutePath
                    }
                }
                if (attempt == 0) Thread.sleep(1500)
            }
        }
        return null
    }

    // ---------- story videos ----------

    /** The AI writes the story for [offer], line by line. [style] blank = the AI picks. [retry] = a free "Start again" (the server decides if it's still free). */
    fun storyScript(brand: Brand, offer: String, lang: String, style: String, retry: Boolean, id: String): Tale {
        val body = JSONObject().put("name", brand.name).put("type", brand.type.ifBlank { brand.cat }).put("area", brand.city.ifBlank { brand.area })
            .put("sells", brand.sellList.joinToString(", ")).put("about", brand.about.take(300)).put("offer", offer.take(400))
            .put("lang", LANG_NAME[lang] ?: "English").put("style", style)
            // the AI director (as on the website): it decides the story kind, style, scenes and its own look, different from last time
            .put("director", true).put("recent", JSONArray(Tales.recent)).apply { Tales.last?.let { put("last", it) } }
        val o = JSONObject(String(postJson("/ads/storyscript" + if (retry) "?retry=1" else "", body, 60)))
        val parts = o.optJSONArray("parts")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { TalePart(it.optString("id"), it.optString("text")) } }
            ?.filter { it.id.isNotBlank() && it.text.isNotBlank() } ?: emptyList()
        if (parts.none { it.id == "hook" } || parts.none { it.id == "cta" }) throw Problem("We couldn't write your story just now. Please try again.")
        fun strs(k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() } } ?: emptyList()
        val st = o.optString("style").takeIf { s -> Tale.STYLES.any { it.first == s } } ?: "trendy"
        val tags = o.optJSONObject("tags")
        val sc = o.optJSONObject("scenes")
        val scenes = JSONObject().put("open", sc?.optString("open").orEmpty().ifBlank { "zoom" }).put("middle", sc?.optString("middle").orEmpty().ifBlank { "own" })
            .put("offer", sc?.optString("offer").orEmpty().ifBlank { "own" }).put("end", sc?.optString("end").orEmpty().ifBlank { "own" })
        val look = o.optJSONObject("look")?.takeIf { it.optString("family").isNotBlank() }
        return Tale(
            id = id, offer = offer, style = st, aiStyle = st, voice = o.optString("voice").takeIf { it in setOf("man", "man2", "woman") } ?: "man",
            music = o.optString("music").ifBlank { Tale.MUSIC_FOR[st]!!.first() }, lang = lang, parts = parts,
            tag1 = tags?.optString("pain1").orEmpty(), tag2 = tags?.optString("pain2").orEmpty(), items = strs("items"),
            badge = o.optString("badge"), badgeSub = o.optString("badgeSub"), queries = strs("photos"),
            colours = o.optInt("colours"), seed = 1 + (Math.random() * 1_000_000).toInt(), kind = o.optString("kind").ifBlank { "problem" },
            scenes = scenes.toString(), why = o.optString("why"), pictures = strs("pictures").take(3),
            look = look?.toString().orEmpty(), ownLook = look != null,
        )
    }

    /** Every line's voice (WAV files on the phone), made together. Lines already made with the same words are not asked for again. */
    fun storyVoices(ctx: Context, parts: List<TalePart>, who: String, lang: String): Map<String, File> {
        val dir = File(ctx.cacheDir, "voice").apply { mkdirs() }
        fun fileOf(p: TalePart) = File(dir, hash("$who|$lang|${p.text}") + ".wav")
        val need = parts.filter { val f = fileOf(it); !(f.exists() && f.length() > 1000) }
        if (need.isNotEmpty()) {
            val body = JSONObject().put("voice", who).put("lang", LANG_NAME[lang] ?: "English")
                .put("parts", JSONArray(need.map { JSONObject().put("id", it.id).put("text", it.text) }))
            val arr = JSONObject(String(postJson("/ads/storyvoice", body, 150))).optJSONArray("parts") ?: throw Problem("We couldn't make the voice just now. Please try again.")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i); val p = need.firstOrNull { it.id == o.optString("id") } ?: continue
                fileOf(p).writeBytes(Base64.decode(o.optString("wav"), Base64.DEFAULT))
            }
        }
        return parts.associate { p -> p.id to fileOf(p).also { if (!it.exists() || it.length() < 1000) throw Problem("We couldn't make the voice just now. Please try again.") } }
    }

    private fun savePicture(ctx: Context, bytes: ByteArray): String {
        val f = File(Store.mediaDir(ctx), "ai_" + hash(bytes.size.toString() + System.nanoTime()) + ".jpg")
        f.writeBytes(bytes)
        return f.absolutePath
    }
}
