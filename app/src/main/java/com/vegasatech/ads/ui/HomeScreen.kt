package com.vegasatech.ads.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Catalog
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.render.AdRenderer
import com.vegasatech.ads.work.Reminders
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.res.painterResource
import com.vegasatech.ads.render.Photos

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val s = Store.state
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LightStatusBar()
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            scope.launch {
                delay(800)
                Store.update { it.copy(ideaShift = it.ideaShift + 1) }
                refreshing = false
                Ui.toast("Fresh ideas for you ✨")
            }
        },
        modifier = Modifier.fillMaxSize().background(Color.White),
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
            item { Top() }
            item { Spacer(Modifier.height(22.dp)); Heading(tr("comingUp").replace("🎉 ", ""), "See all") { Ui.go(Route.Festivals) }; Spacer(Modifier.height(10.dp)); FestRail() }
            item { Spacer(Modifier.height(22.dp)); TodayCard() }
            item { Spacer(Modifier.height(22.dp)); Heading("Ideas for you", "More") { Store.update { it.copy(ideaShift = it.ideaShift + 1) } }; Spacer(Modifier.height(10.dp)) }
            val ideas = Catalog.ideasFor(s.brand.cat, s.ideaShift)
            val rows = ideas.chunked(2)
            items(rows.size) { r ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows[r].forEach { idea ->
                        val ad = remember(idea, s.brand.cat) { Catalog.adFrom(idea, "post") }
                        AdPreview(ad, Modifier.weight(1f).press(scaleTo = 0.97f) { Ui.openEditor(ad.copy(id = Ad().id)) }, scale = 0.3f, corner = 16.dp, showKind = false)
                    }
                    if (rows[r].size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = V.Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        if (action != null) Text(action, color = V.Pink, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.press(onClick = onAction).padding(6.dp))
    }
}

@Composable
private fun Top() {
    val s = Store.state
    Column(Modifier.statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("greet"), color = V.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(s.brand.name.ifBlank { "Vegasa Ads" }, color = V.Ink, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(42.dp).clip(CircleShape).background(V.Surface2).border(1.dp, V.Border, CircleShape).press { Ui.sheet = Sheet.Lang }, contentAlignment = Alignment.Center) {
                Text(com.vegasatech.ads.data.LANG_GLYPH[s.lang] ?: "अ", color = V.Ink, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            }
            Spacer(Modifier.width(10.dp))
            Avatar(42) { Ui.tab = 3 }
        }
        Spacer(Modifier.height(16.dp))
        // The main button: AI, clearly
        Box(
            Modifier.fillMaxWidth().height(64.dp)
                .shadow(18.dp, RoundedCornerShape(20.dp), ambientColor = V.Purple, spotColor = V.Pink)
                .clip(RoundedCornerShape(20.dp)).background(V.ctaBrush()).sheen()
                .press { Ui.sheet = Sheet.Type },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(24.dp)); Spacer(Modifier.width(10.dp))
                Text("Make my ad with AI", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SmallAction(Icons.Rounded.Mic, tr("speak"), Modifier.weight(1f)) { Ui.sheet = Sheet.Voice }
            SmallAction(Icons.Rounded.PhotoCamera, tr("snap").shortLabel(), Modifier.weight(1f)) { Ui.sheet = Sheet.Snap }
        }
        Spacer(Modifier.height(14.dp))
        CategoryRow()
    }
}

