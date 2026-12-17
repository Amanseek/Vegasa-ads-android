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
        Thread {
            if (file.exists()) runCatching { com.vegasatech.ads.data.Backend.sendCrash(file.readText()); file.delete() }
            // Android's own record of why the app last closed: also catches crashes in phone code (sound, microphone, video),
            // freezes, and being closed for using too much memory, which the catcher above can't see
            if (android.os.Build.VERSION.SDK_INT >= 30) runCatching {
                val am = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
                val prefs = getSharedPreferences("crash", MODE_PRIVATE)
                val seen = prefs.getLong("exit", 0L)
                val bad = setOf(android.app.ApplicationExitInfo.REASON_CRASH, android.app.ApplicationExitInfo.REASON_CRASH_NATIVE,
                    android.app.ApplicationExitInfo.REASON_ANR, android.app.ApplicationExitInfo.REASON_LOW_MEMORY, android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE)
                val list = am.getHistoricalProcessExitReasons(packageName, 0, 5).filter { it.timestamp > seen && it.reason in bad }
                for (x in list.reversed()) {
                    val trace = runCatching { x.traceInputStream?.bufferedReader()?.use { it.readText() } }.getOrNull().orEmpty()
                    val log = runCatching { Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "400", "*:E")).inputStream.bufferedReader().use { it.readText() } }.getOrNull().orEmpty()
                    com.vegasatech.ads.data.Backend.sendCrash("App ${BuildConfig.VERSION_NAME} · Android ${android.os.Build.VERSION.RELEASE} · ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}\n" +
                        "Closed because: reason ${x.reason} (${x.description}) · memory ${x.pss / 1024} MB · at ${java.util.Date(x.timestamp)}\n" +
                        trace.take(3500) + "\n--- log ---\n" + log.takeLast(3000))
                }
                list.maxOfOrNull { it.timestamp }?.let { prefs.edit().putLong("exit", it).apply() }
            }
        }.start()
    }
}
