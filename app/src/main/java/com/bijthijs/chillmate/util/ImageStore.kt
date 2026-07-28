package com.bijthijs.chillmate.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.UUID

/**
 * Copies picked photos into the app's private storage (mirroring the iOS
 * external-storage blobs) and loads them back as downsampled bitmaps.
 */
object ImageStore {
    private fun dir(context: Context): File =
        File(context.filesDir, "images").apply { mkdirs() }

    /** Persists the picked image (downscaled to ~1280px, JPEG) and returns its path. */
    fun save(context: Context, uri: Uri): String? = runCatching {
        val source = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: return null

        val maxSide = 1280
        val scale = minOf(1f, maxSide.toFloat() / maxOf(source.width, source.height))
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt(),
                (source.height * scale).toInt(),
                true
            )
        } else source

        val file = File(dir(context), "${UUID.randomUUID()}.jpg")
        file.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        file.absolutePath
    }.getOrNull()

    fun load(path: String): ImageBitmap? = runCatching {
        BitmapFactory.decodeFile(path)?.asImageBitmap()
    }.getOrNull()

    fun delete(path: String) {
        runCatching { File(path).delete() }
    }
}
