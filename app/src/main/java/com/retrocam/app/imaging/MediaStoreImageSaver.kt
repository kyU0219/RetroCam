package com.retrocam.app.imaging

import android.content.ContentResolver
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedPhoto(
    val uri: Uri,
    val displayName: String
)

class MediaStoreImageSaver(
    private val contentResolver: ContentResolver
) {
    suspend fun saveJpeg(
        bitmap: Bitmap,
        quality: Int = DEFAULT_JPEG_QUALITY,
        timestampMillis: Long = System.currentTimeMillis()
    ): Result<SavedPhoto> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = createFileName(timestampMillis)
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, MIME_TYPE_JPEG)
                put(MediaStore.Images.Media.RELATIVE_PATH, OUTPUT_RELATIVE_PATH)
                put(MediaStore.Images.Media.DATE_TAKEN, timestampMillis)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val imageUri = contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ) ?: throw IOException("Failed to create MediaStore entry")

            try {
                contentResolver.openOutputStream(imageUri)?.use { outputStream ->
                    val compressed = bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
                    if (!compressed) {
                        throw IOException("Failed to encode JPEG image")
                    }
                    outputStream.flush()
                } ?: throw IOException("Failed to open output stream for $imageUri")

                val publishValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                contentResolver.update(imageUri, publishValues, null, null)

                SavedPhoto(uri = imageUri, displayName = displayName)
            } catch (t: Throwable) {
                contentResolver.delete(imageUri, null, null)
                throw t
            }
        }
    }

    companion object {
        const val DEFAULT_JPEG_QUALITY: Int = 92
        const val MIME_TYPE_JPEG: String = "image/jpeg"
        val OUTPUT_RELATIVE_PATH: String = "${Environment.DIRECTORY_PICTURES}/RetroCam"

        fun createFileName(timestampMillis: Long): String {
            val formatter = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)
            return "RetroCam_${formatter.format(Date(timestampMillis))}.jpg"
        }
    }
}
