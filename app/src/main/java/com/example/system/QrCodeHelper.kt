package com.example.system

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import kotlin.math.min

object QrCodeHelper {

    /**
     * Generates a styled cyber QR code representation bitmap.
     * Uses deterministic cellular matrix encoding with position detection patterns.
     */
    fun generateStyledQrBitmap(
        content: String,
        size: Int = 512,
        primaryColor: Int = Color.parseColor("#00F0FF"),
        backgroundColor: Int = Color.parseColor("#0C1322")
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)

        val matrixSize = 25
        val cellSize = size.toFloat() / matrixSize
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = primaryColor
            style = Paint.Style.FILL
        }

        // Draw background subtle grid
        val gridPaint = Paint().apply {
            color = Color.parseColor("#15233C")
            strokeWidth = 1f
        }
        for (i in 0..matrixSize) {
            canvas.drawLine(i * cellSize, 0f, i * cellSize, size.toFloat(), gridPaint)
            canvas.drawLine(0f, i * cellSize, size.toFloat(), i * cellSize, gridPaint)
        }

        // Generate deterministic bit pattern from content hash + characters
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(content.toByteArray(StandardCharsets.UTF_8))
        val grid = Array(matrixSize) { BooleanArray(matrixSize) }

        // Finder patterns (top-left, top-right, bottom-left)
        fun setFinder(startX: Int, startY: Int) {
            for (x in 0 until 7) {
                for (y in 0 until 7) {
                    val rX = startX + x
                    val rY = startY + y
                    if (x == 0 || x == 6 || y == 0 || y == 6 || (x in 2..4 && y in 2..4)) {
                        grid[rY][rX] = true
                    }
                }
            }
        }

        setFinder(0, 0)
        setFinder(matrixSize - 7, 0)
        setFinder(0, matrixSize - 7)

        // Alignment & Timing lines
        for (i in 0 until matrixSize) {
            if (i % 2 == 0) {
                grid[6][i] = true
                grid[i][6] = true
            }
        }

        // Fill data based on content bytes
        var bitIndex = 0
        val contentBytes = content.toByteArray()
        for (y in 0 until matrixSize) {
            for (x in 0 until matrixSize) {
                // Skip finder areas
                val inTopLeft = x < 8 && y < 8
                val inTopRight = x >= matrixSize - 8 && y < 8
                val inBottomLeft = x < 8 && y >= matrixSize - 8
                if (inTopLeft || inTopRight || inBottomLeft) continue

                val hashByte = hash[bitIndex % hash.size].toInt()
                val charByte = if (contentBytes.isNotEmpty()) contentBytes[bitIndex % contentBytes.size].toInt() else 0
                val bitVal = ((hashByte xor charByte xor (x * 31 + y * 17)) and 1) == 1
                grid[y][x] = bitVal
                bitIndex++
            }
        }

        // Draw cells with sleek rounded cyber corners
        val cornerRadius = cellSize * 0.35f
        for (y in 0 until matrixSize) {
            for (x in 0 until matrixSize) {
                if (grid[y][x]) {
                    val left = x * cellSize + (cellSize * 0.08f)
                    val top = y * cellSize + (cellSize * 0.08f)
                    val right = (x + 1) * cellSize - (cellSize * 0.08f)
                    val bottom = (y + 1) * cellSize - (cellSize * 0.08f)
                    val rect = RectF(left, top, right, bottom)
                    canvas.drawRoundRect(rect, cornerRadius, cornerRadius, paint)
                }
            }
        }

        // Inner glowing core accent in finder centers
        val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00FF9D")
        }
        fun drawFinderCore(centerX: Float, centerY: Float) {
            val r = cellSize * 0.9f
            canvas.drawCircle(centerX, centerY, r, centerPaint)
        }
        drawFinderCore(3.5f * cellSize, 3.5f * cellSize)
        drawFinderCore((matrixSize - 3.5f) * cellSize, 3.5f * cellSize)
        drawFinderCore(3.5f * cellSize, (matrixSize - 3.5f) * cellSize)

        return bitmap
    }
}
