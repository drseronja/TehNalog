package com.tehnalog.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

/**
 * Fotografije se čuvaju u privatnom folderu aplikacije (files/photos),
 * smanjene na max 1920 px i ispravno zarotirane prema EXIF podacima.
 */
class PhotoStore(private val context: Context) {

    val authority: String get() = "${context.packageName}.fileprovider"

    val directory: File
        get() = File(context.filesDir, DIR).also { if (!it.exists()) it.mkdirs() }

    /** Uvijek koristi samo ime fajla (zaštita od "../" putanja). */
    fun file(fileName: String): File = File(directory, File(fileName).name)

    fun uriFor(fileName: String): Uri = FileProvider.getUriForFile(context, authority, file(fileName))

    /** Privremeni fajl u koji sistemska kamera upisuje sliku. */
    fun createCameraTarget(): Pair<File, Uri> {
        val dir = File(context.cacheDir, "camera").also { it.mkdirs() }
        val f = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        return f to FileProvider.getUriForFile(context, authority, f)
    }

    fun delete(fileName: String) {
        runCatching { file(fileName).delete() }
    }

    fun newFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
        return "IMG_${stamp}_${UUID.randomUUID().toString().take(8)}.jpg"
    }

    /** Kopira i kompresuje sliku iz [uri]. Vraća ime novog fajla ili null ako nije uspjelo. */
    suspend fun importFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val boundsStream = resolver.openInputStream(uri) ?: return@withContext null
            boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DIM) sample *= 2

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decodeStream = resolver.openInputStream(uri) ?: return@withContext null
            var bmp: Bitmap = decodeStream.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return@withContext null

            val rotation = resolver.openInputStream(uri)?.use { exifRotation(it) } ?: 0

            val largest = maxOf(bmp.width, bmp.height)
            if (largest > MAX_DIM) {
                val scale = MAX_DIM.toFloat() / largest
                val scaled = Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * scale).roundToInt().coerceAtLeast(1),
                    (bmp.height * scale).roundToInt().coerceAtLeast(1),
                    true,
                )
                if (scaled !== bmp) bmp.recycle()
                bmp = scaled
            }
            if (rotation != 0) {
                val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                if (rotated !== bmp) bmp.recycle()
                bmp = rotated
            }

            val name = newFileName()
            FileOutputStream(file(name)).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)
            }
            bmp.recycle()
            name
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            null
        }
    }

    private fun exifRotation(input: InputStream): Int = try {
        when (
            ExifInterface(input).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    } catch (e: Exception) {
        0
    }

    companion object {
        const val DIR = "photos"
        private const val MAX_DIM = 1920
        private const val QUALITY = 85
    }
}
