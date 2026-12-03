package com.example.myhealthapp.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object ImageEncoder {

    /**
     * Reads a photo Uri (from camera TakePicture + FileProvider or gallery PickVisualMedia / GetContent),
     * downscales the longest edge to <= 1024px, compresses to JPEG (quality 80),
     * and encodes as a strict single-line Base64 string (Base64.NO_WRAP).
     */
    suspend fun encodeUriToBase64Jpeg(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = 1024,
        jpegQuality: Int = 80
    ): String = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        // Read bytes once so one-shot ContentProvider streams never fail on second open
        val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("无法读取图片文件，请重新拍照或从相册选图")

        if (rawBytes.isEmpty()) {
            throw IllegalStateException("读取到的图片为空（0 字节），请重新拍摄或选择图片")
        }

        val decoded = decodeBitmapFromBytesOrUri(context, uri, rawBytes, maxEdgePx)
            ?: throw IllegalStateException("图片格式无法解码，请尝试重新拍照或选择 JPG/PNG 图片")

        val scaled = scaleBitmapIfNeeded(decoded, maxEdgePx)
        val jpegBytes = ByteArrayOutputStream().use { out ->
            val ok = scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
            if (!ok) {
                throw IllegalStateException("图片压缩为 JPEG 失败")
            }
            out.toByteArray()
        }

        if (scaled !== decoded) {
            scaled.recycle()
        }
        decoded.recycle()

        if (jpegBytes.isEmpty()) {
            throw IllegalStateException("压缩后的 JPEG 数据为空")
        }

        // Strictly single-line Base64 (NO_WRAP) with zero newlines
        Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
            .replace("\r", "")
            .replace("\n", "")
            .trim()
    }

    private fun decodeBitmapFromBytesOrUri(
        context: Context,
        uri: Uri,
        rawBytes: ByteArray,
        maxEdgePx: Int
    ): Bitmap? {
        // Primary path: BitmapFactory with inSampleSize from single byte buffer
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

        if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > maxEdgePx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            if (bmp != null) return bmp
        }

        // Fallback path on Android 9+ (API 28+): ImageDecoder handles HEIC/HEIF/WebP & EXIF cleanly
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return runCatching {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxEdgePx) {
                        val ratio = maxEdgePx.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
        }

        return null
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxEdgePx: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val longest = max(width, height)
        if (longest <= maxEdgePx) return bitmap
        val ratio = maxEdgePx.toFloat() / longest.toFloat()
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
