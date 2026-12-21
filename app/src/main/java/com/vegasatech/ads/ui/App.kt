package com.vegasatech.ads.ui

import androidx.compose.animation.core.RepeatMode

import androidx.compose.material.icons.rounded.AutoAwesome

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import kotlinx.coroutines.delay

@Composable
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
fun Root() {
    val s = Store.state
    // Button names can be read by the phone's test tool (used by our customer test on a virtual phone)
    Box(Modifier.fillMaxSize().background(V.Bg).semantics { testTagsAsResourceId = true }) {
        if (!s.onboarded) {
            Onboarding()
            val r = Ui.route
            AnimatedVisibility(r is Route.Privacy || r is Route.Terms, enter = slideInHorizontally { it } + fadeIn(), exit = slideOutHorizontally { it } + fadeOut()) {
                var last by remember { androidx.compose.runtime.mutableStateOf(true) }
                if (r is Route.Privacy) last = true else if (r is Route.Terms) last = false
                LegalScreen(privacy = last)
            }
        } else {
            val route = Ui.route
            // Keep showing the last page while it slides away.
            var lastRoute by remember { androidx.compose.runtime.mutableStateOf<Route?>(null) }
            if (route != null) lastRoute = route
            Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = Ui.tab,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (slideInHorizontally(tween(320)) { it / 6 * dir } + fadeIn(tween(260))) togetherWith
                            (slideOutHorizontally(tween(260)) { -it / 8 * dir } + fadeOut(tween(200)))
                    },
                    label = "tabs",
                ) { t ->
                    when (t) {
                        0 -> HomeScreen()
                        1 -> MyAdsScreen()
                        2 -> IdeasScreen()
                        else -> BusinessScreen(asTab = true)
                    }
                }
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(130.dp)
                    .background(Brush.verticalGradient(listOf(V.Bg.copy(alpha = 0f), V.Bg.copy(alpha = 0.92f), V.Bg))))
                BottomBar(Modifier.align(Alignment.BottomCenter))
            }
            AnimatedVisibility(
                visible = route != null,
                enter = slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 380f)) { it } + fadeIn(),
                exit = slideOutHorizontally(tween(260)) { it } + fadeOut(),
            ) {
                AnimatedContent(targetState = route ?: lastRoute, label = "route") { r ->
                    Box(Modifier.fillMaxSize().background(V.Bg)) {
                        when (r) {
                            is Route.Editor -> EditorScreen(r.id)
                            Route.Help -> HelpScreen()
                            Route.Support -> SupportScreen()
                            Route.About -> AboutScreen()
                            Route.Plans -> PlansScreen()
                            Route.Festivals -> FestivalsScreen()
                            Route.Privacy -> LegalScreen(privacy = true)
                            Route.Terms -> LegalScreen(privacy = false)
                            is Route.Make -> MakeScreen(r.text, r.forAd)
                            is Route.Ready -> ReadyScreen(r.id)
                            is Route.AdPage -> AdPageScreen(r.id)
                            Route.BrandKit -> BrandKitScreen()
                            Route.Reviews -> ReviewsScreen()
                            is Route.Sizes -> SizesScreen(r.id)
                            is Route.Post -> PostScreen(r.id)
                            Route.Create -> CreateScreen()
                            Route.Pick -> PickScreen()
                            Route.Ask -> AskScreen()
                            Route.Choose -> { val c = LocalContext.current; ChooseScreen(Flow.homeText.trim(), onBack = { Ui.back() }) { if (!Flow.busy) Flow.want = Flow.homeText.trim().ifBlank { "An ad using my own photos and videos" }; Flow.begin(c) } }
                            Route.Learn -> LearnScreen()
                            is Route.Music -> MusicScreen(r.id)
                            is Route.Making -> MakingScreen(r.id)
                            Route.Business -> BusinessScreen()
                            Route.EditBusiness -> BrandScreen()
                            is Route.TaleScript -> TaleScriptScreen(r.id)
                            is Route.TaleMaking -> TaleMakingScreen(r.id)
                            is Route.TaleReady -> TaleReadyScreen(r.id)
                            Route.ActedPick -> ActedPickScreen()
                            is Route.ActedMaking -> ActedMakingScreen(r.id)
                            null -> {}
                        }
                    }
                }
            }
        }
        Sheets()
        MakingOverlay()
        ReadingOverlay()
        StoryViewer()
        RevealOverlay()
        ExportOverlay()
        Confetti(Ui.confetti)
        ToastHost(Modifier.align(Alignment.TopCenter))
    }
}

