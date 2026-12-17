package com.vegasatech.ads.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The first-time answer box, with the effects of the original setup brought back:
 *  - speak and the words appear live as you talk (no pop-up), with rings pulsing around the mic to your voice
 *  - the useful words light up inside the text (the thing, price, offer, day, place, shop name)
 *  - each one flies out of the text into an "AI is picking up" row as a chip, with a pop sound and a little buzz
 * All of it is worked out on the phone, so it costs no AI. Moving values are only read while drawing, so it stays smooth.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveBox(value: String, onChange: (String) -> Unit, hint: String, focus: FocusRequester, lines: Int = 1, number: Boolean = false,
            chips: Boolean = lines > 1, onError: (String) -> Unit = {}) {
    val ctx = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    var base by remember { mutableStateOf("") }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var fieldPos by remember { mutableStateOf(Offset.Zero) }
    var boxPos by remember { mutableStateOf(Offset.Zero) }
    val slots = remember { mutableStateMapOf<String, Offset>() }
    class Fly(val label: String, val from: Offset, val p: Animatable<Float, AnimationVector1D>)
    val flying = remember { mutableStateListOf<Fly>() }
    val shown = remember { mutableStateListOf<String>() }
    val landed = remember { mutableStateListOf<String>() }
    val removed = remember { mutableStateListOf<String>() }
    val listening = LiveListener.listening

    DisposableEffect(Unit) { onDispose { LiveListener.stop() } }

    val hits = remember(value) { if (chips) Words.find(value) else emptyList() }
    LaunchedEffect(hits) {
        hits.forEach { h ->
            if (h.label in shown || h.label in removed) return@forEach
            shown.add(h.label)
            val bx = layout?.takeIf { h.start < it.layoutInput.text.length }?.getBoundingBox(h.start)
            val from = if (bx != null) fieldPos + Offset(bx.left, bx.top) else fieldPos
            val fly = Fly(h.label, from, Animatable(0f))
            flying.add(fly)
            launch {
                var waited = 0
                while (slots[h.label] == null && waited < 30) { delay(16); waited++ }
                fly.p.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
                flying.remove(fly); landed.add(h.label)
                Sfx.pop(landed.size); view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            delay(110)
        }
    }

    fun mic() {
        if (LiveListener.listening) { LiveListener.stop(); return }
        Ui.askMic { ok ->
            if (!ok) { onError("Please allow the microphone to speak, or type instead."); return@askMic }
            base = value.trim()
            LiveListener.start(ctx, onWords = { words, _ -> onChange(((if (base.isEmpty()) "" else "$base ") + words).take(400)) }, onFail = onError)
        }
    }

    val pulse = rememberInfiniteTransition(label = "mic")
    val ph by pulse.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart), label = "ph")

    Box(Modifier.fillMaxWidth().onGloballyPositioned { boxPos = it.positionInRoot() }) {
        Column {
            Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().heightIn(min = if (lines > 1) 120.dp else 58.dp)
                .shadow(if (listening) 18.dp else 0.dp, RoundedCornerShape(19.dp), ambientColor = V.Purple, spotColor = V.Pink)
                .clip(RoundedCornerShape(19.dp)).background(Color.White.copy(alpha = 0.06f))
                .border(if (listening) 1.5.dp else 1.dp, if (listening) V.Pink else V.Purple.copy(alpha = 0.45f), RoundedCornerShape(19.dp))
                .padding(start = 16.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = if (lines > 1) Alignment.Top else Alignment.CenterVertically) {
                Box(Modifier.weight(1f).padding(top = if (lines > 1) 9.dp else 0.dp)) {
                    if (value.isEmpty()) Text(if (listening) "Listening… speak now" else hint, color = Color.White.copy(alpha = 0.35f), fontSize = 16.sp)
                    BasicTextField(value, onChange, singleLine = lines == 1, minLines = lines, readOnly = listening, cursorBrush = SolidColor(V.Pink),
                        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Phone) else KeyboardOptions.Default,
                        visualTransformation = Highlight(hits), onTextLayout = { layout = it },
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 23.sp, fontFamily = Jakarta),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus).onGloballyPositioned { fieldPos = it.positionInRoot() })
                }
                // The mic: rings pulse to your voice while listening
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    if (listening) repeat(2) { i ->
                        Box(Modifier.size(44.dp).graphicsLayer {
                            val p = (ph + i / 2f) % 1f
                            val sc = 1f + p * (0.55f + 0.5f * LiveListener.level)
                            scaleX = sc; scaleY = sc; alpha = (1f - p) * 0.6f
                        }.border(2.dp, if (i == 0) V.Pink else V.Purple, RoundedCornerShape(15.dp)))
                    }
                    Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(AiBrush).press(scaleTo = 0.88f) { mic() }, contentAlignment = Alignment.Center) {
                        if (listening) Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(0.5f, 1f, 0.7f, 0.9f).forEachIndexed { i, f ->
                                Box(Modifier.width(3.dp).height(20.dp).graphicsLayer {
                                    val wob = 0.45f + 0.55f * sin(ph * 6.283f * 2 + i * 1.3f)
                                    scaleY = (0.3f + f * (0.3f + LiveListener.level) * wob).coerceIn(0.2f, 1f)
                                }.clip(RoundedCornerShape(2.dp)).background(Color.White))
                            }
                        } else Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
            if (listening) Text("● Listening… tap the mic to stop", color = V.Pink, fontSize = 12.5.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 22.dp, top = 8.dp))
            if (chips && shown.isNotEmpty()) {
                Row(Modifier.padding(start = 22.dp, top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(V.Pink))
                    Spacer(Modifier.width(6.dp))
                    Text("✦ AI IS PICKING UP", color = V.Lilac, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.6.sp)
                }
                FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shown.forEach { c ->
                        val on = c in landed
                        val sc = remember(c) { Animatable(0.6f) }
                        LaunchedEffect(on) { if (on) sc.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) }
                        Chip(c, ai = false, Modifier.graphicsLayer { alpha = if (on) 1f else 0f; scaleX = sc.value; scaleY = sc.value }
                            .onGloballyPositioned { slots[c] = it.positionInRoot() }) { shown.remove(c); landed.remove(c); removed.add(c) }
                    }
                }
            }
        }
        // Words flying from the text into the row, in a little arc
        flying.forEach { f ->
            val to = slots[f.label] ?: return@forEach
            Chip(f.label, ai = false, Modifier.offset {
                val p = f.p.value
                val x = f.from.x + (to.x - f.from.x) * p - boxPos.x
                val y = f.from.y + (to.y - f.from.y) * p - boxPos.y - sin(p * PI).toFloat() * with(density) { 44.dp.toPx() }
                IntOffset(x.roundToInt(), y.roundToInt())
            }.graphicsLayer { val s = 0.85f + 0.25f * sin(f.p.value * PI).toFloat(); scaleX = s; scaleY = s }
                .shadow(10.dp, RoundedCornerShape(20.dp), ambientColor = V.Purple, spotColor = V.Purple), onRemove = null)
        }
    }
}
