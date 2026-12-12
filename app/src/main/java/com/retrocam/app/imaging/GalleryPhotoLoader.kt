package com.retrocam.app.imaging

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LoadedGalleryPreview(
    val previewBitmap: Bitmap,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val resolvedDateText: String
)

class GalleryPhotoLoader(
    private val contentResolver: ContentResolver
) {
    suspend fun loadForPreview(uri: Uri): LoadedGalleryPreview = withContext(Dispatchers.IO) {
        val resolvedDate = readExifDateText(uri)

        val source = ImageDecoder.createSource(contentResolver, uri)
        val previewBitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            val (targetW, targetH) = BitmapTransform.computeScaledSize(
                width = info.size.width,
                height = info.size.height,
                maxLongEdge = PREVIEW_MAX_LONG_EDGE
            )
            if (targetW != info.size.width || targetH != info.size.height) {
                decoder.setTargetSize(targetW, targetH)
            }
        }

        LoadedGalleryPreview(
            previewBitmap = previewBitmap,
            sourceWidth = previewBitmap.width,
            sourceHeight = previewBitmap.height,
            resolvedDateText = resolvedDate
        )
    }

    suspend fun loadForExport(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
            val (targetW, targetH) = BitmapTransform.computeScaledSize(
                width = info.size.width,
                height = info.size.height,
                maxLongEdge = BitmapTransform.DEFAULT_MAX_LONG_EDGE
            )
            if (targetW != info.size.width || targetH != info.size.height) {
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }

    private fun readExifDateText(uri: Uri): String {
        val exif = runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream)
            }
        }.getOrNull()

        return ExifDateParser.resolveStampDate(
            exifDateTimeOriginal = exif?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
            exifDateTimeDigitized = exif?.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED),
            exifDateTime = exif?.getAttribute(ExifInterface.TAG_DATETIME)
        )
    }

    companion object {
        private const val PREVIEW_MAX_LONG_EDGE: Int = 1600
    }
}
