package com.vegasatech.ads.ui

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.PlayArrow

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.Icons
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.work.Reminders
import com.vegasatech.ads.data.Backend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

/** A title on one line (wrapping only if long), its last word in the pink-purple AI colours. */
@Composable
fun OneLineTitle(title: String, size: Int) {
    val words = title.trim().split(" ")
    Text(androidx.compose.ui.text.buildAnnotatedString {
        if (words.size > 1) append(words.dropLast(1).joinToString(" ") + " ")
        pushStyle(androidx.compose.ui.text.SpanStyle(brush = AiBrush)); append(words.last()); pop()
    }, color = V.Ink, fontSize = size.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, lineHeight = (size * 1.12f).sp)
}

/** Clean page header used by My ads, Ideas and Brand: big two-colour title, one grey line under it. */
@Composable
fun PageHero(icon: String, title: String, sub: String, extra: @Composable () -> Unit = {}) {
    LightStatusBar()
    Column(Modifier.fillMaxWidth().background(V.Card).statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp)) {
        val words = title.trim().split(" ")
        OneLineTitle(title, 30)
        Text(sub, color = Color(0xFFB4AFC4), fontSize = 13.5.sp, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        extra()
    }
}

// ---------------- My ads ----------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MyAdsScreen() {
    val s = Store.state
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var filter by remember { mutableIntStateOf(0) }
    var askDelete by remember { mutableStateOf<Ad?>(null) }
    val all = s.ads.sortedByDescending { it.created }
    val list = when (filter) {
        1 -> all.filter { it.isVideo }
        2 -> all.filter { it.fmt == "post" || it.fmt == "square" || it.fmt == "flyer" }
        3 -> all.filter { it.fmt == "carousel" }
        4 -> all.filter { it.fmt == "story" }
        5 -> all.filter { it.status == "scheduled" }
        else -> all
    }
    DkPage {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 130.dp)) {
        item {
            Column(Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
                GlowTitle("Your ", "ads", "", androidx.compose.ui.text.TextStyle(fontFamily = Jakarta, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp))
                Text("${s.ads.size} made · all saved on your phone" + (s.ads.count { it.status == "scheduled" }.takeIf { it > 0 }?.let { " · $it planned" } ?: ""),
                    color = V.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        item { ActedRow() }
        item { TaleRow() }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                val names = listOf("All", "Videos", "Posts", "Carousels", "Status", "Planned")
                items(names.size) { i -> DkChip(names[i], filter == i) { filter = i } }
            }
        }
        if (list.isEmpty()) {
            item { Empty("video", if (s.ads.isEmpty()) tr("emptyT") else "Nothing here yet", tr("emptyS"), tr("emptyB")) { Flow.start() } }
        } else {
            val rows = list.chunked(2)
            items(rows) { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { ad ->
                        Column(Modifier.weight(1f)) {
                            Box(
                                Modifier.shadow(8.dp, RoundedCornerShape(18.dp))
                                    .clip(RoundedCornerShape(18.dp))
                                    .combinedClickable(
                                        onClick = { Ui.go(Route.AdPage(ad.id)) },
                                        onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); askDelete = ad },
                                    ),
                            ) {
                                AdPreview(if (ad.isCarousel) ad.slide(0) else ad, Modifier.fillMaxWidth(), scale = 0.3f, showKind = false)
                                if (ad.isVideo) Box(Modifier.align(Alignment.TopStart).padding(8.dp).size(26.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)), contentAlignment = Alignment.Center) {
                                    androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.PlayArrow, "Video", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                StatusTag(ad, Modifier.align(Alignment.TopEnd).padding(8.dp))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(ad.title, color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (ad.status == "scheduled" && ad.schedAt > 0) "⏰ " + SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH).format(ad.schedAt)
                                else fmtShort(com.vegasatech.ads.data.Fmt.of(ad.fmt)) + " · " + ago(ad.created),
                                color = Color(0xFF9590A8), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            )
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item { Text("Tap an ad to save it to your gallery, post it again or edit it.", style = Type.small, modifier = Modifier.padding(20.dp)) }
        }
    }
    }
    askDelete?.let { ad ->
        AlertDialog(
            onDismissRequest = { askDelete = null },
            title = { Text("Delete “${ad.title}”?") },
            text = { Text("It will be removed from this phone. This can't be undone.") },
            confirmButton = { TextButton({ Reminders.cancelPost(ctx, ad.id); Store.delete(ctx, ad.id); askDelete = null; Ui.toast("Ad deleted") }) { Text("Delete", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton({ askDelete = null }) { Text("Keep it", color = V.Ink2) } },
        )
    }
}

/** "today", "yesterday", "3 days ago", or the date. */
fun ago(t: Long): String {
    val d = ((System.currentTimeMillis() - t) / 86_400_000L).toInt()
    return when { d <= 0 -> "today"; d == 1 -> "yesterday"; d < 7 -> "$d days ago"; d < 14 -> "last week"; else -> SimpleDateFormat("d MMM", Locale.ENGLISH).format(t) }
}

@Composable
private fun GlassStat(n: Int, label: String, modifier: Modifier) {
    var start by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { start = true }
    val shown by animateIntAsState(if (start) n else 0, tween(900), label = "count")
    Column(
        modifier.glass(18.dp).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("$shown", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun StatusTag(ad: Ad, modifier: Modifier) {
    val (txt, col) = when (ad.status) {
        "shared" -> "✓ " + tr("fShared") to V.Green
        "scheduled" -> "⏰ " + tr("fPlanned") to V.Purple
        else -> tr("fDraft") to Color(0xFF9590A8)
    }
    Text(txt, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold,
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(col).padding(horizontal = 7.dp, vertical = 3.dp))
}

// ---------------- Ideas ----------------

@Composable
fun IdeasScreen() {
    val s = Store.state
    val mine: List<Ad> = s.aiIdeas.ifEmpty {
        Catalog.ideasFor(s.brand.cat, s.ideaShift).map { Catalog.adFrom(it, "video", pal = if (s.theme != null) -1 else null) }
    }
    var asking by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
        item { PageHero("bulb", tr("ideasH"), tr("ideasS")) }
        item { Spacer(Modifier.height(18.dp)); SectionTitle(tr("forYou")); Spacer(Modifier.height(10.dp)) }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(mine) { ad ->
                    Column(Modifier.width(170.dp)) {
                        Box(Modifier.shadow(14.dp, RoundedCornerShape(20.dp), ambientColor = V.Pink, spotColor = V.Pink).clip(RoundedCornerShape(20.dp)).tilt()) {
                            AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.3f, corner = 20.dp)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(ad.title, style = Type.h3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(V.ctaBrush()).press { Ui.openEditor(ad.copy(id = Ad().id)) }, contentAlignment = Alignment.Center) {
                            Text(tr("useIt"), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(14.dp))
            SoftButton(if (asking) "✨ The AI is writing…" else "✨ Ask AI for fresh ideas", Modifier.fillMaxWidth().padding(horizontal = 16.dp), icon = "bulb") {
                if (asking) return@SoftButton
                asking = true
                Ui.scope.launch {
                    val st = Store.state
                    val r = withContext(Dispatchers.IO) { runCatching { Backend.ideas(st.brand, st.lang, null, more = st.aiIdeas.isNotEmpty()) } }
                    asking = false
                    r.onSuccess { ideas ->
                        val pal = if (st.theme != null) -1 else null
                        val ads = ideas.mapIndexed { i, x -> Backend.toAd(x, "video", pal ?: (i % Catalog.PAL.size), st.brand.phone).copy(bg = com.vegasatech.ads.render.Photos.builtInIfFits(st.brand.cat, i)) }
                        Store.update { it.copy(aiIdeas = (ads + it.aiIdeas).distinctBy { a -> a.title }.take(12)) }
                        Ui.toast("${ads.size} fresh ideas for you ✨")
                    }.onFailure { Ui.toast(it.message ?: "Couldn't reach the AI. Please try again.") }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)); SectionTitle(tr("handpicked")); Spacer(Modifier.height(4.dp)) }
        Catalog.CATS.filter { it.key != s.brand.cat }.forEach { c ->
            item {
                Row(Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconTile(c.key, 36.dp, listOf(Color(c.c1), Color(c.c2)))
                    Spacer(Modifier.width(8.dp))
                    Text(c.name, style = Type.h3)
                }
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(Catalog.ideasFor(c.key)) { idea ->
                        val ad = Catalog.adFrom(idea, "post")
                        Column(Modifier.width(112.dp).press { Ui.openEditor(ad.copy(id = Ad().id)) }) {
                            AdPreview(ad, Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(14.dp)), scale = 0.2f, corner = 14.dp)
                            Spacer(Modifier.height(4.dp))
                            Text(idea.title, style = Type.small.copy(color = V.Ink2, fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}



/** One saved ad: a big preview, when it was made and where it went, and what you can do with it. */
@Composable
fun AdPageScreen(id: String) {
    val ad = Store.ad(id) ?: run { LaunchedEffect(Unit) { Ui.back() }; return }
    val ctx = LocalContext.current
    var askDelete by remember { mutableStateOf(false) }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop({ Ui.back() })
            Column(Modifier.weight(1f).verticalScroll(androidx.compose.foundation.rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 118.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(132.dp).glowEdge(radius = 20.dp, width = 1.6.dp).clip(RoundedCornerShape(20.dp)).press {
                        if (ad.isVideo) Ui.openReady(ad.id) else Ui.openEditor(ad)
                    }) {
                        AdPreview(if (ad.isCarousel) ad.slide(0) else ad, Modifier.fillMaxWidth(), scale = 0.22f, corner = 20.dp, showKind = ad.isVideo)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ad.title.ifBlank { "Your ad" }, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 23.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(fmtShort(com.vegasatech.ads.data.Fmt.of(ad.fmt)) + "\nMade " + SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH).format(ad.created),
                            color = V.Muted, fontSize = 12.5.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
                        if (ad.status == "shared") Text("● Posted", color = Color(0xFF7CF5B0), fontSize = 11.5.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp).clip(RoundedCornerShape(99.dp)).background(Color(0x1A7CF5B0)).border(1.dp, Color(0x407CF5B0), RoundedCornerShape(99.dp)).padding(horizontal = 9.dp, vertical = 4.dp))
                        if (ad.isVideo) MusicChip(ad, Modifier.padding(top = 10.dp))
                        if (ad.status == "scheduled" && ad.schedAt > 0) Text("⏰ Planned for " + SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH).format(ad.schedAt),
                            color = Fx.Lilac, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PageAction(Icons.Rounded.Download, "Save to phone gallery", "In the “Jingle” album") { Ui.save(ctx, ad) }
                    PageAction(Icons.Rounded.Collections, "Get every size", "Status, Reel, post, Facebook · free") { Ui.go(Route.Sizes(ad.id)) }
                    ChangeCard(ad)
                    PageAction(Icons.Rounded.AutoAwesome, "Make 3 more like this", null) {
                        Flow.want = ad.title + (if (ad.sub.isNotBlank()) ". " + ad.sub else ""); Flow.fmt = ad.fmt; Flow.begin(ctx)
                    }
                    PageAction(Icons.Rounded.Delete, "Delete this ad", null, red = true) { askDelete = true }
                }
            }
        }
        DkFooter {
            CircleButton(Icons.Rounded.Download, "Save to phone") { Ui.save(ctx, ad) }
            WhiteButton("Post it again", Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Send) { Ui.go(Route.Post(ad.id)) }
        }
    }
    if (askDelete) AlertDialog(
        onDismissRequest = { askDelete = false },
        title = { Text("Delete “${ad.title}”?") },
        text = { Text("It will be removed from this phone. This can't be undone.") },
        confirmButton = { TextButton({ Reminders.cancelPost(ctx, ad.id); Store.delete(ctx, ad.id); askDelete = false; Ui.back(); Ui.toast("Ad deleted") }) { Text("Delete", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton({ askDelete = false }) { Text("Keep it", color = V.Ink2) } },
    )
}

@Composable
private fun PageAction(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String?, red: Boolean = false, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.04f)).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
        .press(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        val tint = if (red) Color(0xFFFF9BB0) else when (icon) { Icons.Rounded.Collections -> Color(0xFF4FD1FF); Icons.Rounded.Edit -> Color(0xFFFFD27A); else -> Fx.Lilac }
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (red) Color(0xFFFF9BB0) else Color.White, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            if (sub != null) Text(sub, color = V.Muted, fontSize = 12.sp)
        }
    }
}
