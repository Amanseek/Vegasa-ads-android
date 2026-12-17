package com.vegasatech.ads

import android.app.Application
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.work.Reminders

class VegasaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // If the app ever crashes, the error (no personal details) is saved and sent to Vegasa the next time it opens
        val file = java.io.File(filesDir, "last-crash.txt")
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                file.writeText("App ${BuildConfig.VERSION_NAME} · Android ${android.os.Build.VERSION.RELEASE} (${android.os.Build.VERSION.SDK_INT}) · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n" +
                    "Screen: ${runCatching { com.vegasatech.ads.ui.Ui.route.toString().take(80) }.getOrDefault("?")}\n" + android.util.Log.getStackTraceString(e).take(6000))
            }
            before?.uncaughtException(t, e)
        }
        com.vegasatech.ads.render.Photos.init(this)
        Store.load(this)
        com.vegasatech.ads.data.Backend.init(this)
        com.vegasatech.ads.data.Billing.init(this)
        com.vegasatech.ads.ui.Sfx.init(this)
        Reminders.createChannel(this)
        if (file.exists()) Thread {
            runCatching { com.vegasatech.ads.data.Backend.sendCrash(file.readText()); file.delete() }
        }.start()
    }
}
