package com.vegasatech.ads

import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import com.vegasatech.ads.data.Brand
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.ui.Route
import com.vegasatech.ads.ui.Sheet
import com.vegasatech.ads.ui.Ui

/** Only in the screenshot build: opens a screen with sample data. */
object Demo {
    fun open(screen: String?, ctx: android.content.Context? = null) {
        if (!BuildConfig.DEMO || screen == null) return
        val now = System.currentTimeMillis()
        val ads = listOf(
            Ad(id = "d1", bg = "res:stock_shop_0", title = "Winter Sale", sub = "Big savings this week", badge = "30% OFF", pal = 0, fmt = "video", status = "shared", created = now - 1000,
                points = "Woollen suits - ₹999|Kurtis - ₹499|Shawls - ₹699|Sweaters - ₹599|Jackets - ₹1,299", quote = "Best quality in Pathankot, and the prices are fair. My whole family shops here.",
                accent = "Winter", tpls = "big|price|coupon"),
            Ad(id = "d2", bg = "res:stock_shop_1", title = "New stock arrived", sub = "Fresh collection is here", badge = "NEW", pal = 1, fmt = "post", status = "scheduled", schedAt = now + 86_400_000, created = now - 2000),
            Ad(id = "d3", bg = "res:stock_any_0", title = "Buy 1 get 1 free", sub = "Only for this weekend", badge = "BOGO", pal = 2, fmt = "story", status = "draft", created = now - 3000),
            Ad(id = "d4", bg = "res:stock_shop_2", title = "Customer reviews", sub = "See why people love us", badge = "★ 4.8", pal = 3, fmt = "square", status = "shared", created = now - 4000),
            Ad(id = "d5", bg = "res:stock_event_0", title = "Wedding Special", sub = "Lehengas and sherwanis", badge = "20% OFF", pal = 4, fmt = "flyer", status = "draft", created = now - 5000),
        )
        val base = AppState(
            lang = "en", onboarded = !screen.startsWith("onboarding"),
            brand = Brand(name = "Gupta Cloth House", type = "Clothes shop", phone = "9876543210", city = "Pathankot", cat = "shop"),
            ads = if (screen == "myads-empty") emptyList() else ads, daily = false, fest = true,
        )
        Store.replace(base)
        Ui.demo = true; Ui.story = null; Ui.aiLeft = 2 to 5; Ui.picsLeft = 1 to 5; Ui.demoMakePick = false; Ui.demoPanel = ""; Ui.plan = null; Ui.planBusy = false; Ui.createPick = null; Ui.createText = ""; Ui.sizeChosen = false; Ui.nextFmt = "video"
        Ui.stack.clear(); Ui.sheet = Sheet.None; Ui.revealId = null; Ui.tab = 0
        when (screen) {
            "lang-hi" -> Store.update { it.copy(lang = "hi") }
            "myads", "myads-empty" -> Ui.tab = 1
            "ideas" -> Ui.tab = 2
            "brand" -> Ui.go(Route.EditBusiness)
            "business" -> Ui.go(Route.Business)
            "create" -> com.vegasatech.ads.ui.Flow.start("An ad for my AI ad app")
            "create-empty" -> com.vegasatech.ads.ui.Flow.start()
            "pick", "pick-carousel" -> { com.vegasatech.ads.ui.Flow.start("An ad for my AI ad app", if (screen == "pick") "video" else "carousel"); if (ctx != null) com.vegasatech.ads.ui.Flow.make(ctx) }
            "music" -> { Store.keep(Store.ad("d1")!!.copy(music = "business", voiceOn = false)); Ui.go(Route.Music("d1")) }
            "making" -> Ui.go(Route.Making("d1"))
            "ready-carousel" -> { Store.keep(Store.ad("d2")!!.copy(id = "dc", fmt = "carousel", slides = "No designer? No problem.|Type what you need|AI makes 3 ads|Try it free today")); Ui.go(Route.Ready("dc")) }
            "story" -> Ui.story = "Today" to ads.take(3).map { it.copy(fmt = "post") }
            "editor" -> Ui.go(Route.Editor("d1"))
            "editor-post" -> Ui.go(Route.Editor("d2"))
            "fest-ad" -> Ui.openEditor(Catalog.festAd(Catalog.FEST.first { it.icon == "lohri" }, 29))
            "type" -> Ui.sheet = Sheet.Type
            "voice" -> Ui.sheet = Sheet.Voice
            "snap" -> Ui.sheet = Sheet.Snap
            "reveal", "ready" -> Ui.go(com.vegasatech.ads.ui.Route.Ready("d2"))
            "home-plan" -> Ui.plan = com.vegasatech.ads.data.Backend.Plan("I want to clear my old stock", "Plan to clear old stock",
                "Old stock sells fastest with a clear deadline. Start tonight on Status, where your regular customers see it first.", listOf(
                    com.vegasatech.ads.data.Backend.PlanStep("video", "Last pieces, sale till Sunday", "WhatsApp Status", "Tonight", "Last pieces sale till Sunday"),
                    com.vegasatech.ads.data.Backend.PlanStep("post", "Price list of 5 winter suits", "Instagram", "Thursday", "Price list of winter suits"),
                    com.vegasatech.ads.data.Backend.PlanStep("status", "Only today: final sale", "WhatsApp Status", "Sunday morning", "Final day of the sale")))
            "size" -> Ui.sheet = Sheet.Size
            "make" -> Ui.go(com.vegasatech.ads.ui.Route.Make("New Year sale on our watches, 20% off till 5 Jan"))
            "make-pick" -> { Ui.demoMakePick = true; Ui.go(com.vegasatech.ads.ui.Route.Make("New Year sale on our watches, 20% off till 5 Jan")) }
            "post" -> Ui.go(com.vegasatech.ads.ui.Route.Post("d2"))
            "editor-photo", "editor-text", "editor-more", "editor-sound" -> { Ui.demoPanel = screen.removePrefix("editor-"); Ui.go(Route.Editor("d1")) }
            "make" -> Ui.startWithFormat(Fmt.VIDEO)
            "help" -> Ui.go(Route.Help)
            "support" -> Ui.go(Route.Support)
            "about" -> Ui.go(Route.About)
            "plans" -> Ui.go(Route.Plans)
            "festivals" -> Ui.go(Route.Festivals)
            "export" -> { Ui.go(Route.Editor("d1")); if (ctx != null) Ui.save(ctx, Store.ad("d1")!!) }
            "privacy" -> Ui.go(Route.Privacy)
            "terms" -> Ui.go(Route.Terms)
            else -> if (screen?.startsWith("tpl-") == true) {
                // Show ad d1 in one design (screenshot test of every design)
                Store.keep(Store.ad("d1")!!.copy(tpl = screen.removePrefix("tpl-")))
                Ui.go(Route.Editor("d1"))
            }
        }
        Ui.demoOnboardingStep = 0; Ui.demoText = ""
        if (screen == "onboarding2") Ui.demoOnboardingStep = 1
        if (screen == "onboarding3" || screen == "onboarding4") {
            Ui.demoOnboardingStep = if (screen == "onboarding4") 3 else 2
            Ui.demoText = "Meri Pathankot mein men's accessories ki dukaan hai, Style Hub. Sunglasses, watches aur wallets bechte hain"
            Store.brand { it.copy(kind = "business") }
        }
        Catalog.FEST.size
    }
}
