package com.vegasatech.ads.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.vegasatech.ads.R
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Fmt
import kotlin.math.max

/**
 * Real photos behind every ad.
 * Three hand-picked photos per business type ship with the app (res/drawable-nodpi/stock_*.webp, see PHOTO_CREDITS.md),
 * so the first ads always look good, even offline. "Another photo" then goes online for more.
 * A built-in photo is stored on the ad as "res:stock_<type>_<n>".
 */
object Photos {
    private lateinit var app: Context
    fun init(ctx: Context) { app = ctx.applicationContext }
    /** The app context (for downloads from places without a screen). */
    fun context(): Context = app

    private val RES = mapOf(
        "fest_india_0" to R.drawable.fest_india_0,
        "fest_india_1" to R.drawable.fest_india_1,
        "fest_lohri_0" to R.drawable.fest_lohri_0,
        "fest_lohri_1" to R.drawable.fest_lohri_1,
        "fest_newyear_0" to R.drawable.fest_newyear_0,
        "fest_newyear_1" to R.drawable.fest_newyear_1,
        "fest_valentine_0" to R.drawable.fest_valentine_0,
        "fest_valentine_1" to R.drawable.fest_valentine_1,
        "fest_women_0" to R.drawable.fest_women_0,
        "fest_women_1" to R.drawable.fest_women_1,
        "fest_xmas_0" to R.drawable.fest_xmas_0,
        "fest_xmas_1" to R.drawable.fest_xmas_1,
        "stock_any_0" to R.drawable.stock_any_0,
        "stock_any_1" to R.drawable.stock_any_1,
        "stock_any_2" to R.drawable.stock_any_2,
        "stock_any_3" to R.drawable.stock_any_3,
        "stock_any_4" to R.drawable.stock_any_4,
        "stock_classes_0" to R.drawable.stock_classes_0,
        "stock_classes_1" to R.drawable.stock_classes_1,
        "stock_classes_2" to R.drawable.stock_classes_2,
        "stock_classes_3" to R.drawable.stock_classes_3,
        "stock_classes_4" to R.drawable.stock_classes_4,
        "stock_classes_5" to R.drawable.stock_classes_5,
        "stock_clinic_0" to R.drawable.stock_clinic_0,
        "stock_clinic_1" to R.drawable.stock_clinic_1,
        "stock_clinic_2" to R.drawable.stock_clinic_2,
        "stock_clinic_3" to R.drawable.stock_clinic_3,
        "stock_clinic_4" to R.drawable.stock_clinic_4,
        "stock_clinic_5" to R.drawable.stock_clinic_5,
        "stock_event_0" to R.drawable.stock_event_0,
        "stock_event_1" to R.drawable.stock_event_1,
        "stock_event_2" to R.drawable.stock_event_2,
        "stock_event_3" to R.drawable.stock_event_3,
        "stock_event_4" to R.drawable.stock_event_4,
        "stock_event_5" to R.drawable.stock_event_5,
        "stock_food_0" to R.drawable.stock_food_0,
        "stock_food_1" to R.drawable.stock_food_1,
        "stock_food_2" to R.drawable.stock_food_2,
        "stock_food_3" to R.drawable.stock_food_3,
        "stock_food_4" to R.drawable.stock_food_4,
        "stock_food_5" to R.drawable.stock_food_5,
        "stock_food_6" to R.drawable.stock_food_6,
        "stock_food_7" to R.drawable.stock_food_7,
        "stock_hotel_0" to R.drawable.stock_hotel_0,
        "stock_hotel_1" to R.drawable.stock_hotel_1,
        "stock_hotel_2" to R.drawable.stock_hotel_2,
        "stock_hotel_3" to R.drawable.stock_hotel_3,
        "stock_hotel_4" to R.drawable.stock_hotel_4,
        "stock_hotel_5" to R.drawable.stock_hotel_5,
        "stock_hotel_6" to R.drawable.stock_hotel_6,
        "stock_hotel_7" to R.drawable.stock_hotel_7,
        "stock_salon_0" to R.drawable.stock_salon_0,
        "stock_salon_1" to R.drawable.stock_salon_1,
        "stock_salon_2" to R.drawable.stock_salon_2,
        "stock_salon_3" to R.drawable.stock_salon_3,
        "stock_salon_4" to R.drawable.stock_salon_4,
        "stock_salon_5" to R.drawable.stock_salon_5,
        "stock_salon_6" to R.drawable.stock_salon_6,
        "stock_salon_7" to R.drawable.stock_salon_7,
        "stock_shop_0" to R.drawable.stock_shop_0,
        "stock_shop_1" to R.drawable.stock_shop_1,
        "stock_shop_2" to R.drawable.stock_shop_2,
        "stock_shop_3" to R.drawable.stock_shop_3,
        "stock_shop_4" to R.drawable.stock_shop_4,
        "stock_shop_5" to R.drawable.stock_shop_5,
        "stock_shop_6" to R.drawable.stock_shop_6,
        "stock_shop_7" to R.drawable.stock_shop_7,
    )

