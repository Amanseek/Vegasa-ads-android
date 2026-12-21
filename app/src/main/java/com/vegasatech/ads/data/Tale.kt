package com.vegasatech.ads.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/*
 * Story video ("Tale" in the code, so it isn't mixed up with the older multi-scene "story" ads):
 * the AI writes a tiny story for the shop's offer, line by line. Each line is said by the voice and shown on screen
 * in one of the styles (7 fixed ones, or the AI's own "Made for you" look). The video itself is made on the phone (render/TaleMaker.kt).
 */

/** One spoken line: its role (hook, pain1, pain2, turn, shop, items, offer, cta) and the words. */
data class TalePart(val id: String, val text: String)

data class Tale(
    val id: String,
    val offer: String,               // what the owner typed
    val style: String,               // trendy | sale | clean | elegant | festive | neon | food
    val aiStyle: String,             // the style the AI picked (shown as "Auto")
    val voice: String,               // man (Shubh) | man2 (Sunny) | woman (Ishita)
    val music: String,               // a music id (Backend.MUSIC)
    val lang: String,                // the app's language code when it was written
    val parts: List<TalePart>,
    val tag1: String = "", val tag2: String = "",   // short sticker words for the two problems
    val items: List<String> = emptyList(),
    val badge: String = "", val badgeSub: String = "",
    val queries: List<String> = emptyList(),        // free-photo searches the AI suggested
    val photos: List<String> = emptyList(),         // the photos in the video (files on the phone), first = main
    val photoN: Int = 0,                            // how many times "another free photo" was asked (to get new ones)
    val video: String = "",                         // the finished MP4 (empty until made)
    val shared: Boolean = false,                    // shared or saved: "Start again" is then a new video
    val retried: Boolean = false,                   // the free "Start again" was used on this video
    val made: Long = System.currentTimeMillis(),
    // the AI director (same as the website): colours, story kind, scene designs, why, pictures made for this ad, its own look
    val colours: Int = 0,                           // the AI's colour set inside the style
    val seed: Int = 0,                              // varies the small touches; a new one for every new video
    val kind: String = "problem",                   // problem | question | reasons | beforeafter | hurry | festival
    val scenes: String = "",                        // the AI's design for each scene, as JSON {open, middle, offer, end}
    val why: String = "",                           // why the AI chose this, for the owner
    val pictures: List<String> = emptyList(),       // the AI's descriptions of 3 pictures made just for this ad
    val look: String = "",                          // the AI's own look as JSON (fonts, colours, text effect, movement); blank = none
    val ownLook: Boolean = false,                   // they keep the AI's own look ("Made for you")
) {
    val usesLook get() = ownLook && look.isNotBlank()
    fun part(id: String) = parts.firstOrNull { it.id == id }

    fun toJson(): JSONObject = JSONObject().put("id", id).put("offer", offer).put("style", style).put("aiStyle", aiStyle).put("voice", voice)
        .put("music", music).put("lang", lang).put("parts", JSONArray(parts.map { JSONObject().put("id", it.id).put("text", it.text) }))
        .put("tag1", tag1).put("tag2", tag2).put("items", JSONArray(items)).put("badge", badge).put("badgeSub", badgeSub)
        .put("queries", JSONArray(queries)).put("photos", JSONArray(photos)).put("photoN", photoN).put("video", video)
        .put("shared", shared).put("retried", retried).put("made", made)
        .put("colours", colours).put("seed", seed).put("kind", kind).put("scenes", scenes).put("why", why).put("pictures", JSONArray(pictures))
        .put("look", look).put("ownLook", ownLook)

    companion object {
        val STYLES = listOf("trendy" to "Trendy Reel", "sale" to "Big Sale", "clean" to "Clean & Simple", "elegant" to "Elegant",
            "festive" to "Festive", "neon" to "Neon Night", "food" to "Food & Cafe")
        fun styleName(s: String) = STYLES.firstOrNull { it.first == s }?.second ?: "Trendy Reel"
        /** Music that suits each style (the first is the usual one). */
        val MUSIC_FOR = mapOf("trendy" to listOf("bollywood", "sale", "upbeat"), "elegant" to listOf("festive", "luxury", "shaadi"), "food" to listOf("bhangra", "upbeat", "bollywood"),
            "sale" to listOf("sale", "upbeat", "bollywood"), "clean" to listOf("calm", "business", "lofi"), "festive" to listOf("festive", "shaadi", "devotional"),
            "neon" to listOf("gym", "upbeat", "cinematic"))
        /** The three ad voices (Sarvam): the server's names for them, and what the owner sees. */
        val VOICES = listOf("man" to "Shubh · man", "man2" to "Sunny · man", "woman" to "Ishita · woman")

        private fun list(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }

        fun fromJson(o: JSONObject): Tale = Tale(
            id = o.optString("id"), offer = o.optString("offer"), style = o.optString("style", "trendy"), aiStyle = o.optString("aiStyle", o.optString("style", "trendy")),
            voice = o.optString("voice", "woman"), music = o.optString("music", "bollywood"), lang = o.optString("lang", "hing"),
            parts = o.optJSONArray("parts")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { TalePart(it.optString("id"), it.optString("text")) } } ?: emptyList(),
            tag1 = o.optString("tag1"), tag2 = o.optString("tag2"), items = list(o.optJSONArray("items")), badge = o.optString("badge"), badgeSub = o.optString("badgeSub"),
            queries = list(o.optJSONArray("queries")), photos = list(o.optJSONArray("photos")), photoN = o.optInt("photoN"), video = o.optString("video"),
            shared = o.optBoolean("shared"), retried = o.optBoolean("retried"), made = o.optLong("made", System.currentTimeMillis()),
            colours = o.optInt("colours"), seed = o.optInt("seed"), kind = o.optString("kind", "problem"), scenes = o.optString("scenes"), why = o.optString("why"),
            pictures = list(o.optJSONArray("pictures")), look = o.optString("look"), ownLook = o.optBoolean("ownLook"),
        )
    }
}

