package com.mehrdad.tetroautoplayer

import android.graphics.Bitmap
import android.graphics.Color

/**
 * Reads the 9x9 board and discovers each preview piece from its occupied cells.
 * Piece recognition is shape-agnostic: it does not use a catalogue of named pieces.
 */
object TetroBoardAnalyzer {
    private data class PointN(val x: Float, val y: Float)

    // Calibrated against the current Tetro Tiles screen layout.
    private val pieceSlotCenters = listOf(0.2330f, 0.5253f, 0.7656f)
    private const val PIECE_GRID_COLS = 5
    private const val PIECE_GRID_ROWS = 5
    private const val PIECE_CELL_WIDTH = 0.0506f
    private const val PIECE_CELL_HEIGHT = 0.0230f
    private const val PIECE_GRID_CENTER_Y = 0.8565f


    data class SuggestedGesture(
        val pieceIndex: Int,
        val row: Int,
        val col: Int,
        val fromX: Float,
        val fromY: Float,
        val toX: Float,
        val toY: Float
    )

    /** Re-detects the current screen and converts only the first solver move to screen coordinates. */
    fun firstMove(bitmap: Bitmap): SuggestedGesture? {
        val board = Array(9) { CharArray(9) { '.' } }
        for (row in 0 until 9) {
            for (col in 0 until 9) {
                val x = (bitmap.width * (0.0955f + col * 0.1006f)).toInt().coerceIn(0, bitmap.width - 1)
                val y = (bitmap.height * (0.2923f + row * 0.04557f)).toInt().coerceIn(0, bitmap.height - 1)
                board[row][col] = classifyBoardCell(bitmap.getPixel(x, y))
            }
        }
        val pieces = pieceSlotCenters.map { detectPiece(bitmap, it) }
        val solution = TetroSolver.solve(board.map { it.concatToString() }, pieces) ?: return null
        val move = solution.moves.firstOrNull() ?: return null
        val piece = pieces.getOrNull(move.pieceIndex) ?: return null
        if (piece.isEmpty()) return null
        val pieceHeight = piece.size
        val pieceWidth = piece.maxOf { it.length }
        val targetCenterX = 0.0955f + (move.col + (pieceWidth - 1) / 2f) * 0.1006f
        val targetCenterY = 0.2923f + (move.row + (pieceHeight - 1) / 2f) * 0.04557f
        val sourceCenterX = pieceSlotCenters[move.pieceIndex]
        return SuggestedGesture(
            move.pieceIndex, move.row, move.col,
            bitmap.width * sourceCenterX,
            bitmap.height * PIECE_GRID_CENTER_Y,
            bitmap.width * targetCenterX,
            bitmap.height * targetCenterY
        )
    }

    fun analyze(bitmap: Bitmap): String {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 300 || h < 600) return "تصویر برای تحلیل خیلی کوچک است: ${w}×${h}"

        val board = Array(9) { CharArray(9) { '.' } }
        for (row in 0 until 9) {
            for (col in 0 until 9) {
                val x = (w * (0.0955f + col * 0.1006f)).toInt().coerceIn(0, w - 1)
                val y = (h * (0.2923f + row * 0.04557f)).toInt().coerceIn(0, h - 1)
                board[row][col] = classifyBoardCell(bitmap.getPixel(x, y))
            }
        }

        val report = StringBuilder()
        report.append("تشخیص جدول ۹×۹\n")
        report.append("B = آبی، O = نارنجی، . = خالی\n\n")
        board.forEach { report.append(it.concatToString()).append('\n') }

        report.append("\nتشخیص عمومی قطعات (بدون محدودیت به شکل‌های از پیش تعریف‌شده):\n")
        val detectedPieces = mutableListOf<List<String>>()
        pieceSlotCenters.forEachIndexed { index, centerX ->
            val detected = detectPiece(bitmap, centerX)
            detectedPieces.add(detected)
            report.append("قطعه ${index + 1}: ")
            if (detected.isEmpty()) {
                report.append("تشخیص نشد یا جایگاه خالی است\n")
            } else {
                report.append("${detected.sumOf { row -> row.count { it != '.' } }} خانه\n")
                detected.forEach { report.append(it).append('\n') }
            }
        }