private data class TabItem(val icon: ImageVector, val key: String)

@Composable
private fun BottomBar(modifier: Modifier) {
    // A small floating dark bar: Home, the glowing AI button, My ads
    Box(modifier.navigationBarsPadding().padding(bottom = 14.dp)) {
        Row(
            Modifier.height(66.dp).shadow(24.dp, RoundedCornerShape(33.dp), ambientColor = V.Purple, spotColor = V.Purple)
                .clip(RoundedCornerShape(33.dp)).background(Color(0xE6141019)).border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(33.dp)).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Home makes the ads now, so the bar is just the three places: Home, your ads, your business
            BarItem(Icons.Rounded.Home, "Home", Ui.tab == 0) { Ui.tab = 0 }
            BarItem(Icons.Rounded.Collections, "My ads", Ui.tab == 1) { Ui.tab = 1 }
            BarItem(Icons.Rounded.Storefront, "Business", Ui.tab == 3) { Ui.tab = 3 }
        }
    }
}

@Composable
private fun BarItem(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Column(Modifier.width(74.dp).press(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = if (on) Color.White else Color.White.copy(alpha = 0.45f), modifier = Modifier.size(23.dp))
        Text(label, fontSize = 11.sp, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.Medium, color = if (on) Color.White else Color.White.copy(alpha = 0.45f), maxLines = 1)
    }
}