/** The owner's story videos, newest first (kept on the phone, the last 30). */
object Tales {
    val list = mutableStateListOf<Tale>()
    private const val PREFS = "tales"

    fun load(ctx: Context) {
        if (last == null) loadLast(ctx)
        if (list.isNotEmpty()) return
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("all", null) ?: return
        runCatching { val a = JSONArray(raw); list.addAll((0 until a.length()).map { Tale.fromJson(a.getJSONObject(it)) }) }
    }

    fun get(id: String): Tale? = list.firstOrNull { it.id == id }

    /** Adds or replaces [t] and saves the list. */
    fun keep(ctx: Context, t: Tale) {
        val i = list.indexOfFirst { it.id == t.id }
        if (i >= 0) list[i] = t else list.add(0, t)
        while (list.size > 30) {
            val old = list.removeAt(list.lastIndex)
            if (old.video.isNotBlank()) runCatching { java.io.File(old.video).delete() }
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("all", JSONArray(list.map { it.toJson() }).toString()).apply()
    }

    /** What they made last time and the last 2 story kinds, so the AI makes the next one different. */
    var last: JSONObject? = null; private set
    var recent: List<String> = emptyList(); private set
    fun loadLast(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        last = runCatching { JSONObject(p.getString("last", "") ?: "") }.getOrNull()
        recent = runCatching { JSONArray(p.getString("recent", "[]")).let { a -> (0 until a.length()).map { a.optString(it) } } }.getOrDefault(emptyList())
    }
    fun remember(ctx: Context, t: Tale) {
        val sc = runCatching { JSONObject(t.scenes) }.getOrNull()
        val l = JSONObject().put("kind", t.kind).put("style", t.style).put("open", sc?.optString("open").orEmpty()).put("middle", sc?.optString("middle").orEmpty())
            .put("offer", sc?.optString("offer").orEmpty()).put("look", runCatching { JSONObject(t.look).optString("family") }.getOrDefault(""))
        last = l; recent = (listOf(t.kind) + recent.filter { it != t.kind }).take(2)
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("last", l.toString()).putString("recent", JSONArray(recent).toString()).apply()
    }

    fun remove(ctx: Context, id: String) {
        val t = get(id) ?: return
        list.remove(t)
        if (t.video.isNotBlank()) runCatching { java.io.File(t.video).delete() }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("all", JSONArray(list.map { it.toJson() }).toString()).apply()
    }
}
