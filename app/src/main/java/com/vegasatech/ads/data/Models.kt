package com.vegasatech.ads.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Standard ad sizes. Every size is a ratio the big apps accept without cropping.
 * (designW x designH) is what we draw and save; video is encoded at a lighter size.
 */
enum class Fmt(val key: String, val w: Int, val h: Int, val icon: String) {
    VIDEO("video", 1080, 1920, "video"),   // 9:16 Reels / Status / Shorts
    POST("post", 1080, 1350, "post"),      // 4:5 Instagram / Facebook feed
    SQUARE("square", 1080, 1080, "post"),  // 1:1 any feed, WhatsApp DP
    STORY("story", 1080, 1920, "story"),   // 9:16 WhatsApp Status / Stories
    FLYER("flyer", 1240, 1754, "flyer"),   // A-paper ratio (1:1.414) for printing
    REEL("reel", 1080, 1920, "video"),     // 9:16 Instagram Reel: a longer video (15 seconds)
    CAROUSEL("carousel", 1080, 1350, "post"); // 4:5 slides people swipe (one picture per slide)

    val sizeLabel: String get() = when (this) {
        VIDEO -> "9:16 · 1080×1920"
        POST -> "4:5 · 1080×1350"
        SQUARE -> "1:1 · 1080×1080"
        STORY -> "9:16 · 1080×1920"
        FLYER -> "A4/A5 · 1240×1754"
        REEL -> "9:16 · 1080×1920"
        CAROUSEL -> "4:5 · 1080×1350 · slides"
    }

    /** The name people see. */
    val label: String get() = when (this) {
        VIDEO -> "Video ad"; REEL -> "Reel"; CAROUSEL -> "Carousel"; POST -> "Photo post"; SQUARE -> "Square post"; STORY -> "Status or story"; FLYER -> "Poster to print"
    }

    companion object {
        fun of(k: String?): Fmt = entries.firstOrNull { it.key == k } ?: VIDEO
    }
}

