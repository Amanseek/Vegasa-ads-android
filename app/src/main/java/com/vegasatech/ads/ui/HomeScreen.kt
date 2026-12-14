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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val s = Store.state
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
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
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
            item { Hero() }
            item { Spacer(Modifier.height(18.dp)); TodayCard() }
            item { Spacer(Modifier.height(24.dp)); SectionTitle(tr("promoting")); Spacer(Modifier.height(10.dp)); CategoryRow() }
            item { Spacer(Modifier.height(24.dp)); SectionTitle(tr("comingUp"), action = tr("seeAll")) { Ui.go(Route.Festivals) }; Spacer(Modifier.height(10.dp)); FestRail() }
            item { Spacer(Modifier.height(24.dp)); SectionTitle(tr("trending"), action = tr("more")) { Store.update { it.copy(ideaShift = it.ideaShift + 1) } }; Spacer(Modifier.height(10.dp)) }
            val ideas = Catalog.ideasFor(s.brand.cat, s.ideaShift)
            val rows = ideas.chunked(2)
            items(rows.size) { r ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows[r].forEach { idea -> FlipCard(Catalog.adFrom(idea, "video"), Modifier.weight(1f)) }
                    if (rows[r].size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Hero() {
    val s = Store.state
    val shine = shineOffset()
    val calm = LocalMotion.current.calm
    val inf = rememberInfiniteTransition(label = "float")
    val bob by inf.animateFloat(-6f, 6f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(V.heroBrush()),
    ) {
        // moving light across the hero
        Box(Modifier.matchParentSize().background(Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent),
            start = androidx.compose.ui.geometry.Offset(shine * 1200f, 0f), end = androidx.compose.ui.geometry.Offset(shine * 1200f + 500f, 900f))))
        Icon3D("video", 104.dp, Modifier.align(Alignment.TopEnd).padding(top = 128.dp, end = 10.dp)
            .graphicsLayer { if (!calm) { translationY = bob * density; rotationZ = 10f + bob / 2 } ; alpha = 0.95f })
        Column(Modifier.statusBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("greet") + if (s.brand.name.isNotBlank()) ", " + s.brand.name.split(" ").first() else "", color = Color.White.copy(alpha = 0.9f), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)).press { Ui.sheet = Sheet.Lang }, contentAlignment = Alignment.Center) {
                    Text(com.vegasatech.ads.data.LANG_GLYPH[s.lang] ?: "अ", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                }
                Spacer(Modifier.width(10.dp))
                Avatar(42) { Ui.tab = 3 }
            }
            Spacer(Modifier.height(16.dp))
            Text(tr("headline"), color = Color.White, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(26.dp)).padding(18.dp),
            ) {
                Column {
                    Text(tr("tag"), color = V.Gold, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(4.dp))
                    Text(tr("heroTitle"), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 25.sp)
                    Text(tr("heroSub"), color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                    Spacer(Modifier.height(14.dp))
                    Box(
                        Modifier.fillMaxWidth().height(56.dp).shadow(12.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp))
                            .background(Color.White).press { Ui.sheet = Sheet.Type },
                        contentAlignment = Alignment.Center,
                    ) { Text(tr("makeMy"), color = V.Pink, fontSize = 18.sp, fontWeight = FontWeight.Black) }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickBtn("mic", tr("speak"), Modifier.weight(1f)) { Ui.sheet = Sheet.Voice }
                        QuickBtn("cam", tr("snap"), Modifier.weight(1f)) { Ui.sheet = Sheet.Snap }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickBtn(icon: String, text: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(50.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.2f)).press(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon3D(icon, 26.dp); Spacer(Modifier.width(6.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Avatar(sizeDp: Int, onClick: () -> Unit) {
    val s = Store.state
    val logo = remember(s.brand.logo) { AdRenderer.photo(s.brand.logo, 200) }
    Box(Modifier.size(sizeDp.dp).clip(CircleShape).background(Color.White).border(2.dp, Color.White, CircleShape).press(onClick = onClick), contentAlignment = Alignment.Center) {
        if (logo != null) androidx.compose.foundation.Image(logo.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text(s.brand.name.firstOrNull()?.uppercase() ?: "V", color = V.Pink, fontWeight = FontWeight.Black, fontSize = (sizeDp / 2.4).sp)
    }
}

@Composable
private fun TodayCard() {
    val s = Store.state
    val ctx = LocalContext.current
    val idea = Catalog.ideasFor(s.brand.cat, s.ideaShift + (System.currentTimeMillis() / 86_400_000L).toInt()).first()
    val ad = Catalog.adFrom(idea, "post", pal = if (s.theme != null) -1 else null)
    Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth().tilt(6f), pad = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AdPreview(ad, Modifier.width(112.dp).press { Ui.openEditor(ad.copy(id = Ad().id)) }, scale = 0.25f, corner = 14.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("todayH"), style = Type.label)
                Spacer(Modifier.height(2.dp))
                Text(idea.title, style = Type.h2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(idea.sub, style = Type.small)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.clip(RoundedCornerShape(12.dp)).background(V.ctaBrush()).press { Ui.openEditor(ad.copy(id = Ad().id)) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                    Text(tr("useIt"), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                }
                if (!s.daily) {
                    Text("🔔 " + tr("remind"), color = V.Pink, fontWeight = FontWeight.Bold, fontSize = 13.sp,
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
}

@Composable
fun CategoryRow(onPick: (String) -> Unit = {}) {
    val s = Store.state
    val st = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LazyRow(state = st, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(Catalog.CATS) { i, c ->
            val on = s.brand.cat == c.key
            val sc by animateFloatAsState(if (on) 1.08f else 1f, spring(dampingRatio = 0.4f, stiffness = 500f), label = "cat")
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.press {
                Store.brand { it.copy(cat = c.key) }
                onPick(c.key)
                scope.launch { st.animateScrollToItem(maxOf(0, i - 1)) }
            }) {
                Box(
                    Modifier.size(76.dp).graphicsLayer { scaleX = sc; scaleY = sc }
                        .shadow(if (on) 14.dp else 4.dp, RoundedCornerShape(24.dp), ambientColor = V.Pink, spotColor = V.Pink)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(c.c1), Color(c.c2))))
                        .border(if (on) 2.5.dp else 0.dp, if (on) V.Pink else Color.Transparent, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon3D(c.key, 50.dp)
                    if (on) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(20.dp).clip(CircleShape).background(V.Pink), contentAlignment = Alignment.Center) {
                        Text("✓", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(c.name, fontSize = 13.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) V.Pink else V.Ink2)
            }
        }
    }
}

/** Festival cards that turn in 3D as they slide (coverflow). */
@Composable
private fun FestRail() {
    val st = rememberLazyListState()
    val calm = LocalMotion.current.calm
    val fests = remember { Catalog.festsSorted() }
    LazyRow(state = st, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(fests) { i, (f, d) ->
            val turn = if (calm) 0f else coverTurn(st, i)
            Box(
                Modifier.size(150.dp, 196.dp)
                    .graphicsLayer {
                        rotationY = turn * 22f; scaleX = 1f - abs(turn) * 0.06f; scaleY = 1f - abs(turn) * 0.06f
                        cameraDistance = 12f * density
                    }
                    .shadow(12.dp, RoundedCornerShape(24.dp), ambientColor = Color(f.c2), spotColor = Color(f.c2))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(f.c1), Color(f.c2))))
                    .tilt()
                    .press { Ui.openEditor(Catalog.festAd(f, d)) }
                    .padding(12.dp),
            ) {
                Text("${f.day} ${f.month}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 8.dp, vertical = 3.dp))
                if (d <= 21) Text(if (d == 0) "TODAY" else "$d days left", color = Color(0xFF4A2C00), fontSize = 11.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.TopEnd).clip(RoundedCornerShape(10.dp)).background(V.Gold).padding(horizontal = 7.dp, vertical = 3.dp))
                Icon3D(f.icon, 70.dp, Modifier.align(Alignment.Center).offset(y = (-6).dp))
                Column(Modifier.align(Alignment.BottomStart)) {
                    Text(f.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Make ad →", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** -1..1: how far an item is from the middle of the row. */
private fun coverTurn(st: LazyListState, index: Int): Float {
    val info = st.layoutInfo
    val item = info.visibleItemsInfo.firstOrNull { it.index == index } ?: return 0f
    val center = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    val mid = item.offset + item.size / 2f
    return ((mid - center) / (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(1)).coerceIn(-1f, 1f) * -1.4f
}

/** Tap to flip: front shows the ad, back shows "Use this ad". */
@Composable
private fun FlipCard(ad: Ad, modifier: Modifier) {
    var flipped by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (flipped) 180f else 0f, spring(dampingRatio = 0.7f, stiffness = 260f), label = "flip")
    Box(
        modifier.graphicsLayer { rotationY = rot; cameraDistance = 14f * density }
            .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = V.Purple, spotColor = V.Purple)
            .clip(RoundedCornerShape(20.dp)).background(Color.White)
            .press { flipped = !flipped },
    ) {
        if (rot <= 90f) {
            AdPreview(ad, Modifier.fillMaxWidth(), scale = 0.3f, corner = 20.dp)
        } else {
            Box(Modifier.matchParentSizeCompat(ad).graphicsLayer { rotationY = 180f }.background(V.heroBrush()).padding(14.dp)) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon3D("video", 54.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(ad.title, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 2)
                    Text(ad.sub, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 2)
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).press { Ui.openEditor(ad.copy(id = Ad().id)) }.padding(horizontal = 14.dp, vertical = 9.dp)) {
                        Text(tr("useIt"), color = V.Pink, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

private fun Modifier.matchParentSizeCompat(ad: Ad): Modifier {
    val f = com.vegasatech.ads.data.Fmt.of(ad.fmt)
    return this.fillMaxWidth().aspectRatio(f.w / f.h.toFloat())
}
