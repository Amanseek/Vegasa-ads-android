package com.vegasatech.ads.ui

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.R
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.automirrored.rounded.Send
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.AdRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

private val ICONS = mapOf(
    "shop" to R.drawable.ic3d_shop, "food" to R.drawable.ic3d_food, "hotel" to R.drawable.ic3d_hotel,
    "salon" to R.drawable.ic3d_salon, "classes" to R.drawable.ic3d_classes, "clinic" to R.drawable.ic3d_clinic,
    "event" to R.drawable.ic3d_event, "any" to R.drawable.ic3d_any, "xmas" to R.drawable.ic3d_xmas,
    "newyear" to R.drawable.ic3d_newyear, "lohri" to R.drawable.ic3d_lohri, "india" to R.drawable.ic3d_india,
    "valentine" to R.drawable.ic3d_valentine, "women" to R.drawable.ic3d_women, "mic" to R.drawable.ic3d_mic,
    "cam" to R.drawable.ic3d_cam, "video" to R.drawable.ic3d_video, "post" to R.drawable.ic3d_post,
    "story" to R.drawable.ic3d_story, "flyer" to R.drawable.ic3d_flyer, "sun" to R.drawable.ic3d_sun,
    "chart" to R.drawable.ic3d_chart, "tap" to R.drawable.ic3d_tap, "phonetap" to R.drawable.ic3d_phonetap,
    "cal" to R.drawable.ic3d_cal, "bulb" to R.drawable.ic3d_bulb, "palette" to R.drawable.ic3d_palette,
    "store" to R.drawable.ic3d_store, "globe" to R.drawable.ic3d_globe, "crown" to R.drawable.ic3d_crown,
    "bell" to R.drawable.ic3d_bell, "gem" to R.drawable.ic3d_gem, "rocket" to R.drawable.ic3d_rocket,
    "sprout" to R.drawable.ic3d_sprout, "phone" to R.drawable.ic3d_phone, "pin" to R.drawable.ic3d_pin,
    "tag" to R.drawable.ic3d_tag, "up" to R.drawable.ic3d_up, "memo" to R.drawable.ic3d_memo,
    "target" to R.drawable.ic3d_target, "date" to R.drawable.ic3d_date, "check" to R.drawable.ic3d_check,
    "send" to R.drawable.ic3d_send, "trophy" to R.drawable.ic3d_trophy,
)

/** A clean line icon for each key (these used to be cartoon 3D pictures). */
fun lineIcon(key: String): androidx.compose.ui.graphics.vector.ImageVector = with(androidx.compose.material.icons.Icons.Rounded) {
    when (key) {
        "shop", "store" -> Storefront; "food" -> Restaurant; "hotel" -> Hotel; "salon" -> ContentCut; "classes" -> School
        "clinic" -> LocalHospital; "event", "newyear" -> Celebration; "xmas" -> Park; "lohri" -> LocalFireDepartment; "india" -> Flag
        "valentine" -> FavoriteBorder; "women" -> Face; "mic" -> Mic; "cam" -> PhotoCamera; "video" -> Videocam; "post" -> Photo
        "story" -> StayCurrentPortrait; "flyer" -> Print; "sun" -> WbSunny; "chart" -> BarChart; "tap" -> TouchApp; "phonetap" -> PhoneAndroid
        "cal", "date" -> CalendarMonth; "bulb" -> TipsAndUpdates; "palette" -> Palette; "globe" -> Language; "crown" -> WorkspacePremium
        "bell" -> NotificationsNone; "gem" -> Diamond; "rocket" -> RocketLaunch; "sprout" -> Spa; "phone" -> Call; "pin" -> Place
        "tag" -> Sell; "up" -> TrendingUp; "memo" -> EditNote; "target" -> TrackChanges; "check" -> CheckCircleOutline
        "send" -> androidx.compose.material.icons.Icons.AutoMirrored.Rounded.Send; "trophy" -> EmojiEvents; else -> AutoAwesome
    }
}

