package com.mehrdad.tetroautoplayer

import android.graphics.Bitmap

object TetroBoardAnalyzer {
    private data class PointN(val x: Float, val y: Float)

    private val pieceCenters = listOf(
        listOf(
            PointN(0.1823f, 0.8450f), PointN(0.2330f, 0.8450f),
            PointN(0.2836f, 0.8450f), PointN(0.2836f, 0.8680f)
        ),
        listOf(
            PointN(0.4747f, 0.8450f), PointN(0.5253f, 0.8450f),
            PointN(0.4747f, 0.8680f)
        ),
        listOf(
            PointN(0.7149f, 0.8570f), PointN(0.7656f, 0.8570f),
            PointN(0.8162f, 0.8570f)
        )
    )

    fun analyze(bitmap: Bitmap): String {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 300 || h < 600) return "تصویر برای تحلیل خیلی کوچک است: ${w}×${h}"

        val board = Array(9) { CharArray(9) { '.' } }
        for (row in 0 until 9) {
            for (col in 0 until 9) {
                val x = (w * (0.0955f + col * 0.1006f)).toInt().coerceIn(0, w - 1)
                val y = (h * (0.2923f + row * 0.04557f)).toInt().coerceIn(0, h - 1)
                board[row][col] = classify(bitmap.getPixel(x, y))
            }
        }

        val report = StringBuilder()
        report.append("تشخیص جدول ۹×۹\n")
        report.append("B = خانه آبی، O = خانه نارنجی، . = خالی\n\n")
        board.forEach { report.append(it.concatToString()).append('\n') }
        report.append("\nقطعات پایین صفحه:\n")
        pieceCenters.forEachIndexed { index, centers ->
            val cells = centers.mapNotNull { p ->
                val x = (w * p.x).toInt().coerceIn(0, w - 1)
                val y = (h * p.y).toInt().coerceIn(0, h - 1)
                val color = classify(bitmap.getPixel(x, y))
                if (color == '.') null else color
            }
            report.append("قطعه ${index + 1}: ${cells.size} خانه ")
            report.append(if (cells.isEmpty()) "(تشخیص نشد)" else cells.joinToString(""))
            report.append('\n')
        }
        report.append("\nاین نسخه فقط وضعیت تصویر را تشخیص می‌دهد؛ هنوز حرکت خودکار انجام نمی‌دهد.")
        return report.toString()
    }

    private fun classify(color: Int): Char {
        val r = android.graphics.Color.red(color)
        val g = android.graphics.Color.green(color)
        val b = android.graphics.Color.blue(color)
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        if (max < 135 || max - min < 65 || g < 85) return '.'
        return if (b > r * 1.18 && b > g * 1.08) 'B'
        else if (r > b * 1.35) 'O'
        else '.'
    }
}
