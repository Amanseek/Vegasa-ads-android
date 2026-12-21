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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.work.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/*
 * The first time someone opens the app, one straight path to their first ad:
 *   Welcome -> What is the ad for? -> 1 to 3 questions (they type or speak; we only show examples) -> What to make
 *   -> the ads are made in front of them -> Pick -> Music -> Making -> Ready -> Post. Home comes after.
 */

/** One question: the words, a few examples (shown, never tapped), and where the answer is kept. */
data class FirstQ(val q: String, val examples: List<String>, val key: String, val number: Boolean = false)

object FirstRun {
    var text by mutableStateOf("")
    var busy by mutableStateOf(false)
    val questions = mutableStateListOf<FirstQ>()
    val answers = mutableStateListOf<String>()
    var extra = ""   // answers to the ad's own question, added to what they asked for

    private val PARTY = Regex("birthday|party|wedding|shaadi|anniversary|fest\\b|college|invite|janamdin|sagai|engagement", RegexOption.IGNORE_CASE)

    /** Reads what they want, understands the business, and works out the 1-3 things still missing. */
    fun read(after: () -> Unit) {
        if (busy || text.isBlank()) return
        busy = true
        Ui.scope.launch {
            val st = Store.state
            val words = text.trim()
            val party = PARTY.containsMatchIn(words)
            if (!Ui.demo) {
                // 1) who they are, from their own words (no Google search here, so it's quick)
                val b = withContext(Dispatchers.IO) { withTimeoutOrNull(20_000) { runCatching { Backend.biz(words, if (party) "party" else "business", st.lang, quick = true) }.getOrNull() } }
                // "Mere juice corner" is how they talk about it, not the shop's name: then we ask for the name
                val realName = b?.name?.trim()?.takeUnless { Regex("^(mer[aei]|my|hamar[aei]|our|apn[aei]|humar[aei])\\b", RegexOption.IGNORE_CASE).containsMatchIn(it) } ?: ""
                if (b != null) Store.brand { o ->
                    o.copy(
                        name = o.name.ifBlank { realName }, type = o.type.ifBlank { b.type }, cat = b.cat.ifBlank { o.cat },
                        city = o.city.ifBlank { b.city }, area = o.area.ifBlank { b.area }, phone = o.phone.ifBlank { b.phone },
                        sells = (o.sellList + b.sells).distinct().joinToString("|"), kind = if (party) "party" else o.kind,
                    )
                }
            }
            // (their idea is for this ad only: it's not kept as the business's own words, or its lines would show up in later ads)
            // 2) the one thing this ad needs (price, offer, date...), as the AI sees it
            val brand = Store.state.brand
            val ask = if (Ui.demo) Backend.Ask("What is the price of the mango shake?", listOf("₹60", "₹50 for students"), "")
                else withContext(Dispatchers.IO) { withTimeoutOrNull(20_000) { Backend.ask(brand, words, Flow.suggest(words), st.lang) } }
            val qs = mutableListOf<FirstQ>()
            if (ask != null) qs.add(FirstQ(ask.q, ask.options, ask.key.ifBlank { "ad" }))
            if (!party) {
                // the AI picked a name from their words: check it once, so a wrong guess never goes on every ad
                if (brand.name.isNotBlank() && st.brand.name.isBlank())
                    qs.add(0, FirstQ("Is “${brand.name}” your shop's name? If not, type the right one.", listOf(brand.name), "name"))
                if (brand.name.isBlank()) qs.add(FirstQ("What is your shop or business called?", listOf("Sharma Juice Corner", "Gupta Cloth House"), "name"))
                if (brand.phone.isBlank()) qs.add(FirstQ("Your WhatsApp number, for orders?", listOf("98765 43210"), "phone", number = true))
                if (brand.landmark.isBlank() && qs.none { it.key == "landmark" })
                    qs.add(FirstQ("Where is your shop? Tell a place people know.", listOf("Near bus stand, Pathankot", "Opposite SBI, Dhangu Road"), "landmark"))
            }
            questions.clear(); questions.addAll(qs.take(3))
            answers.clear(); repeat(questions.size) { answers.add("") }
            extra = ""
            Flow.fmt = Flow.suggest(words)
            busy = false
            after()
        }
    }

