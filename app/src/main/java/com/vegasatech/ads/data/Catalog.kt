package com.vegasatech.ads.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Cat(val key: String, val name: String, val c1: Long, val c2: Long)
data class Idea(val title: String, val sub: String, val pal: Int, val badge: String)
data class Fest(val md: String, val name: String, val icon: String, val c1: Long, val c2: Long) {
    fun daysLeft(today: LocalDate = LocalDate.now()): Int {
        val (m, d) = md.split("-").map { it.toInt() }
        var date = LocalDate.of(today.year, m, d)
        if (date.isBefore(today)) date = date.plusYears(1)
        return ChronoUnit.DAYS.between(today, date).toInt()
    }
    val month: String get() = listOf("JAN","FEB","MAR","APR","MAY","JUN","JUL","AUG","SEP","OCT","NOV","DEC")[md.take(2).toInt() - 1]
    val day: Int get() = md.takeLast(2).toInt()
}

object Catalog {
    val CATS = listOf(
        Cat("shop", "Shop", 0xFFDDF0FF, 0xFFB7DCFF),
        Cat("food", "Food", 0xFFFFF0D6, 0xFFFFD79A),
        Cat("hotel", "Hotel", 0xFFFFE3E3, 0xFFFFC2C2),
        Cat("salon", "Salon", 0xFFFFE7F3, 0xFFFFC6E3),
        Cat("classes", "Classes", 0xFFECE8FF, 0xFFD4CCFF),
        Cat("clinic", "Clinic", 0xFFE2F7EF, 0xFFB9EBD8),
        Cat("event", "Event", 0xFFFFF3D1, 0xFFFFE08A),
        Cat("any", "Anything", 0xFFFFF6D9, 0xFFFFE7A3),
    )

    /** Three-stop gradients used on the ads. */
    val PAL: List<List<Long>> = listOf(
        listOf(0xFFFF8A65, 0xFFD81B60, 0xFF6A1B9A),
        listOf(0xFF7FD1FF, 0xFF3C6FD8, 0xFF1E2F7A),
        listOf(0xFFFFD36E, 0xFFF57C00, 0xFFB23A00),
        listOf(0xFF6EE7B7, 0xFF0F766E, 0xFF063B36),
        listOf(0xFFC48BFF, 0xFF6C3CC6, 0xFF2E1A6B),
        listOf(0xFF2B2B2B, 0xFF141414, 0xFFD4AF37),
    )

    val IDEAS: Map<String, List<Idea>> = mapOf(
        "shop" to listOf(Idea("Flat 50% off sale", "Big savings this week", 0, "50% OFF"), Idea("New stock arrived", "Fresh collection is here", 1, "NEW"), Idea("Buy 1 get 1 free", "Only for this weekend", 2, "BOGO"), Idea("Customer reviews", "See why people love us", 3, "★ 4.8")),
        "food" to listOf(Idea("Weekend thali offer", "Ghar jaisa khana", 2, "₹199"), Idea("Free home delivery", "Order on WhatsApp", 3, "FREE"), Idea("New on the menu", "Taste it today", 0, "NEW"), Idea("Family combo", "Feeds 4 people", 4, "SAVE")),
        "hotel" to listOf(Idea("Weekend getaway", "Rooms with a view", 1, "20% OFF"), Idea("Bonfire nights", "Warm winter evenings", 2, "NEW"), Idea("Family package", "Stay 3, pay 2", 3, "DEAL"), Idea("Guest reviews", "Loved by travellers", 4, "★ 4.7")),
        "salon" to listOf(Idea("Bridal makeover", "Book your date now", 4, "BRIDAL"), Idea("Festive glow facial", "Look your best", 0, "30% OFF"), Idea("Haircut combo", "Cut, wash and style", 1, "₹299"), Idea("Happy clients", "Real results", 3, "★ 4.9")),
        "classes" to listOf(Idea("Admissions open", "New batch starting", 1, "OPEN"), Idea("Toppers of the year", "Proud of our students", 2, "★ RESULTS"), Idea("Free demo class", "Come and try", 3, "FREE"), Idea("Crash course", "Score more in 30 days", 0, "NEW")),
        "clinic" to listOf(Idea("Free health check-up", "This Sunday only", 3, "FREE"), Idea("New doctor joined", "Book an appointment", 1, "NEW"), Idea("Family health plan", "Care for everyone", 4, "PLAN"), Idea("Patient reviews", "Trusted care", 0, "★ 4.8")),
        "event" to listOf(Idea("Grand opening", "You are invited", 2, "OPEN"), Idea("Live music night", "This Saturday", 4, "LIVE"), Idea("Early bird tickets", "Book before Friday", 0, "SAVE"), Idea("Highlights", "Watch the best moments", 1, "▶")),
        "any" to listOf(Idea("Big sale", "Limited time only", 0, "SALE"), Idea("Something new", "Come and see", 1, "NEW"), Idea("Special offer", "Today only", 2, "OFFER"), Idea("Thank you customers", "Celebrating you", 3, "♥")),
    )

