package com.vegasatech.ads.data

import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Problems that aren't crashes but that we want to hear about (making ads or a video failed).
 * Goes to Firebase with the crash reports. Never sends what the owner typed, their photos or their phone number.
 * Does nothing if Firebase isn't set up.
 */
object Report {
    fun problem(where: String, e: Throwable) {
        runCatching {
            val c = FirebaseCrashlytics.getInstance()
            c.setCustomKey("where", where)
            c.recordException(e)
        }
    }

    fun note(text: String) { runCatching { FirebaseCrashlytics.getInstance().log(text.take(200)) } }
}
