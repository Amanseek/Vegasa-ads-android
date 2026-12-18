package com.vegasatech.ads.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File

/** App state lives here. Saved as a small JSON file in private app storage. */
object Store {
    var state by mutableStateOf(AppState())
        private set

    private var file: File? = null

    fun load(ctx: Context) {
        val f = File(ctx.filesDir, "state.json")
        file = f
        state = runCatching { AppState.from(JSONObject(f.readText())) }.getOrElse { AppState() }
        // Older versions kept the first ad's idea as the business's own words, so its lines showed up in later ads.
        // If those words are just an earlier ad's idea, forget them (the ads themselves stay in My ads).
        val about = state.brand.about.trim()
        if (about.isNotEmpty()) {
            val head = about.take(60).lowercase()
            if (state.ads.any { it.want.trim().lowercase().startsWith(head) }) update { it.copy(brand = it.brand.copy(about = "")) }
        }
    }

    fun update(block: (AppState) -> AppState) {
        state = block(state)
        persist()
    }

    private fun persist() {
        val f = file ?: return
        runCatching {
            val tmp = File(f.parentFile, "state.tmp")
            tmp.writeText(state.toJson().toString())
            if (!tmp.renameTo(f)) { f.writeText(tmp.readText()); tmp.delete() }
        }
    }

    /** Replace everything (used by the screenshot build). */
    fun replace(s: AppState) { state = s; persist() }

    fun keep(ad: Ad) = update { s ->
        val i = s.ads.indexOfFirst { it.id == ad.id }
        s.copy(ads = if (i < 0) s.ads + ad else s.ads.toMutableList().also { it[i] = ad })
    }

    fun ad(id: String?): Ad? = state.ads.firstOrNull { it.id == id }

    fun delete(ctx: Context, id: String) {
        val ad = ad(id) ?: return
        if (ad.bg.isNotEmpty() && state.ads.count { it.bg == ad.bg } == 1) runCatching { File(ad.bg).delete() }
        update { s -> s.copy(ads = s.ads.filterNot { it.id == id }) }
        ctx.cacheDir.resolve("share").deleteRecursively()
    }

    fun brand(block: (Brand) -> Brand) = update { it.copy(brand = block(it.brand)) }

    /** "Clear my data": removes every ad, photo, logo and setting from this phone. */
    fun clearAll(ctx: Context) {
        File(ctx.filesDir, "ads").deleteRecursively()
        ctx.cacheDir.deleteRecursively()
        state = AppState()
        persist()
    }

    fun mediaDir(ctx: Context): File = File(ctx.filesDir, "ads").apply { mkdirs() }
}