    /** Drawable id for a "res:..." photo path. */
    fun resIdOf(path: String): Int? = RES[path.removePrefix("res:")]

    /** Drawable id of a built-in photo (for screens that show it directly). */
    fun resId(cat: String, n: Int = 0): Int = RES.getValue(builtIn(cat, n).removePrefix("res:"))

    private fun type(cat: String) = if (RES.containsKey("stock_${cat}_0")) cat else "any"
    /** How many built-in photos a business type has. */
    fun count(cat: String): Int = RES.keys.count { it.startsWith("stock_${type(cat)}_") }
    fun builtIn(cat: String, n: Int) = "res:stock_${type(cat)}_${Math.floorMod(n, count(cat))}"
    /**
     * Do the built-in photos of this business type fit this business? The shop photos are all clothes,
     * so a watch or phone shop must never get them.
     */
    fun fits(cat: String): Boolean {
        if (type(cat) != "shop") return true
        val b = com.vegasatech.ads.data.Store.state.brand
        val words = (b.type + " " + b.sells + " " + b.name).lowercase()
        return words.isBlank() || CLOTHES.containsMatchIn(words)
    }
    private val CLOTHES = Regex("cloth|kapd|suit|saree|sari|kurt|lehenga|dress|garment|boutique|textile|shirt|jeans|readymade|apparel|wear")
    /** A built-in photo if it fits the business, otherwise "" (the design's own colours). */
    fun builtInIfFits(cat: String, n: Int): String = if (fits(cat)) builtIn(cat, n) else ""
    /** All built-in photos of a business type, for the photo picker. */
    fun all(cat: String): List<String> = (0 until count(cat)).map { builtIn(cat, it) }
    /** Festival photo (Fest.icon is the key: xmas, newyear, lohri, india, valentine, women). */
    fun fest(key: String, n: Int = 0): String? = "res:fest_${key}_${Math.floorMod(n, 2)}".takeIf { RES.containsKey(it.removePrefix("res:")) }
    fun isBuiltIn(path: String) = path.startsWith("res:")

    /** Decodes a built-in photo. */
    fun decode(path: String, maxSide: Int): Bitmap? {
        val id = RES[path.removePrefix("res:")] ?: return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(app.resources, id, o)
        var s = 1
        while (max(o.outWidth, o.outHeight) / (s * 2) >= maxSide) s *= 2
        return BitmapFactory.decodeResource(app.resources, id, BitmapFactory.Options().apply { inSampleSize = s })
    }

    /** A festival photo when the idea is about a festival we have photos for ("christmas", "lohri", …). */
    fun forSeason(season: String, n: Int = 0): String? {
        val x = season.lowercase()
        if (x.isBlank() || x == "none") return null
        val key = com.vegasatech.ads.data.Catalog.FEST.firstOrNull { f -> f.name.lowercase().split(" ", "'")[0].let { x.contains(it) } }?.icon
            ?: when { "new year" in x || "newyear" in x -> "newyear"; "republic" in x || "independence" in x -> "india"; else -> null }
        return key?.let { fest(it, n) }
    }

    private val prefs get() = app.getSharedPreferences("vegasa", Context.MODE_PRIVATE)

    /** Photo for a new ad: the built-in ones in turn, so ads one after another don't look the same. */
    fun next(cat: String): String {
        val k = "photo_${type(cat)}"
        val n = prefs.getInt(k, 0)
        prefs.edit().putInt(k, n + 1).apply()
        return builtIn(cat, n)
    }

    /** "Change picture → Another photo". Runs off the main thread (may download). */
    fun another(current: String, cat: String, fmt: String): String {
        val t = type(cat)
        val m = Regex("res:stock_${t}_(\\d)").find(current)
        if (m != null && fits(cat) && m.groupValues[1].toInt() < count(t) - 1) return builtIn(t, m.groupValues[1].toInt() + 1)
        if (current.isEmpty() && fits(cat)) return builtIn(t, 0)
        val k = "web_$t"
        val n = prefs.getInt(k, 0)
        prefs.edit().putInt(k, n + 1).apply()
        val tall = Fmt.of(fmt).h > Fmt.of(fmt).w * 1.1f
        val sells = com.vegasatech.ads.data.Store.state.brand.sellList
        if (sells.isNotEmpty()) runCatching { Backend.photoFor(app, sells[n % sells.size], tall, n / sells.size) }.getOrNull()?.let { return it }
        if (!fits(cat)) return current
        return runCatching { Backend.webPhoto(app, t, tall, n) }.getOrNull() ?: builtIn(t, 0)
    }
}
