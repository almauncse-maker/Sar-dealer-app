package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PhotoWatermarkHelper {
  /**
   * Decodes captured/picked URI, applies EXIF orientation, scales down to max 960px,
   * burns a visible Date, Time, Union, Dealer, and GPS Lat/Long watermark bar onto the photo,
   * and iteratively compresses JPEG to stay <= ~100 KB.
   */
  fun createWatermarkedInspectionPhoto(
    context: Context,
    sourceUri: Uri?,
    dealerName: String,
    unionName: String,
    latitude: Double,
    longitude: Double,
  ): String {
    val decoded = if (sourceUri != null) {
      runCatching {
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
          BitmapFactory.decodeStream(input)
        }
      }.getOrNull()
    } else {
      null
    }

    val orientedBitmap = if (decoded != null && sourceUri != null) {
      applyExifOrientation(context, sourceUri, decoded)
    } else {
      null
    }

    val rawBitmap = orientedBitmap ?: createFallbackInspectionBitmap(dealerName)

    val maxDim = 960
    val scale = minOf(maxDim.toFloat() / rawBitmap.width, maxDim.toFloat() / rawBitmap.height, 1f)
    val targetW = (rawBitmap.width * scale).toInt().coerceAtLeast(320)
    val targetH = (rawBitmap.height * scale).toInt().coerceAtLeast(240)
    val scaled = Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
    val mutable = scaled.copy(Bitmap.Config.ARGB_8888, true)

    val canvas = Canvas(mutable)
    val barHeight = (targetH * 0.20f).coerceIn(72f, 150f)
    val bgPaint = Paint().apply {
      color = Color.argb(200, 15, 23, 42)
      style = Paint.Style.FILL
    }
    canvas.drawRect(0f, targetH - barHeight, targetW.toFloat(), targetH.toFloat(), bgPaint)

    val textPaint = Paint().apply {
      color = Color.WHITE
      textSize = (barHeight * 0.21f).coerceIn(14f, 26f)
      isAntiAlias = true
      isFakeBoldText = true
    }
    val subPaint = Paint().apply {
      color = Color.parseColor("#A7F3D0")
      textSize = (barHeight * 0.19f).coerceIn(12f, 22f)
      isAntiAlias = true
    }

    val timestamp = SimpleDateFormat("dd/MM/yyyy hh:mm:ss a", Locale.getDefault()).format(Date())
    val gpsLine = String.format(Locale.US, "GPS: %.5f° N, %.5f° E", latitude, longitude)

    val padX = 16f
    val startY = targetH - barHeight + textPaint.textSize + 8f
    canvas.drawText("মাঠ পরিদর্শন: $dealerName (ইউনিয়ন: $unionName)", padX, startY, textPaint)
    canvas.drawText("সময়: $timestamp", padX, startY + textPaint.textSize + 6f, subPaint)
    canvas.drawText(gpsLine, padX, startY + (textPaint.textSize + 6f) * 2f, subPaint)

    val outDir = File(context.filesDir, "inspections").apply { mkdirs() }
    val outFile = File(outDir, "saao_inspect_${System.currentTimeMillis()}.jpg")

    var quality = 85
    val baos = ByteArrayOutputStream()
    do {
      baos.reset()
      mutable.compress(Bitmap.CompressFormat.JPEG, quality, baos)
      quality -= 10
    } while (baos.size() > 102_400 && quality >= 25)

    FileOutputStream(outFile).use { fos ->
      fos.write(baos.toByteArray())
    }
    return outFile.absolutePath
  }

  private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
    val orientation = runCatching {
      context.contentResolver.openInputStream(uri)?.use { stream ->
        ExifInterface(stream).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL,
        )
      }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val degrees = when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> 90f
      ExifInterface.ORIENTATION_ROTATE_180 -> 180f
      ExifInterface.ORIENTATION_ROTATE_270 -> 270f
      else -> 0f
    }
    if (degrees == 0f) return bitmap
    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  }

  private fun createFallbackInspectionBitmap(dealerName: String): Bitmap {
    val bmp = Bitmap.createBitmap(720, 540, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    c.drawColor(Color.parseColor("#ECFDF5"))
    val p = Paint().apply {
      color = Color.parseColor("#15803D")
      textSize = 28f
      isAntiAlias = true
      isFakeBoldText = true
    }
    c.drawText("গোডাউন সরেজমিন পরিদর্শন ছবি", 120f, 220f, p)
    c.drawText(dealerName, 120f, 270f, p)
    return bmp
  }
}
