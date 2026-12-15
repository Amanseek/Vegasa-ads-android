package com.vegasatech.ads.ui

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vegasatech.ads.data.Backend
import com.vegasatech.ads.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * "Help AI know your business": the AI asks one question at a time and suggests answers.
 * The owner has the final say: tap a suggestion, change it in the box, type or speak their own, or skip.
 * Answers are kept with the business and used in every ad. At the end they see everything the AI knows and can remove any.
 */
@Composable
fun LearnScreen() {
    val s = Store.state
    var q by remember { mutableStateOf<Backend.Learn?>(null) }
    var loading by remember { mutableStateOf(true) }
    var done by remember { mutableStateOf(false) }
    var answer by remember { mutableStateOf("") }
    var skipped by remember { mutableStateOf(listOf<String>()) }
    fun next() {
        loading = true; answer = ""
        if (Ui.demo) {
            q = Backend.Learn("What do you sell the most?", "So AI shows your best products", listOf("Wrist watches", "Sunglasses", "Leather wallets"))
            loading = false; return
        }
        Ui.scope.launch {
            val st = Store.state
            // questions they skipped count as asked, so the AI moves on
            val b = st.brand.copy(facts = (st.brand.facts.lines() + skipped.map { "$it|" }).filter { it.isNotBlank() }.joinToString("\n"))
            val r = withContext(Dispatchers.IO) { runCatching { Backend.learn(b, st.lang) } }
            loading = false
            r.onSuccess { if (it == null) done = true else q = it }.onFailure { Ui.toast("Couldn't reach the AI. Please try again."); done = true }
        }
    }
    fun save(a: String) {
        val cur = q ?: return
        if (a.isNotBlank()) when (cur.key) {
            "landmark" -> Store.brand { it.copy(landmark = a.trim().take(80)) }
            "hours" -> Store.brand { it.copy(hours = a.trim().take(40)) }
        }
        if (a.isNotBlank()) Store.brand { b -> b.copy(facts = (b.facts.lines().filter { it.isNotBlank() && !it.startsWith(cur.q + "|") } + "${cur.q}|${a.trim().take(160)}").joinToString("\n")) }
        else skipped = skipped + cur.q
        Sfx.pop(); next()
    }
    LaunchedEffect(Unit) { next() }
    val count = s.brand.factList.size
    DkPage {
        Column(Modifier.fillMaxSize().imePadding()) {
            DkTop({ Ui.back() }, step = if (done) 7 else (count + skipped.size + 1).coerceAtMost(7), steps = 7)
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 110.dp)) {
                Spacer(Modifier.height(18.dp))
                Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(9.dp)).background(AiBrush), contentAlignment = Alignment.Center) { Text("✦", color = Color.White, fontSize = 13.sp) }
                    Spacer(Modifier.width(10.dp))
                    Text(if (done) "AI knows your business" else "Getting to know your business", color = V.Lilac, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                when {
                    done -> {
                        DkTitle("Thank you!", "AI will use this in every ad. Tap ✕ to remove anything that's wrong.")
                        Spacer(Modifier.height(16.dp))
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            s.brand.factList.forEachIndexed { i, (fq, fa) ->
                                ChoiceRow(fa, fq, modifier = Modifier.enterUp(i), trailing = {
                                    Icon(Icons.Rounded.Close, "Remove", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(20.dp).press {
                                        Store.brand { b -> b.copy(facts = b.facts.lines().filter { !it.startsWith("$fq|") }.joinToString("\n")) }
                                    })
                                }) { }
                            }
                        }
                    }
                    loading || q == null -> Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(Modifier.size(28.dp), color = V.Lilac, strokeWidth = 2.5.dp)
                            Text("AI is thinking of the next question…", color = V.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
                        }
                    }
                    else -> {
                        val cur = q!!
                        DkTitle(cur.q, if (cur.why.isNotBlank()) cur.why else null)
                        Spacer(Modifier.height(18.dp))
                        Text("AI's guesses: tap one, or change it below", color = V.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 22.dp))
                        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            cur.options.forEachIndexed { i, o -> ChoiceRow(o, null, selected = answer == o, modifier = Modifier.enterUp(i)) { answer = o } }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Your answer", color = V.Muted, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 22.dp))
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.06f)).border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)).padding(start = 16.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {
                                if (answer.isEmpty()) Text("Type, or tap a guess above", color = Color.White.copy(alpha = 0.35f), fontSize = 15.sp)
                                BasicTextField(answer, { answer = it.take(160) }, cursorBrush = SolidColor(V.Pink),
                                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = Jakarta), modifier = Modifier.fillMaxWidth())
                            }
                            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(AiBrush).press(scaleTo = 0.88f) { Ui.listen { heard -> answer = heard } },
                                contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Mic, "Speak", tint = Color.White, modifier = Modifier.size(20.dp)) }
                        }
                    }
                }
            }
        }
        DkFooter {
            if (done) WhiteButton("Done", Modifier.weight(1f)) { Ui.back() }
            else if (!loading && q != null) {
                GhostButton("Skip", Modifier.weight(1f)) { save("") }
                WhiteButton("Save · next", Modifier.weight(1.5f), enabled = answer.isNotBlank()) { save(answer) }
            }
        }
    }
}
