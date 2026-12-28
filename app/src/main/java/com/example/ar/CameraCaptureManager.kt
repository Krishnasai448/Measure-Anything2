package com.example.ar

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.core.content.FileProvider
import com.example.core.model.ProjectedFrameOverlay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Captures the live ARCore GLSurfaceView via PixelCopy and composites crisp vector
 * measurement lines, anchor markers, labels, and an estimate watermark into app-specific
 * storage. Uses MediaStore for optional Gallery export with zero storage permissions on API 29+.
 */
object CameraCaptureManager {

    suspend fun captureAndSave(
        context: Context,
        surfaceView: SurfaceView,
        overlay: ProjectedFrameOverlay,
        headlineText: String?
    ): Result<String> = withContext(Dispatchers.Main) {
        val width = surfaceView.width
        val height = surfaceView.height
        if (width <= 0 || height <= 0) {
            return@withContext Result.failure(IllegalStateException("Camera view is not ready yet."))
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val copyResult = suspendCancellableCoroutine { cont ->
            PixelCopy.request(
                surfaceView,
                bitmap,
                { result -> cont.resume(result) },
                Handler(Looper.getMainLooper())
            )
        }

        if (copyResult != PixelCopy.SUCCESS) {
            bitmap.recycle()
            return@withContext Result.failure(IllegalStateException("Screenshot capture failed (code $copyResult)."))
        }

        drawMeasurementOverlayOnBitmap(bitmap, overlay, headlineText)

        withContext(Dispatchers.IO) {
            runCatching {
                val capturesDir = File(context.filesDir, "captures").apply { mkdirs() }
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val file = File(capturesDir, "MeasureAnything_$timestamp.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                }

                // Also publish to Pictures/MeasureAnything on Android 10+ (zero permissions required)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    saveToGalleryScopedStorage(context, bitmap, file.name)
                }

                bitmap.recycle()
                file.absolutePath
            }.onFailure {
                bitmap.recycle()
            }
        }
    }

    private fun saveToGalleryScopedStorage(context: Context, bitmap: Bitmap, fileName: String) {
        runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MeasureAnything")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    private fun drawMeasurementOverlayOnBitmap(
        bitmap: Bitmap,
        overlay: ProjectedFrameOverlay,
        headlineText: String?
    ) {
        val canvas = Canvas(bitmap)
        val amber = Color.parseColor("#FFB300")
        val cyan = Color.parseColor("#00D1B2")
        val labelBg = Color.parseColor("#E610161F")

        // Polygon fill
        if (overlay.polygonFillPoints.size >= 3 && overlay.polygonFillPoints.all { it.isInFrontOfCamera }) {
            val path = Path().apply {
                moveTo(overlay.polygonFillPoints[0].xPx, overlay.polygonFillPoints[0].yPx)
                for (i in 1 until overlay.polygonFillPoints.size) {
                    lineTo(overlay.polygonFillPoints[i].xPx, overlay.polygonFillPoints[i].yPx)
                }
                close()
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(56, 0, 209, 178)
                style = Paint.Style.FILL
            }
            canvas.drawPath(path, fillPaint)
        }

        // Segments & labels
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 7f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = labelBg
            style = Paint.Style.FILL
        }
        val pillStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = amber
            strokeWidth = 2.5f
            style = Paint.Style.STROKE
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        for (seg in overlay.segments) {
            if (!seg.start.isInFrontOfCamera || !seg.end.isInFrontOfCamera) continue
            linePaint.color = if (seg.isHeightAxis) cyan else amber
            linePaint.pathEffect = if (seg.isClosingSegment) {
                DashPathEffect(floatArrayOf(18f, 12f), 0f)
            } else {
                null
            }
            canvas.drawLine(seg.start.xPx, seg.start.yPx, seg.end.xPx, seg.end.yPx, linePaint)

            if (seg.mid.isInFrontOfCamera && seg.label.isNotBlank()) {
                val tw = textPaint.measureText(seg.label)
                val rect = RectF(
                    seg.mid.xPx - tw / 2f - 22f,
                    seg.mid.yPx - 32f,
                    seg.mid.xPx + tw / 2f + 22f,
                    seg.mid.yPx + 24f
                )
                pillStroke.color = if (seg.isHeightAxis) cyan else amber
                canvas.drawRoundRect(rect, 20f, 20f, pillPaint)
                canvas.drawRoundRect(rect, 20f, 20f, pillStroke)
                canvas.drawText(seg.label, seg.mid.xPx, seg.mid.yPx + 10f, textPaint)
            }
        }

        // Anchor points
        val dotOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val dotInner = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = amber
            style = Paint.Style.FILL
        }
        for ((_, pt) in overlay.points) {
            if (!pt.isInFrontOfCamera) continue
            canvas.drawCircle(pt.xPx, pt.yPx, 15f, dotOuter)
            canvas.drawCircle(pt.xPx, pt.yPx, 9f, dotInner)
        }

        // Subtle watermark & headline badge
        if (!headlineText.isNullOrBlank()) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val tw = badgePaint.measureText(headlineText)
            val cx = bitmap.width / 2f
            val y = 130f
            val rect = RectF(cx - tw / 2f - 36f, y - 50f, cx + tw / 2f + 36f, y + 26f)
            canvas.drawRoundRect(rect, 28f, 28f, pillPaint)
            canvas.drawText(headlineText, cx, y, badgePaint)
        }

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, 255, 255, 255)
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "MeasureAnything • AR Estimate (not certified survey)",
            bitmap.width / 2f,
            bitmap.height - 42f,
            footPaint
        )
    }

    fun shareImageAndSummary(context: Context, imagePath: String?, summaryText: String) {
        val intent = Intent(Intent.ACTION_SEND)
        if (!imagePath.isNullOrBlank()) {
            val file = File(imagePath)
            if (file.exists()) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                intent.type = "image/jpeg"
                intent.putExtra(Intent.EXTRA_STREAM, uri)
                intent.putExtra(Intent.EXTRA_TEXT, summaryText)
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                intent.type = "text/plain"
                intent.putExtra(Intent.EXTRA_TEXT, summaryText)
            }
        } else {
            intent.type = "text/plain"
            intent.putExtra(Intent.EXTRA_TEXT, summaryText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Measurement"))
    }
}