    val FEST = listOf(
        Fest("12-25", "Christmas", "xmas", 0xFFFF6B6B, 0xFFB71C1C),
        Fest("01-01", "New Year", "newyear", 0xFF8E7CFF, 0xFF2E1A6B),
        Fest("01-13", "Lohri", "lohri", 0xFFFFB347, 0xFFB23A00),
        Fest("01-26", "Republic Day", "india", 0xFF3DDCB0, 0xFF0A8F6A),
        Fest("02-14", "Valentine's Day", "valentine", 0xFFFF7EB3, 0xFFE2215F),
        Fest("03-08", "Women's Day", "women", 0xFFC48BFF, 0xFF6C3CC6),
        Fest("08-15", "Independence Day", "india", 0xFFFF9933, 0xFF138808),
    )

    fun festsSorted(): List<Pair<Fest, Int>> = FEST.map { it to it.daysLeft() }.sortedBy { it.second }

    /** Ideas for a category, rotated by pull-to-refresh. */
    fun ideasFor(cat: String, shift: Int = 0): List<Idea> {
        val l = IDEAS[cat] ?: IDEAS.getValue("any")
        val s = ((shift % l.size) + l.size) % l.size
        return l.drop(s) + l.take(s)
    }

    fun adFrom(i: Idea, fmt: String = "video", pal: Int? = null, cat: String = Store.state.brand.cat): Ad {
        val tpl = when {
            i.badge.contains("₹") -> "price"
            i.badge.contains("★") -> "review"
            i.badge.equals("NEW", true) -> "newarrival"
            i.badge.contains("%") || i.badge.equals("BOGO", true) -> "coupon"
            i.badge.equals("FREE", true) -> "split"
            else -> "big"
        }
        return Ad(title = i.title, sub = i.sub, badge = i.badge, pal = pal ?: i.pal, fmt = fmt, tpl = tpl, tpls = "$tpl|big|split|minimal",
            bg = com.vegasatech.ads.render.Photos.builtInIfFits(cat, Math.floorMod(i.title.hashCode(), 8)))
    }

    /** Words for finding stock photos online, per business type. Tested to return fitting photos. */
    val PHOTO_Q = mapOf(
        "shop" to listOf("clothing store", "boutique"), "food" to listOf("indian food", "restaurant"),
        "hotel" to listOf("hotel room", "hotel"), "salon" to listOf("salon"), "classes" to listOf("classroom", "teacher"),
        "clinic" to listOf("doctor"), "event" to listOf("wedding", "party"), "any" to listOf("shopping", "store"),
    )

    fun festAd(f: Fest, days: Int) = Ad(
        title = (if (f.icon == "xmas") "Merry " else "Happy ") + f.name,
        sub = "Wishing you and your family joy, health and success.", badge = if (days <= 21) "OFFER" else "",
        pal = FEST.indexOf(f) % PAL.size, fmt = "video", tpl = "greeting", tpls = "greeting|big|countdown|minimal",
        accent = if (f.icon == "xmas") "Merry" else "Happy", season = f.name.lowercase(),
        bg = com.vegasatech.ads.render.Photos.fest(f.icon) ?: "", music = "festive",
    )

    val HI = mapOf(
        "Big Sale" to "बड़ी सेल", "Big sale" to "बड़ी सेल", "Flat 50% off sale" to "फ्लैट 50% छूट",
        "New stock arrived" to "नया माल आ गया", "Buy 1 get 1 free" to "एक के साथ एक फ्री",
        "Limited time only" to "सिर्फ़ कुछ दिन", "Big savings this week" to "इस हफ़्ते भारी बचत",
        "Order on WhatsApp" to "WhatsApp पर ऑर्डर करें", "Grand Opening" to "शानदार शुभारंभ",
        "Grand opening" to "शानदार शुभारंभ", "Diwali Sale" to "दिवाली सेल", "Special offer" to "खास ऑफ़र",
        "Today only" to "सिर्फ़ आज", "Free home delivery" to "फ्री होम डिलीवरी", "Admissions open" to "दाखिले शुरू",
        "Free demo class" to "फ्री डेमो क्लास", "Free health check-up" to "फ्री हेल्थ चेकअप",
        "Special offers inside" to "अंदर खास ऑफ़र", "Come and see" to "आइए और देखिए",
        "Something new" to "कुछ नया", "Fresh collection is here" to "नया कलेक्शन आ गया",
    )

    val CITIES = listOf(
        "Pathankot", "Amritsar", "Jalandhar", "Ludhiana", "Chandigarh", "Mohali", "Patiala", "Bathinda",
        "Gurdaspur", "Hoshiarpur", "Jammu", "Delhi", "Mumbai", "Pune", "Jaipur", "Lucknow", "Dehradun",
        "Rishikesh", "Shimla", "Dharamshala", "Kangra", "Bengaluru", "Hyderabad", "Kolkata", "Chennai",
    )
}