data class Ad(
    val id: String = UUID.randomUUID().toString().take(12),
    val title: String = "Big Sale",
    val sub: String = "Limited time only",
    val badge: String = "SALE",
    val pal: Int = 0,           // -1 = brand colours from logo
    val size: Float = 1f,       // title size factor 0.6..1.5
    val fmt: String = "video",
    val bg: String = "",        // path of a photo in app storage
    val status: String = "draft", // draft | shared | scheduled
    val taps: Int = 0,
    val created: Long = System.currentTimeMillis(),
    val schedAt: Long = 0L,
    val schedWhere: String = "",
    // From the AI and the sound panel
    val caption: String = "",       // text sent along when sharing
    val cta: String = "",
    val mood: String = "",          // picture mood words, "|"-separated
    val season: String = "",
    val voiceOn: Boolean = true,
    val voiceWho: String = "woman", // woman | man
    val script: String = "",        // words the voice says (empty = AI writes them)
    val music: String = "upbeat",   // music id, "" = no music
    // Design (render/Designs): which look, and the extra words some looks use
    val tpl: String = "big",
    val tpls: String = "",          // designs the AI suggested, "|"-separated, best first
    val points: String = "",        // list lines (what's included, menu items), "|"-separated
    val quote: String = "",         // a customer's line for the review design
    val accent: String = "",        // one small word above the big line (e.g. Celebrate)
    val why: String = "",           // the AI's reason for this ad, in plain words (shown on "Your ad, ready")
    val slides: String = "",        // carousel: the line on each slide, "|"-separated (empty = one picture)
    val scenes: String = "",        // story video: JSON list of scenes {role, words, sub, pic, bg} (empty = one picture)
    val wa: Boolean = true,         // show the WhatsApp button (else the ad's own action words, like "Visit us today")
    val btn: Boolean = true,        // draw the action button at all (off on the middle scenes of a story video; not saved)
    val look: String = "",          // how the words are designed: bold | elegant | festive | fun | clean | neon | stamp | hand ("" = the classic look)
    val hl: String = "",            // one word of the big line shown in colour
    val pos: String = "",           // where the words sit: top | bottom ("" = bottom)
    val want: String = "",          // what the owner first asked this ad to be about (keeps AI changes on the same ad)
    val td: String = "",            // the AI's design of the words on this scene (JSON: font, size, pos, align, hl, mark, anim)
    val contact: String = "",       // how people reach them for this ad: visit | whatsapp | call | online | none ("" = WhatsApp button as before)
    val alive: Boolean = false,     // "Premium video": every scene becomes a short real AI video clip when the video is made
) {
    /**
     * The words on the ad's action button and whether it is a WhatsApp (green) one:
     * visit = where to find them and when, whatsapp/call = the number, online = the AI's action words, none = no button.
     */
    fun action(b: Brand): Pair<String, Boolean>? {
        val ph = b.phone.trim()
        return when (contact) {
            "none" -> null
            "visit" -> listOf(b.landmark.ifBlank { listOf(b.area, b.city).filter { it.isNotBlank() }.joinToString(", ") }, b.hours).filter { it.isNotBlank() }
                .joinToString(" · ").ifBlank { cta.ifBlank { "Visit us today" } } to false
            "call" -> (if (ph.isNotBlank()) "Call or WhatsApp $ph" else cta.ifBlank { "Call us today" }) to ph.isNotBlank()
            "online" -> cta.ifBlank { "Try it today" } to false
            "whatsapp" -> (if (ph.isNotBlank()) "WhatsApp $ph" else "Order on WhatsApp") to true
            else -> if (!wa) cta.ifBlank { "Visit us today" } to false else (if (ph.isNotBlank()) "WhatsApp $ph" else "Order on WhatsApp") to true
        }
    }
    /** The scenes of a story video, in order (scene 1 is the ad itself). */
    val sceneList: List<Scene> get() = Scene.parse(scenes)
    val isStory: Boolean get() = isVideo && sceneList.size > 1
    /** Scene [i] as an ad: its own words and picture, the same design and colours. */
    fun scene(i: Int): Ad {
        val l = sceneList
        if (l.size < 2) return this
        val c = l[i.coerceIn(0, l.lastIndex)]
        val last = i >= l.lastIndex
        return copy(title = c.words.ifBlank { title }, sub = c.sub, bg = c.bg.ifBlank { bg }, td = c.d,
            badge = if (c.role == "offer" || i == 0) badge else "", scenes = "",
            // the action button and number only on the last scene, so the story isn't covered by it
            btn = last)
    }
    val slideList: List<String> get() = slides.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    /** Moving ads (video and reel) are shared as an MP4 with music. */
    val isVideo: Boolean get() = fmt == "video" || fmt == "reel"
    val isCarousel: Boolean get() = fmt == "carousel" && slideList.size > 1
    /** Slide [i] of a carousel: the same design with that slide's line (the first keeps the small line, the last the button words). */
    fun slide(i: Int): Ad {
        val l = slideList
        if (l.size < 2) return this
        val k = i.coerceIn(0, l.lastIndex)
        return copy(title = l[k], sub = if (k == 0) sub else if (k == l.lastIndex) cta.ifBlank { sub } else "", badge = if (k == 0) badge else "${k + 1}/${l.size}")
    }
    val pointList: List<String> get() = points.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("title", title).put("sub", sub).put("badge", badge)
        .put("pal", pal).put("size", size.toDouble()).put("fmt", fmt).put("bg", bg)
        .put("status", status).put("taps", taps).put("created", created)
        .put("schedAt", schedAt).put("schedWhere", schedWhere)
        .put("caption", caption).put("cta", cta).put("mood", mood).put("season", season)
        .put("voiceOn", voiceOn).put("voiceWho", voiceWho).put("script", script).put("music", music)
        .put("tpl", tpl).put("tpls", tpls).put("points", points).put("quote", quote).put("accent", accent).put("why", why).put("slides", slides).put("scenes", scenes).put("wa", wa).put("contact", contact)
        .put("look", look).put("hl", hl).put("pos", pos).put("want", want).put("td", td).put("alive", alive)

    companion object {
        fun from(o: JSONObject) = Ad(
            id = o.optString("id", UUID.randomUUID().toString().take(12)),
            title = o.optString("title"), sub = o.optString("sub"), badge = o.optString("badge"),
            pal = o.optInt("pal"), size = o.optDouble("size", 1.0).toFloat(), fmt = o.optString("fmt", "video"),
            bg = o.optString("bg"), status = o.optString("status", "draft"), taps = o.optInt("taps"),
            created = o.optLong("created", System.currentTimeMillis()),
            schedAt = o.optLong("schedAt"), schedWhere = o.optString("schedWhere"),
            caption = o.optString("caption"), cta = o.optString("cta"), mood = o.optString("mood"), season = o.optString("season"),
            voiceOn = o.optBoolean("voiceOn", true), voiceWho = o.optString("voiceWho", "woman"),
            script = o.optString("script"), music = o.optString("music", "upbeat"),
            tpl = o.optString("tpl", "big"), tpls = o.optString("tpls"), points = o.optString("points"),
            quote = o.optString("quote"), accent = o.optString("accent"), why = o.optString("why"), slides = o.optString("slides"), scenes = o.optString("scenes"), wa = o.optBoolean("wa", true), contact = o.optString("contact"),
            look = o.optString("look"), hl = o.optString("hl"), pos = o.optString("pos"), want = o.optString("want"), td = o.optString("td"), alive = o.optBoolean("alive"),
        )
    }
}

