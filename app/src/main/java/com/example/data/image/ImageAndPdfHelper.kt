package com.example.data.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.QueuedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ImageAndPdfHelper {

    suspend fun loadUris(context: Context, uris: List<Uri>, maxPdfPages: Int): List<QueuedImage> =
        withContext(Dispatchers.IO) {
            val out = mutableListOf<QueuedImage>()
            for (uri in uris) {
                if (isPdf(context, uri)) {
                    out.addAll(renderPdf(context, uri, maxPdfPages))
                } else {
                    loadBitmap(context, uri)?.let { bmp ->
                        out.add(buildImageEntry(bmp))
                    }
                }
            }
            out
        }

    suspend fun loadSingleUri(context: Context, uri: Uri): QueuedImage? =
        withContext(Dispatchers.IO) {
            loadBitmap(context, uri)?.let { buildImageEntry(it) }
        }

    fun buildImageEntry(src: Bitmap): QueuedImage {
        val display = scaleBitmapMax(src, 1400)
        val raw = scaleBitmapMax(src, 3200)
        return QueuedImage(
            displayBitmap = display,
            rawBitmap = raw
        )
    }

    fun cropManualRect(
        rawBitmap: Bitmap,
        normLeft: Float,
        normTop: Float,
        normRight: Float,
        normBottom: Float
    ): QueuedImage {
        val w = rawBitmap.width
        val h = rawBitmap.height
        val x = (normLeft.coerceIn(0f, 1f) * w).roundToInt().coerceIn(0, max(0, w - 1))
        val y = (normTop.coerceIn(0f, 1f) * h).roundToInt().coerceIn(0, max(0, h - 1))
        val right = (normRight.coerceIn(0f, 1f) * w).roundToInt().coerceIn(x + 1, w)
        val bottom = (normBottom.coerceIn(0f, 1f) * h).roundToInt().coerceIn(y + 1, h)
        val cw = max(1, right - x)
        val ch = max(1, bottom - y)
        val cropped = Bitmap.createBitmap(rawBitmap, x, y, cw, ch)
        return buildImageEntry(cropped)
    }

    fun cropBoxFromRaw(rawBitmap: Bitmap, box: List<Int>?): Bitmap? {
        if (box == null || box.size != 4) return null
        val y1 = box[0]
        val x1 = box[1]
        val y2 = box[2]
        val x2 = box[3]
        if (y2 <= y1 || x2 <= x1) return null

        val w = rawBitmap.width
        val h = rawBitmap.height
        val py = max(25, ((y2 - y1) * 0.45f).roundToInt())
        val px = max(28, ((x2 - x1) * 0.10f).roundToInt())
        val cy1 = max(0, y1 - py)
        val cy2 = min(1000, y2 + py)
        val cx1 = max(0, x1 - px)
        val cx2 = min(1000, x2 + px)

        val sx = ((cx1 / 1000f) * w).roundToInt().coerceIn(0, max(0, w - 1))
        val sy = ((cy1 / 1000f) * h).roundToInt().coerceIn(0, max(0, h - 1))
        val sw = max(20, (((cx2 - cx1) / 1000f) * w).roundToInt()).coerceAtMost(w - sx)
        val sh = max(20, (((cy2 - cy1) / 1000f) * h).roundToInt()).coerceAtMost(h - sy)
        if (sw <= 0 || sh <= 0) return null

        val cropped = Bitmap.createBitmap(rawBitmap, sx, sy, sw, sh)
        return scaleBitmapMax(cropped, 1500)
    }

    fun createCameraImageFile(context: Context): File {
        val dir = File(context.cacheDir, "camera").apply { mkdirs() }
        return File(dir, "scan_${System.currentTimeMillis()}.jpg")
    }

    private fun isPdf(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri).orEmpty()
        if (mime.equals("application/pdf", ignoreCase = true)) return true
        val name = queryFileName(context, uri)
        return name.endsWith(".pdf", ignoreCase = true)
    }

    private fun queryFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx).orEmpty()
            }
        }
        return uri.lastPathSegment.orEmpty()
    }

    private fun renderPdf(context: Context, uri: Uri, maxPages: Int): List<QueuedImage> {
        val out = mutableListOf<QueuedImage>()
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return out
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val count = min(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    renderer.openPage(i).use { page ->
                        val targetScale = 2.6f
                        var width = (page.width * targetScale).roundToInt()
                        var height = (page.height * targetScale).roundToInt()
                        if (width > 3000 || height > 3000) {
                            val ratio = 3000f / max(width, height)
                            width = (width * ratio).roundToInt()
                            height = (height * ratio).roundToInt()
                        }
                        val bmp = Bitmap.createBitmap(max(1, width), max(1, height), Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        out.add(buildImageEntry(bmp))
                    }
                }
            }
        }
        return out
    }

    private fun loadBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        var sampleSize = 1
        while (boundsOpts.outWidth / sampleSize > 3200 || boundsOpts.outHeight / sampleSize > 3200) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val rotation = readExifRotation(context, uri)
        if (rotation == 0) return decoded
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    }

    private fun readExifRotation(context: Context, uri: Uri): Int {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (_: Exception) {
            0
        }
    }

    private fun scaleBitmapMax(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = maxDim.toFloat() / max(w, h)
        val dw = max(1, (w * ratio).roundToInt())
        val dh = max(1, (h * ratio).roundToInt())
        return Bitmap.createScaledBitmap(src, dw, dh, true)
    }
}