private val TINTS = listOf(Color(0xFFFDEEF5) to Color(0xFFD6246E), Color(0xFFF3EFFF) to Color(0xFF6A4CF0), Color(0xFFEEF3FF) to Color(0xFF3A6EE8),
    Color(0xFFE7F9EE) to Color(0xFF1E9E57), Color(0xFFFFF4E5) to Color(0xFFD97A00))

/** Glossy 3D icons (3dicons by Vijay Verma, CC0, the pink-purple "gradient" style) for the keys we have them for. */
fun icon3d(key: String): Int? = when (key) {
    "video" -> R.drawable.i3d_video_camera; "cam", "insta" -> R.drawable.i3d_camera; "post", "palette", "logo" -> R.drawable.i3d_picture
    "story", "phone", "phonetap" -> R.drawable.i3d_mobile; "mic" -> R.drawable.i3d_mic; "bulb" -> R.drawable.i3d_bulb
    "gem", "crown" -> R.drawable.i3d_crown; "rocket", "up" -> R.drawable.i3d_rocket; "bell" -> R.drawable.i3d_notify_heart
    "cal", "date", "sun" -> R.drawable.i3d_calender; "pin" -> R.drawable.i3d_map_pin; "tag", "sell" -> R.drawable.i3d_gift
    "trophy" -> R.drawable.i3d_trophy; "check" -> R.drawable.i3d_tick; "send", "chat" -> R.drawable.i3d_chat
    "megaphone" -> R.drawable.i3d_megaphone; "money" -> R.drawable.i3d_money_bag; "gift" -> R.drawable.i3d_gift; "fire", "lohri" -> R.drawable.i3d_fire
    "star", "target" -> R.drawable.i3d_star; "heart", "valentine" -> R.drawable.i3d_heart; "magic", "any" -> R.drawable.i3d_magic_trick
    "medal" -> R.drawable.i3d_medal; "sprout" -> R.drawable.i3d_star
    else -> null
}

/** A glossy 3D icon if we have one for [key], else a line icon in a soft coloured rounded square. */
@Composable
fun Icon3D(key: String, size: Dp, modifier: Modifier = Modifier) {
    icon3d(key)?.let { Image(painterResource(it), null, modifier.size(size)); return }
    val (bg, fg) = TINTS[Math.floorMod(key.hashCode(), TINTS.size)]
    Box(modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(bg), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(lineIcon(key), null, tint = fg, modifier = Modifier.size(size * 0.54f))
    }
}

/** Springy press: shrinks on touch, bounces back, light haptic tick. */
fun Modifier.press(enabled: Boolean = true, scaleTo: Float = 0.95f, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val calm = LocalMotion.current.calm
    val s by animateFloatAsState(if (pressed && !calm) scaleTo else 1f, spring(dampingRatio = 0.45f, stiffness = 600f), label = "press")
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(src, indication = null, enabled = enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** 3D tilt: the card leans toward your finger with a soft glare, then springs back. */
fun Modifier.tilt(max: Float = 10f): Modifier = composed {
    val m = LocalMotion.current
    if (m.calm) return@composed this
    val lim = if (m.lite) max / 2 else max
    var size by remember { mutableStateOf(IntSize.Zero) }
    var tx by remember { mutableStateOf(0f) }
    var ty by remember { mutableStateOf(0f) }
    var glare by remember { mutableStateOf<Offset?>(null) }
    val rx by animateFloatAsState(tx, spring(dampingRatio = 0.5f, stiffness = 320f), label = "rx")
    val ry by animateFloatAsState(ty, spring(dampingRatio = 0.5f, stiffness = 320f), label = "ry")
    this
        .onSizeChanged { size = it }
        .pointerInput(lim) {
            awaitEachGesture {
                fun set(p: Offset) {
                    if (size.width == 0 || size.height == 0) return
                    val x = (p.x / size.width).coerceIn(0f, 1f)
                    val y = (p.y / size.height).coerceIn(0f, 1f)
                    glare = Offset(x, y); tx = (0.5f - y) * lim * 2; ty = (x - 0.5f) * lim * 2
                }
                val down = awaitFirstDown(requireUnconsumed = false)
                set(down.position)
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull() ?: break
                    if (!ch.pressed) break
                    set(ch.position)
                }
                glare = null; tx = 0f; ty = 0f
            }
        }
        .graphicsLayer {
            rotationX = rx; rotationY = ry
            cameraDistance = 14f * density
            compositingStrategy = CompositingStrategy.Offscreen
        }
        .drawWithContent {
            drawContent()
            val g = glare
            if (g != null) drawRect(
                Brush.radialGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(g.x * size.width, g.y * size.height), radius = this.size.maxDimension * 0.6f),
                blendMode = BlendMode.SrcAtop,
            )
        }
}