data class Brand(
    val name: String = "",
    val type: String = "",
    val phone: String = "",
    val city: String = "",
    val logo: String = "",
    val cat: String = "shop",
    // Filled in by the AI from what the owner said (and Google): see the setup screens
    val kind: String = "business",  // business | instagram | party | festival
    val sells: String = "",         // what they sell, "|"-separated
    val about: String = "",         // the owner's own words
    val area: String = "",
    val insta: String = "",
    val rating: String = "",        // Google rating, e.g. "4.6"
    val reviews: Int = 0,
    val facts: String = "",         // what the owner told the AI about the business ("Question|Answer" per line), used in every ad
    val landmark: String = "",      // where to find them, short: "Near Bus Stand, Dalhousie Road"
    val hours: String = "",         // opening hours: "9 am to 10 pm"
    val maps: String = "",          // Google Maps link (for captions)
    val badge: Boolean = true,      // brand kit: shop name (and logo) on every ad
) {
    val factList: List<Pair<String, String>> get() = facts.lines().mapNotNull { l -> l.split("|", limit = 2).takeIf { it.size == 2 && it[1].isNotBlank() }?.let { it[0] to it[1] } }
    val sellList: List<String> get() = sells.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    fun toJson(): JSONObject = JSONObject().put("name", name).put("type", type).put("phone", phone)
        .put("city", city).put("logo", logo).put("cat", cat)
        .put("kind", kind).put("sells", sells).put("about", about).put("area", area).put("insta", insta)
        .put("rating", rating).put("reviews", reviews).put("facts", facts).put("landmark", landmark).put("hours", hours).put("maps", maps).put("badge", badge)

    companion object {
        fun from(o: JSONObject?) = if (o == null) Brand() else Brand(
            o.optString("name"), o.optString("type"), o.optString("phone"),
            o.optString("city"), o.optString("logo"), o.optString("cat", "shop"),
            kind = o.optString("kind", "business"), sells = o.optString("sells"), about = o.optString("about"),
            area = o.optString("area"), insta = o.optString("insta"), rating = o.optString("rating"), reviews = o.optInt("reviews"), facts = o.optString("facts"),
            landmark = o.optString("landmark"), hours = o.optString("hours"), maps = o.optString("maps"), badge = o.optBoolean("badge", true),
        )
    }
}

