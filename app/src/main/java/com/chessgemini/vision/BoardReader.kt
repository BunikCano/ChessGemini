package com.chessgemini.vision

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import kotlin.math.abs

object BoardReader {

    // Screenshot_2026-12-27 referanslı ilk kalibrasyon (720x1650)
    fun defaultChessComRect(): RectF = RectF(0f, 575f, 720f, 1295f)

    data class SquareTemplate(
        val pieceChar: Char, // 'P','N','B','R','Q','K','p','n','b','r','q','k'
        val lumaMap: FloatArray // 16x16 normalize edilmiş merkez parlaklık/şekil
    )

    // İsteğe bağlı: kullanıcının ilk kurulumda veya temada öğrettiği şablonlar
    private val templates = mutableListOf<SquareTemplate>()

    fun registerTemplate(pieceChar: Char, cellBitmap: Bitmap) {
        val map = extractCenterGrid(cellBitmap, 16)
        templates.removeAll { it.pieceChar == pieceChar }
        templates.add(SquareTemplate(pieceChar, map))
    }

    /**
     * Tam ekran bitmap'ten 8x8 kareyi kırpıp FEN yerleşimi üretir.
     * isFlipped = true ise Siyah alttadır.
     */
    fun readFenPlacement(
        screenBitmap: Bitmap,
        boardRect: RectF = defaultChessComRect(),
        isFlipped: Boolean = false
    ): String {
        val left = boardRect.left.toInt().coerceIn(0, screenBitmap.width - 1)
        val top = boardRect.top.toInt().coerceIn(0, screenBitmap.height - 1)
        val right = boardRect.right.toInt().coerceIn(left + 1, screenBitmap.width)
        val bottom = boardRect.bottom.toInt().coerceIn(top + 1, screenBitmap.height)

        val boardBmp = Bitmap.createBitmap(screenBitmap, left, top, right - left, bottom - top)
        val cellW = boardBmp.width / 8f
        val cellH = boardBmp.height / 8f

        val rows = Array(8) { CharArray(8) { '.' } }

        try {
            for (r in 0 until 8) {
                for (c in 0 until 8) {
                    val sx = (c * cellW).toInt()
                    val sy = (r * cellH).toInt()
                    val cw = cellW.toInt().coerceAtLeast(1)
                    val ch = cellH.toInt().coerceAtLeast(1)

                    val cell = Bitmap.createBitmap(boardBmp, sx, sy, cw, ch)
                    val piece = classifyCell(cell, isLightSquare = (r + c) % 2 == 0)
                    cell.recycle()

                    val targetR = if (isFlipped) 7 - r else r
                    val targetC = if (isFlipped) 7 - c else c
                    rows[targetR][targetC] = piece
                }
            }
        } finally {
            boardBmp.recycle()
        }

        return rows.joinToString("/") { row ->
            val sb = StringBuilder()
            var empty = 0
            for (ch in row) {
                if (ch == '.') {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(ch)
                }
            }
            if (empty > 0) sb.append(empty)
            sb.toString()
        }
    }

    private fun classifyCell(cell: Bitmap, isLightSquare: Boolean): Char {
        val centerGrid = extractCenterGrid(cell, 16)
        val borderLuma = averageBorderLuma(cell)
        val centerLuma = centerGrid.average().toFloat()

        // 1. Boş kare kontrolü: merkez ile kenar parlaklık farkı küçükse boş say
        val contrast = abs(centerLuma - borderLuma)
        if (contrast < 0.08f) return '.'

        // 2. Şablon varsa en yakın taşı bul
        if (templates.isNotEmpty()) {
            var bestChar = '.'
            var bestDist = Float.MAX_VALUE
            for (tpl in templates) {
                val dist = l1Distance(centerGrid, tpl.lumaMap)
                if (dist < bestDist) {
                    bestDist = dist
                    bestChar = tpl.pieceChar
                }
            }
            if (bestDist < 0.22f) return bestChar
        }

        // 3. Şablon yoksa kaba renk fallback (sadece test amaçlı)
        val isWhitePiece = centerLuma > (if (isLightSquare) 0.62f else 0.52f)
        return if (isWhitePiece) 'P' else 'p'
    }

    private fun extractCenterGrid(cell: Bitmap, size: Int): FloatArray {
        val insetX = (cell.width * 0.15f).toInt()
        val insetY = (cell.height * 0.15f).toInt()
        val cropW = (cell.width - insetX * 2).coerceAtLeast(1)
        val cropH = (cell.height - insetY * 2).coerceAtLeast(1)

        val cropped = Bitmap.createBitmap(cell, insetX, insetY, cropW, cropH)
        val scaled = Bitmap.createScaledBitmap(cropped, size, size, true)
        cropped.recycle()

        val pixels = IntArray(size * size)
        scaled.getPixels(pixels, 0, size, 0, 0, size, size)
        scaled.recycle()

        return FloatArray(pixels.size) { i ->
            val p = pixels[i]
            val luma = (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f
            luma
        }
    }

    private fun averageBorderLuma(cell: Bitmap): Float {
        val w = cell.width
        val h = cell.height
        var sum = 0f
        var count = 0
        for (x in 0 until w step 2) {
            sum += lumaAt(cell, x, 1)
            sum += lumaAt(cell, x, (h - 2).coerceAtLeast(0))
            count += 2
        }
        return if (count == 0) 0.5f else sum / count
    }

    private fun lumaAt(bmp: Bitmap, x: Int, y: Int): Float {
        val p = bmp.getPixel(x.coerceIn(0, bmp.width - 1), y.coerceIn(0, bmp.height - 1))
        return (0.299f * Color.red(p) + 0.587f * Color.green(p) + 0.114f * Color.blue(p)) / 255f
    }

    private fun l1Distance(a: FloatArray, b: FloatArray): Float {
        val n = minOf(a.size, b.size)
        var sum = 0f
        for (i in 0 until n) sum += abs(a[i] - b[i])
        return sum / n
    }
}
