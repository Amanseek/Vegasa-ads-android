package com.vegasatech.ads

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.vegasatech.ads.data.SPEECH_LANG
import com.vegasatech.ads.data.Store
import com.vegasatech.ads.render.Media
import com.vegasatech.ads.ui.Root
import com.vegasatech.ads.ui.Ui
import com.vegasatech.ads.ui.Mine
import com.vegasatech.ads.ui.VegasaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var lastBack = 0L

    override fun onResume() {
        super.onResume()
        com.vegasatech.ads.ui.Grow.maybeAsk(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Story videos are recorded from a hidden WebView: it must draw the whole page when asked (before any WebView exists)
        runCatching { android.webkit.WebView.enableSlowWholeDocumentDraw() }
        com.vegasatech.ads.render.TaleMaker.host = java.lang.ref.WeakReference(this)
        runCatching { com.vegasatech.ads.data.Tales.load(this) }
        // Light status-bar icons: every screen starts with a dark header.
        enableEdgeToEdge(statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT), navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        openFromNotification(intent)
        setContent {
            VegasaTheme {
                Hooks()
                // On the home screen, the first back press only shows a note; a second one within 2 seconds closes the app
                BackHandler {
                    if (!Ui.back()) {
                        val now = android.os.SystemClock.elapsedRealtime()
                        if (now - lastBack < 2000) finish() else { lastBack = now; Ui.toast("Press back again to close Jingle") }
                    }
                }
                Root()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFromNotification(intent)
    }

    private fun openFromNotification(i: Intent?) {
        Demo.open(i?.getStringExtra("screen"), this)
        val id = i?.getStringExtra("adId") ?: return
        Store.ad(id)?.let { Ui.openEditor(it) }
    }
}

/** Connects the screens to the phone: microphone, camera, gallery, permissions. */
private var manyBack: ((List<Uri>) -> Unit)? = null

@Composable
private fun Hooks() {
    val ctx = LocalContext.current
    val holder = remember { arrayOfNulls<(Any?) -> Unit>(6) }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val text = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        holder[0]?.invoke(text)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        holder[1]?.invoke(uri)
    }
    val many = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris: List<Uri> ->
        manyBack?.invoke(uris)
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        holder[2]?.invoke(ok)
    }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> holder[3]?.invoke(ok) }
    val storage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> holder[4]?.invoke(ok) }
    val mic = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> holder[5]?.invoke(ok) }

    SideEffect {
        Ui.listen = { onText ->
            holder[0] = { t -> (t as? String)?.takeIf { it.isNotBlank() }?.let(onText) }
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, SPEECH_LANG[Store.state.lang] ?: "en-IN")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Tell us what your ad is about")
            }
            if (runCatching { speech.launch(i) }.isFailure) Ui.toast("Voice typing isn't available on this phone. Please type instead.")
        }
        Ui.pickPhoto = { onPath ->
            holder[1] = { u ->
                (u as? Uri)?.let { uri ->
                    Ui.scope.launch {
                        val p = withContext(Dispatchers.IO) { Media.importPhoto(ctx, uri) }
                        if (p != null) onPath(p) else Ui.toast("Couldn't open that photo.")
                    }
                }
            }
            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        Ui.pickMedia = { onList ->
            manyBack = { uris ->
                if (uris.isNotEmpty()) Ui.scope.launch {
                    val got = withContext(Dispatchers.IO) {
                        uris.mapNotNull { uri ->
                            val type = ctx.contentResolver.getType(uri) ?: ""
                            if (type.startsWith("video")) Media.importVideo(ctx, uri)?.let { (v, still) -> Mine(v, true, still) }
                            else Media.importPhoto(ctx, uri)?.let { Mine(it, false, it) }
                        }
                    }
                    if (got.isEmpty()) Ui.toast("Couldn't open those. Try other photos or videos.") else onList(got)
                }
            }
            many.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }
        Ui.takePhoto = { onPath ->
            val uri = Media.newCameraUri(ctx)
            holder[2] = { ok ->
                if (ok == true) Ui.scope.launch {
                    val p = withContext(Dispatchers.IO) { Media.importPhoto(ctx, uri) }
                    if (p != null) onPath(p) else Ui.toast("Couldn't open that photo.")
                }
            }
            if (runCatching { camera.launch(uri) }.isFailure) Ui.toast("No camera app found. Pick from gallery instead.")
        }
        Ui.askNotify = { onResult ->
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                holder[3] = { ok -> onResult(ok == true) }
                notify.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else onResult(true)
        }
        Ui.askMic = { onResult ->
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                holder[5] = { ok -> onResult(ok == true) }
                mic.launch(Manifest.permission.RECORD_AUDIO)
            } else onResult(true)
        }
        Ui.askStorage = { onResult ->
            if (Build.VERSION.SDK_INT < 29 &&
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                holder[4] = { ok -> onResult(ok == true) }
                storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } else onResult(true)
        }
    }
}