/** Big gradient call-to-action button. */
@Composable
fun GradientButton(text: String, modifier: Modifier = Modifier, brush: Brush = V.ctaBrush(), height: Dp = 56.dp, icon: String? = null, onClick: () -> Unit) {
    Box(
        modifier
            .height(height)
            .shadow(14.dp, RoundedCornerShape(18.dp), ambientColor = V.Pink, spotColor = V.Pink)
            .clip(RoundedCornerShape(18.dp))
            .background(brush)
            .press(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { androidx.compose.material3.Icon(lineIcon(icon), null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Jakarta)
        }
    }
}

/** Soft white button. */
@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: String? = null, color: Color = V.Ink, onClick: () -> Unit) {
    Box(
        modifier
            .height(50.dp)
            .shadow(6.dp, RoundedCornerShape(16.dp), ambientColor = V.Purple.copy(alpha = 0.3f), spotColor = V.Purple.copy(alpha = 0.3f))
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .press(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { androidx.compose.material3.Icon(lineIcon(icon), null, tint = color, modifier = Modifier.size(19.dp)); Spacer(Modifier.width(6.dp)) }
            Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A live preview of an ad, drawn off the main thread. Video ads get a play button in the middle. */
@Composable
fun AdPreview(ad: Ad, modifier: Modifier = Modifier, scale: Float = 0.4f, corner: Dp = 18.dp, showKind: Boolean = true) {
    val s = Store.state
    val f = Fmt.of(ad.fmt)
    val bmp by produceState<Bitmap?>(null, ad, s.brand, s.plan, s.theme, scale) {
        value = withContext(Dispatchers.Default) { runCatching { AdRenderer.render(ad, s, scale) }.getOrNull() }
    }
    Box(modifier.aspectRatio(f.w / f.h.toFloat()).clip(RoundedCornerShape(corner)).background(Brush.linearGradient(listOf(V.Pink.copy(alpha = 0.35f), V.Purple.copy(alpha = 0.35f))))) {
        bmp?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (showKind && ad.fmt == "video") {
            Box(
                Modifier.align(androidx.compose.ui.BiasAlignment(0f, -0.22f)).fillMaxWidth(0.2f).aspectRatio(1f)
                    .clip(CircleShape).background(Color.Black.copy(alpha = 0.28f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.PlayArrow, "Video", tint = Color.White, modifier = Modifier.fillMaxSize(0.62f)) }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = Type.h2, modifier = Modifier.weight(1f))
        if (action != null) Text(action, color = V.Pink, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.press(onClick = onAction).padding(6.dp))
    }
}

@Composable
fun Pill(text: String, on: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (on) V.Ink else Color(0xFFF6F5F9))
            .press(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) { Text(text, color = if (on) Color.White else Color(0xFF3C3850), fontWeight = FontWeight.Bold, fontSize = 13.sp) }
}

/** Rounded white card. */
@Composable
fun Card(modifier: Modifier = Modifier, pad: Dp = 16.dp, content: @Composable () -> Unit) {
    Box(
        modifier
            .shadow(10.dp, RoundedCornerShape(22.dp), ambientColor = V.Purple.copy(alpha = 0.25f), spotColor = V.Purple.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(22.dp))
            .background(Color.White)
            .padding(pad),
    ) { content() }
}

@Composable
fun ToggleRow(icon: String, title: String, sub: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(title, style = Type.h3); Text(sub, style = Type.small) }
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedTrackColor = V.Pink, checkedThumbColor = Color.White))
    }
}