        val solution = TetroSolver.solve(board.map { it.concatToString() }, detectedPieces)
        report.append("\nپیشنهاد حل‌کننده (ردیف و ستون از ۱ تا ۹):\n")
        if (solution == null) {
            report.append("برای وضعیت تشخیص‌داده‌شده راه‌حل معتبری برای هر سه قطعه پیدا نشد. ابتدا دقت تشخیص تصویر را بررسی می‌کنیم.")
        } else {
            solution.moves.forEachIndexed { step, move ->
                report.append("${step + 1}) قطعه ${move.pieceIndex + 1}: ردیف ${move.row + 1}، ستون ${move.col + 1}\n")
            }
            report.append("تعداد ردیف/ستون‌های پاک‌شده در این توالی: ${solution.linesCleared}\n")
        }
        report.append("\nاین مرحله فقط پیشنهاد حرکت می‌دهد؛ هیچ حرکتی روی بازی اجرا نمی‌شود.")
        return report.toString()
    }

    private fun detectPiece(bitmap: Bitmap, slotCenterX: Float): List<String> {
        val occupied = Array(PIECE_GRID_ROWS) { BooleanArray(PIECE_GRID_COLS) }
        val colors = Array(PIECE_GRID_ROWS) { CharArray(PIECE_GRID_COLS) { '.' } }

        for (row in 0 until PIECE_GRID_ROWS) {
            for (col in 0 until PIECE_GRID_COLS) {
                val nx = slotCenterX + (col - 2) * PIECE_CELL_WIDTH
                val ny = PIECE_GRID_CENTER_Y + (row - 2) * PIECE_CELL_HEIGHT
                val cx = (bitmap.width * nx).toInt()
                val cy = (bitmap.height * ny).toInt()
                if (isColoredBlock(bitmap, cx, cy)) {
                    occupied[row][col] = true
                    colors[row][col] = classifyPieceColor(bitmap.getPixel(
                        cx.coerceIn(0, bitmap.width - 1),
                        cy.coerceIn(0, bitmap.height - 1)
                    ))
                }
            }
        }

        val cells = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until PIECE_GRID_ROWS) {
            for (c in 0 until PIECE_GRID_COLS) {
                if (occupied[r][c]) cells.add(r to c)
            }
        }
        if (cells.isEmpty()) return emptyList()

        val minRow = cells.minOf { it.first }
        val maxRow = cells.maxOf { it.first }
        val minCol = cells.minOf { it.second }
        val maxCol = cells.maxOf { it.second }

        val result = mutableListOf<String>()
        for (r in minRow..maxRow) {
            val line = buildString {
                for (c in minCol..maxCol) append(if (occupied[r][c]) colors[r][c] else '.')
            }
            result.add(line)
        }
        return result
    }

    /**
     * Samples a small 3x3 patch around a cell center. This tolerates slight
     * alignment errors and recognizes any sufficiently saturated block color.
     */
    private fun isColoredBlock(bitmap: Bitmap, centerX: Int, centerY: Int): Boolean {
        var coloredSamples = 0
        val dx = (bitmap.width * PIECE_CELL_WIDTH * 0.14f).toInt().coerceAtLeast(1)
        val dy = (bitmap.height * PIECE_CELL_HEIGHT * 0.14f).toInt().coerceAtLeast(1)
        for (oy in -1..1) {
            for (ox in -1..1) {
                val x = (centerX + ox * dx).coerceIn(0, bitmap.width - 1)
                val y = (centerY + oy * dy).coerceIn(0, bitmap.height - 1)
                val hsv = FloatArray(3)
                Color.colorToHSV(bitmap.getPixel(x, y), hsv)
                if (hsv[1] >= 0.22f && hsv[2] >= 0.28f) coloredSamples++
            }
        }
        return coloredSamples >= 3
    }

    private fun classifyPieceColor(color: Int): Char {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        val hue = hsv[0]
        return when {
            hue >= 185f && hue <= 255f -> 'B'
            hue <= 45f || hue >= 345f -> 'O'
            else -> 'X'
        }
    }

    private fun classifyBoardCell(color: Int): Char {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        if (max < 135 || max - min < 65 || g < 85) return '.'
        return if (b > r * 1.18 && b > g * 1.08) 'B'
        else if (r > b * 1.35) 'O'
        else '.'
    }
}
