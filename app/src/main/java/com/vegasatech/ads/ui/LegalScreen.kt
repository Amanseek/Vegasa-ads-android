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
    "What the app keeps" to "Your business name, type, phone number and city, your logo and colours, the photos and videos you add, and the ads you make. All of it is saved inside the app on this phone.",
    "When you use the AI" to "To make your ads, the app sends the words you type or speak, and your business name, type, city and phone number, to Vegasa Tech's server. Our server uses AI services to write the words, choose a design and make pictures: OpenAI, with Google Gemini as a backup. The ad's voice is made with Sarvam AI or OpenAI. These services receive only what is needed to make your ad and do not get your phone's contacts or other files. If you turn on “Make it come alive”, each scene's picture (your own photo or an AI picture) is sent to an AI video service (through OpenRouter) to make a short moving clip.",
    "Your own photos and videos" to "Photos and videos you pick are used inside the app on your phone to make your ad. They are not uploaded, unless you use a feature that clearly says it improves your photo with AI.",
    "Customer reviews" to "If you turn a customer's review into an ad, the words you paste and the first name you give are sent to our server so the AI can write the ad. Only use reviews your customer is happy for you to share.",
    "Stock pictures and clips" to "Some ads use free stock photos and video clips from Pexels and Pixabay. Our server searches them using a few words about your ad (for example \"mango shake\"), never your name or phone number.",
    "How long we keep things" to "Voices are kept on our server for up to 30 days, then deleted. Pictures and moving clips the AI makes (never your own photos) may be kept and reused for other ads; they never include your name, phone number or other details. Clips made from your own photos are kept for up to 30 days, then deleted, and are never shared. We keep simple counts of AI use to keep the service fair and running.",
    "Phone id" to "The app makes a random number for your phone. It is used only to count your AI uses. It doesn't show who you are.",
    "Payments" to "Payments are handled by Google Play. We never see your card, UPI or bank details. When you buy a plan, the app sends Google's purchase receipt to Vegasa Tech so we can check with Google that it is paid and turn on your plan.",
    "Shop board photos" to "When you snap your shop board, the words are read on your phone using Google's on-phone text reader. The photo is not uploaded.",
    "Speaking to the app" to "When you tap the mic, your phone's voice typing (usually Google) turns your words into text. Vegasa Tech receives only the text, not your voice.",
    "Sharing" to "Your ad only leaves the phone when you tap Post, Share or Save. Then it goes to the app you choose, like WhatsApp, or to your gallery.",
    "Reminders" to "Reminders are set up on your phone. You can turn them off any time in the app or in your phone's settings.",
    "Deleting your data" to "Business → Edit → Clear my data removes everything from this phone. Uninstalling the app also removes it. To ask us to delete anything kept on our server, write to ai@vegasatech.in.",
    "Children" to "The app is made for business owners and is not meant for children under 13.",
    "Changes" to "If this policy changes, we will update this page and show important changes in the app.",
    "Contact" to "Questions? Write to ai@vegasatech.in. Vegasa Tech (Aman Gupta, proprietor), Pathankot, Punjab, India.",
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
            Text("Last updated: 17 December 2026", style = Type.small, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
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