@Composable
fun IconTile(icon: String, size: Dp = 40.dp, bg: List<Color> = emptyList()) { Icon3D(icon, size) }

@Composable
fun LinkRow(icon: String, title: String, sub: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().press(scaleTo = 0.98f, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.h3)
            if (sub != null) Text(sub, style = Type.small)
        }
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.ChevronRight, null, tint = Color(0xFFC4C0D0), modifier = Modifier.size(18.dp))
    }
}

/** Celebration burst. */
@Composable
fun Confetti(trigger: Int) {
    val m = LocalMotion.current
    if (m.calm || trigger == 0) return
    val count = if (m.lite) 30 else 70
    val bits = remember(trigger) {
        List(count) {
            floatArrayOf(Random.nextFloat(), Random.nextFloat() * 0.3f, 0.6f + Random.nextFloat() * 0.8f, Random.nextFloat() * 360f, (it % 5).toFloat())
        }
    }
    val p = remember(trigger) { Animatable2() }
    LaunchedEffect(trigger) { p.run() }
    val cols = listOf(V.Pink, V.Purple, V.Gold, V.Green, Color(0xFFFF7A59))
    Canvas(Modifier.fillMaxSize()) {
        val t = p.value
        if (t >= 1f) return@Canvas
        bits.forEach { b ->
            val y = (-0.1f + (t * b[2]) * 1.3f - b[1] * 0.2f) * size.height
            val x = b[0] * size.width + kotlin.math.sin((t * 8 + b[3]).toDouble()).toFloat() * 20f
            rotateRect(cols[b[4].toInt()], Offset(x, y), b[3] + t * 720f, 1f - t * 0.6f)
        }
    }
}

private class Animatable2 {
    val anim = androidx.compose.animation.core.Animatable(0f)
    val value get() = anim.value
    suspend fun run() { anim.snapTo(0f); anim.animateTo(1f, tween(2600, easing = LinearEasing)) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.rotateRect(c: Color, at: Offset, deg: Float, alpha: Float) {
    rotate(deg, at) {
        drawRect(c.copy(alpha = alpha.coerceIn(0f, 1f)), topLeft = Offset(at.x - 6f, at.y - 10f), size = androidx.compose.ui.geometry.Size(12f, 20f))
    }
}

/** Slowly turning shine used on heroes and the business card. */
@Composable
fun shineOffset(): Float {
    val calm = LocalMotion.current.calm
    if (calm) return 0.3f
    val inf = rememberInfiniteTransition(label = "shine")
    val v by inf.animateFloat(-0.6f, 1.6f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "shineV")
    return v
}

@Composable
fun Empty(icon: String, title: String, sub: String, button: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon3D(icon, 72.dp)
        Spacer(Modifier.height(16.dp))
        Text(title, style = Type.h2, textAlign = TextAlign.Center)
        Text(sub, style = Type.body, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        GradientButton(button, Modifier.fillMaxWidth(0.8f), onClick = onClick)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 8.dp) = Box(Modifier.size(size).clip(CircleShape).background(color))

/** Dark status-bar icons while this screen is shown (for white screens). */
@Composable
fun LightStatusBar() {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(Unit) {
        val win = (view.context as? android.app.Activity)?.window
        val c = win?.let { androidx.core.view.WindowCompat.getInsetsController(it, view) }
        c?.isAppearanceLightStatusBars = true
        onDispose { c?.isAppearanceLightStatusBars = false }
    }
}
