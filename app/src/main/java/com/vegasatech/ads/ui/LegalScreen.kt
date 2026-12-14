package com.vegasatech.ads.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val PRIVACY = listOf(
    "In short" to "Your ads, photos and logo are saved on your phone. When you ask the AI for help, only what it needs is sent to Vegasa Tech. We don't sell your data and we don't show you ads.",
    "What the app keeps" to "Your business name, type, phone number and city, your logo, the photos you add, and the ads you make. All of it is saved inside the app on this phone only.",
    "When you use the AI" to "To write your ad, record the voice, add music or make a picture, the app sends your business name, type, city, phone number and the ad's words to Vegasa Tech's server. It uses Google's Gemini AI to make the result. If you tap \"Better photo\", that photo is sent too. Voices and pictures are kept on our server for up to 30 days so you can use them again, then deleted.",
    "Phone id" to "The app makes a random number for your phone. It is used only to count your AI uses each day. It doesn't show who you are.",
    "Payments" to "Payments are handled by Google Play. We never see your card, UPI or bank details. When you buy a plan, the app sends Google's purchase receipt to Vegasa Tech so we can check with Google that it is paid and give your phone the bigger daily AI limits.",
    "Shop board photos" to "When you snap your shop board, the words are read on your phone (using Google's on-phone text reader). The photo is not uploaded.",
    "Speaking to the app" to "When you tap the mic, your phone's voice typing (usually Google) turns your words into text. Vegasa Tech doesn't receive or keep your voice.",
    "Sharing" to "Your ad only leaves the phone when you tap Share or Save. Then it goes to the app you choose, like WhatsApp, or to your gallery.",
    "Reminders" to "Reminders are set up on your phone. You can turn them off any time in Brand, or in your phone's settings.",
    "Deleting your data" to "Brand → Clear my data removes everything from this phone. Uninstalling the app also removes it.",
    "Children" to "The app is made for business owners and is not meant for children.",
    "Contact" to "Questions? Write to ai@vegasatech.in. Vegasa Tech, Pathankot, Punjab, India.",
)

private val TERMS = listOf(
    "Using the app" to "Vegasa Ads helps you make ads for your own business. By using it, you agree to these terms.",
    "Your content" to "The words, photos and logo you add are yours. Only use photos and logos you own or have the right to use.",
    "Be honest in your ads" to "Don't make ads that are false, misleading, hateful or against the law. Offers and prices in your ads are your responsibility.",
    "Ideas and designs" to "Ad ideas and designs are suggestions. Please check every ad before you share it.",
    "Plans and payments" to "The Free plan costs nothing. Pro and Business are paid through Google Play, monthly, every 3 months or yearly. They renew by themselves until you cancel. You can cancel any time in Google Play; you keep your plan until the end of the time you paid for. Refunds follow Google Play's rules. Nothing is charged without your clear approval in Google Play.",
    "Changes" to "We may improve the app and update these terms. Important changes will be shown in the app.",
    "No guarantee" to "We work hard to keep the app working well, but we can't promise it will always be free of mistakes or available.",
    "Contact" to "Questions? Write to ai@vegasatech.in. Vegasa Tech, Pathankot, Punjab, India.",
)

@Composable
fun LegalScreen(privacy: Boolean) {
    SubPage(if (privacy) "Privacy policy" else "Terms of use") {
        Column(Modifier.padding(16.dp)) {
            Text("Last updated: December 2026", style = Type.small, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
            (if (privacy) PRIVACY else TERMS).forEach { (h, b) ->
                Card(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column {
                        Text(h, style = Type.h3)
                        Spacer(Modifier.height(4.dp))
                        Text(b, style = Type.body.copy(fontSize = 14.sp))
                    }
                }
            }
        }
    }
}
