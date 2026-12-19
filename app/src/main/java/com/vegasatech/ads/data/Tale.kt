package com.vegasatech.ads.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/*
 * Story video ("Tale" in the code, so it isn't mixed up with the older multi-scene "story" ads):
 * the AI writes a tiny story for the shop's offer, line by line. Each line is said by the voice and shown on screen
 * in one of the styles (trendy, elegant, food). The video itself is made on the phone (render/TaleMaker.kt).
 */

/** One spoken line: its role (hook, pain1, pain2, turn, shop, items, offer, cta) and the words. */
data class TalePart(val id: String, val text: String)

data class Tale(
    val id: String,
    val offer: String,               // what the owner typed
    val style: String,               // trendy | elegant | food
    val aiStyle: String,             // the style the AI picked (shown as "Auto")
    val voice: String,               // man | woman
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
) {
    fun part(id: String) = parts.firstOrNull { it.id == id }

    fun toJson(): JSONObject = JSONObject().put("id", id).put("offer", offer).put("style", style).put("aiStyle", aiStyle).put("voice", voice)
        .put("music", music).put("lang", lang).put("parts", JSONArray(parts.map { JSONObject().put("id", it.id).put("text", it.text) }))
        .put("tag1", tag1).put("tag2", tag2).put("items", JSONArray(items)).put("badge", badge).put("badgeSub", badgeSub)
        .put("queries", JSONArray(queries)).put("photos", JSONArray(photos)).put("photoN", photoN).put("video", video)
        .put("shared", shared).put("retried", retried).put("made", made)

    companion object {
        val STYLES = listOf("trendy" to "Trendy Reel", "elegant" to "Elegant", "food" to "Food & Cafe")
        fun styleName(s: String) = STYLES.firstOrNull { it.first == s }?.second ?: "Trendy Reel"
        /** Music that suits each style (the first is the usual one). */
        val MUSIC_FOR = mapOf("trendy" to listOf("bollywood", "sale", "upbeat"), "elegant" to listOf("festive", "luxury", "shaadi"), "food" to listOf("bhangra", "upbeat", "bollywood"))

        private fun list(a: JSONArray?): List<String> = if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }

        fun fromJson(o: JSONObject): Tale = Tale(
            id = o.optString("id"), offer = o.optString("offer"), style = o.optString("style", "trendy"), aiStyle = o.optString("aiStyle", o.optString("style", "trendy")),
            voice = o.optString("voice", "woman"), music = o.optString("music", "bollywood"), lang = o.optString("lang", "hing"),
            parts = o.optJSONArray("parts")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { TalePart(it.optString("id"), it.optString("text")) } } ?: emptyList(),
            tag1 = o.optString("tag1"), tag2 = o.optString("tag2"), items = list(o.optJSONArray("items")), badge = o.optString("badge"), badgeSub = o.optString("badgeSub"),
            queries = list(o.optJSONArray("queries")), photos = list(o.optJSONArray("photos")), photoN = o.optInt("photoN"), video = o.optString("video"),
            shared = o.optBoolean("shared"), retried = o.optBoolean("retried"), made = o.optLong("made", System.currentTimeMillis()),
        )
    }
}

/** The owner's story videos, newest first (kept on the phone, the last 30). */
object Tales {
    val list = mutableStateListOf<Tale>()
    private const val PREFS = "tales"

    fun load(ctx: Context) {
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

    fun remove(ctx: Context, id: String) {
        val t = get(id) ?: return
        list.remove(t)
        if (t.video.isNotBlank()) runCatching { java.io.File(t.video).delete() }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("all", JSONArray(list.map { it.toJson() }).toString()).apply()
    }
}
