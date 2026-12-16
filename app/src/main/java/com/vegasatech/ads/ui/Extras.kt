package com.vegasatech.ads.ui

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.Media
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ---------------- What customers say: a happy message or review becomes an ad ----------------

@Composable
fun ReviewsScreen() {
    val ctx = LocalContext.current
    var words by remember { mutableStateOf("") }
    var who by remember { mutableStateOf("") }
    DkPage(Modifier.imePadding()) {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 118.dp)) {
                GlowTitle("What customers ", "say", "", TextStyle(fontFamily = Jakarta, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp))
                Text("Paste a happy message from WhatsApp or a Google review. AI turns it into ads.", color = V.Muted, fontSize = 13.5.sp, lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
                Column(Modifier.fillMaxWidth().glowEdge(radius = 22.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xF00E0B16)).padding(16.dp)) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 96.dp)) {
                        if (words.isEmpty()) Text("“Bhaiya aapka mango shake best hai, roz aate hain”", color = Color.White.copy(alpha = 0.34f), fontSize = 16.sp, lineHeight = 23.sp)
                        BasicTextField(words, { words = it.take(400) }, textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 23.sp, fontFamily = Jakarta),
                            cursorBrush = SolidColor(V.Pink), modifier = Modifier.fillMaxWidth())
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 10.dp)) {
                        Text("— ", color = V.Muted, fontSize = 14.sp)
                        Box(Modifier.weight(1f)) {
                            if (who.isEmpty()) Text("First name, e.g. Priya", color = Color.White.copy(alpha = 0.34f), fontSize = 14.sp)
                            BasicTextField(who, { who = it.take(30) }, singleLine = true, textStyle = TextStyle(color = Color.White, fontSize = 14.sp, fontFamily = Jakarta),
                                cursorBrush = SolidColor(V.Pink), modifier = Modifier.fillMaxWidth())
                        }
                        Box(Modifier.size(40.dp).clip(CircleShape).background(AiBrush).press { Ui.listen { heard -> words = (words + " " + heard).trim() } }, contentAlignment = Alignment.Center) {
                            androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Text("Only the first name is shown. Please ask the customer before you share their words.", color = Color(0xFF8C86A0), fontSize = 12.sp, lineHeight = 16.sp,
                    modifier = Modifier.padding(top = 12.dp))
            }
        }
        DkFooter {
            WhiteButton("✦  Make 3 ads from this", Modifier.weight(1f), enabled = words.trim().length >= 8 && !Flow.checking) {
                val name = who.trim().split(" ").firstOrNull().orEmpty()
                Flow.want = "A customer review ad (5 stars). Use the customer's own words as the big quote, shortened if needed, and keep its meaning: " +
                    "\"${words.trim()}\"" + (if (name.isNotBlank()) " — $name" else "") + ". Show the stars and a way to order or visit."
                Flow.fmt = "post"; Flow.fmtPicked = true; Flow.mine.clear()
                Flow.begin(ctx)
            }
        }
    }
}

// ---------------- One ad, every size ----------------

private data class Size(val fmt: Fmt, val label: String)
private val ALL_SIZES = listOf(Size(Fmt.STORY, "WhatsApp Status"), Size(Fmt.VIDEO, "Instagram Reel"), Size(Fmt.POST, "Instagram post"), Size(Fmt.SQUARE, "Facebook"))

@Composable
fun SizesScreen(id: String) {
    val ad = Store.ad(id) ?: return
    val ctx = LocalContext.current
    val picked = remember { mutableStateListOf<Int>().apply { addAll(ALL_SIZES.indices) } }
    var busy by remember { mutableStateOf(false) }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() })
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 118.dp)) {
                GlowTitle("One ad, ", "every size", "", TextStyle(fontFamily = Jakarta, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp))
                Text("Same words and pictures, ready for each app. Tap to pick.", color = V.Muted, fontSize = 13.5.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
                ALL_SIZES.chunked(2).forEachIndexed { r, row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
                        row.forEachIndexed { c, z ->
                            val i = r * 2 + c
                            val on = i in picked
                            Column(Modifier.weight(1f).press { if (on) picked.remove(i) else picked.add(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth(if (z.fmt.h > z.fmt.w * 1.4f) 0.72f else 0.95f).clip(RoundedCornerShape(14.dp))
                                    .border(if (on) 2.dp else 1.dp, if (on) Color.White else Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))) {
                                    AdPreview(sized(ad, z.fmt), Modifier.fillMaxWidth(), scale = 0.18f, corner = 14.dp, showKind = false)
                                }
                                Row(Modifier.padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                    TickCircle(on); Spacer(Modifier.width(6.dp))
                                    Text(z.label, color = Color(0xFFCFCADB), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0x147CF5B0)).border(1.dp, Color(0x407CF5B0), RoundedCornerShape(16.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("✓", color = Color(0xFF7CF5B0), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(10.dp))
                    Text(if (ad.isVideo) "Made on your phone, no extra AI. Status and Reel are the video; post and Facebook are pictures of it."
                        else "All made on your phone. No extra AI used.", color = Color(0xFFD9FBE8), fontSize = 12.5.sp, lineHeight = 17.sp)
                }
            }
        }
        DkFooter {
            WhiteButton(if (busy) "Saving…" else "Save ${picked.size} to gallery", Modifier.weight(1f), enabled = picked.isNotEmpty() && !busy) {
                busy = true
                Ui.askStorage { ok ->
                    if (!ok) { busy = false; Ui.toast("Allow storage to save on this phone."); return@askStorage }
                    Ui.scope.launch {
                        val s = Store.state
                        var video: java.io.File? = null
                        val files = picked.sorted().map { ALL_SIZES[it] }.mapNotNull { z ->
                            if (ad.isVideo && (z.fmt == Fmt.STORY || z.fmt == Fmt.VIDEO)) {
                                if (video == null) video = Ui.videoFor(ctx, ad)
                                video
                            } else withContext(Dispatchers.IO) { runCatching { Media.shareFile(ctx, sized(ad, z.fmt), s) }.getOrNull() }
                        }.distinct()
                        val good = withContext(Dispatchers.IO) { files.count { Media.saveToGallery(ctx, it) } }
                        busy = false
                        Ui.toast(if (good == files.size && good > 0) "Saved $good to your gallery ✓ (Vegasa Ads folder)" else "Saved $good of ${files.size}. Try again for the rest.")
                    }
                }
            }
        }
    }
}

/** The same ad laid out for another size: a picture at that shape (videos become a picture of their first scene). */
private fun sized(ad: Ad, f: Fmt): Ad = when {
    ad.isVideo && f != Fmt.VIDEO && f != Fmt.STORY -> ad.scene(0).copy(fmt = f.key, scenes = "")
    ad.isCarousel -> ad.slide(0).copy(fmt = f.key)
    else -> ad.copy(fmt = f.key)
}