@Composable
private fun SmallAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.height(52.dp).clip(RoundedCornerShape(16.dp)).background(V.Surface2).border(1.dp, V.Border, RoundedCornerShape(16.dp)).press(onClick = onClick),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = V.Ink, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
        Text(label, color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Keeps button labels to two short words so they never get cut off. */
private fun String.shortLabel(): String = if (length <= 14) this else split(" ").take(2).joinToString(" ")

@Composable
fun Avatar(sizeDp: Int, onClick: () -> Unit) {
    val s = Store.state
    val logo = remember(s.brand.logo) { AdRenderer.photo(s.brand.logo, 200) }
    Box(Modifier.size(sizeDp.dp).clip(CircleShape).background(V.Surface2).border(1.dp, V.Border, CircleShape).press(onClick = onClick), contentAlignment = Alignment.Center) {
        if (logo != null) androidx.compose.foundation.Image(logo.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(s.brand.name.firstOrNull()?.uppercase() ?: "V", color = V.Pink, fontWeight = FontWeight.Black, fontSize = (sizeDp / 2.4).sp)
    }
}

@Composable
private fun TodayCard() {
    val s = Store.state
    val ctx = LocalContext.current
    val idea = Catalog.ideasFor(s.brand.cat, s.ideaShift + (System.currentTimeMillis() / 86_400_000L).toInt()).first()
    val ad = remember(idea, s.brand.cat) { Catalog.adFrom(idea, "post", pal = if (s.theme != null) -1 else null) }
    Row(Modifier.padding(horizontal = 18.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(V.Surface2).border(1.dp, V.Border, RoundedCornerShape(20.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        AdPreview(ad, Modifier.width(104.dp).press { Ui.openEditor(ad.copy(id = Ad().id)) }, scale = 0.25f, corner = 12.dp, showKind = false)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("todayH").replace("☀️ ", ""), color = V.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(idea.title, color = V.Ink, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(idea.sub, style = Type.small)
            Spacer(Modifier.height(10.dp))
            Box(Modifier.clip(RoundedCornerShape(12.dp)).background(V.Ink).press { Ui.openEditor(ad.copy(id = Ad().id)) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                Text(tr("useIt"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            if (!s.daily) {
                Text(tr("remind"), color = V.Pink, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    modifier = Modifier.padding(top = 8.dp).press {
                        Ui.askNotify { ok ->
                            if (ok) {
                                Store.update { it.copy(daily = true) }; Reminders.syncDaily(ctx)
                                Ui.toast("Done. A fresh ad every morning ☀️")
                            } else Ui.toast("Allow notifications to get reminders")
                        }
                    })
            }
        }
    }
}

/** Business types as small round photos. */
@Composable
fun CategoryRow(onPick: (String) -> Unit = {}) {
    val s = Store.state
    val st = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyRow(state = st, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(Catalog.CATS) { i, c ->
            val on = s.brand.cat == c.key
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.press {
                Store.brand { it.copy(cat = c.key) }
                onPick(c.key)
                scope.launch { st.animateScrollToItem(maxOf(0, i - 1)) }
            }) {
                androidx.compose.foundation.Image(painterResource(Photos.resId(c.key, 0)), null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(58.dp).clip(CircleShape).border(if (on) 3.dp else 1.dp, if (on) V.Pink else V.Border, CircleShape))
                Spacer(Modifier.height(5.dp))
                Text(c.name, fontSize = 12.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) V.Pink else V.Ink2)
            }
        }
    }
}

/** Festivals coming up, each with a ready ad (festival photo and greeting design). */
@Composable
private fun FestRail() {
    val fests = remember { Catalog.festsSorted() }
    val s = Store.state
    LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(fests) { (f, d) ->
            val ad = remember(f, s.brand.name, s.lang) { Catalog.festAd(f, d) }
            Column(Modifier.width(150.dp).press(scaleTo = 0.97f) { Ui.openEditor(ad.copy(id = Ad().id)) }) {
                Box {
                    AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.22f, corner = 16.dp, showKind = false)
                    Text(if (d == 0) "Today" else "in $d days", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(8.dp).clip(RoundedCornerShape(6.dp)).background(V.Pink).padding(horizontal = 7.dp, vertical = 3.dp))
                    Box(Modifier.align(Alignment.Center).size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.88f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, "Play", tint = V.Ink, modifier = Modifier.size(26.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(f.name, color = V.Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Video ready · tap to share", color = Color(0xFF1E9E57), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