    /** Keeps one answer where it belongs: the business card, or the words of this ad. */
    fun keep(i: Int, a: String) {
        val q = questions.getOrNull(i) ?: return
        answers[i] = a
        val v = a.trim(); if (v.isEmpty()) return
        when (q.key) {
            "name" -> Store.brand { it.copy(name = v.take(60)) }
            "phone" -> Store.brand { it.copy(phone = v.filter { c -> c.isDigit() || c == '+' || c == ' ' }.trim().take(16)) }
            "landmark" -> Store.brand { it.copy(landmark = v.take(80)) }
            "hours" -> Store.brand { it.copy(hours = v.take(40)) }
            else -> extra += "\n${q.q} $v"
        }
    }

    /** Last step: finish setup and make the ads in front of them. */
    fun make(ctx: android.content.Context) {
        Store.update { it.copy(onboarded = true) }
        Reminders.syncDaily(ctx)
        Ui.stack.clear()
        Flow.want = text.trim()
        Flow.makeWith(ctx, extra)
    }
}

// ---------------- Page: What do you want an ad for? ----------------

@Composable
fun FirstAsk(onBack: () -> Unit, onNext: () -> Unit) {
    val focus = remember { FocusRequester() }
    var msg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { if (Ui.demoText.isNotEmpty() && FirstRun.text.isEmpty()) FirstRun.text = Ui.demoText; runCatching { focus.requestFocus() } }
    DkPage(Modifier.imePadding()) {
        Column(Modifier.fillMaxSize()) {
            DkTop(onBack, step = 1, steps = 3)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                Spacer(Modifier.height(20.dp))
                DkTitle("What do you want\nan ad for?", "Say it the way you'd tell a friend, in your own language.")
                Spacer(Modifier.height(18.dp))
                LiveBox(FirstRun.text, { FirstRun.text = it.take(400); msg = null }, "Type here, or tap the mic and speak…", focus, lines = 3, onError = { msg = it })
                msg?.let { Text(it, color = V.Pink, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)) }
                Examples(listOf("Mere juice corner ka naya mango shake, ₹60", "Diwali sale at Gupta Cloth House, 20% off", "Riya's 18th birthday party, Saturday 8 pm"))
            }
        }
        DkFooter {
            AiGlowButton(if (FirstRun.busy) "Reading what you want…" else "Next", Modifier.weight(1f), enabled = FirstRun.text.trim().length >= 4 && !FirstRun.busy) {
                LiveListener.stop(); FirstRun.read(onNext)
            }
        }
    }
}

// ---------------- Page: one question at a time ----------------

@Composable
fun FirstQuestion(i: Int, onBack: () -> Unit, onNext: () -> Unit) {
    val q = FirstRun.questions.getOrNull(i) ?: run { LaunchedEffect(Unit) { onNext() }; return }
    val focus = remember(i) { FocusRequester() }
    var text by remember(i) { mutableStateOf(FirstRun.answers.getOrElse(i) { "" }) }
    LaunchedEffect(i) { runCatching { focus.requestFocus() } }
    DkPage(Modifier.imePadding()) {
        Column(Modifier.fillMaxSize()) {
            DkTop(onBack, step = 2, steps = 3)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(AiBrush), contentAlignment = Alignment.Center) { Text("✦", color = Color.White, fontSize = 12.sp) }
                    Spacer(Modifier.width(9.dp))
                    Text(if (FirstRun.questions.size > 1) "Question ${i + 1} of ${FirstRun.questions.size}" else "One quick question", color = V.Lilac, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                DkTitle(q.q, "So your ad says the right thing.", size = 26)
                Spacer(Modifier.height(18.dp))
                LiveBox(text, { text = it.take(120) }, if (q.number) "Your number" else "Your answer", focus, lines = 1, number = q.number, chips = false)
                Examples(q.examples)
            }
        }
        DkFooter {
            GhostButton("Skip", Modifier.weight(1f)) { FirstRun.keep(i, ""); onNext() }
            WhiteButton("Next", Modifier.weight(1.6f), enabled = text.isNotBlank()) { LiveListener.stop(); FirstRun.keep(i, text); onNext() }
        }
    }
}