data class AppState(
    val lang: String = "en",
    val brand: Brand = Brand(),
    val theme: List<Int>? = null,   // two ARGB colours taken from the logo
    val plan: String = "free",
    val ads: List<Ad> = emptyList(),
    val daily: Boolean = false,
    val fest: Boolean = true,
    val onboarded: Boolean = false,
    val ideaShift: Int = 0,
    val aiIdeas: List<Ad> = emptyList(),   // fresh ideas the AI wrote for this business
    val sounds: Boolean = true,            // little pops and sparkles (never when the phone is on silent)
    val paidPlan: String = "",             // the last paid plan Google Play told us about ("pro"/"business"), kept after it ends
    val paidUntil: Long = 0,               // until when it was paid (to show "Ends on" or "Expired")
    val renews: Boolean = true,            // false when they turned auto-renew off
) {
    fun toJson(): JSONObject {
        val arr = JSONArray(); ads.forEach { arr.put(it.toJson()) }
        val o = JSONObject().put("lang", lang).put("brand", brand.toJson()).put("plan", plan)
            .put("ads", arr).put("daily", daily).put("fest", fest).put("onboarded", onboarded)
            .put("ideaShift", ideaShift).put("sounds", sounds).put("paidPlan", paidPlan).put("paidUntil", paidUntil).put("renews", renews)
            .put("aiIdeas", JSONArray().apply { aiIdeas.forEach { put(it.toJson()) } })
        theme?.let { t -> o.put("theme", JSONArray().apply { t.forEach { put(it) } }) }
        return o
    }

    companion object {
        fun from(o: JSONObject): AppState {
            val arr = o.optJSONArray("ads") ?: JSONArray()
            val ads = (0 until arr.length()).mapNotNull { runCatching { Ad.from(arr.getJSONObject(it)) }.getOrNull() }
            val t = o.optJSONArray("theme")?.let { a -> (0 until a.length()).map { a.getInt(it) } }
            return AppState(
                lang = o.optString("lang", "en"), brand = Brand.from(o.optJSONObject("brand")),
                theme = t?.takeIf { it.size >= 2 }, plan = o.optString("plan", "free"), ads = ads,
                paidPlan = o.optString("paidPlan"), paidUntil = o.optLong("paidUntil"), renews = o.optBoolean("renews", true),
                daily = o.optBoolean("daily"), fest = o.optBoolean("fest", true), sounds = o.optBoolean("sounds", true),
                onboarded = o.optBoolean("onboarded"), ideaShift = o.optInt("ideaShift"),
                aiIdeas = o.optJSONArray("aiIdeas")?.let { a -> (0 until a.length()).mapNotNull { runCatching { Ad.from(a.getJSONObject(it)) }.getOrNull() } } ?: emptyList(),
            )
        }
    }
}


/** One scene of a story video: its role (hook, product, offer, trust, action), the words, what the picture shows, and the picture file. */
/** One scene of a story video. [clip] = words to find a real moving clip; [video] = that clip on the phone (played behind the words). */
data class Scene(val role: String, val words: String, val sub: String, val pic: String, val bg: String, val clip: String = "", val video: String = "", val d: String = "", val still: Boolean = false) {
    // still: in a Premium video, the owner chose to keep this scene as a still photo (no new moving clip, no cost)
    fun toJson(): org.json.JSONObject = org.json.JSONObject().put("role", role).put("words", words).put("sub", sub).put("pic", pic).put("bg", bg).put("clip", clip).put("video", video).put("d", d).put("still", still)
    companion object {
        fun parse(s: String): List<Scene> = if (s.isBlank()) emptyList() else runCatching {
            val a = org.json.JSONArray(s)
            (0 until a.length()).map { a.getJSONObject(it) }.map { Scene(it.optString("role"), it.optString("words"), it.optString("sub"), it.optString("pic"), it.optString("bg"), it.optString("clip"), it.optString("video"), it.optString("d"), it.optBoolean("still")) }
        }.getOrDefault(emptyList())
        fun write(l: List<Scene>): String = org.json.JSONArray().apply { l.forEach { put(it.toJson()) } }.toString()
    }
}
