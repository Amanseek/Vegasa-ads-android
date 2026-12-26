package com.vegasatech.ads.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.review.ReviewManagerFactory

/** Helping the app grow: share Jingle with a friend, rate it on Play, and Google's own rating pop-up after a first good moment. */
object Grow {
    private const val PLAY = "https://play.google.com/store/apps/details?id=com.vegasatech.ads"
    private const val PREFS = "grow"

    /** The phone's share sheet with a short ready message and the Play Store link. */
    fun shareApp(ctx: Context) {
        val text = "I make ads for my business in a minute with Jingle. Videos, reels and posters in Hindi and English, free to try: $PLAY"
        val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
        runCatching { ctx.startActivity(Intent.createChooser(i, "Share Jingle").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Ui.toast("No app found to share with.") }
    }

    /** Opens Jingle's page in the Play Store app (or the browser if Play isn't there). */
    fun rateInPlay(ctx: Context) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.vegasatech.ads")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { ctx.startActivity(market) }.isFailure) Links.open(ctx, PLAY)
    }

    /** Call when someone has shared or saved an ad. The pop-up is asked for the next time they are back in the app. */
    fun won(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.getBoolean("asked", false)) p.edit().putBoolean("pending", true).apply()
    }

    /** After saving (they stay in the app): ask a moment later, if the app is in front. */
    fun wonHere(ctx: Context) {
        won(ctx)
        var c = ctx
        while (c is android.content.ContextWrapper && c !is Activity) c = c.baseContext
        val a = c as? Activity ?: return
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ if (!a.isFinishing) maybeAsk(a) }, 1500)
    }

    /** From the app's onResume: shows Google's rating pop-up once, after the first shared or saved ad. Google decides if it really shows. */
    fun maybeAsk(a: Activity) {
        val p = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.getBoolean("pending", false) || p.getBoolean("asked", false)) return
        p.edit().putBoolean("asked", true).putBoolean("pending", false).apply()
        runCatching {
            val m = ReviewManagerFactory.create(a)
            m.requestReviewFlow().addOnCompleteListener { t ->
                if (t.isSuccessful && !a.isFinishing) runCatching { m.launchReviewFlow(a, t.result) }
            }
        }
    }
}