// ---------------- Page: What should we make? ----------------

@Composable
fun FirstKind(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val suggested = remember { Flow.suggest(FirstRun.text) }
    DkPage {
        Column(Modifier.fillMaxSize()) {
            DkTop(onBack, step = 3, steps = 3)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 118.dp)) {
                Spacer(Modifier.height(18.dp))
                DkTitle("What should\nwe make?", "AI makes 3 for you to pick from.")
                Spacer(Modifier.height(16.dp))
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SIZES.forEachIndexed { k, s ->
                        ChoiceRow(s.name, s.sub, selected = Flow.fmt == s.key, suggested = s.key == suggested, modifier = Modifier.enterUp(k),
                            lead = { KindShape(s.key) }) { Flow.fmt = s.key; Sfx.pop(k) }
                    }
                }
                if (Flow.fmt == "video" || Flow.fmt == "reel") {
                    Text("How many scenes?", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 22.dp, top = 18.dp, bottom = 8.dp))
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(3 to "Quick · 3 pictures", 5 to "Full story · 5 pictures").forEach { (n, sub) ->
                            val on = Flow.scenesN == n
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(if (on) Color.White.copy(alpha = 0.09f) else Color.Transparent)
                                .border(1.dp, if (on) Color.White.copy(alpha = 0.38f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                .press(scaleTo = 0.97f) { Flow.scenesN = n }.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("$n scenes", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                    TickCircle(on)
                                }
                                Text(sub, color = V.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
        DkFooter { AiGlowButton("Make my ads", Modifier.weight(1f)) { FirstRun.make(ctx) } }
    }
}

// ---------------- shared pieces ----------------

/** A big box they type into, with a mic button. */
@Composable
fun AnswerBox(value: String, onChange: (String) -> Unit, hint: String, focus: FocusRequester, lines: Int = 1, number: Boolean = false, onMic: () -> Unit) {
    Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().heightIn(min = if (lines > 1) 112.dp else 58.dp).clip(RoundedCornerShape(19.dp))
        .background(Color.White.copy(alpha = 0.06f)).border(1.dp, V.Purple.copy(alpha = 0.45f), RoundedCornerShape(19.dp)).padding(start = 16.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = if (lines > 1) Alignment.Top else Alignment.CenterVertically) {
        Box(Modifier.weight(1f).padding(top = if (lines > 1) 9.dp else 0.dp)) {
            if (value.isEmpty()) Text(hint, color = Color.White.copy(alpha = 0.35f), fontSize = 16.sp)
            BasicTextField(value, onChange, singleLine = lines == 1, minLines = lines, cursorBrush = SolidColor(V.Pink),
                keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Phone) else KeyboardOptions.Default,
                textStyle = TextStyle(color = Color.White, fontSize = 16.sp, lineHeight = 22.sp, fontFamily = Jakarta), modifier = Modifier.fillMaxWidth().focusRequester(focus))
        }
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(15.dp)).background(AiBrush).press(scaleTo = 0.88f, onClick = onMic), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}

/** "For example" lines in grey. Only to show what kind of answer fits; they are not buttons. */
@Composable
fun Examples(list: List<String>) {
    val ex = list.filter { it.isNotBlank() }.take(3)
    if (ex.isEmpty()) return
    Column(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
        Text("For example", color = V.Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        ex.forEach { Text("“$it”", color = Color.White.copy(alpha = 0.45f), fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 5.dp)) }
    }
}
