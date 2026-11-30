package com.aturdana.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/** Menyimpan foto ke penyimpanan privat aplikasi (diperkecil + diputar sesuai EXIF). */
object ImageUtil {
    private const val MAX_SIDE = 1280

    private fun photosDir(context: Context): File =
        File(context.filesDir, "photos").apply { mkdirs() }

    /** File sementara tujuan kamera; dibagikan lewat FileProvider. */
    fun cameraTempFile(context: Context): File {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        return File(dir, "capture.jpg").apply { createNewFile() }
    }

    /** Mengembalikan path file hasil salinan, atau null jika gagal. */
    suspend fun importFromUri(context: Context, uri: Uri): String? =
        importFrom(context) { context.contentResolver.openInputStream(uri) }

    suspend fun importFromFile(context: Context, file: File): String? {
        val result = importFrom(context) { if (file.exists()) file.inputStream() else null }
        file.delete()
        return result
    }

    private suspend fun importFrom(context: Context, open: () -> InputStream?): String? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
                }
                val bitmap = open()?.use { BitmapFactory.decodeStream(it, null, options) }
                    ?: return@withContext null
                val rotation = open()?.use { rotationOf(ExifInterface(it)) } ?: 0
                val file = File(photosDir(context), "foto_" + System.currentTimeMillis() + ".jpg")
                file.outputStream().use { out ->
                    rotate(bitmap, rotation).compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                file.absolutePath
            } catch (e: Exception) {
                null
            }
        }

    /** Membaca foto tersimpan untuk ditampilkan (sudah diperkecil). */
    suspend fun load(path: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
            }
            BitmapFactory.decodeFile(path, options)
        } catch (e: Exception) {
            null
        }
    }

    /** Hanya menghapus file yang berada di folder foto aplikasi. */
    fun delete(context: Context, path: String?) {
        if (path == null) return
        val file = File(path)
        if (file.parentFile?.absolutePath == photosDir(context).absolutePath) file.delete()
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        val longest = maxOf(width, height)
        while (longest / sample > MAX_SIDE) sample *= 2
        return sample
    }

    private fun rotationOf(exif: ExifInterface): Int =
        when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        if (degrees == 0) return bitmap
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