@Composable
private fun MakingOverlay() {
    val steps = Ui.makingSteps
    AnimatedVisibility(steps.isNotEmpty(), enter = fadeIn(tween(200)), exit = fadeOut(tween(300))) {
        Box(
            Modifier.fillMaxSize().background(Color(0xF0120E24)).clickable(remember { MutableInteractionSource() }, null) {},
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val photo = Ui.makingPhoto
                if (photo != null) ScanPhoto(photo) else Orb()
                Spacer(Modifier.height(28.dp))
                AnimatedContent(steps.getOrNull(Ui.makingIndex) ?: "", transitionSpec = {
                    (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                }, label = "step") { t ->
                    Text(t, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 32.dp))
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    steps.indices.forEach { i ->
                        val w by animateDpAsState(if (i == Ui.makingIndex) 22.dp else 8.dp, label = "dot")
                        Box(Modifier.size(w, 8.dp).clip(CircleShape).background(if (i <= Ui.makingIndex) V.Pink else Color.White.copy(alpha = 0.25f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun Orb() {
    val calm = LocalMotion.current.calm
    val inf = rememberInfiniteTransition(label = "orb")
    val r by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "r")
    val p by inf.animateFloat(0.92f, 1.08f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "p")
    Box(
        Modifier.size(130.dp).graphicsLayer { if (!calm) { rotationZ = r; scaleX = p; scaleY = p } }
            .shadow(40.dp, CircleShape, ambientColor = V.Pink, spotColor = V.Pink)
            .clip(CircleShape)
            .background(Brush.sweepGradient(listOf(V.Pink, V.Purple, Color(0xFF38BDF8), V.Gold, V.Pink))),
        contentAlignment = Alignment.Center,
    ) { Box(Modifier.size(96.dp).clip(CircleShape).background(Color(0xFF120E24)), contentAlignment = Alignment.Center) { Icon3D("any", 52.dp) } }
}

@Composable
private fun ScanPhoto(path: String) {
    val bmp = remember(path) { com.vegasatech.ads.render.AdRenderer.photo(path, 800) }
    val inf = rememberInfiniteTransition(label = "scan")
    val y by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "y")
    var h by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    Box(Modifier.widthIn(max = 260.dp).clip(RoundedCornerShape(18.dp)).onSizeChanged { h = it.height }) {
        if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth())
        else Box(Modifier.size(220.dp).background(Color.White.copy(alpha = 0.1f)))
        Box(Modifier.fillMaxWidth().height(4.dp).offset(y = with(density) { (h * y).toDp() }).background(Brush.horizontalGradient(listOf(Color.Transparent, V.Pink, Color.Transparent))))
    }
}

@Composable
private fun RevealOverlay() {
    val id = Ui.revealId
    val ad = id?.let { Store.ad(it) }
    val ctx = LocalContext.current
    AnimatedVisibility(ad != null, enter = fadeIn(tween(250)), exit = fadeOut(tween(220))) {
        val a = ad ?: return@AnimatedVisibility
        Box(
            Modifier.fillMaxSize().background(Color(0xE6120E24)).clickable(remember { MutableInteractionSource() }, null) { Ui.revealId = null },
            contentAlignment = Alignment.Center,
        ) {
            Column(Modifier.padding(24.dp).statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(tr("ready"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text(tr("readyS"), color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                Spacer(Modifier.height(18.dp))
                val rise = remember { androidx.compose.animation.core.Animatable(0f) }
                androidx.compose.runtime.LaunchedEffect(a.id) { rise.snapTo(0f); rise.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 160f)) }
                AdPreview(
                    a,
                    Modifier.fillMaxWidth(0.72f).heightCap()
                        .graphicsLayer {
                            val v = rise.value
                            rotationX = (1 - v) * 55f; scaleX = 0.7f + 0.3f * v; scaleY = 0.7f + 0.3f * v
                            translationY = (1 - v) * 220f; cameraDistance = 16f * density
                        }
                        .shadow(30.dp, RoundedCornerShape(22.dp), ambientColor = V.Pink, spotColor = V.Pink)
                        .tilt(),
                    scale = 0.5f, corner = 22.dp,
                )
                Spacer(Modifier.height(22.dp))
                GradientButton(tr("shareWa"), Modifier.fillMaxWidth(0.85f), brush = Brush.horizontalGradient(listOf(Color(0xFF25D366), Color(0xFF128C7E))), icon = "send") {
                    Ui.revealId = null; Ui.share(ctx, a, whatsApp = true)
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(0.85f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SoftButton(tr("edit"), Modifier.weight(1f), icon = "memo") { Ui.openEditor(a) }
                    SoftButton(tr("done"), Modifier.weight(1f), icon = "check") { Ui.revealId = null }
                }
            }
        }
    }
}

/** Keeps tall ads from pushing the buttons off small screens. */
private fun Modifier.heightCap(): Modifier = this.then(Modifier.widthIn(max = 300.dp))

@Composable
private fun ExportOverlay() {
    val p = Ui.exporting
    // The "Making your video" page shows its own progress
    AnimatedVisibility(p != null && Ui.route !is Route.Making, enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0xCC120E24)).clickable(remember { MutableInteractionSource() }, null) {}, contentAlignment = Alignment.Center) {
            Card(Modifier.fillMaxWidth(0.8f)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon3D("video", 56.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(Ui.exportMsg.ifBlank { "Making your video…" }, style = Type.h3)
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { p ?: 0f }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), color = V.Pink, trackColor = V.Line)
                    Spacer(Modifier.height(6.dp))
                    Text("${((p ?: 0f) * 100).toInt()}%", style = Type.small)
                }
            }
        }
    }
}

@Composable
private fun ToastHost(modifier: Modifier) {
    val msg = Ui.toast
    AnimatedVisibility(msg != null, modifier.statusBarsPadding().padding(top = 12.dp),
        enter = slideInVertically(spring(dampingRatio = 0.6f)) { -it * 2 } + fadeIn(),
        exit = slideOutVertically { -it * 2 } + fadeOut()) {
        var last by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
        if (msg != null) last = msg
        Box(
            Modifier.padding(horizontal = 24.dp).shadow(16.dp, RoundedCornerShape(18.dp)).clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF26222F)).border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp)).padding(horizontal = 18.dp, vertical = 12.dp),
        ) { Text(last, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center) }
    }
}

/** Small helper so screens can wait a frame before animating in. */
suspend fun settle() = delay(16)
