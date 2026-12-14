package com.vegasatech.ads

import android.app.Application
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.work.Reminders

class VegasaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        com.vegasatech.ads.render.Photos.init(this)
        Store.load(this)
        com.vegasatech.ads.data.Backend.init(this)
        com.vegasatech.ads.data.Billing.init(this)
        com.vegasatech.ads.ui.Sfx.init(this)
        Reminders.createChannel(this)
    }
}
