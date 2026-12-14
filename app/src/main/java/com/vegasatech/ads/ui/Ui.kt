package com.vegasatech.ads.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.Fmt
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.data.tr
import com.vegasatech.ads.render.Media
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Route {
    data class Editor(val id: String) : Route
    data object Help : Route
    data object Support : Route
    data object About : Route
    data object Plans : Route
    data object Festivals : Route
    data object Privacy : Route
    data object Terms : Route
}

enum class Sheet { None, Type, Voice, Schedule, Lang, Snap }

/** Everything the screens share: where we are, sheets, overlays, toasts. */
object Ui {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    var tab by mutableStateOf(0)
    var demoOnboardingStep by mutableStateOf(0)
    val stack = mutableStateListOf<Route>()
    var sheet by mutableStateOf(Sheet.None)

    var makingSteps by mutableStateOf<List<String>>(emptyList())
    var makingIndex by mutableStateOf(0)
    var makingPhoto by mutableStateOf<String?>(null)
    var revealId by mutableStateOf<String?>(null)
    var confetti by mutableStateOf(0)

    var toast by mutableStateOf<String?>(null)
    private var toastN = 0

    /** 0..1 while a video is being made, null otherwise. */
    var exporting by mutableStateOf<Float?>(null)

    /** Format chosen in the "What do you want to make?" sheet; used by voice and snap too. */
    var nextFmt by mutableStateOf("video")

    // Hooks set by MainActivity (they need the Activity to open other apps).
    var listen: (onText: (String) -> Unit) -> Unit = {}
    var pickPhoto: (onPath: (String) -> Unit) -> Unit = {}
    var takePhoto: (onPath: (String) -> Unit) -> Unit = {}
    var askNotify: (onResult: (Boolean) -> Unit) -> Unit = { it(true) }
    var askStorage: (onResult: (Boolean) -> Unit) -> Unit = { it(true) }

    val route: Route? get() = stack.lastOrNull()
    fun go(r: Route) { stack.add(r) }
    fun back(): Boolean {
        if (sheet != Sheet.None) { sheet = Sheet.None; return true }
        if (revealId != null) { revealId = null; return true }
        if (stack.isNotEmpty()) { stack.removeAt(stack.lastIndex); return true }
        if (tab != 0) { tab = 0; return true }
        return false
    }

    fun toast(msg: String) {
        val n = ++toastN
        toast = msg
        scope.launch { delay(2300); if (toastN == n) toast = null }
    }

    fun openEditor(ad: Ad) {
        Store.keep(ad)
        sheet = Sheet.None
        revealId = null
        stack.removeAll { it is Route.Editor }
        go(Route.Editor(ad.id))
    }

    /** "Making your ad…" steps, then the 3D reveal with confetti. */
    fun make(ad: Ad, steps: List<String>? = null) {
        sheet = Sheet.None
        val st = steps ?: tr("making").split("|")
        makingSteps = st
        makingIndex = 0
        scope.launch {
            for (i in st.indices) { makingIndex = i; delay(650) }
            delay(250)
            Store.keep(ad)
            makingSteps = emptyList()
            makingPhoto = null
            revealId = ad.id
            confetti++
        }
    }

    fun startWithFormat(fmt: Fmt) {
        nextFmt = fmt.key
        val b = Store.state.brand
        val idea = com.vegasatech.ads.data.Catalog.ideasFor(b.cat, Store.state.ideaShift).first()
        make(com.vegasatech.ads.data.Catalog.adFrom(idea, fmt.key, pal = if (Store.state.theme != null) -1 else null))
    }

    /** Share as picture, or as an MP4 for video ads. */
    fun share(ctx: Context, ad: Ad, whatsApp: Boolean = true) {
        if (exporting != null) return
        scope.launch {
            val s = Store.state
            val file = if (ad.fmt == "video") {
                exporting = 0f
                val out = Media.videoFile(ctx, ad)
                val ok = withContext(Dispatchers.Default) {
                    runCatching { com.vegasatech.ads.render.VideoExporter.export(ad, s, out) { p -> scope.launch { exporting = p } } }.isSuccess
                }
                exporting = null
                if (ok && out.length() > 0) out else {
                    toast("Couldn't make the video on this phone. Sharing a picture instead.")
                    withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) }
                }
            } else withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) }
            val text = (s.brand.name.ifBlank { "" }.let { if (it.isNotEmpty()) "$it — " else "" }) + ad.title
            if (Media.share(ctx, file, text, whatsApp)) {
                Store.keep(ad.copy(status = "shared"))
            } else toast("No app found to share with.")
        }
    }

    fun save(ctx: Context, ad: Ad) {
        if (exporting != null) return
        askStorage { granted ->
            if (!granted) { toast("Allow storage to save on this phone."); return@askStorage }
            scope.launch {
                val s = Store.state
                val file = if (ad.fmt == "video") {
                    exporting = 0f
                    val out = Media.videoFile(ctx, ad)
                    val ok = withContext(Dispatchers.Default) {
                        runCatching { com.vegasatech.ads.render.VideoExporter.export(ad, s, out) { p -> scope.launch { exporting = p } } }.isSuccess
                    }
                    exporting = null
                    if (ok) out else withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) }
                } else withContext(Dispatchers.IO) { Media.shareFile(ctx, ad, s) }
                val ok = withContext(Dispatchers.IO) { Media.saveToGallery(ctx, file) }
                toast(if (ok) "Saved to your gallery ✓ (Vegasa Ads folder)" else "Couldn't save. Try Share instead.")
            }
        }
    }
}
