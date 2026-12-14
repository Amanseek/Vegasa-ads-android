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

    private val RES = mapOf(
        "stock_hotel_0" to R.drawable.stock_hotel_0, "stock_hotel_1" to R.drawable.stock_hotel_1, "stock_hotel_2" to R.drawable.stock_hotel_2, 
        "stock_shop_0" to R.drawable.stock_shop_0, "stock_shop_1" to R.drawable.stock_shop_1, "stock_shop_2" to R.drawable.stock_shop_2, 
        "stock_food_0" to R.drawable.stock_food_0, "stock_food_1" to R.drawable.stock_food_1, "stock_food_2" to R.drawable.stock_food_2, 
        "stock_salon_0" to R.drawable.stock_salon_0, "stock_salon_1" to R.drawable.stock_salon_1, "stock_salon_2" to R.drawable.stock_salon_2, 
        "stock_classes_0" to R.drawable.stock_classes_0, "stock_classes_1" to R.drawable.stock_classes_1, "stock_classes_2" to R.drawable.stock_classes_2, 
        "stock_clinic_0" to R.drawable.stock_clinic_0, "stock_clinic_1" to R.drawable.stock_clinic_1, "stock_clinic_2" to R.drawable.stock_clinic_2, 
        "stock_event_0" to R.drawable.stock_event_0, "stock_event_1" to R.drawable.stock_event_1, "stock_event_2" to R.drawable.stock_event_2, 
        "stock_any_0" to R.drawable.stock_any_0, "stock_any_1" to R.drawable.stock_any_1, "stock_any_2" to R.drawable.stock_any_2,     )

    /** Drawable id of a built-in photo (for screens that show it directly). */
    fun resId(cat: String, n: Int = 0): Int = RES.getValue("stock_${type(cat)}_${((n % 3) + 3) % 3}")

    private fun type(cat: String) = if (RES.containsKey("stock_${cat}_0")) cat else "any"
    fun builtIn(cat: String, n: Int) = "res:stock_${type(cat)}_${((n % 3) + 3) % 3}"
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
        if (m != null && m.groupValues[1].toInt() < 2) return builtIn(t, m.groupValues[1].toInt() + 1)
        if (current.isEmpty()) return builtIn(t, 0)
        val k = "web_$t"
        val n = prefs.getInt(k, 0)
        prefs.edit().putInt(k, n + 1).apply()
        val tall = Fmt.of(fmt).h > Fmt.of(fmt).w * 1.1f
        return runCatching { Backend.webPhoto(app, t, tall, n) }.getOrNull() ?: builtIn(t, 0)
    }
}
