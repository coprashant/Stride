package com.stride.app.ui.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max

// Creates the camera target file and decodes picked or captured photos at a safe size
object BackgroundPhotoLoader {
    private const val DIR = "share_backgrounds"
    private const val MAX_AGE_MILLIS = 24L * 60L * 60L * 1000L

    // Long side kept at 2400 px so the 1920 px story card stays sharp without using much memory
    const val MAX_SIDE = 2400

    // A new empty file in the private cache for the camera app to write into
    fun createCameraTarget(context: Context): Uri {
        val dir = File(context.cacheDir, DIR).apply { mkdirs() }
        val now = System.currentTimeMillis()
        dir.listFiles()?.forEach { if (now - it.lastModified() > MAX_AGE_MILLIS) it.delete() }
        val file = File(dir, "camera_$now.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    // Returns null when the picture cannot be read. Call this off the main thread
    fun load(context: Context, uri: Uri): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeModern(context, uri) else decodeLegacy(context, uri)
    } catch (error: Exception) {
        null
    } catch (error: OutOfMemoryError) {
        null
    }

    // ImageDecoder applies the photo rotation by itself. Software memory is needed because
    // hardware bitmaps cannot be drawn onto the card canvas
    private fun decodeModern(context: Context, uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longSide = max(info.size.width, info.size.height)
            decoder.setTargetSampleSize(sampleFor(longSide))
        }
    }

    private fun decodeLegacy(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleFor(max(bounds.outWidth, bounds.outHeight))
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null

        val degrees = readRotation(context, uri)
        if (degrees == 0) return decoded
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated !== decoded) decoded.recycle()
        return rotated
    }

    private fun readRotation(context: Context, uri: Uri): Int {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return 0
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (error: Exception) {
            0
        }
    }

    // Power of two sample size that keeps the long side at or above MAX_SIDE only when needed
    private fun sampleFor(longSide: Int): Int {
        var sample = 1
        while (longSide / (sample * 2) >= MAX_SIDE) sample *= 2
        return sample
    }
}
