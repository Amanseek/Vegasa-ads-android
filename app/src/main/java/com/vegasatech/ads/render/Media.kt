package com.vegasatech.ads.render

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.palette.graphics.Palette
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.vegasatech.ads.data.Ad
import com.vegasatech.ads.data.AppState
import com.vegasatech.ads.data.Store
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.coroutines.resume

object Media {

    private fun safeName(ad: Ad) = ad.title.replace(Regex("[^A-Za-z0-9 ]"), "").trim().ifEmpty { "ad" }.take(30)

    /** Reads a picked photo, shrinks it and keeps a private copy. Returns its path. */
    fun importPhoto(ctx: Context, uri: Uri, maxSide: Int = 1600, name: String? = null): String? = runCatching {
        val bmp: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
                val m = maxOf(info.size.width, info.size.height)
                if (m > maxSide) { val s = maxSide / m.toFloat(); d.setTargetSize((info.size.width * s).toInt(), (info.size.height * s).toInt()) }
                d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            ctx.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }!!.let { AdRenderer.fit(it, maxSide) }
        }
        keepBitmap(ctx, bmp, name)
    }.getOrNull()

    /** Keeps a private copy of a picked video (up to about 150 MB) and a still from it. Returns (video, still). */
    fun importVideo(ctx: Context, uri: Uri): Pair<String, String>? = runCatching {
        val id = UUID.randomUUID().toString().take(10)
        val f = File(Store.mediaDir(ctx), "vid_$id.mp4")
        ctx.contentResolver.openInputStream(uri)!!.use { i -> FileOutputStream(f).use { o ->
            val buf = ByteArray(64 * 1024); var total = 0L
            while (true) { val n = i.read(buf); if (n < 0) break; total += n; if (total > 150L * 1024 * 1024) break; o.write(buf, 0, n) }
        } }
        val r = android.media.MediaMetadataRetriever()
        val still = try { r.setDataSource(f.absolutePath); r.getFrameAtTime(500_000L)?.let { keepBitmap(ctx, AdRenderer.fit(it, 1280)) } ?: "" } finally { r.release() }
        f.absolutePath to still
    }.getOrNull()

    fun keepBitmap(ctx: Context, bmp: Bitmap, name: String? = null): String {
        val isLogo = name != null
        val f = File(Store.mediaDir(ctx), (name ?: UUID.randomUUID().toString().take(10)) + if (isLogo) ".png" else ".jpg")
        FileOutputStream(f).use {
            if (isLogo) bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
            else bmp.compress(Bitmap.CompressFormat.JPEG, 88, it)
        }
        AdRenderer.forget(f.absolutePath)
        return f.absolutePath
    }

    fun shareFile(ctx: Context, ad: Ad, s: AppState): File {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        val f = File(dir, safeName(ad) + ".png")
        val b = AdRenderer.render(ad, s)
        FileOutputStream(f).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        b.recycle()
        return f
    }

    /** Every slide of a carousel as its own picture, in order. */
    fun slideFiles(ctx: Context, ad: Ad, s: AppState): List<File> {
        val dir = File(ctx.cacheDir, "share").apply { mkdirs() }
        return ad.slideList.indices.map { i ->
            val f = File(dir, safeName(ad) + "-${i + 1}.png")
            val b = AdRenderer.render(ad.slide(i), s)
            FileOutputStream(f).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            b.recycle(); f
        }
    }

    /** Shares several pictures at once (a carousel), to the chosen app when it's there. */
    fun shareMany(ctx: Context, files: List<File>, text: String, whatsApp: Boolean, instagram: Boolean = false, facebook: Boolean = false): Boolean {
        val uris = ArrayList(files.map { FileProvider.getUriForFile(ctx, ctx.packageName + ".files", it) })
        val base = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/png"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (whatsApp || instagram || facebook) {
            for (pkg in when { instagram -> listOf("com.instagram.android"); facebook -> listOf("com.facebook.katana", "com.facebook.lite"); else -> listOf("com.whatsapp", "com.whatsapp.w4b") }) {
                val i = Intent(base).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { ctx.startActivity(i) }.isSuccess) return true
            }
        }
        return runCatching { ctx.startActivity(Intent.createChooser(base, "Share your ad").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }

    fun videoFile(ctx: Context, ad: Ad): File =
        File(File(ctx.cacheDir, "share").apply { mkdirs() }, safeName(ad) + ".mp4")

    /** Opens the share sheet; [whatsApp] tries WhatsApp first. */
    fun share(ctx: Context, file: File, text: String, whatsApp: Boolean, instagram: Boolean = false, facebook: Boolean = false): Boolean {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val mime = if (file.name.endsWith(".mp4")) "video/mp4" else "image/png"
        val base = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (whatsApp || instagram || facebook) {
            for (pkg in when { instagram -> listOf("com.instagram.android"); facebook -> listOf("com.facebook.katana", "com.facebook.lite"); else -> listOf("com.whatsapp", "com.whatsapp.w4b") }) {
                val i = Intent(base).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { ctx.startActivity(i) }.isSuccess) return true
            }
        }
        return runCatching {
            ctx.startActivity(Intent.createChooser(base, "Share your ad").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

    /** Saves into the phone gallery under "Vegasa Ads". */
    fun saveToGallery(ctx: Context, file: File): Boolean = runCatching {
        val video = file.name.endsWith(".mp4")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, System.currentTimeMillis().toString() + "_" + file.name)
            put(MediaStore.MediaColumns.MIME_TYPE, if (video) "video/mp4" else "image/png")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, (if (video) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES) + "/Vegasa Ads")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val coll = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val uri = ctx.contentResolver.insert(coll, values) ?: return false
        ctx.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
        if (Build.VERSION.SDK_INT >= 29) {
            values.clear(); values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            ctx.contentResolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)

    /** Two strong colours from the logo, for the app and the "brand colours" ad look. */
    fun themeFromLogo(path: String): List<Int>? {
        val b = AdRenderer.photo(path, 300) ?: return null
        val p = Palette.from(b).generate()
        val a = p.vibrantSwatch?.rgb ?: p.dominantSwatch?.rgb ?: return null
        val c = p.darkVibrantSwatch?.rgb ?: p.darkMutedSwatch?.rgb ?: p.mutedSwatch?.rgb ?: AdRenderer.darken(a, 0.4f)
        return listOf(a, c)
    }

    /** Reads text from a shop board photo, on the phone (no internet needed). */
    suspend fun readText(ctx: Context, path: String): String = suspendCancellableCoroutine { cont ->
        val bmp = AdRenderer.photo(path, 1600)
        if (bmp == null) { cont.resume(""); return@suspendCancellableCoroutine }
        val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        rec.process(InputImage.fromBitmap(bmp, 0))
            .addOnSuccessListener { if (cont.isActive) cont.resume(it.text) }
            .addOnFailureListener { if (cont.isActive) cont.resume("") }
            .addOnCompleteListener { rec.close() }
    }

    fun newCameraUri(ctx: Context): Uri {
        val f = File(File(ctx.cacheDir, "camera").apply { mkdirs() }, "shot_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    }
}
