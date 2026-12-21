package com.vegasatech.ads.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.runtime.mutableStateListOf
import com.vegasatech.ads.render.AdRenderer
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

/*
 * Acted ads (the same as on the website): one of Jingle's presenters acts in the owner's ad.
 * The server writes 4 connected scenes, makes a free preview of the 4 pictures, then (after "Make the full video")
 * the moving clips and the voice. The phone puts the video together (render/ActedMaker.kt).
 */

/** A presenter: who they are, and their hello in each language. */
data class Presenter(val id: Int, val name: String, val gender: String, val age: Int, val tags: List<String>, val text: Map<String, String>)

/** One acted ad made on this phone (the finished video is kept here). */
data class ActedAd(val id: String, val presenter: Int, val pname: String, val name: String, val video: String = "", val cover: String = "",
                   val made: Long = System.currentTimeMillis()) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("presenter", presenter).put("pname", pname).put("name", name)
        .put("video", video).put("cover", cover).put("made", made)
    companion object {
        fun from(o: JSONObject) = ActedAd(o.optString("id"), o.optInt("presenter"), o.optString("pname"), o.optString("name"),
            o.optString("video"), o.optString("cover"), o.optLong("made"))
    }
}

object Acted {
    /** The languages the presenters say hello in (first four shown first). */
    val LANGS = listOf("Hindi" to "हिंदी", "English" to "English", "Punjabi" to "ਪੰਜਾਬੀ", "Tamil" to "தமிழ்", "Hinglish" to "Hinglish", "Bengali" to "বাংলা",
        "Marathi" to "मराठी", "Gujarati" to "ગુજરાતી", "Telugu" to "తెలుగు", "Kannada" to "ಕನ್ನಡ", "Malayalam" to "മലയാളം", "Odia" to "ଓଡ଼ିଆ")
    /** The app's language code -> the presenters' language name. */
    fun langOf(code: String) = when (code) { "hi" -> "Hindi"; "pa" -> "Punjabi"; "ta" -> "Tamil"; "hing" -> "Hinglish"; "bn" -> "Bengali"; "mr" -> "Marathi"
        "gu" -> "Gujarati"; "te" -> "Telugu"; "kn" -> "Kannada"; "ml" -> "Malayalam"; "or" -> "Odia"; else -> "English" }
    const val PRICE = 149

    // ---------- the server ----------
    fun presenters(): List<Presenter> {
        val a = JSONArray(String(Backend.bytes("/jingle/presenters/list.json", 30)))
        return (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            val t = o.optJSONObject("text") ?: JSONObject()
            Presenter(o.optInt("id"), o.optString("name"), o.optString("gender"), o.optInt("age"),
                o.optJSONArray("tags")?.let { x -> (0 until x.length()).map { x.optString(it) } } ?: emptyList(),
                t.keys().asSequence().associateWith { t.optString(it) })
        }
    }

    /** A server picture or sound, kept on the phone once (cache). */
    fun file(ctx: Context, path: String, ext: String): File {
        val f = File(ctx.cacheDir, "acted/" + path.hashCode().toUInt().toString(16) + "." + ext)
        if (!f.exists() || f.length() < 100) { f.parentFile?.mkdirs(); f.writeBytes(Backend.bytes(path, 90)) }
        return f
    }
    fun face(ctx: Context, id: Int): File? = runCatching { file(ctx, "/ads/presenter/$id-0.jpg", "jpg") }.getOrNull()
    fun hello(ctx: Context, id: Int, lang: String): File? = runCatching { file(ctx, "/jingle/presenters/$id-$lang.m4a", "m4a") }.getOrNull()

    /** Starts an acted ad: the presenter, the language, what it's about and up to 5 of their photos. Returns the job's id. */
    fun start(ctx: Context, presenter: Int, lang: String, name: String, offer: String, photos: List<String>): String {
        val pics = photos.take(5).mapNotNull { p -> runCatching {
            val b: Bitmap = AdRenderer.photo(p, 1280) ?: return@runCatching null
            val out = ByteArrayOutputStream(); b.compress(Bitmap.CompressFormat.JPEG, 86, out)
            "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull() }
        val body = JSONObject().put("presenter", presenter).put("lang", lang).put("name", name.take(60)).put("offer", offer.take(300))
            .put("photos", JSONArray(pics)).put("len", 15).apply { last(ctx)?.let { put("last", it) } }
        val id = Backend.post("/ads/acted", body, 60).optString("id")
        if (id.isBlank()) throw Backend.Problem("We couldn't start your acted ad. Please try again.")
        return id
    }
    fun status(id: String): JSONObject = Backend.getJson("/ads/acted/$id", 40)
    fun go(id: String): JSONObject = Backend.post("/ads/acted/$id/go", JSONObject(), 40)
    fun retry(id: String): JSONObject = Backend.post("/ads/acted/$id/retry", JSONObject(), 40)

    // ---------- what's kept on the phone ----------
    private const val PREFS = "acted"
    val list = mutableStateListOf<ActedAd>()
    /** The job being made right now (so leaving and coming back carries on). */
    fun job(ctx: Context): String? = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("job", null)
    fun setJob(ctx: Context, id: String?) { ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("job", id).apply() }
    /** What the last acted ad was like, so the AI director makes the next one different. */
    fun last(ctx: Context): JSONObject? = runCatching { JSONObject(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("last", "") ?: "") }.getOrNull()
    fun setLast(ctx: Context, look: JSONObject) { ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("last", look.toString()).apply() }

    fun load(ctx: Context) {
        if (list.isNotEmpty()) return
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("all", null) ?: return
        runCatching { val a = JSONArray(raw); list.addAll((0 until a.length()).map { ActedAd.from(a.getJSONObject(it)) }) }
    }
    fun keep(ctx: Context, a: ActedAd) {
        val i = list.indexOfFirst { it.id == a.id }
        if (i >= 0) list[i] = a else list.add(0, a)
        while (list.size > 20) { val old = list.removeAt(list.lastIndex); if (old.video.isNotBlank()) runCatching { File(old.video).delete() } }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("all", JSONArray(list.map { it.toJson() }).toString()).apply()
    }
    fun get(id: String) = list.firstOrNull { it.id == id }
}
